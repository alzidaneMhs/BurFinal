"""Runs the game test server that Mojang ships inside the Minecraft client, and reads the worlds that it writes.

Nothing is downloaded, the launcher folder is only read, no window opens and no server port is used.
"""

import collections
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

PROJECT = Path(__file__).resolve().parent.parent.parent
PACK = PROJECT / "src/main/resources/burfinal_worldgen"
BUILD = PROJECT / "build/worldgen-check"
VERSION = "1.21.11"
DIMENSIONS = {"overworld": (-64, 384), "nether": (0, 256), "end": (0, 256)}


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


def region_folder(folder, dimension):
    return folder / f"universe/gametestworld/dimensions/burfinal/{dimension}/region"


def read_chunks(folder, wanted=None):
    """The chunks of a world, or only those whose position is wanted."""
    for path in sorted(folder.glob("*.mca")):
        left, front = (int(part) * 32 for part in path.name.split(".")[1:3])
        data = path.read_bytes()
        for entry in range(1024):
            position = (left + entry % 32, front + entry // 32)
            start = int.from_bytes(data[entry * 4:entry * 4 + 3]) * 4096
            if start and (wanted is None or position in wanted):
                length = int.from_bytes(data[start:start + 4])
                yield position, read_nbt(zlib.decompress(data[start + 5:start + 4 + length]))


def unpack(container, size, least):
    palette = container["palette"]
    if "data" not in container:
        return palette, numpy.zeros(size, int)
    bits = max(least, (len(palette) - 1).bit_length())
    shifts = numpy.arange(64 // bits, dtype="u8") * numpy.uint64(bits)
    numbers = (container["data"].astype("u8")[:, None] >> shifts) & numpy.uint64((1 << bits) - 1)
    return palette, numbers.reshape(-1)[:size].astype(int)


class Names:
    """Gives every block name a number, so that whole areas fit into one array."""

    def __init__(self):
        self.numbers = {"air": 0}

    def number(self, name):
        return self.numbers.setdefault(name, len(self.numbers))

    def list(self):
        return numpy.array(list(self.numbers))


def read_blocks(chunk, dimension, names):
    """Every block of a chunk as [y][z][x]."""
    low, height = DIMENSIONS[dimension]
    blocks = numpy.zeros((height, 16, 16), numpy.int32)
    for section in chunk["sections"]:
        bottom = section["Y"] * 16 - low
        if 0 <= bottom < height and "block_states" in section:
            palette, numbers = unpack(section["block_states"], 4096, 4)
            known = numpy.array([names.number(entry["Name"].removeprefix("minecraft:")) for entry in palette])
            blocks[bottom:bottom + 16] = known[numbers].reshape(16, 16, 16)
    return blocks


def biome_counts(chunk):
    counts = collections.Counter()
    for section in chunk["sections"]:
        if "biomes" in section:
            palette, numbers = unpack(section["biomes"], 64, 1)
            for index, number in enumerate(numpy.bincount(numbers, minlength=len(palette))):
                if number:
                    counts[palette[index]] += int(number)
    return counts


def classpath():
    home = Path(os.environ["APPDATA"], ".minecraft") if os.name == "nt" else Path.home() / ".minecraft"
    folder = home / "versions" / VERSION
    if not (folder / f"{VERSION}.jar").exists():
        sys.exit(f"Minecraft {VERSION} was not found in {home}. Start it once with the launcher.")
    libraries = json.loads((folder / f"{VERSION}.json").read_text("utf-8"))["libraries"]
    paths = [home / "libraries" / library["downloads"]["artifact"]["path"]
             for library in libraries if "artifact" in library.get("downloads", {})]
    return [folder / f"{VERSION}.jar", *(path for path in paths if path.exists())]


def compile_starter():
    classes = BUILD / "classes"
    classes.mkdir(parents=True, exist_ok=True)
    subprocess.run(["javac", "-d", str(classes), str(PROJECT / "tools/WorldgenCheck.java")], check=True)
    return classes


def write(path, content):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(content if isinstance(content, str) else json.dumps(content), "utf-8")


ERROR = re.compile(r"/(ERROR|FATAL)]|Exception|Caused by")


class Result:
    def __init__(self, folder, code, log, seconds):
        self.folder, self.code, self.log, self.seconds = folder, code, log, seconds
        self.errors = [line for line in log.splitlines() if ERROR.search(line)]
        path = folder / "universe/gametestworld/data/command_storage_check.dat"
        self.storage = {}
        if path.exists():
            import gzip
            self.storage = read_nbt(gzip.decompress(path.read_bytes()))["data"]["contents"].get("out", {})

    @property
    def failed(self):
        return bool(self.code or self.errors)


def run(name, seed, functions, paths, classes, dimensions=tuple(DIMENSIONS), ticks=60, memory="3G", timeout=280, extra=None, java=()):
    """Starts one server. The functions run after another, with the given number of ticks between them."""
    folder = BUILD / name
    shutil.rmtree(folder, ignore_errors=True)
    shutil.copytree(PACK, folder / "packs/worldgen")
    data = folder / "packs/check/data"
    write(data.parent / "pack.mcmeta", {"pack": {"description": "Check", "min_format": [94, 1], "max_format": [94, 1]}})
    write(data / "minecraft/tags/function/load.json", {"values": ["check:load"]})
    load = ["say CHECK started"]
    for index, lines in enumerate(functions):
        write(data / f"check/function/part{index}.mcfunction", "\n".join(lines) + "\n")
        load.append(f"schedule function check:part{index} {1 + index * ticks}t")
    write(data / "check/function/load.mcfunction", "\n".join(load) + "\n")
    # The test itself does nothing. It only keeps the server running until the functions are done.
    write(data / "check/test_instance/wait.json", {
        "type": "minecraft:function", "function": "minecraft:always_pass", "environment": "minecraft:default",
        "structure": "minecraft:empty", "setup_ticks": len(functions) * ticks + 40, "max_ticks": 1})
    # The game test server ignores dimensions of datapacks and only creates those of this preset.
    with zipfile.ZipFile(paths[0]) as jar:
        flat = json.loads(jar.read("data/minecraft/worldgen/world_preset/flat.json"))
    for dimension in dimensions:
        flat["dimensions"][f"burfinal:{dimension}"] = json.loads((PACK / f"data/burfinal/dimension/{dimension}.json").read_text("utf-8"))
    write(data / "minecraft/worldgen/world_preset/flat.json", flat)
    if extra:
        extra(folder)
    began = time.time()
    try:
        process = subprocess.run(
            ["java", f"-Xmx{memory}", *java, "-cp", os.pathsep.join(map(str, [classes, *paths])), "burfinal.check.WorldgenCheck", str(seed),
             "--packs", "packs", "--universe", "universe", "--tests", "check:*"],
            cwd=folder, capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=timeout)
        code, log = process.returncode, process.stdout + process.stderr
    except subprocess.TimeoutExpired as expired:
        code, log = "timeout", (expired.stdout or b"").decode("utf-8", "replace")
    write(folder / "log.txt", log)
    return Result(folder, code, log, time.time() - began)


def forceload(dimension, x1, z1, x2, z2):
    """Asks for all chunks of an area. One command may only ask for 256 of them."""
    return [f"execute in burfinal:{dimension} run forceload add {x} {z} {min(x + 255, x2)} {min(z + 255, z2)}"
            for x in range(x1, x2 + 1, 256) for z in range(z1, z2 + 1, 256)]


def ask(commands, dimension, high=310):
    """Runs commands in command blocks, because only those remember the answer. Two functions: ask, and collect."""
    begin = [f"execute in burfinal:{dimension} run forceload add 0 0 15 255"]
    questions, answers = [], []
    for index, (name, command) in enumerate(commands.items()):
        x, z = index % 7 * 2, index // 7 * 2
        text = command.replace("\\", "\\\\").replace('"', '\\"')
        questions.append(f"execute in burfinal:{dimension} run setblock {x} {high} {z} command_block{{Command:\"{text}\"}}")
        questions.append(f"execute in burfinal:{dimension} run setblock {x} {high + 1} {z} redstone_block")
        answers.append(f"execute in burfinal:{dimension} run data modify storage check:out {name} set from block {x} {high} {z} LastOutput")
    return begin, questions, answers


def answer_position(answer):
    """The coordinates in the answer of /locate."""
    if "not_found" in str(answer):
        # The time in front of the answer has three numbers too.
        return None
    match = re.search(r"with\D*?\[\D*?(-?\d+)\D+?(-?\d+|~)\D+?(-?\d+)", str(answer))
    return (int(match[1]), None if match[2] == "~" else int(match[2]), int(match[3])) if match else None


def reports():
    """The lists of blocks, items, creatures, sounds and more that the game itself writes."""
    folder = BUILD / "reports"
    if not (folder / "reports/blocks.json").exists():
        folder.mkdir(parents=True, exist_ok=True)
        subprocess.run(["java", "-cp", os.pathsep.join(map(str, classpath())), "net.minecraft.data.Main", "--reports", "--output", str(folder)],
                       cwd=folder, check=True, capture_output=True)
    return {name: json.loads((folder / f"reports/{name}.json").read_text(encoding="utf-8")) for name in ("blocks", "registries")}
