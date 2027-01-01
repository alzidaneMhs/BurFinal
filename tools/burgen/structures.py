"""Writes the structures: templates, their place in the world, the loot tables, and the index that the plugin uses."""

import gzip
import json
import os
import re
import struct
import zlib
from concurrent.futures import ProcessPoolExecutor

from . import loot, terrains
from .catalog import TIERS, everything, make
from .nbt import DATA_VERSION, tag
from .opening import OPEN, yard

# How often a structure is chosen among those that fit to the biome.
WEIGHTS = dict(zip(TIERS, (400, 280, 180, 100, 50, 20)))
# Chunks between two structures, and the least distance. No structure is wider than 112 blocks, so 9 chunks keep them apart.
SPREAD = {"overworld": (23, 9), "overworld_caves": (24, 9), "nether": (20, 9), "end": (22, 9)}
LOWEST, SEA = {"overworld": -64, "nether": 0, "end": 0}, {"overworld": 63, "nether": 34, "end": 20}
DEPTH = 14
LIFT = {"overworld": 45, "nether": 34, "end": 40}
# Minecraft builds in the order of these steps, one chunk after another. In the last one, the trees and rocks of a chunk are there before the building.
STEP = "top_layer_modification"
MONSTERS = "enderman skeleton drowned zombie wither_skeleton blaze stray shulker endermite piglin magma_cube pillager silverfish piglin_brute husk " \
           "ghast hoglin zombified_piglin phantom cave_spider creeper vindicator guardian breeze".split()
STATE = re.compile(r"(?:minecraft:)?([a-z0-9_]+)(?:\[(.*)])?")


def key(state):
    """The palette entry of a block."""
    name, properties = STATE.fullmatch(state).groups()
    return {"Name": f"minecraft:{name}", **({"Properties": dict(sorted(part.split("=") for part in properties.split(",")))} if properties else {})}


def template(size, blocks, data):
    """The bytes of a structure template. Writing the blocks directly is ten times as fast as going through dictionaries."""
    palette = sorted(set(blocks.values()))
    number = {state: index for index, state in enumerate(palette)}
    parts = []
    pack = struct.Struct(">iiii").pack
    for pos in sorted(blocks, key=lambda pos: (pos[1], pos[2], pos[0])):
        numbers = pack(number[blocks[pos]], *pos)
        parts.append(b"\x03\0\x05state" + numbers[:4] + b"\x09\0\x03pos\x03\0\0\0\x03" + numbers[4:])
        if pos in data:
            parts.append(b"\x0a\0\x03nbt" + tag(data[pos])[1])
        parts.append(b"\0")
    head = {"DataVersion": DATA_VERSION, "size": list(size), "palette": [key(state) for state in palette], "entities": []}
    body = tag(head)[1][:-1] + b"\x09\0\x06blocks\x0a" + struct.pack(">i", len(blocks)) + b"".join(parts) + b"\0"
    return gzip.compress(b"\x0a\0\0" + body, 7, mtime=0)


def spawner(mob):
    return {"id": "minecraft:mob_spawner", "Delay": 20, "MinSpawnDelay": 240, "MaxSpawnDelay": 800, "SpawnCount": 2, "MaxNearbyEntities": 4,
            "RequiredPlayerRange": 14, "SpawnRange": 4, "SpawnData": {"entity": {"id": f"minecraft:{mob}"}}, "SpawnPotentials": []}


def jigsaw(name, target, pool, state):
    return {"id": "minecraft:jigsaw", "name": name, "target": target, "pool": pool, "joint": "aligned", "selection_priority": 0,
            "placement_priority": 0, "final_state": "minecraft:" + state.removeprefix("minecraft:")}


def middle(size, blocks, layers):
    """The block next to the middle that exists in all of the given layers."""
    x, z = size[0] / 2, size[2] / 2
    places = [pos for pos in blocks if pos[1] == layers[0] and all((pos[0], layer, pos[2]) in blocks for layer in layers)]
    if not places:
        raise ValueError(f"no common block in the layers {layers}")
    return min(places, key=lambda pos: ((pos[0] - x) ** 2 + (pos[2] - z) ** 2, pos))


# Blocks that fall, grow, flow or are often replaced say little about how a building stands.
UNSTABLE = re.compile("air$|water|lava|sand$|gravel|powder|leaves|grass|fern|flower|vine|moss_|snow|ice$|torch|lantern|fire|jigsaw|chest|barrel|spawner|mushroom|roots|sculk|"
                      "coral|kelp|pickle|sapling|bush|petals|dirt|mycelium|podzol|chain|candle|glass|ladder|rail|cobweb|crop|wheat|bed|carpet|dripstone")


