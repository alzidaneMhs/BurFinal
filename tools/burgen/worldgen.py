"""Puts the catalog together into the files of the datapack."""

import json
import shutil

from . import density, structures, surface, terrains
from .features import state
from .nbt import write_template

CATEGORIES = ("monster", "creature", "ambient", "axolotls", "underground_water_creature", "water_creature", "water_ambient", "misc")
MUSIC_PAUSE = {"min_delay": 12000, "max_delay": 24000}

# The nether of BurFinal has no ceiling, so that its mountains can be seen and structures find the ground.
NETHER_TYPE = {
    "ambient_light": 0.1, "coordinate_scale": 1.0, "has_ceiling": False, "has_fixed_time": True, "has_skylight": False,
    "height": 256, "logical_height": 256, "min_y": 0, "infiniburn": "#minecraft:infiniburn_nether", "cardinal_light": "nether",
    "monster_spawn_block_light_limit": 15, "monster_spawn_light_level": 7, "skybox": "none", "timelines": "#minecraft:in_nether",
    "attributes": {
        "minecraft:gameplay/bed_rule": {"can_set_spawn": "never", "can_sleep": "never", "explodes": True},
        "minecraft:gameplay/can_start_raid": False, "minecraft:gameplay/fast_lava": True, "minecraft:gameplay/piglins_zombify": False,
        "minecraft:gameplay/respawn_anchor_works": True, "minecraft:gameplay/sky_light_level": 4.0,
        "minecraft:gameplay/snow_golem_melts": True, "minecraft:gameplay/water_evaporates": True,
        "minecraft:visual/default_dripstone_particle": {"type": "minecraft:dripping_dripstone_lava"},
        "minecraft:visual/fog_end_distance": 176.0, "minecraft:visual/fog_start_distance": 24.0,
        "minecraft:visual/sky_light_color": "#7a7aff", "minecraft:visual/sky_light_factor": 0.0}}
END_TYPE = {
    "ambient_light": 0.25, "coordinate_scale": 1.0, "has_ceiling": False, "has_fixed_time": True, "has_skylight": True,
    "height": 256, "logical_height": 256, "min_y": 0, "infiniburn": "#minecraft:infiniburn_end",
    "monster_spawn_block_light_limit": 0, "monster_spawn_light_level": 15, "skybox": "end", "timelines": "#minecraft:in_end",
    "attributes": {
        "minecraft:gameplay/bed_rule": {"can_set_spawn": "never", "can_sleep": "never", "explodes": True},
        "minecraft:gameplay/respawn_anchor_works": False, "minecraft:visual/fog_color": "#181318", "minecraft:visual/sky_color": "#000000",
        "minecraft:visual/sky_light_color": "#e580ff", "minecraft:visual/sky_light_factor": 0.0}}


def climate(**ranges):
    whole = [-2.0, 2.0]
    return {"offset": 0.0, **{name: ranges.get(name, whole) for name in
                              ("temperature", "humidity", "continentalness", "erosion", "weirdness", "depth")}}


