"""Generates the embedded datapack with the real Minecraft 1.21.11 engine and several seeds, and checks the result.

    python tools/check_worldgen.py --seeds 11 22 33 [--cells 5] [--servers 6] [--write docs/LOKASI-UJI.md]

It needs Python 3 with NumPy, Java 21 or newer, and a Minecraft launcher that has downloaded version 1.21.11. Nothing is downloaded and the launcher folder is
only read. No window opens and no server port is used: this is the game test server that Mojang ships inside the client. One seed takes about three minutes.

For every seed it asks the game where each biome is, and generates every chunk in which a structure may begin in the middle of the world. This proves that the
datapack is valid and that biomes and structures really generate. It does NOT prove that Paper finds the pack inside the plugin, and it does not show what a
player sees. Both stay manual tests.
"""

import argparse
import collections
import json
import shutil
import statistics
import time
from concurrent.futures import ThreadPoolExecutor

from burgen import engine, spots

INDEX = json.loads((engine.PROJECT / "src/main/resources/structure-index.json").read_text("utf-8"))
TERRAINS = engine.PROJECT / "src/main/resources/content/terrains"
GROUPS = {"overworld": ("overworld", "overworld_caves"), "nether": ("nether",), "end": ("end",)}
# Loading a chunk of the Overworld costs much more, so its places are split over more servers.
SPOTS = {"overworld": 40, "nether": 130, "end": 130}


def biomes(dimension):
    source = json.loads((engine.PACK / f"data/burfinal/dimension/{dimension}.json").read_text("utf-8"))["generator"]["biome_source"]
    return sorted({entry["biome"].removeprefix("burfinal:") for entry in source["biomes"]})


def names():
    """What players read, by the ID of the biome."""
    found = {}
    for file in TERRAINS.glob("*.yml"):
        lines = dict(line.split(": ", 1) for line in file.read_text("utf-8").splitlines() if line.startswith(("id: ", "name: ", "signature: ")))
        found[lines["id"].removeprefix("burfinal:")] = (lines["name"].strip('"'), lines.get("signature") == "true")
    return found


def locate(seed, dimension, paths, classes):
    wanted = biomes(dimension)
    questions = engine.ask({name: f"locate biome burfinal:{name}" for name in wanted}, dimension, 310 if dimension == "overworld" else 250)
    result = engine.run(f"biomes_{dimension}_{seed}", seed, questions, paths, classes, (dimension,), ticks=100, timeout=270)
    return result, {name: engine.answer_position(result.storage.get(name)) for name in wanted}


def begin(seed, dimension, group, part, places, paths, classes):
    """Everything that begins in the given chunks: its name, its chunk and the boxes of its parts."""
    load = [f"execute in burfinal:{dimension} run forceload add {x * 16} {z * 16}" for x, z in places]
    result = engine.run(f"starts_{group}_{seed}_{part}", seed, [load], paths, classes, (dimension,), ticks=10, timeout=270, memory="4G")
    starts, seen = [], 0
    for position, chunk in engine.read_chunks(engine.region_folder(result.folder, dimension), set(places)):
        seen += 1
        for key, start in chunk["structures"]["starts"].items():
            if start.get("id") != "INVALID":
                starts.append((key.split(":")[1], position, [[int(value) for value in child["BB"]] for child in start["Children"][:2]]))
    return result, seen, starts


def around(boxes):
    return [min(box[axis] for box in boxes) if axis < 3 else max(box[axis] for box in boxes) for axis in range(6)]


def overlaps(one, other):
    return all(one[axis] <= other[axis + 3] and other[axis] <= one[axis + 3] for axis in range(3))