def fingerprint(size, blocks, ground, number=28):
    """Blocks that tell how a building was turned: in the other directions, something else is at their place."""
    wide, long = size[0], size[2]

    def others(x, y, z):
        yield wide - 1 - x, y, long - 1 - z
        if wide == long:
            yield long - 1 - z, y, x
            yield z, y, wide - 1 - x

    def name(pos):
        return blocks.get(pos, "nothing").split("[")[0]

    good = [pos for pos in blocks if pos[1] >= ground and not UNSTABLE.search(blocks[pos]) and all(name(other) != name(pos) for other in others(*pos))]
    # The same choice every time, but spread over the whole building.
    good.sort(key=lambda pos: zlib.crc32(repr(pos).encode()))
    return [[*pos, name(pos)] for pos in good[:number]]


def rooms(blocks, ground, number=64):
    """Places inside that the building keeps free. If there is stone, something of the landscape has grown into it."""
    free = [pos for pos, block in blocks.items() if pos[1] >= ground and block in ("air", "cave_air", "minecraft:air")]
    free.sort(key=lambda pos: zlib.crc32(repr(pos).encode()))
    return [list(pos) for pos in free[:number]]


def profile(entry):
    return f"{entry.theme}_{entry.tier.lower()}"


def build(number):
    """One structure as (id, files, index entry)."""
    entry = everything()[number]
    result = make(entry)
    size, ground, blocks = result["size"], result["ground"], result["blocks"]
    split = entry.place in ("ground", "sea")
    if split:
        # Minecraft also digs around the bottom of the lower piece. That has to happen far enough below the ground.
        extra = max(0, DEPTH - ground)
        size, ground = [size[0], size[1] + extra, size[2]], ground + extra
        blocks = {(x, y + extra, z): block for (x, y, z), block in blocks.items()}
        result["data"] = {(x, y + extra, z): value for (x, y, z), value in result["data"].items()}
        result["markers"] = [(role, x, y + extra, z) for role, x, y, z in result["markers"]]
        result["exits"] = [(x, y + extra, z, side) for x, y, z, side in result.get("exits", ())]
    data, chests = {}, []
    for pos, (kind, value) in result["data"].items():
        if kind == "loot":
            name = value or profile(entry)
            data[pos] = {"id": "minecraft:barrel" if "barrel" in blocks[pos] else "minecraft:chest", "LootTable": f"burfinal:managed/{name}",
                         "PublicBukkitValues": {"burfinal:loot": f"burfinal:{name}"}}
            chests.append([*pos, f"burfinal:{name}"])
        else:
            data[pos] = spawner(value)
    inside = rooms(blocks, ground)
    # Rooms are filled with the air of caves. It is the same for players, but the landscape can tell it from the open sky, see protect(). In the sea, the water has to
    # stay where only the ground must not be, see WET.
    names = {"air": "cave_air", "minecraft:air": "cave_air", OPEN: "air" if entry.place == "sea" else "cave_air"}
    blocks = {pos: names.get(block, block) for pos, block in blocks.items()}
    markers = {}
    for role, *pos in result["markers"]:
        markers.setdefault(role, []).append(pos)
    blocks, files, folder = dict(blocks), {}, f"structure/{entry.dimension}/{entry.id}"
    ids = f"burfinal:{entry.dimension}/{entry.id}"

    def joint(pos, facing, *fields):
        data[pos] = jigsaw(*fields, blocks[pos])
        blocks[pos] = f"jigsaw[orientation={facing}_{'north' if facing in ('up', 'down') else 'up'}]"

    joints = []
    if split:
        # The part below the ground is a piece of its own. The other one then begins with the floor, and Minecraft
        # adjusts the terrain to the bottom of a piece.
        x, _, z = middle(size, {pos: 0 for pos in blocks if pos not in data}, (ground - 1, ground))
        joints = [(x, ground - 1, z), (x, ground, z)]
        states = [blocks[pos] for pos in joints]
        joint(joints[0], "up", "burfinal:center", "burfinal:floor", f"burfinal:{entry.id}/building")
        joint(joints[1], "down", "burfinal:floor", "minecraft:empty", "minecraft:empty")
        for *pos, side in result["exits"]:
            joints.append(tuple(pos))
            states.append(blocks[joints[-1]])
            joint(joints[-1], side, "burfinal:door", "burfinal:yard", f"burfinal:yard{pos[1] - ground - 1}")

        def part(low, high):
            return ([size[0], high - low, size[2]], {(px, py - low, pz): block for (px, py, pz), block in blocks.items() if low <= py < high},
                    {(px, py - low, pz): block for (px, py, pz), block in data.items() if low <= py < high})

        files[f"{folder}_base.nbt"] = template(*part(0, ground))
        files[f"{folder}.nbt"] = template(*part(ground, size[1]))
    else:
        layer = min(ground, size[1] - 1)
        while True:
            try:
                x, _, z = middle(size, {pos: 0 for pos in blocks if pos not in data}, (layer,))
                break
            except ValueError:
                layer -= 1
        joints = [(x, layer, z)]
        states = [blocks[joints[0]]]
        joint(joints[0], "up", "burfinal:center", "minecraft:empty", "minecraft:empty")
        files[f"{folder}.nbt"] = template(size, blocks, data)
    index = {"dimension": entry.dimension, "tier": entry.tier, "place": entry.place, "theme": entry.theme, "size": size, "ground": ground, "split": split,
             "profile": f"burfinal:{profile(entry)}", "boss": entry.boss, "joints": [[*pos, state] for pos, state in zip(joints, states)],
             "prints": fingerprint(size, blocks, ground), "rooms": inside, "markers": markers, "chests": sorted(chests), "templates": [f"{ids}_base", ids] if split else [ids], "blocks": len(blocks),
             "uses": sorted({STATE.fullmatch(block).group(1) for block in blocks.values()})}
    return entry.id, files, index


