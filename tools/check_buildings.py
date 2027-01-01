"""Generates every kind of building in its own landscape with the real Minecraft 1.21.11 engine, and compares each block with the plan.

    python tools/check_buildings.py [--seed 11] [--each 1] [--servers 8] [--only id id ...]

check_worldgen.py shows that buildings appear. This shows what the landscape has done to them: Minecraft decorates one chunk after another, so rocks and trees can
grow into a building that is there already. For every building it tells whether its altars, seals, inscriptions and chests are still there, whether the plugin can
recognize it, whether somebody can get in from outside, and how many blocks are not as planned. Rare buildings get the same chance as common ones for this.
Needs the same things as check_worldgen.py. The first run looks for the buildings and remembers where they are, which takes about four minutes. With --again, only the
buildings themselves are generated, which is enough as long as no biome and no structure set has changed.
"""

import argparse
import collections
import json
import shutil
import sys
import time
from concurrent.futures import ProcessPoolExecutor

import numpy

from burgen import catalog, engine, spots, structures
from burgen.inspect_structures import passable
from burgen.placing import turned

STONES = ("altar", "seal", "relic", "bell", "key")
GROUPS = {"overworld": ("overworld", "overworld_caves"), "nether": ("nether",), "end": ("end",)}
INDEX = json.loads((engine.PROJECT / "src/main/resources/structure-index.json").read_text("utf-8"))
NUMBER = {entry.id: number for number, entry in enumerate(catalog.everything())}
SAME = {("grass_block", "dirt"), ("mycelium", "dirt"), ("warped_nylium", "netherrack"), ("crimson_nylium", "netherrack"), ("podzol", "dirt")}


def fair(only):
    """All kinds of buildings are equally likely, or only some exist."""
    def change(folder):
        for path in (folder / "packs/worldgen/data/burfinal/worldgen/structure_set").glob("*.json"):
            rule = json.loads(path.read_text("utf-8"))
            chosen = [{**one, "weight": 1} for one in rule["structures"] if not only or one["structure"].split(":")[1] in only]
            rule["structures"] = chosen or [{**rule["structures"][0], "weight": 1}]
            path.write_text(json.dumps(rule), "utf-8")
    return change


def starts(job):
    seed, dimension, part, places, only, paths, classes = job
    load = [f"execute in burfinal:{dimension} run forceload add {x * 16} {z * 16}" for x, z in places]
    result = engine.run(f"buildings_find_{dimension}_{seed}_{part}", seed, [load], paths, classes, (dimension,), ticks=10, timeout=270, memory="4G", extra=fair(only))
    found = []
    for position, chunk in engine.read_chunks(engine.region_folder(result.folder, dimension), set(places)):
        for key, start in chunk["structures"]["starts"].items():
            if start.get("id") != "INVALID":
                found.append((dimension, key.split(":")[1], [[int(value) for value in child["BB"]] for child in start["Children"][:2 if INDEX[key.split(":")[1]]["split"] else 1]]))
    shutil.rmtree(result.folder / "universe", ignore_errors=True)
    return result.errors[:3], found


def look(job):
    seed, dimension, part, wanted, only, paths, classes = job
    low, height = engine.DIMENSIONS[dimension]
    load, areas = [], []
    for name, boxes in wanted:
        x1, z1, x2, z2 = min(b[0] for b in boxes) - 14, min(b[2] for b in boxes) - 14, max(b[3] for b in boxes) + 14, max(b[5] for b in boxes) + 14
        load += engine.forceload(dimension, x1, z1, x2, z2)
        areas.append({(x, z) for x in range(x1 >> 4, (x2 >> 4) + 1) for z in range(z1 >> 4, (z2 >> 4) + 1)})
    result = engine.run(f"buildings_look_{dimension}_{seed}_{part}", seed, [load], paths, classes, (dimension,), ticks=20, timeout=280, memory="5G", extra=fair(only))
    names, chunks = engine.Names(), {}
    for position, chunk in engine.read_chunks(engine.region_folder(result.folder, dimension), set().union(*areas)):
        chunks[position] = engine.read_blocks(chunk, dimension, names)
    known = names.list()
    open_ = numpy.array([passable(str(name)) for name in known])
    report = [examine(name, boxes, area, chunks, known, open_, low, height) for (name, boxes), area in zip(wanted, areas)]
    shutil.rmtree(result.folder / "universe", ignore_errors=True)
    return result.errors[:3], report


