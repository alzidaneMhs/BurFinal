"""Loads world generation settings of server owners into the real engine of Minecraft and measures what they change.

First run `gradlew test --tests *SettingsPackTest`. That lets the plugin itself write the datapacks into build/settings-check.
"""
import json
import shutil
import sys
from concurrent.futures import ThreadPoolExecutor

import numpy

from burgen import engine, spots
from check_worldgen import GROUPS, INDEX, around, biomes

SEED = 11
FOLDER = engine.BUILD.parent / "settings-check"
GRID = [(x * 16 - 32, z * 16 - 32) for x in range(5) for z in range(5)]


def overlay(scenario):
    """Puts the settings above the pack, and into the preset, because the test server takes its dimensions from there."""
    def add(folder):
        if scenario == "extreme":
            return
        shutil.copytree(FOLDER / scenario, folder / "packs/worldgen_settings")
        preset = folder / "packs/check/data/minecraft/worldgen/world_preset/flat.json"
        content = json.loads(preset.read_text("utf-8"))
        for file in (FOLDER / scenario).glob("data/burfinal/dimension/*.json"):
            if f"burfinal:{file.stem}" in content["dimensions"]:
                content["dimensions"][f"burfinal:{file.stem}"] = json.loads(file.read_text("utf-8"))
        engine.write(preset, content)
    return add


def places(scenario, dimension):
    found = set()
    for group in GROUPS[dimension]:
        file = FOLDER / scenario / f"data/burfinal/worldgen/structure_set/{group}.json"
        original = spots.placement
        if scenario != "extreme" and file.exists():
            changed = json.loads(file.read_text("utf-8"))["placement"]
            spots.placement = lambda _: changed
        found |= set(spots.spots(group, SEED, 1 if dimension == "overworld" else 2))
        spots.placement = original
    return found


def look(work):
    scenario, dimension, wanted, paths, classes = work
    load = [f"execute in burfinal:{dimension} run forceload add {x * 16} {z * 16}" for x, z in {*wanted, *GRID}]
    result = engine.run(f"settings_{scenario}_{dimension}", SEED, [load], paths, classes, (dimension,), ticks=10, timeout=280, memory="4G", extra=overlay(scenario))
    names, tops, solid, starts, held = engine.Names(), [], [], [], []
    low, _ = engine.DIMENSIONS[dimension]
    for position, chunk in engine.read_chunks(engine.region_folder(result.folder, dimension), {*wanted, *GRID}):
        blocks = engine.read_blocks(chunk, dimension, names)
        full = blocks > 0
        if position in GRID:
            top = full.shape[0] - 1 - full[::-1].argmax(axis=0)
            tops.append(numpy.where(full.any(axis=0), top + low, low))
            solid.append(full.mean())
        for key, start in chunk["structures"]["starts"].items():
            if start.get("id") != "INVALID":
                name = key.split(":")[1]
                starts.append(name)
                bottom = around([[int(value) for value in child["BB"]] for child in start["Children"][:2]])[1] - low
                if INDEX[name]["place"] == "ground" and bottom > 1:
                    held.append(full[bottom - 1].mean() > 0.5)
    shutil.rmtree(result.folder / "universe", ignore_errors=True)
    return result, numpy.array(tops), numpy.array(solid), starts, held


def find(work):
    scenario, dimension, paths, classes = work
    wanted = biomes(dimension)
    questions = engine.ask({name: f"locate biome burfinal:{name}" for name in wanted}, dimension, 310 if dimension == "overworld" else 250)
    result = engine.run(f"settings_biomes_{scenario}_{dimension}", SEED, questions, paths, classes, (dimension,), ticks=100, timeout=280, extra=overlay(scenario))
    shutil.rmtree(result.folder / "universe", ignore_errors=True)
    return result, [name for name in wanted if not engine.answer_position(result.storage.get(name))]


def main():
    paths, classes = engine.classpath(), engine.compile_starter()
    failed = False
    works = [(scenario, dimension, places(scenario, dimension), paths, classes) for scenario in ("extreme", "dramatic", "default", "changed") for dimension in engine.DIMENSIONS]
    searches = [("default", "overworld", paths, classes), *(("changed", dimension, paths, classes) for dimension in engine.DIMENSIONS)]
    with ThreadPoolExecutor(6) as pool:
        looks, finds = pool.map(look, works), pool.map(find, searches)
        for (scenario, dimension, wanted, *_), (result, tops, solid, starts, held) in zip(works, looks):
            failed |= result.failed
            ground = f"{numpy.percentile(tops, 5):.0f}/{numpy.median(tops):.0f}/{numpy.percentile(tops, 95):.0f}/{tops.max():.0f}" if tops.size else "no chunks"
            print(f"{scenario:9} {dimension:9} {result.seconds:4.0f} s, {len(result.errors)} errors | height 5%/50%/95%/most {ground} | filled {solid.mean():.3f} | "
                  f"{len(starts)} structures at {len(wanted)} places, {len(set(starts))} kinds, ground below {sum(held)}/{len(held)}", flush=True)
            for error in result.errors[:2]:
                print("   ", error[:400])
            if scenario == "changed":
                # They also switch off everything in the End, and mythic structures in the Overworld.
                wrong = [name for name in starts if dimension == "end" or dimension == "overworld" and INDEX[name]["tier"] == "MYTHIC"]
                failed |= bool(wrong)
                print("    structures that should not be there:", wrong or "none")
        for (scenario, dimension, *_), (result, missing) in zip(searches, finds):
            # Those settings switch off this biome, and nothing else.
            failed |= result.failed or missing != (["void_wastes"] if (scenario, dimension) == ("changed", "overworld") else [])
            print(f"{scenario:9} {dimension:9} {result.seconds:4.0f} s, {len(result.errors)} errors | biomes not within 6400 blocks: {', '.join(missing) or 'none'}", flush=True)
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main()