def placement(entry, index):
    """The worldgen structure."""
    dimension, ground, (_, high, _) = entry.dimension, index["ground"], index["size"]
    anchor = index["joints"][0][1]
    # Minecraft adds no piece at all when the size is 0, not even the first one, and does not say so.
    result = {"type": "minecraft:jigsaw", "biomes": f"#burfinal:has_structure/{entry.id}", "step": STEP, "spawn_overrides": {},
              "terrain_adaptation": "none", "start_pool": f"burfinal:{entry.id}", "start_jigsaw_name": "burfinal:center", "size": 2,
              "max_distance_from_center": 116, "use_expansion_hack": False,
              "liquid_settings": "apply_waterlogging" if entry.wet or entry.place == "water" else "ignore_waterlogging"}
    if entry.mobs and entry.mobs[0] in MONSTERS:
        result["spawn_overrides"]["monster"] = {"bounding_box": "piece", "spawns": [
            {"type": f"minecraft:{entry.mobs[0]}", "weight": 1, "minCount": 1, "maxCount": 2}]}
    if entry.place == "cave":
        levels = [terrain["shape"]["middle"] for terrain in terrains.listed(terrains.CAVES) if terrain["id"] in entry.biomes]
        result.update(terrain_adaptation="beard_box", start_height={
            "type": "minecraft:uniform", "min_inclusive": {"absolute": max(-52 + ground, min(levels) - 8)}, "max_inclusive": {"absolute": max(levels) + 6}})
        return result
    # Minecraft puts the lowest layer on the highest block. The floor has to replace that block.
    lift = LIFT[dimension] if entry.place == "sky" else 0
    result["start_height"] = {"absolute": lift - ground}
    result["project_start_to_heightmap"] = "OCEAN_FLOOR_WG" if entry.place == "sea" else "WORLD_SURFACE_WG"
    if entry.place in ("ground", "sea"):
        result["terrain_adaptation"] = "beard_thin"
    if entry.place == "ground":
        # Not on water, on lava or in the void: the piece with the foundation would be too low then.
        result["dimension_padding"] = {"bottom": max(1, SEA[dimension] - LOWEST[dimension] - ground), "top": 0}
    elif entry.place == "sky":
        result["dimension_padding"] = {"bottom": 60 - LOWEST[dimension] - ground, "top": 2}
    return result


# Where there is water already, a free place does not replace it.
WET = {"processor_type": "minecraft:rule", "rules": [{"input_predicate": {"predicate_type": "minecraft:block_match", "block": "minecraft:air"},
                                                      "location_predicate": {"predicate_type": "minecraft:block_match", "block": "minecraft:water"},
                                                      "output_state": {"Name": "minecraft:water", "Properties": {"level": "0"}}}]}


def pool(location, *processors):
    return {"fallback": "minecraft:empty", "elements": [{"weight": 1, "element": {
        "element_type": "minecraft:single_pool_element", "location": location, "projection": "rigid", "processors": {"processors": list(processors)}}}]}


def write_yard(pack):
    """The free place in front of a door. Trees and lakes stay as they are."""
    for step in (0, 1):
        size, blocks, door = yard(step)
        blocks[door] = "jigsaw[orientation=north_up]"
        (pack.folder / f"structure/yard{step}.nbt").write_bytes(template(size, blocks, {door: jigsaw("burfinal:yard", "minecraft:empty", "minecraft:empty", "cave_air")}))
        pack.write(f"worldgen/template_pool/yard{step}", pool(f"burfinal:yard{step}", {"processor_type": "minecraft:protected_blocks", "value": "#burfinal:outside"}))
    pack.write("tags/block/outside", {"values": ["#minecraft:logs", "#minecraft:leaves", "minecraft:water", "minecraft:lava"]})


def named(content):
    """All blocks that a file of the world generation mentions."""
    return set(re.findall(r'"minecraft:([a-z0-9_]+)"', json.dumps(content)))


