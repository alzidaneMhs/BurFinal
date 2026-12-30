"""Writes the structure templates of the embedded datapack.

Usage: python tools/build_structures.py
Needs nothing but Python. The same input always gives the same files.
"""

import gzip
import math
import random
import struct
from pathlib import Path

TEMPLATES = Path(__file__).parent.parent / "src/main/resources/burfinal_worldgen/data/burfinal/structure"
DATA_VERSION = 4671  # Minecraft 1.21.11

INT, STRING, LIST, COMPOUND = 3, 8, 9, 10


def tag(value):
    """The NBT type and the bytes of a value. Only the types that templates need."""
    if isinstance(value, int):
        return INT, struct.pack(">i", value)
    if isinstance(value, str):
        data = value.encode()
        return STRING, struct.pack(">H", len(data)) + data
    if isinstance(value, dict):
        body = b"".join(bytes([kind]) + tag(key)[1] + data for key, (kind, data) in
                        ((key, tag(item)) for key, item in value.items()))
        return COMPOUND, body + b"\0"
    items = [tag(item) for item in value]
    kind = items[0][0] if items else 0
    return LIST, bytes([kind]) + struct.pack(">i", len(items)) + b"".join(data for _, data in items)


class Template:
    def __init__(self, width, height, depth):
        self.size = [width, height, depth]
        self.blocks = {}

    def set(self, x, y, z, name, **properties):
        self.blocks[x, y, z] = (f"minecraft:{name}", tuple(sorted(properties.items())))

    def write(self, name):
        palette = sorted(set(self.blocks.values()))
        states = []
        for block, properties in palette:
            states.append({"Name": block, **({"Properties": dict(properties)} if properties else {})})
        blocks = [{"state": palette.index(state), "pos": list(pos)}
                  for pos, state in sorted(self.blocks.items(), key=lambda entry: (entry[0][1], entry[0][2], entry[0][0]))]
        root = {"DataVersion": DATA_VERSION, "size": self.size, "palette": states, "blocks": blocks, "entities": []}
        path = TEMPLATES / f"{name}.nbt"
        path.parent.mkdir(parents=True, exist_ok=True)
        data = b"\x0a\0\0" + tag(root)[1]
        path.write_bytes(gzip.compress(data, mtime=0))
        print(f"{name}: {self.size}, {len(blocks)} blocks")


def rift_obelisk():
    """A cracked obelisk on a round plaza, between four broken pillars."""
    size, height, center = 13, 20, 6
    template = Template(size, height, size)
    pick = random.Random(1)

    def bricks():
        return pick.choices(["polished_blackstone_bricks", "cracked_polished_blackstone_bricks", "gilded_blackstone"],
                            [12, 5, 1])[0]

    inside = [(x, z) for x in range(size) for z in range(size) if (x - center) ** 2 + (z - center) ** 2 <= 41]
    for x, z in inside:
        ring = max(abs(x - center), abs(z - center))
        template.set(x, 0, z, "obsidian" if ring == 3 else bricks())
        # Air keeps terrain and spires out of the building.
        for y in range(1, height):
            template.set(x, y, z, "air")

    # Steps around the foot of the obelisk.
    for offset in range(-1, 2):
        for x, z, facing in ((offset, -2, "south"), (offset, 2, "north"), (-2, offset, "east"), (2, offset, "west")):
            template.set(center + x, 1, center + z, "polished_blackstone_brick_stairs",
                         facing=facing, half="bottom", shape="straight", waterlogged="false")

    # The obelisk gets thinner towards the top. The rift is a crack of crying obsidian on every side.
    for y in range(1, 17):
        for x in range(-1, 2):
            for z in range(-1, 2):
                corner = abs(x) + abs(z) == 2
                if corner and y > 11:
                    continue
                rift = not corner and (y % 5 in (2, 3) or y > 13)
                template.set(center + x, y, center + z, "crying_obsidian" if rift else bricks())
    for y in (17, 18):
        template.set(center, y, center, "obsidian")
    template.set(center, 19, center, "end_rod", facing="up")

    # Four pillars, each broken at another height.
    for (x, z), top in zip(((2, 2), (10, 2), (2, 10), (10, 10)), (7, 4, 5, 8)):
        for y in range(1, top):
            template.set(x, y, z, "polished_basalt", axis="y")
        if top > 5:
            template.set(x, top, z, "chiseled_polished_blackstone")
            template.set(x, top + 1, z, "soul_lantern", hanging="false", waterlogged="false")
    template.write("rift_obelisk")


def void_spire(number, height, radius, lean, shards):
    """A leaning shard of rock with smaller ones around its foot, and the cracks that glow in it.

    The feature puts the lowest 15 to 24 layers below the ground, so the shards keep their full width up to there. The
    layers that are always deep below stay empty: nobody would see them, and they would only slow the generation down.
    """
    size, center, buried, deep = 21, 10, 20, 12
    rock, veins = Template(size, height, size), Template(size, height, size)
    pick = random.Random(number)

    def shard(x0, z0, top, width, lean_x, lean_z):
        # Five flat sides of different distance make a splinter instead of a round tower.
        turn = pick.uniform(0, math.tau)
        sides = [(turn + side * math.tau / 5 + pick.uniform(-0.25, 0.25), pick.uniform(0.75, 1.15)) for side in range(5)]
        crack = pick.uniform(0, math.tau)
        for y in range(deep, top):
            above = max(0, y - buried) / max(1, top - buried)
            thickness = width * (1 - above) ** 0.75
            middle_x, middle_z = x0 + lean_x * above, z0 + lean_z * above
            for x in range(size):
                for z in range(size):
                    dx, dz = x - middle_x, z - middle_z
                    edge = max((dx * math.cos(angle) + dz * math.sin(angle)) / far for angle, far in sides)
                    if edge > thickness + 0.3:
                        continue
                    # Slanted layers of rock, and obsidian towards the tip.
                    layer = (y + dx * 0.6 + dz * 0.4 + pick.uniform(-0.8, 0.8)) % 11
                    name = "blackstone"
                    if above > 0.6 and pick.random() < above:
                        name = "obsidian"
                    elif layer < 2:
                        name = "cobbled_deepslate"
                    elif layer > 9:
                        name = "smooth_basalt"
                    rock.set(x, y, z, name)
                    angle = math.atan2(dz, dx) - crack - y * 0.09
                    if y > buried - 6 and abs(math.remainder(angle, math.tau)) < 0.35 and edge > thickness - 1:
                        veins.set(x, y, z, "crying_obsidian")

    shard(center - lean[0] / 2, center - lean[1] / 2, height, radius, *lean)
    for _ in range(shards):
        angle = pick.uniform(0, math.tau)
        x, z = math.cos(angle), math.sin(angle)
        far = radius + 1
        shard(center + x * far, center + z * far, buried + pick.randint(7, 16), pick.uniform(1.4, 2.2), x * 3, z * 3)
    rock.write(f"void_spire/rock_{number}")
    veins.write(f"void_spire/veins_{number}")


if __name__ == "__main__":
    rift_obelisk()
    void_spire(1, 62, 5.0, (6, 3), 3)
    void_spire(2, 54, 4.2, (-5, 5), 2)
    void_spire(3, 46, 3.6, (2, -7), 4)
    void_spire(4, 38, 2.8, (4, 4), 2)
