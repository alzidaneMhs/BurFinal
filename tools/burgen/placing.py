"""Lets Minecraft place every structure once in a flat world, and compares the result with the building block by block."""

import collections

import numpy

from . import catalog, engine, structures

SPACE, HIGH = 144, 60
AIRS = ("air", "cave_air", "void_air")


def turned(x, z, wide, long, turn):
    """The position in a structure that was turned clockwise by a number of quarters. The plugin uses the same rule."""
    return ((x, z), (long - 1 - z, x), (wide - 1 - x, long - 1 - z), (z, wide - 1 - x))[turn]


def place(job):
    """Places the structures with the given numbers in one server."""
    part, numbers, paths, classes = job
    entries = [catalog.everything()[number] for number in numbers]
    spots = [(index % 6 * SPACE, index // 6 * SPACE) for index in range(len(entries))]
    load = [f"forceload add {x - 64 + a} {z - 64 + b} {x - 64 + a + 63} {z - 64 + b + 63}" for x, z in spots for a in (0, 64) for b in (0, 64)]
    begin = [f"place jigsaw burfinal:{entry.id} burfinal:center 1 {x} {HIGH} {z}" for entry, (x, z) in zip(entries, spots)]
    result = engine.run(f"placing_{part}", 1, [load, begin], paths, classes, (), ticks=60, timeout=170)
    names = engine.Names()
    chunks = {position: engine.read_blocks(chunk, "overworld", names) for position, chunk in
              engine.read_chunks(result.folder / "universe/gametestworld/region")}
    known = names.list()
    report = []
    for entry, (x, z) in zip(entries, spots):
        _, files, index = structures.build(catalog.everything().index(entry))
        report.append((entry.id, *compare(entry, index, chunks, known, x, z)))
    return result, report


def compare(entry, index, chunks, known, x, z):
    """How many of the blocks are where the index says, for the best rotation and for the second best."""
    # Minecraft puts the lowest layer one block below the chosen height.
    built = catalog.make(entry)
    extra = index["ground"] - built["ground"]
    wide, long = index["size"][0], index["size"][2]
    ax, ay, az, _ = index["joints"][0]
    scores = []
    for turn in range(4):
        px, pz = turned(ax, az, wide, long, turn)
        fits, wrong = 0, collections.Counter()
        for (bx, by, bz), state in built["blocks"].items():
            tx, tz = turned(bx, bz, wide, long, turn)
            wx, wy, wz = x + tx - px, HIGH - 1 + by + extra - ay + 64, z + tz - pz
            chunk = chunks.get((wx >> 4, wz >> 4))
            found = known[chunk[wy, wz & 15, wx & 15]] if chunk is not None else "nothing"
            wanted = state.removeprefix("minecraft:").split("[")[0]
            # Every kind of air is as good as the other: rooms get the air of caves.
            if found == wanted or wanted in AIRS and str(found) in AIRS:
                fits += 1
            else:
                wrong[wanted, str(found)] += 1
        scores.append((fits / len(built["blocks"]), turn, wrong.most_common(3)))
    scores.sort(reverse=True, key=lambda score: score[0])
    return scores[0], scores[1][0]
