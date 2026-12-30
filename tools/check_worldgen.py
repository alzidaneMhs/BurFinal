"""Generates the embedded datapack with the real Minecraft 1.21.11 engine and checks the result.

Usage: python tools/check_worldgen.py [--seeds 1 2 3] [--keep]

Needs Python 3 with NumPy, Java 21 or newer, and a Minecraft launcher that has downloaded version 1.21.11. Nothing is
downloaded and the launcher folder is only read. No window opens and no server port is used: this is the game test
server that Mojang ships inside the client.

This proves that the datapack is valid and that chunks contain the biome, the terrain feature and the structure. It does
NOT prove that Paper finds the pack inside the plugin, and it does not show what a player sees. That stays a manual test.
"""

import argparse
import collections
import concurrent.futures
import gzip
import json
import os
import re
import shutil
import struct
import subprocess
import sys
import time
import zipfile
import zlib
from pathlib import Path

import numpy

PROJECT = Path(__file__).resolve().parent.parent
PACK = PROJECT / "src/main/resources/burfinal_worldgen"
BUILD = PROJECT / "build/worldgen-check"
VERSION = "1.21.11"
DIMENSION, BIOME = "burfinal:poc", "burfinal:void_wastes"
FEATURE, STRUCTURE = "burfinal:void_spire", "burfinal:rift_obelisk"

AREA = 192  # Blocks from the middle to every side.
GROUND = {"blackstone", "cobbled_deepslate", "smooth_basalt"}

LOAD = f"""
say CHECK generating
{{forceload}}
say CHECK generated
execute in {DIMENSION} positioned 0 100 0 store success storage check:out locate_biome int 1 run locate biome {BIOME}
execute in {DIMENSION} positioned 0 100 0 store success storage check:out locate_structure int 1 run locate structure {STRUCTURE}
schedule function check:place 20t
"""
PLACE = f"""
execute in {DIMENSION} store success storage check:out place_feature int 1 run place feature {FEATURE} 8 250 8
execute in {DIMENSION} store success storage check:out place_structure int 1 run place structure {STRUCTURE} 72 100 72
"""


# Reading of NBT and region files.

def read_nbt(data):
    at = 0

    def take(form):
        nonlocal at
        value, = struct.unpack_from(">" + form, data, at)
        at += struct.calcsize(form)
        return value

    def raw(length):
        nonlocal at
        at += length
        return data[at - length:at]

    def value(kind):
        if kind in (1, 2, 3, 4, 5, 6):
            return take("bhiqfd"[kind - 1])
        if kind in (7, 11, 12):
            size, form = {7: (1, "i1"), 11: (4, ">i4"), 12: (8, ">u8")}[kind]
            return numpy.frombuffer(raw(take("i") * size), form)
        if kind == 8:
            return raw(take("H")).decode("utf-8", "replace")
        if kind == 9:
            inner = take("b")
            return [value(inner) for _ in range(take("i"))]
        compound = {}
        while inner := take("b"):
            name = value(8)
            compound[name] = value(inner)
        return compound

    kind = take("b")
    value(8)
    return value(kind)


def read_chunks(folder):
    for path in folder.glob("*.mca"):
        data = path.read_bytes()
        for entry in range(1024):
            start = int.from_bytes(data[entry * 4:entry * 4 + 3]) * 4096
            if start:
                length = int.from_bytes(data[start:start + 4])
                yield read_nbt(zlib.decompress(data[start + 5:start + 4 + length]))