def protect(pack, used):
    """Trees and rocks of a chunk that is generated later can reach into a building. They may not replace what only buildings are made of, nor fill their rooms."""
    folder = pack.folder / "worldgen"
    natural = {"jigsaw", "water", "lava", "bedrock", "stone", "deepslate", "netherrack", "end_stone"}
    for path in (folder / "noise_settings").glob("*.json"):
        natural |= named(json.loads(path.read_text("utf-8")))
    landmarks = set()
    for path in (pack.folder / "structure/landmark").glob("*.nbt"):
        landmarks |= set(block.decode() for block in re.findall(rb"minecraft:([a-z0-9_]+)", gzip.decompress(path.read_bytes())))
    plants = {block for block in used if re.search("leaves|grass|fern|vine|moss|mushroom|roots|sapling|bush|snow|ice$|dirt|sculk|coral|flower|tulip|petals|sand$|gravel", block)
              and not re.search("mossy|cut_", block)}
    solid = used - natural - plants | {"cave_air"}
    pack.write("tags/block/building", {"values": [f"minecraft:{block}" for block in sorted(solid)]})
    # The veins of a rock are put onto the rock itself, so they have to be allowed to replace it.
    pack.write("tags/block/building_only", {"values": [f"minecraft:{block}" for block in sorted(solid - landmarks | {"cave_air"})]})
    # Lakes, geodes and the vanilla dungeons already keep off chests.
    pack.write("../minecraft/tags/block/features_cannot_replace", {"values": ["minecraft:lodestone", "minecraft:barrel"]})


def write(pack, terrain_list):
    """Writes everything into the pack and returns the index."""
    pack.clear("structure/overworld", "structure/nether", "structure/end", "worldgen/structure", "worldgen/structure_set", "worldgen/template_pool",
               "tags/worldgen/biome/has_structure", "loot_table/managed")
    entries = everything()
    known = {terrain["id"] for terrain in terrain_list}
    for entry in entries:
        if strange := [biome for biome in entry.biomes if biome not in known]:
            raise ValueError(f"{entry.id}: unknown biomes {strange}")
    with ProcessPoolExecutor(min(16, os.cpu_count() or 1)) as workers:
        results = list(workers.map(build, range(len(entries)), chunksize=2))
    write_yard(pack)
    protect(pack, {block for _, _, content in results for block in content.pop("uses")})
    index, sets = {}, {name: [] for name in SPREAD}
    for entry, (name, files, content) in zip(entries, results):
        for path, data in files.items():
            target = pack.folder / path
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_bytes(data)
        index[name] = content
        pack.write(f"worldgen/structure/{name}", placement(entry, content))
        pack.write(f"worldgen/template_pool/{name}", pool(content["templates"][0]))
        if content["split"]:
            pack.write(f"worldgen/template_pool/{name}/building", pool(content["templates"][1], *[WET] * (entry.place == "sea")))
        pack.write(f"tags/worldgen/biome/has_structure/{name}", {"values": [f"burfinal:{biome}" for biome in entry.biomes]})
        group = "overworld_caves" if entry.place == "cave" else entry.dimension
        content["set"], content["weight"] = group, WEIGHTS[entry.tier] * entry.weight // 10
        sets[group].append({"structure": f"burfinal:{name}", "weight": content["weight"]})
        pack.write(f"loot_table/managed/{profile(entry)}", loot.fallback(entry.theme, entry.tier))
    for name, chosen in sets.items():
        spacing, separation = SPREAD[name]
        where = {"type": "minecraft:random_spread", "spacing": spacing, "separation": separation, "salt": zlib.crc32(f"burfinal:{name}".encode()) & 0x7FFFFFFF}
        if name == "overworld_caves":
            where["exclusion_zone"] = {"other_set": "burfinal:overworld", "chunk_count": 6}
        pack.write(f"worldgen/structure_set/{name}", {"structures": chosen, "placement": where})
    return index


def text(value):
    return json.dumps(value, ensure_ascii=False)


def write_yaml(folder, index):
    """One file per structure for the owner of the server."""
    for entry in everything():
        content = index[entry.id]
        lines = [f"id: burfinal:{entry.id}", f"name: {text(entry.name)}", f"dimension: {entry.dimension.upper()}", f"rarity: {entry.tier}",
                 "placement:", "  # Read when the server starts, for chunks that do not exist yet.", "  enabled: true", f"  weight: {content['weight']}",
                 f"  biomes: [{', '.join('burfinal:' + biome for biome in entry.biomes)}]",
                 "discovery:", "  enabled: true", "  first-visit-only: true", f"  subtitle: {text(entry.text)}",
                 f"loot-profile: {content['profile']}"]
        path = folder / entry.dimension / f"{entry.id}.yml"
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text("\n".join(lines) + "\n", "utf-8", newline="\n")
