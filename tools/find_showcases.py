"""Finds the most extreme mountain, group of floating islands and cave near the biomes that check_worldgen.py has located, and writes them into its page.

    python tools/find_showcases.py docs/LOKASI-UJI.md

It generates 12 x 12 chunks around each biome with the real engine and measures them.
"""
import json
import pathlib
import re
import shutil
import sys
from concurrent.futures import ThreadPoolExecutor

import numpy

from burgen import engine

SIDE = 12
WANTED = {"Extreme mountain": ("skybreaker_range", "crownspine_peaks"), "Floating islands": ("floating_crown_isles", "shattered_sky_archipelago"),
          "Giant cave": ("abyssal_cavern_network", "cathedral_caverns")}
LOW = engine.DIMENSIONS["overworld"][0]


def world(work):
    """Which blocks of an area are filled, as [y][z][x]."""
    seed, biome, (x, _, z), paths, classes = work
    left, front = x // 16 - SIDE // 2, z // 16 - SIDE // 2
    load = engine.forceload("overworld", left * 16, front * 16, (left + SIDE) * 16 - 1, (front + SIDE) * 16 - 1)
    result = engine.run(f"show_{biome}", seed, [load], paths, classes, ("overworld",), ticks=10, timeout=280, memory="4G")
    full = numpy.zeros((engine.DIMENSIONS["overworld"][1], SIDE * 16, SIDE * 16), bool)
    names, seen = engine.Names(), 0
    wanted = {(left + i, front + j) for i in range(SIDE) for j in range(SIDE)}
    for (i, j), chunk in engine.read_chunks(engine.region_folder(result.folder, "overworld"), wanted):
        blocks = engine.read_blocks(chunk, "overworld", names)
        i, j = (i - left) * 16, (j - front) * 16
        full[:, j:j + 16, i:i + 16] = blocks > 0
        seen += 1
    shutil.rmtree(result.folder / "universe", ignore_errors=True)
    if result.failed or seen != SIDE * SIDE:
        raise SystemExit(f"{biome}: code {result.code}, {seen} chunks, {result.errors[:2]}")
    return biome, full, left * 16, front * 16


def tops(full):
    return numpy.where(full.any(axis=0), full.shape[0] - 1 - full[::-1].argmax(axis=0), 0)


def mountain(full):
    top = tops(full)
    z, x = numpy.unravel_index(top.argmax(), top.shape)
    near = top[max(0, z - 48):z + 49, max(0, x - 48):x + 49]
    return top.max() - near.min(), (x, top.max() + 6, z), f"peak at Y {top.max() + LOW}, {top.max() - near.min()} blocks above the lowest point within 48 blocks"


def islands(full):
    """The largest amount of rock above the sky line that has at least 25 blocks of air below."""
    line = 150 - LOW
    ground = numpy.where(full[:line].any(axis=0), line - 1 - full[:line][::-1].argmax(axis=0), 0)
    first = numpy.where(full[line:].any(axis=0), line + full[line:].argmax(axis=0), 0)
    float_ = (first - ground > 25) & (first > 0)
    score = numpy.zeros_like(ground)
    for z in range(32, SIDE * 16 - 32, 8):
        for x in range(32, SIDE * 16 - 32, 8):
            score[z, x] = float_[z - 32:z + 32, x - 32:x + 32].sum()
    if not score.max():
        return 0, (0, 0, 0), ""
    z, x = numpy.unravel_index(score.argmax(), score.shape)
    top = tops(full)[z - 32:z + 32, x - 32:x + 32].max()
    return score.max(), (x, top + 10, z), f"islands cover {score.max() * 100 // 4096}% of the 64 x 64 blocks around it, the highest at Y {top + LOW}"


def cave(full):
    """The highest column of air that has rock above."""
    top = tops(full)
    best = 0, (0, 0, 0)
    run = numpy.zeros(top.shape, int)
    for y in range(full.shape[0]):
        closed = full[y] & (run > best[0]) & (y < top - 12)
        if closed.any():
            value = numpy.where(closed, run, 0)
            z, x = numpy.unravel_index(value.argmax(), value.shape)
            best = int(value.max()), (x, y - value.max() // 2, z)
        run = numpy.where(full[y], 0, run + 1)
    return best[0], best[1], f"{best[0]} blocks from floor to ceiling"


def main():
    page = pathlib.Path(sys.argv[1])
    report = json.loads((engine.BUILD / "report.json").read_text("utf-8"))
    seed = report["seeds"][0]
    located = report["located"][f"{seed} overworld"]
    paths, classes = engine.classpath(), engine.compile_starter()
    works = [(seed, biome, located[biome], paths, classes) for biomes in WANTED.values() for biome in biomes if located[biome]]
    with ThreadPoolExecutor(6) as pool:
        areas = {biome: rest for biome, *rest in pool.map(world, works)}
    lines = ["## Three places to see first", "", "| What to see | Biome | Size | Command |", "|---|---|---|---|"]
    for (title, biomes), measure in zip(WANTED.items(), (mountain, islands, cave)):
        (score, (x, y, z), text), biome, (_, left, front) = max(((measure(areas[biome][0]), biome, areas[biome]) for biome in biomes if biome in areas), key=lambda one: one[0][0])
        lines.append(f"| {title} | `{biome}` | {text} | `/tp {left + x} {y + LOW} {front + z}` |")
        print(lines[-1])
    lines += ["", "All three are in `burfinal:overworld` and were measured in chunks that the engine generated.", ""]
    text = re.sub(r"## Three places.*?(?=## Overworld)", "", page.read_text("utf-8"), flags=re.S)
    page.write_text(text.replace("## Overworld", "\n".join(lines) + "\n## Overworld", 1), encoding="utf-8", newline="\n")


if __name__ == "__main__":
    main()