def read_blocks(chunk):
    """Every block of a chunk as [y][z][x], and the names that its numbers stand for. The lowest layer is y = -64."""
    names, layers = [], []
    for section in sorted(chunk["sections"], key=lambda part: part["Y"]):
        if not -4 <= section["Y"] < 20:
            continue
        states = section["block_states"]
        palette = [state["Name"].removeprefix("minecraft:") for state in states["palette"]]
        if "data" in states:
            bits = max(4, (len(palette) - 1).bit_length())
            shifts = numpy.arange(64 // bits, dtype="u8") * numpy.uint64(bits)
            numbers = (states["data"].astype("u8")[:, None] >> shifts) & numpy.uint64((1 << bits) - 1)
            numbers = numbers.reshape(-1)[:4096].astype(int)
        else:
            numbers = numpy.zeros(4096, int)
        layers.append((numbers + len(names)).reshape(16, 16, 16))
        names += palette
    return numpy.concatenate(layers), numpy.array(names)


# Running the engine.

def classpath():
    home = Path(os.environ["APPDATA"], ".minecraft") if os.name == "nt" else Path.home() / ".minecraft"
    folder = home / "versions" / VERSION
    if not (folder / f"{VERSION}.jar").exists():
        sys.exit(f"Minecraft {VERSION} was not found in {home}. Start it once with the launcher.")
    libraries = json.loads((folder / f"{VERSION}.json").read_text("utf-8"))["libraries"]
    paths = [home / "libraries" / library["downloads"]["artifact"]["path"]
             for library in libraries if "artifact" in library.get("downloads", {})]
    return [folder / f"{VERSION}.jar", *(path for path in paths if path.exists())]


def write(path, content):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(content if isinstance(content, str) else json.dumps(content), "utf-8")


def prepare(folder, flat):
    """The packs of a run: the embedded one, and one that asks for chunks and tries the commands."""
    shutil.rmtree(folder, ignore_errors=True)
    shutil.copytree(PACK, folder / "packs/worldgen")
    data = folder / "packs/check/data"
    write(data.parent / "pack.mcmeta", {"pack": {"description": "Check", "min_format": [94, 1], "max_format": [94, 1]}})
    write(data / "minecraft/tags/function/load.json", {"values": ["check:load"]})
    # A command may only ask for 256 chunks.
    corners = [(x, z) for x in range(-AREA, AREA, 128) for z in range(-AREA, AREA, 128)]
    forceload = "\n".join(f"execute in {DIMENSION} run forceload add {x} {z} {x + 127} {z + 127}" for x, z in corners)
    write(data / "check/function/load.mcfunction", LOAD.format(forceload=forceload))
    write(data / "check/function/place.mcfunction", PLACE)
    # The test itself does nothing. It only keeps the server running until the functions are done.
    write(data / "check/test_instance/wait.json", {
        "type": "minecraft:function", "function": "minecraft:always_pass", "environment": "minecraft:default",
        "structure": "minecraft:empty", "setup_ticks": 1000, "max_ticks": 1})
    # The game test server ignores dimensions of datapacks and only creates those of this preset.
    flat["dimensions"][DIMENSION] = json.loads((PACK / "data/burfinal/dimension/poc.json").read_text("utf-8"))
    write(data / "minecraft/worldgen/world_preset/flat.json", flat)


def run(seed, paths, classes):
    folder = BUILD / f"seed{seed}"
    with zipfile.ZipFile(paths[0]) as jar:
        flat = json.loads(jar.read("data/minecraft/worldgen/world_preset/flat.json"))
    prepare(folder, flat)
    began = time.time()
    process = subprocess.run(
        ["java", "-Xmx3G", "-cp", os.pathsep.join(map(str, [classes, *paths])), "burfinal.check.WorldgenCheck", str(seed),
         "--packs", "packs", "--universe", "universe", "--tests", "check:*"],
        cwd=folder, capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=300)
    log = process.stdout + process.stderr
    write(folder / "log.txt", log)
    return folder, process.returncode, log, time.time() - began


# Looking at the result.

def inspect(folder):
    world = folder / "universe/gametestworld"
    found, ground = collections.Counter(), collections.Counter()
    chunks, obelisks = [], []
    for chunk in read_chunks(world / "dimensions/burfinal/poc/region"):
        if -AREA <= chunk["xPos"] * 16 < AREA and -AREA <= chunk["zPos"] * 16 < AREA:
            if chunk["Status"] == "minecraft:full":
                chunks.append(chunk)
        start = chunk["structures"]["starts"].get(STRUCTURE)
        if start and start["id"] != "INVALID":
            obelisks.append(start["Children"][0]["BB"].tolist())
    # Only those that are completely inside of the area have to be finished.
    obelisks = [box for box in obelisks if min(box[0], box[2]) >= -AREA and max(box[3], box[5]) < AREA]
    found["chunks"], found["obelisks"] = len(chunks), len(obelisks)
    for chunk in chunks:
        left, front = chunk["xPos"] * 16, chunk["zPos"] * 16
        blocks, names = read_blocks(chunk)
        named = names[blocks]
        for x1, y1, z1, x2, y2, z2 in obelisks:
            if x1 < left + 16 and x2 >= left and z1 < front + 16 and z2 >= front:
                part = named[y1 + 64:y2 + 65, max(z1 - front, 0):z2 - front + 1, max(x1 - left, 0):x2 - left + 1]
                found["obelisk tips"] += int((part == "end_rod").sum())
                part[part != "air"] = "obelisk"
        if left in (0, 64) and front in (0, 64):
            continue  # The commands placed something here.
        biomes = {name for section in chunk["sections"] if section["Y"] >= 3 for name in section["biomes"]["palette"]}
        if biomes == {BIOME}:
            found["biome chunks"] += 1
            top = named.shape[0] - 1 - numpy.argmax(named[::-1] != "air", axis=0)
            ground.update(numpy.take_along_axis(named, top[None], 0).reshape(-1).tolist())
            # A spire is rock with a tip of obsidian and has cracks. Without the rock, only the cracks would be there.
            above = named[64 + 63:]
            found["biome chunks with spires"] += bool((above == "obsidian").sum() > 20 and (above == "crying_obsidian").any())
    storage = read_nbt(gzip.decompress((world / "data/command_storage_check.dat").read_bytes()))
    return found, storage["data"]["contents"]["out"], ground


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--seeds", type=int, nargs="+", default=[2, 3, 5, 6])
    parser.add_argument("--keep", action="store_true", help="keep the generated worlds in build/worldgen-check")
    options = parser.parse_args()

    paths = classpath()
    classes = BUILD / "classes"
    classes.mkdir(parents=True, exist_ok=True)
    subprocess.run(["javac", "-d", str(classes), str(PROJECT / "tools/WorldgenCheck.java")], check=True)

    total, surface, problems = collections.Counter(), collections.Counter(), []
    with concurrent.futures.ThreadPoolExecutor(4) as pool:
        for seed, (folder, code, log, seconds) in zip(options.seeds, pool.map(lambda seed: run(seed, paths, classes), options.seeds)):
            print(f"\nSeed {seed}: {seconds:.0f} s")
            errors = [line for line in log.splitlines() if re.search(r"/(ERROR|FATAL)]|Exception|Caused by", line)]
            if code or errors or f"CHECK options {seed} true" not in log:
                problems.append(f"seed {seed}: the engine reported problems, see {folder / 'log.txt'}")
                print("\n".join(errors[:10]))
                if not (folder / "universe/gametestworld/data/command_storage_check.dat").exists():
                    continue
            found, commands, ground = inspect(folder)
            total += found
            surface += ground
            print("  " + ", ".join(f"{name}: {count}" for name, count in found.items()))
            print("  commands: " + ", ".join(f"{name} {'ok' if value else 'FAILED'}" for name, value in commands.items()))
            print("  ground: " + ", ".join(f"{name} {count}" for name, count in ground.most_common(6)))
            if found["chunks"] != (AREA // 8) ** 2:
                problems.append(f"seed {seed}: only {found['chunks']} chunks were finished")
            if found["obelisk tips"] != found["obelisks"]:
                problems.append(f"seed {seed}: {found['obelisks']} obelisks, but {found['obelisk tips']} of them complete")
            if len(commands) != 4:
                problems.append(f"seed {seed}: not every command was run")
            problems += [f"seed {seed}: {name} failed" for name, value in commands.items() if not value]
            if not options.keep:
                shutil.rmtree(folder / "universe")

    for name in ("biome chunks", "biome chunks with spires", "obelisks"):
        if not total[name]:
            problems.append(f"no seed had {name}")
    del surface["water"]
    if sum(surface[name] for name in GROUND) < 0.8 * surface.total():
        problems.append("the ground of the biome is made of the wrong blocks")
    print("\n" + ("\n".join(["FAILED", *problems]) if problems else "PASSED"))
    sys.exit(bool(problems))


if __name__ == "__main__":
    main()