def table(seed, located, starts):
    """The first seed as a page for whoever tests in the game."""
    called = names()
    located = {dimension: {name: place for name, place in found.items() if name in called} for dimension, found in located.items()}
    lines = [f"# Test locations for seed `{seed}`", "",
             "This page is written by `tools/check_worldgen.py` from worlds that the real Minecraft 1.21.11 engine generated. The coordinates are only valid for this seed and",
             "the default world generation settings. In any other world, use `/locate biome burfinal:<id>` or `/burfinal structure locate <id>` from inside the dimension.", "",
             "Enter the dimension first with `/burfinal world enter <overworld|nether|end>`, then switch to spectator mode and use the `/tp` commands in the tables.", ""]
    for dimension in engine.DIMENSIONS:
        lines += [f"## {dimension.capitalize()}", "", "### Biomes", "", "| Biome | ID | Command |", "|---|---|---|"]
        for name, place in sorted(located[dimension].items(), key=lambda one: (not called[one[0]][1], called[one[0]][0])):
            title, signature = called[name]
            where = f"`/tp {place[0]} {place[1] if place[1] is not None else 160} {place[2]}`" if place else "none within 6400 blocks"
            lines.append(f"| {f'**{title}** (main)' if signature else title} | `{name}` | {where} |")
        nearest = {}
        for name, _, boxes in starts[dimension]:
            box = around(boxes)
            middle = ((box[0] + box[3]) // 2, box[4] + 12, (box[2] + box[5]) // 2)
            far = middle[0] ** 2 + middle[2] ** 2
            if name not in nearest or far < nearest[name][0]:
                nearest[name] = far, middle
        lines += ["", "### Structures closest to the middle of the world", "", "| Structure | Rarity | Boss | Command |", "|---|---|---|---|"]
        for name, (_, (x, y, z)) in sorted(nearest.items(), key=lambda one: one[1][0]):
            entry = INDEX[name]
            lines.append(f"| `{name}` | {entry['tier'].lower()} | {'`' + entry['boss'].removeprefix('burfinal:') + '`' if entry['boss'] else '-'} | `/tp {x} {y} {z}` |")
        lines.append("")
    return "\n".join(lines)


def main():
    options = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    options.add_argument("--seeds", type=int, nargs="+", default=[11])
    options.add_argument("--cells", type=int, default=5, help="cells of the structure grid from the middle to every side")
    options.add_argument("--servers", type=int, default=6, help="how many run at the same time. Each needs up to 4 GB")
    options.add_argument("--write", help="writes the places of the first seed into this file")
    options = options.parse_args()
    paths, classes = engine.classpath(), engine.compile_starter()
    began, problems = time.time(), []
    located, starts, seen = {}, collections.defaultdict(list), collections.Counter()

    def job(work):
        kind, seed, dimension, *rest = work
        result, *found = locate(seed, dimension, paths, classes) if kind == "biomes" else begin(seed, dimension, *rest, paths, classes)
        shutil.rmtree(result.folder / "universe", ignore_errors=True)
        return work, result, found

    # The slow ones first, so that no server waits at the end.
    jobs = [("starts", seed, dimension, group, part, list(all_spots)[part * SPOTS[dimension]:(part + 1) * SPOTS[dimension]])
            for seed in options.seeds for dimension, groups in GROUPS.items() for group in groups for all_spots in [list(spots.spots(group, seed, options.cells))]
            for part in range((len(all_spots) - 1) // SPOTS[dimension] + 1)]
    jobs += [("biomes", seed, dimension) for seed in options.seeds for dimension in engine.DIMENSIONS]
    with ThreadPoolExecutor(options.servers) as pool:
        for (kind, seed, dimension, *rest), result, found in pool.map(job, jobs):
            name = result.folder.name
            print(f"{name}: {result.seconds:.0f} s, {len(result.errors)} errors", flush=True)
            if result.failed:
                problems.append(f"{name}: code {result.code} {result.errors[:2]}")
            if kind == "biomes":
                located[seed, dimension] = found[0]
                missing = [biome for biome, place in found[0].items() if not place]
                if missing:
                    print(f"   not within 6400 blocks: {', '.join(missing)}")
            else:
                seen[rest[0]] += len(rest[2])
                if found[0] != len(rest[2]):
                    problems.append(f"{name}: only {found[0]} of {len(rest[2])} chunks were generated")
                starts[seed, dimension] += found[1]

    print("\nStructures by set:")
    for dimension, groups in GROUPS.items():
        for group in groups:
            count = collections.Counter(name for seed in options.seeds for name, _, _ in starts[seed, dimension] if INDEX[name]["set"] == group)
            possible = {name for name, entry in INDEX.items() if entry["set"] == group}
            print(f"  {group}: {sum(count.values())} in {seen[group]} cells, {len(count)} of {len(possible)} kinds. Never: {', '.join(sorted(possible - count.keys())) or '-'}")
    for place in sorted({entry["place"] for entry in INDEX.values()}):
        if not any(INDEX[name]["place"] == place for found in starts.values() for name, _, _ in found):
            problems.append(f"not a single structure of the kind '{place}' was generated")
    print("Biomes that were found, by seed:")
    for seed in options.seeds:
        print(f"  {seed}: " + ", ".join(f"{dimension} {sum(1 for place in located[seed, dimension].values() if place)}/{len(located[seed, dimension])}" for dimension in engine.DIMENSIONS))
    together = [name for dimension in engine.DIMENSIONS for name in biomes(dimension) if not any(located[seed, dimension][name] for seed in options.seeds)]
    if together:
        problems.append(f"biomes that no seed has: {together}")
    print("Blocks to the nearest neighbor (median, least):")
    for dimension in engine.DIMENSIONS:
        gaps = []
        for seed in options.seeds:
            all_boxes = [(name, around(boxes)) for name, _, boxes in starts[seed, dimension]]
            middles = [((box[0] + box[3]) / 2, (box[2] + box[5]) / 2) for _, box in all_boxes]
            for number, (name, box) in enumerate(all_boxes):
                others = [((middles[number][0] - x) ** 2 + (middles[number][1] - z) ** 2) ** 0.5 for other, (x, z) in enumerate(middles) if other != number]
                gaps.append(min(others, default=0))
                problems += [f"seed {seed}: {name} touches {other} at {box}" for other, other_box in all_boxes[number + 1:] if overlaps(box, other_box)]
        for name, _, boxes in (start for seed in options.seeds for start in starts[seed, dimension]):
            if INDEX[name]["split"] and len(boxes) != 2:
                problems.append(f"{name} has {len(boxes)} parts instead of 2")
        print(f"  {dimension}: {statistics.median(gaps):.0f}, {min(gaps):.0f}")
    (engine.BUILD / "report.json").write_text(json.dumps({"seeds": options.seeds, "located": {f"{seed} {dimension}": found for (seed, dimension), found in located.items()},
                                                          "starts": {f"{seed} {dimension}": found for (seed, dimension), found in starts.items()}}), "utf-8")
    if options.write:
        first = options.seeds[0]
        page = table(first, {dimension: located[first, dimension] for dimension in engine.DIMENSIONS}, {dimension: starts[first, dimension] for dimension in engine.DIMENSIONS})
        (engine.PROJECT / options.write).write_text(page, encoding="utf-8", newline="\n")
    print(f"\n{'PROBLEMS' if problems else 'OK'} after {time.time() - began:.0f} s")
    for problem in problems:
        print(" -", problem)
    raise SystemExit(bool(problems))


if __name__ == "__main__":
    main()