def biome(terrain, features, common):
    sky, fog, water, water_fog, grass, foliage = terrain["colors"]
    attributes = {"minecraft:visual/sky_color": sky, "minecraft:visual/fog_color": fog, "minecraft:visual/water_fog_color": water_fog,
                  "minecraft:audio/background_music": {"default": {"sound": f"minecraft:{terrain['music']}", **MUSIC_PAUSE}},
                  "minecraft:audio/ambient_sounds": {"mood": {"sound": f"minecraft:{terrain['mood']}", "tick_delay": 6000,
                                                              "block_search_extent": 8, "offset": 2.0}}}
    if terrain["particle"]:
        attributes["minecraft:visual/ambient_particles"] = [
            {"particle": {"type": f"minecraft:{terrain['particle']}", **({"roll": 0.0} if terrain["particle"] == "sculk_charge" else {})},
             "probability": terrain["chance"]}]
    spawners = {category: [] for category in CATEGORIES}
    for category, entries in terrains.MOBS[terrain["mobs"]].items():
        spawners[category] = [{"type": f"minecraft:{kind}", "weight": weight, "minCount": least, "maxCount": most}
                              for kind, weight, least, most in entries]
    if terrain["dimension"] == "overworld":
        spawners["ambient"] = [{"type": "minecraft:bat", "weight": 10, "minCount": 2, "maxCount": 6}]
        spawners["underground_water_creature"] = [{"type": "minecraft:glow_squid", "weight": 10, "minCount": 2, "maxCount": 4}]
    known = features.steps
    names = [f"burfinal:{name}" if f"burfinal:{name}" in known else f"minecraft:{name}" for name in [*common, *terrain["features"]]]
    # A Warden costs so much of the budget that a second one does not fit nearby.
    costs = {"minecraft:warden": {"charge": 1.0, "energy_budget": 0.12}} if terrain["mobs"] == "sculk" else {}
    return {
        "has_precipitation": terrain["rain"], "temperature": terrain["temperature"], "downfall": terrain["downfall"],
        "attributes": attributes,
        "effects": {"water_color": water, "grass_color": grass, "foliage_color": foliage, "dry_foliage_color": terrain.get("dry", foliage)},
        "spawners": spawners, "spawn_costs": costs,
        "carvers": ["minecraft:cave", "minecraft:canyon"] if terrain["dimension"] == "overworld" else [],
        "features": features.ordered(names)}


class Pack:
    def __init__(self, folder):
        self.folder = folder / "data/burfinal"

    def write(self, path, content):
        path = self.folder / f"{path}.json"
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(json.dumps(content, indent=1) + "\n", "utf-8", newline="\n")

    def clear(self, *paths):
        for path in paths:
            shutil.rmtree(self.folder / path, ignore_errors=True)


def noise_settings(low, height, block, fluid, sea, rule, router, aquifers=False):
    return {
        "aquifers_enabled": aquifers, "ore_veins_enabled": False, "legacy_random_source": False, "disable_mob_generation": False,
        "default_block": state(block), "default_fluid": state(fluid), "sea_level": sea, "spawn_target": [],
        "noise": {"min_y": low, "height": height, "size_horizontal": 1, "size_vertical": 2},
        "noise_router": {**density.EMPTY_ROUTER, **router}, "surface_rule": rule}


def dimension(kind, settings, entries):
    return {"type": kind, "generator": {"type": "minecraft:noise", "settings": settings, "biome_source": {
        "type": "minecraft:multi_noise", "biomes": [{"biome": f"burfinal:{name}", "parameters": climate(**ranges)} for name, ranges in entries]}}}


def catalog():
    """Every terrain with the dimension it belongs to."""
    parts = {"overworld": terrains.OVERWORLD, "nether": terrains.NETHER_MAP, "end": terrains.END_MAP}
    result = []
    for name, rows in parts.items():
        for terrain in terrains.listed(rows):
            terrain["dimension"], terrain["cave"] = name, False
            result.append(terrain)
    for terrain in terrains.listed(terrains.CAVES):
        terrain["dimension"], terrain["cave"] = "overworld", True
        result.append(terrain)
    return result