def examine(name, boxes, area, chunks, known, open_, low, height):
    index = INDEX[name]
    if not area <= chunks.keys():
        return {"name": name, "problem": f"{len(area - chunks.keys())} chunks were not generated"}
    left, front = min(x for x, _ in area) * 16, min(z for _, z in area) * 16
    wide_, deep_ = (max(x for x, _ in area) + 1) * 16 - left, (max(z for _, z in area) + 1) * 16 - front
    world = numpy.zeros((height, deep_, wide_), numpy.int32)
    for x, z in area:
        world[:, z * 16 - front:z * 16 - front + 16, x * 16 - left:x * 16 - left + 16] = chunks[x, z]
    x0, y0, z0 = (min(box[axis] for box in boxes) for axis in range(3))
    wide, _, long = index["size"]

    def spot(x, y, z, turn):
        tx, tz = turned(x, z, wide, long, turn)
        return y0 + y - low, z0 + tz - front, x0 + tx - left

    def at(x, y, z, turn):
        try:
            return str(known[world[spot(x, y, z, turn)]])
        except IndexError:
            return "nothing"

    shares = [sum(at(x, y, z, turn) == block for x, y, z, block in index["prints"]) / len(index["prints"]) for turn in range(4)]
    turn = max(range(4), key=shares.__getitem__)
    entry = catalog.everything()[NUMBER[name]]
    built = catalog.make(entry)
    extra = index["ground"] - built["ground"]
    joints = {tuple(joint[:3]) for joint in index["joints"]}
    filled, broken = collections.Counter(), collections.Counter()
    for (x, y, z), state in built["blocks"].items():
        wanted, found = state.removeprefix("minecraft:").split("[")[0], at(x, y + extra, z, turn)
        if wanted != found and (x, y + extra, z) not in joints and (wanted, found) not in SAME:
            if wanted in ("air", "cave_air", "void_air"):
                if found in ("air", "cave_air") or wanted == "void_air" and found == "water":
                    continue
                filled[found] += 1
            else:
                broken[wanted, found] += 1
    lost = {role: sum(at(*place, turn) != "lodestone" for place in places) for role, places in index["markers"].items() if role in STONES}
    chests = sum(at(*chest[:3], turn) not in ("chest", "barrel") for chest in index["chests"])
    # Everything through which a player can move, from outside to the stones and chests.
    free = open_[world]
    free = free[:-1] & free[1:]
    reached = numpy.zeros_like(free)
    reached[-1] = free[-1]
    for side in (numpy.s_[:, 0], numpy.s_[:, -1], numpy.s_[:, :, 0], numpy.s_[:, :, -1]):
        reached[side] = free[side]
    while True:
        more = reached.copy()
        for axis in range(3):
            forward, backward = [slice(None)] * 3, [slice(None)] * 3
            forward[axis], backward[axis] = slice(1, None), slice(None, -1)
            more[tuple(forward)] |= reached[tuple(backward)]
            more[tuple(backward)] |= reached[tuple(forward)]
        more &= free
        if (more == reached).all():
            break
        reached = more

    def near(place):
        y, z, x = spot(*place, turn)
        return bool(reached[max(0, y - 2):y + 2, max(0, z - 2):z + 3, max(0, x - 2):x + 3].any())

    goals = [("chest", chest[:3]) for chest in index["chests"]] + [(role, place) for role in (*STONES, "boss", "entrance") for place in index["markers"].get(role, ())]
    closed = collections.Counter(role for role, place in goals if not near(place))
    return {"name": name, "place": index["place"], "at": [x0 + wide // 2, y0 + index["ground"] + 1, z0 + long // 2], "blocks": len(built["blocks"]), "turn": turn,
            "recognized": shares[turn] >= 0.5 and shares[turn] - sorted(shares)[-2] >= 0.25, "share": round(shares[turn], 2),
            "lost": {role: count for role, count in lost.items() if count}, "chests": chests, "closed": dict(closed), "filled": sum(filled.values()), "broken": sum(broken.values()),
            "with": [(str(block), count) for block, count in filled.most_common(5)], "instead": [(*pair, count) for pair, count in broken.most_common(5)]}


def main():
    options = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    options.add_argument("--seed", type=int, default=11)
    options.add_argument("--each", type=int, default=1, help="how many buildings of every kind")
    options.add_argument("--cells", type=int, default=9, help="cells of the structure grid from the middle to every side")
    options.add_argument("--servers", type=int, default=12, help="how many run at the same time. Each needs up to 5 GB")
    options.add_argument("--only", nargs="*", default=[])
    options.add_argument("--again", action="store_true", help="use the places that the last run has found")
    options.add_argument("--rounds", type=int, default=3, help="how often to look for the kinds that are still missing, further away each time")
    options.add_argument("--json", default="build/buildings.json")
    options = options.parse_args()
    paths, classes = engine.classpath(), engine.compile_starter()
    kinds = set(options.only) or set(INDEX)
    seed, errors, found, places_file = options.seed, [], {}, engine.PROJECT / "build/buildings-found.json"
    began = time.time()
    if options.again:
        found = json.loads(places_file.read_text("utf-8"))
    with ProcessPoolExecutor(options.servers) as pool:
        for step in range(0 if options.again else options.rounds):
            # From the second round on, only the missing kinds exist. Everything else would take their place.
            missing = kinds - found.keys()
            if not missing:
                break
            only, jobs = missing if step or options.only else set(), []
            for dimension, groups in GROUPS.items():
                for group in groups:
                    if any(INDEX[name]["set"] == group for name in missing):
                        cells = options.cells + 5 * step if group == dimension else 4 + 3 * step
                        inner = set(spots.spots(group, seed, cells - 5)) if step and group == dimension and not options.only else set()
                        places = [place for place in spots.spots(group, seed, cells) if place not in inner or step == 1]
                        size = 40 if dimension == "overworld" else 100
                        parts = (len(places) - 1) // size + 1
                        jobs += [(seed, dimension, f"{group}_{part}", places[part::parts], only, paths, classes) for part in range(parts)]
            for (_, _, _, _, rule, _, _), (wrong, some) in zip(jobs, pool.map(starts, jobs)):
                errors += wrong
                for dimension, name, boxes in some:
                    if name in missing:
                        found.setdefault(name, []).append((dimension, boxes, sorted(rule)))
            print(f"{time.time() - began:.0f} s: {len(found)} of {len(kinds)} kinds found. Missing: {', '.join(sorted(kinds - found.keys())) or '-'}", flush=True)
        if not options.again and not options.only:
            places_file.write_text(json.dumps(found), "utf-8")
        work = collections.defaultdict(list)
        for name in sorted(found.keys() & kinds):
            for dimension, boxes, rule in found[name][:options.each]:
                work[dimension, tuple(rule)].append((name, boxes))
        jobs = []
        for (dimension, rule), buildings in work.items():
            parts = (len(buildings) - 1) // (5 if dimension == "overworld" else 9) + 1
            buildings.sort(key=lambda one: -INDEX[one[0]]["size"][0] * INDEX[one[0]]["size"][2])
            jobs += [(seed, dimension, f"{len(rule)}_{part}", buildings[part::parts], set(rule), paths, classes) for part in range(parts)]
        report = []
        for wrong, some in pool.map(look, jobs):
            errors += wrong
            report += some
    (engine.PROJECT / options.json).write_text(json.dumps(report), "utf-8")
    bad = 0
    for one in sorted(report, key=lambda one: -(one.get("filled", 0) + one.get("broken", 0)) / one.get("blocks", 1)):
        serious = "problem" in one or one["lost"] or one["chests"] or one["closed"] or not one["recognized"]
        bad += bool(serious)
        if serious or one["filled"] + one["broken"] > one["blocks"] * 0.005:
            print("BAD " if serious else "    ", {key: value for key, value in one.items() if value not in ({}, 0)})
    print(f"{time.time() - began:.0f} s: {len(report)} buildings examined, {bad} with something important missing, {sum(not (one.get('filled') or one.get('broken')) for one in report)} without any difference, "
          f"{len(errors)} errors {errors[:2]}")
    sys.exit(bool(errors))


if __name__ == "__main__":
    main()
