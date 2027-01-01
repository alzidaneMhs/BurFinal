"""Counts which terrain features Minecraft really places in every biome. Run check_worldgen.py first, because it finds the biomes.

    python tools/check_features.py [--seeds 11 2026] [--servers 8] [--biomes void_wastes ...]

A feature that never succeeds makes no error, so nothing else would notice it. For every biome 5 x 5 chunks are generated. Whatever should have been tried at
least three times there and was not placed once is listed, and has to be looked at.
"""
import argparse
import json
import re
import shutil
import sys
import zipfile
from concurrent.futures import ThreadPoolExecutor

from burgen import engine

WORLDGEN = engine.PACK / "data/burfinal/worldgen"


def count(work):
    biome, seed, dimension, (x, _, z), paths, classes = work
    load = [f"execute in burfinal:{dimension} run forceload add {x - 32} {z - 32} {x + 32} {z + 32}"]
    result = engine.run(f"features_{seed}_{biome}", seed, [load], paths, classes, (dimension,), ticks=10, timeout=200,
                        java=("-DMC_DEBUG_ENABLED=true", "-DMC_DEBUG_FEATURE_COUNT=true"))
    shutil.rmtree(result.folder / "universe", ignore_errors=True)
    return result, {name: int(number) for number, name in re.findall(r"FEATURE (\d+) (\S+)", result.log)}


def tries(name, vanilla):
    """How often it is tried in one chunk, as far as its placement says that."""
    space, short = name.split(":")
    text = (WORLDGEN / f"placed_feature/{short}.json").read_text("utf-8") if space == "burfinal" else vanilla.read(f"data/minecraft/worldgen/placed_feature/{short}.json")
    result = 1.0
    for modifier in json.loads(text)["placement"]:
        if modifier["type"] == "minecraft:rarity_filter":
            result /= modifier["chance"]
        elif modifier["type"] == "minecraft:count":
            amount = modifier["count"]
            if isinstance(amount, dict):
                amount = sum(entry["data"] * entry["weight"] for entry in amount["distribution"]) / sum(entry["weight"] for entry in amount["distribution"]) \
                    if "distribution" in amount else amount.get("max_inclusive", 1) / 2
            result *= amount
    return result


def main():
    options = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    options.add_argument("--seeds", type=int, nargs="+", default=[11])
    options.add_argument("--servers", type=int, default=8)
    options.add_argument("--biomes", nargs="+", help="only these")
    options = options.parse_args()
    report = json.loads((engine.BUILD / "report.json").read_text("utf-8"))
    paths, classes = engine.classpath(), engine.compile_starter()
    works = [(biome, seed, dimension, place, paths, classes) for seed in options.seeds for dimension in engine.DIMENSIONS
             for biome, place in report["located"][f"{seed} {dimension}"].items() if place and (not options.biomes or biome in options.biomes)]
    placed, used, failed = set(), set(), False
    with ThreadPoolExecutor(options.servers) as pool, zipfile.ZipFile(paths[0]) as vanilla:
        for (biome, seed, *_), (result, found) in zip(works, pool.map(count, works)):
            failed |= result.failed or not found
            own = {name for step in json.loads((WORLDGEN / f"biome/{biome}.json").read_text("utf-8"))["features"] for name in step}
            placed |= found.keys()
            used |= own
            missing = {name: 25 * tries(name, vanilla) for name in own - found.keys()}
            line = ", ".join(f"{name.removeprefix('minecraft:')} ({number:.0f} tries)" for name, number in sorted(missing.items()) if number >= 3)
            print(f"{seed} {biome}: {result.seconds:.0f} s, {len(result.errors)} errors, {len(own & found.keys())} of {len(own)}" + (f". Not placed: {line}" if line else ""), flush=True)
    print(f"{len(used)} features are used by biomes, {len(used & placed)} were placed. Never: {', '.join(sorted(used - placed)) or '-'}")
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main()