def build(folder):
    pack = Pack(folder)
    pack.clear("dimension", "dimension_type", "worldgen/density_function", "worldgen/noise", "worldgen/configured_feature",
               "worldgen/placed_feature", "worldgen/biome", "structure/landmark")
    everything = catalog()
    for name, settings in density.NOISES.items():
        pack.write(f"worldgen/noise/{name}", settings)
    # The profile of the server owner only replaces these two files.
    pack.write("worldgen/density_function/profile/relief", 1.0)
    pack.write("worldgen/density_function/profile/islands", 1.0)

    def functions(name, files):
        for file, content in files.items():
            pack.write(f"worldgen/density_function/{name}/{file}", content)

    # The surface rules start this many blocks below the expected ground: deeper where there are overhangs.
    for terrain in terrains.listed(terrains.OVERWORLD):
        factor = terrain["shape"].get("factor", 5.0)
        if isinstance(factor, list):
            factor = min(value for _, value in factor)
        terrain["shape"]["margin"] = round(10 + 34 / factor)
    axes = {name: (f"burfinal:{name}/region_t", f"burfinal:{name}/region_c") for name in ("overworld", "nether", "end")}
    surface_map = density.Map("overworld", terrains.OVERWORLD, axes["overworld"], density.REGION)
    # In the caves, the row is the second noise.
    cave_map = density.Map("overworld", terrains.CAVES, ("burfinal:overworld/cave_b", "burfinal:overworld/cave_a"), density.CAVE_REGION)
    nether_map = density.Map("nether", terrains.NETHER_MAP, axes["nether"], density.REGION)
    end_map = density.Map("end", terrains.END_MAP, axes["end"], density.REGION)

    files, router = density.overworld(surface_map, cave_map)
    functions("overworld", files)
    pack.write("worldgen/noise_settings/overworld", noise_settings(
        -64, 384, "stone", "water[level=0]", 63, surface.overworld(terrains.listed(terrains.OVERWORLD)), router, aquifers=True))
    entries = [(cell["id"], {"temperature": t, "humidity": c, "depth": (-2.0, 0.22)}) for cell, t, c in surface_map.parameters()]
    entries += [(cell["id"], {"weirdness": b, "erosion": a, "depth": (0.22, 2.0)}) for cell, b, a in cave_map.parameters()]
    pack.write("dimension/overworld", dimension("minecraft:overworld", "burfinal:overworld", entries))

    files, router = density.nether(nether_map)
    functions("nether", files)
    pack.write("worldgen/noise_settings/nether", noise_settings(
        0, 256, "netherrack", "lava[level=0]", 32, surface.nether(terrains.listed(terrains.NETHER_MAP)), router))
    pack.write("dimension_type/nether", NETHER_TYPE)
    pack.write("dimension/nether", dimension("burfinal:nether", "burfinal:nether", [
        (cell["id"], {"temperature": t, "humidity": c}) for cell, t, c in nether_map.parameters()]))

    files, router = density.end(end_map)
    functions("end", files)
    pack.write("worldgen/noise_settings/end", noise_settings(
        0, 256, "end_stone", "air", 0, surface.end(terrains.listed(terrains.END_MAP)), router))
    pack.write("dimension_type/end", END_TYPE)
    entries = [(cell["id"], {"temperature": t, "humidity": c, "continentalness": (0.0, 2.0)}) for cell, t, c in end_map.parameters()]
    pack.write("dimension/end", dimension("burfinal:end", "burfinal:end", [*entries, ("outer_void", {"continentalness": (-2.0, 0.0)})]))

    features = terrains.make_features()
    common = {"overworld": terrains.everywhere(), "nether": terrains.NETHER, "end": []}
    void = {**terrains.VOID, "dimension": "end", "cave": False}
    for terrain in [*everything, void]:
        pack.write(f"worldgen/biome/{terrain['id']}", biome(terrain, features, common[terrain["dimension"]]))
    for name, content in features.configured.items():
        pack.write(f"worldgen/configured_feature/{name}", content)
    for name, content in features.placed.items():
        pack.write(f"worldgen/placed_feature/{name}", content)
    write_landmarks(pack, features)
    return everything, structures.write(pack, everything)


def write_landmarks(pack, features):
    def blocks(form):
        return {pos: ("minecraft:" + state(text)["Name"].split(":")[1], tuple(sorted(state(text).get("Properties", {}).items())), None)
                for pos, text in form.blocks.items()}

    folder = pack.folder / "structure/landmark"
    write_template(folder / "nothing.nbt", (1, 1, 1), {})
    for family, forms in features.landmarks.items():
        for index, (form, veins) in enumerate(forms):
            size = (form.size, form.height, form.size)
            write_template(folder / f"{family}_{index + 1}.nbt", size, blocks(form))
            if veins:
                write_template(folder / f"{family}_{index + 1}_veins.nbt", size, blocks(veins))
