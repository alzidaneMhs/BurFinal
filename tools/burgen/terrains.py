"""The catalog of the 10 signature biomes and the 55 terrains: shape, colors, ground, plants and creatures."""

from .features import CEILING, FLOOR, Features, below, between, on
from .landmarks import everything

GRASS = {"top": "grass_block[snowy=false]", "under": "dirt", "wet": "gravel"}
SNOW = {"top": "snow_block", "under": "dirt", "wet": "gravel", "steep": "stone"}


def ground(base, **changes):
    return {**base, **changes}


# Creatures: category -> [(type, weight, least, most)].
NIGHT = [("spider", 100, 2, 4), ("zombie", 95, 2, 4), ("skeleton", 100, 2, 4), ("creeper", 100, 2, 4), ("enderman", 10, 1, 4), ("witch", 5, 1, 1)]
MOBS = {
    "plains": {"monster": NIGHT, "creature": [("sheep", 12, 2, 4), ("cow", 8, 2, 4), ("horse", 5, 2, 4), ("chicken", 10, 2, 4)]},
    "forest": {"monster": NIGHT, "creature": [("wolf", 5, 2, 4), ("pig", 10, 2, 4), ("fox", 6, 1, 3), ("chicken", 8, 2, 4)]},
    "cold": {"monster": [("stray", 90, 2, 4), ("skeleton", 20, 1, 2), ("spider", 60, 1, 3), ("creeper", 60, 1, 3), ("enderman", 10, 1, 2)],
             "creature": [("polar_bear", 3, 1, 2), ("rabbit", 10, 2, 3), ("fox", 6, 1, 2)]},
    "peaks": {"monster": NIGHT, "creature": [("goat", 10, 1, 3), ("llama", 5, 2, 4)]},
    "jungle": {"monster": NIGHT, "creature": [("parrot", 20, 1, 2), ("ocelot", 4, 1, 3), ("panda", 1, 1, 2), ("chicken", 10, 2, 4)]},
    "swamp": {"monster": [("bogged", 60, 1, 3), ("zombie", 80, 2, 4), ("slime", 40, 1, 2), ("witch", 15, 1, 1), ("creeper", 60, 1, 3)],
              "creature": [("frog", 10, 2, 5)]},
    "desert": {"monster": [("husk", 100, 2, 4), ("skeleton", 60, 1, 3), ("spider", 60, 1, 3), ("creeper", 50, 1, 2), ("enderman", 10, 1, 2)],
               "creature": [("camel", 2, 1, 1), ("rabbit", 6, 2, 3), ("armadillo", 6, 1, 2)]},
    "fire": {"monster": [("magma_cube", 60, 1, 3), ("husk", 60, 2, 3), ("blaze", 8, 1, 1), ("skeleton", 40, 1, 2)], "creature": []},
    "fungus": {"monster": NIGHT[:5], "creature": [("mooshroom", 8, 2, 4)]},
    "void": {"monster": [("skeleton", 60, 1, 3), ("spider", 40, 1, 2), ("enderman", 40, 1, 2), ("phantom", 5, 1, 1)], "creature": []},
    "storm": {"monster": [("stray", 40, 1, 3), ("creeper", 80, 1, 3), ("skeleton", 60, 1, 3), ("breeze", 4, 1, 1)], "creature": [("goat", 10, 1, 3)]},
    "sculk": {"monster": [("warden", 1, 1, 1), ("skeleton", 40, 1, 2), ("spider", 40, 1, 2)], "creature": []},
    "sea": {"monster": [("drowned", 80, 1, 3), ("skeleton", 40, 1, 3), ("creeper", 40, 1, 2)],
            "water_creature": [("squid", 10, 1, 4), ("dolphin", 2, 1, 2)],
            "water_ambient": [("tropical_fish", 20, 4, 8), ("pufferfish", 10, 1, 3)]},
    "crystal": {"monster": [("skeleton", 60, 1, 3), ("spider", 40, 1, 3), ("enderman", 30, 1, 3), ("silverfish", 10, 1, 3)], "creature": [("allay", 1, 1, 1), ("rabbit", 6, 2, 3)]},
    "cave": {"monster": [*NIGHT[:4], ("cave_spider", 30, 1, 3)], "creature": []},
    "nether": {"monster": [("zombified_piglin", 100, 2, 4), ("ghast", 25, 1, 1), ("magma_cube", 15, 1, 3), ("piglin", 15, 2, 4)], "creature": [("strider", 60, 1, 2)]},
    "crimson": {"monster": [("zombified_piglin", 1, 2, 4), ("hoglin", 9, 2, 4), ("piglin", 5, 2, 4)], "creature": [("strider", 60, 1, 2)]},
    "warped": {"monster": [("enderman", 1, 2, 4), ("ghast", 1, 1, 1)], "creature": [("strider", 60, 1, 2)]},
    "soul": {"monster": [("skeleton", 20, 2, 4), ("ghast", 30, 1, 1), ("enderman", 1, 2, 4)], "creature": [("strider", 60, 1, 2)]},
    "basalt": {"monster": [("magma_cube", 100, 2, 5), ("blaze", 10, 1, 2), ("ghast", 20, 1, 1)], "creature": [("strider", 60, 1, 2)]},
    "bones": {"monster": [("wither_skeleton", 20, 1, 3), ("skeleton", 40, 2, 4), ("zombified_piglin", 40, 1, 3)], "creature": [("strider", 60, 1, 2)]},
    "end": {"monster": [("enderman", 10, 2, 4)], "creature": []},
    "astral": {"monster": [("enderman", 10, 1, 3), ("phantom", 3, 1, 2)], "creature": [("allay", 2, 1, 2)]},
}


def make_features():
    f, forms = Features(), everything()

    def landmark(name, number, family=None, **options):
        f.landmark(name, family or name, forms[family or name], number, **options)

    # Landmarks, from the largest to the smallest.
    landmark("world_tree", 1 / 4)
    landmark("elder_tree", 1 / 2)
    landmark("petrified_tree", 1 / 3)
    landmark("abyss_mushroom", 1 / 2)
    landmark("crimson_spire", 1 / 2)
    landmark("astral_tree", 1 / 6)
    landmark("drowned_tree", 1 / 2, water=6)
    landmark("glow_mushroom", 1 / 2)
    landmark("chorus_pillar", 1 / 2)
    landmark("thorn_vine", 1 / 3)
    landmark("giant_ribs", 1 / 7)
    landmark("giant_skull", 1 / 16)
    landmark("fire_vent", 1 / 5)
    landmark("void_spire", 1 / 3)
    landmark("ice_spire", 1 / 2)
    landmark("ice_spire_rare", 1 / 7, "ice_spire")
    landmark("obsidian_shard", 1 / 5)
    landmark("chalk_needle", 1 / 6)
    landmark("blackglass_shard", 1 / 3)
    landmark("red_spire", 1 / 7)
    landmark("ash_pillar", 1 / 4)
    landmark("sculk_pillar", 1 / 4)
    landmark("crystal_spire", 1 / 3)
    landmark("crystal_spire_rare", 1 / 7, "crystal_spire")
    landmark("azure_crystal", 1 / 6)
    landmark("star_crystal", 1 / 3)
    landmark("end_shard", 1 / 4)
    landmark("storm_rod", 1 / 6)
    landmark("meteor", 1 / 12)
    landmark("star_meteor", 1 / 5)
    landmark("red_coral", 1 / 3, under_water=14)
    landmark("reef_coral", 1 / 2, under_water=8)

    # Rocks.
    f.pillars("dripstone_pillars", 48)
    f.iceberg("ice_mountain", "minecraft:iceberg_packed", 1 / 6)
    f.iceberg("blue_ice_mountain", "minecraft:iceberg_blue", 1 / 14)
    f.boulder("mossy_boulder", "mossy_cobblestone", 1 / 3)
    f.boulder("blackstone_boulder", "blackstone", 1 / 2)
    f.boulder("deepslate_boulder", "cobbled_deepslate", 1 / 2)
    f.boulder("magma_boulder", "magma_block", 1 / 3)
    f.boulder("calcite_boulder", "calcite", 1 / 3)
    f.boulder("andesite_boulder", "andesite", 1 / 3)
    f.boulder("glowstone_cluster", "glowstone", 1 / 3)
    f.boulder("end_boulder", "end_stone_bricks", 1 / 5)

    # Pools and springs.
    f.lake("lava_pool", "lava", "basalt[axis=y]", 1 / 6)
    f.lake("clear_pool", "water", "moss_block", 1 / 4)
    f.lake("ink_pool", "water", "blackstone", 1 / 8)
    f.lake("mineral_pool", "water", "calcite", 1 / 4)
    waterfall_rocks = ["stone", "andesite", "diorite", "granite", "dirt", "calcite", "tuff", "deepslate", "moss_block", "packed_ice", "blue_ice"]
    f.spring("waterfall", "water", waterfall_rocks, 140, 60, 260)
    f.spring("lavafall", "lava", ["stone", "basalt", "blackstone", "smooth_basalt", "magma_block", "andesite", "tuff"], 40, 40, 260)

    # Different kinds of rock below the ground.
    f.blob("calcite_blob", "calcite", 60, 10, -60, 70)
    f.blob("basalt_blob", "smooth_basalt", 60, 12, -64, 50)
    f.blob("magma_blob", "magma_block", 24, 14, -64, 20)
    f.blob("bone_blob", "bone_block[axis=y]", 22, 14, -60, 50)
    f.blob("amethyst_blob", "amethyst_block", 26, 6, -60, 40)
    f.blob("prismarine_blob", "prismarine", 30, 8, -50, 20)
    f.blob("black_blob", "blackstone", 64, 14, -60, 50)
    f.blob("mud_blob", "packed_mud", 50, 12, -60, 60)
    f.blob("root_blob", "muddy_mangrove_roots[axis=y]", 40, 14, -60, 60)
    f.blob("sculk_blob", "sculk", 20, 12, -60, 50)
    f.rich("rich_iron", "raw_iron_block", 9, 1)
    f.rich("rich_copper", "raw_copper_block", 10, 1)
    f.rich("rich_gold", "raw_gold_block", 8, 1 / 3)

    # Caves: what grows on floors and hangs from ceilings.
    f.ground_patch("crystal_floor", "calcite", {"amethyst_cluster[facing=up,waterlogged=false]": 3, "large_amethyst_bud[facing=up,waterlogged=false]": 2,
                                                "medium_amethyst_bud[facing=up,waterlogged=false]": 2}, 0.28, 40, "moss_replaceable")
    f.ground_patch("crystal_ceiling", "amethyst_block", {"amethyst_cluster[facing=down,waterlogged=false]": 1}, 0.22, 40, "moss_replaceable", ceiling=True)
    f.ground_patch("root_floor", "moss_block", {"short_grass": 5, "fern": 3, "moss_carpet": 6, "flowering_azalea": 1, "brown_mushroom": 1}, 0.4, 70, "moss_replaceable")
    f.ground_patch("root_ceiling", "muddy_mangrove_roots[axis=y]", {"hanging_roots[waterlogged=false]": 1}, 0.45, 60, "moss_replaceable", ceiling=True)
    f.ground_patch("bone_floor", "gravel", {"bone_block[axis=y]": 1}, 0.05, 50, "moss_replaceable")
    f.ground_patch("sea_floor", "sand", {"sea_pickle[pickles=3,waterlogged=false]": 1}, 0.0, 40, "moss_replaceable")
    f.ground_patch("dark_floor", "tuff", {"cobweb": 1}, 0.03, 40, "moss_replaceable")
    f.ground_patch("basalt_floor", "smooth_basalt", {"fire[age=0,east=false,north=false,south=false,up=false,west=false]": 1}, 0.03, 40, "moss_replaceable")
    f.ground_patch("glow_floor", "mycelium[snowy=false]", {"brown_mushroom": 3, "red_mushroom": 2}, 0.2, 30, "moss_replaceable")
    f.column("root_column", {"mangrove_roots[waterlogged=false]": 5, "muddy_mangrove_roots[axis=y]": 2}, None, 22, 60)
    f.column("hanging_chain", "iron_chain[axis=y,waterlogged=false]", "lantern[hanging=true,waterlogged=false]", 9, 5)
    f.column("crystal_column", {"amethyst_block": 4, "purple_stained_glass": 2}, "amethyst_cluster[facing=down,waterlogged=false]", 7, 22)
    f.column("crystal_stalk", {"amethyst_block": 4, "purple_stained_glass": 2}, "amethyst_cluster[facing=up,waterlogged=false]", 6, 22, up=True)
    f.column("basalt_drop", "basalt[axis=y]", None, 9, 50)
    f.column("basalt_stalk", "basalt[axis=y]", "magma_block", 7, 30, up=True)
    f.column("cobweb_drop", "cobweb", None, 2, 12)
    f.column("moss_drop", "pale_hanging_moss[tip=false]", "pale_hanging_moss[tip=true]", 8, 60)
    f.again("many_geodes", 2, "minecraft:amethyst_geode", [*[{"type": "minecraft:rarity_filter", "chance": 3}], {"type": "minecraft:in_square"}, between(-50, 40), {"type": "minecraft:biome"}])
    f.again("hidden_geodes", 2, "minecraft:amethyst_geode", [{"type": "minecraft:rarity_filter", "chance": 3}, {"type": "minecraft:in_square"}, *below(3)])
    f.again("sculk_surface", 7, "minecraft:sculk_patch_deep_dark", [{"type": "minecraft:count", "count": 6}, {"type": "minecraft:in_square"}, on("WORLD_SURFACE_WG"), {"type": "minecraft:biome"}])
    f.again("small_columns", 4, "minecraft:small_basalt_columns", [{"type": "minecraft:count", "count": 3}, {"type": "minecraft:in_square"}, on("OCEAN_FLOOR_WG"), {"type": "minecraft:biome"}])
    f.again("large_columns", 4, "minecraft:large_basalt_columns", [{"type": "minecraft:count", "count": 1}, {"type": "minecraft:in_square"}, on("OCEAN_FLOOR_WG"), {"type": "minecraft:biome"}])

    # Plants on the ground.
    f.patch("wheat_waves", {"tall_dry_grass": 5, "short_dry_grass": 5, "short_grass": 4}, 12, tries=64)
    f.patch("fern_carpet", {"fern": 6, "short_grass": 3, "moss_carpet": 2}, 9, tries=48)
    f.patch("glow_growth", {"brown_mushroom": 3, "red_mushroom": 1, "warped_fungus": 2, "warped_roots": 5, "nether_sprouts": 5}, 7, tries=48, below=["mycelium", "moss_block", "grass_block", "warped_nylium"])
    f.patch("void_growth", {"dead_bush": 2, "wither_rose": 1, "crimson_roots": 1}, 1, tries=16)
    f.patch("bone_scatter", {"bone_block[axis=x]": 1, "bone_block[axis=z]": 1}, 1, tries=4)
    f.patch("crystal_growth", {"amethyst_cluster[facing=up,waterlogged=false]": 2, "large_amethyst_bud[facing=up,waterlogged=false]": 2, "small_amethyst_bud[facing=up,waterlogged=false]": 3}, 3, tries=16)
    f.patch("ember", {"fire[age=0,east=false,north=false,south=false,up=false,west=false]": 1}, 1, tries=8, below=["magma_block", "netherrack", "basalt", "blackstone"])
    f.patch("soul_ember", {"soul_fire": 1}, 1, tries=16, below=["soul_sand", "soul_soil"])
    f.patch("snow_drift", {"snow[layers=2]": 3, "snow[layers=3]": 2, "snow[layers=5]": 1}, 6, tries=48)
    f.patch("pale_flowers", {"closed_eyeblossom": 1, "lily_of_the_valley": 3, "white_tulip": 3, "oxeye_daisy": 3}, 3)
    f.patch("garden_flowers", {"allium": 2, "azure_bluet": 3, "blue_orchid": 2, "pink_tulip": 2, "flowering_azalea": 1}, 6, below=["grass_block", "moss_block"])
    f.patch("sun_flowers", {"dandelion": 3, "orange_tulip": 2, "torchflower": 1}, 3)
    f.patch("star_flowers", {"allium": 2, "end_rod[facing=up]": 1, "blue_orchid": 2}, 2, tries=12, below=["grass_block", "moss_block", "end_stone"])
    f.patch("nether_growth_red", {"crimson_roots": 8, "crimson_fungus": 1, "nether_sprouts": 1}, 8, tries=48, below=["crimson_nylium", "netherrack"])
    f.patch("nether_growth_blue", {"warped_roots": 8, "warped_fungus": 1, "nether_sprouts": 6}, 8, tries=48, below=["warped_nylium", "netherrack"])
    f.add("crimson_forest", 9, "minecraft:crimson_fungus", None, [{"type": "minecraft:count_on_every_layer", "count": 5}, {"type": "minecraft:biome"}])
    f.add("warped_forest", 9, "minecraft:warped_fungus", None, [{"type": "minecraft:count_on_every_layer", "count": 5}, {"type": "minecraft:biome"}])
    f.add("chorus_field", 9, "minecraft:chorus_plant", None, [{"type": "minecraft:count", "count": 3}, {"type": "minecraft:in_square"}, on("MOTION_BLOCKING"), {"type": "minecraft:biome"}])
    return f


CAVES_BELOW = "monster_room monster_room_deep lake_lava_underground amethyst_geode".split()
ORES = ("ore_dirt ore_gravel ore_granite_upper ore_granite_lower ore_diorite_upper ore_diorite_lower ore_andesite_upper ore_andesite_lower "
        "ore_tuff ore_coal_upper ore_coal_lower ore_iron_upper ore_iron_middle ore_iron_small ore_gold ore_gold_lower ore_redstone "
        "ore_redstone_lower ore_diamond ore_diamond_medium ore_diamond_large ore_diamond_buried ore_lapis ore_lapis_buried ore_copper "
        "underwater_magma").split()
NETHER = ("spring_open ore_magma spring_closed ore_gravel_nether ore_blackstone ore_gold_nether ore_quartz_nether "
          "ore_ancient_debris_large ore_debris_small").split()


def T(id, name, share, shape, colors, soil, mobs, plants, purpose, **more):
    """colors: sky, fog, water, water fog, grass, foliage."""
    return {"id": id, "name": name, "share": share, "shape": shape, "colors": colors.split(), "ground": soil, "mobs": mobs,
            "features": plants.split(), "purpose": purpose, "signature": more.pop("signature", False), "particle": None, "chance": 0.01,
            "temperature": 0.7, "downfall": 0.5, "rain": True, "music": "music.game", "mood": "ambient.cave", "loop": None, **more}


LUSH = GRASS
COLD = {"temperature": -0.4, "downfall": 0.6}
HOT = {"temperature": 2.0, "downfall": 0.0, "rain": False}

OVERWORLD = [
    # Frozen.
    (1.1, [
        T("glacierfall_basin", "Glacierfall Basin", 1.0,
          {"base": [(0.2, 52), (0.55, 60), (0.8, 118)], "canyon": 28, "terrace": 34, "hills": 8, "factor": 4},
          "#a9c9ff #cfe4ff #2f63c7 #12306b #80b497 #60a17b",
          {"top": "snow_block", "under": "packed_ice", "wet": "gravel", "steep": "blue_ice", "patches": [("packed_ice", "ice", 0.1, 10)]},
          "cold", "ice_spire_rare ice_mountain blue_ice_mountain ice_patch snow_drift spring_water waterfall", "A frozen lake below glacier walls, with crevasses that hide caves",
          particle="snowflake", **COLD),
        T("frostfang_expanse", "The Frostfang Expanse", 1.5, {"base": 78, "hills": 16, "needle": 26, "canyon": 34, "factor": 4},
          "#dfeaf7 #d5e6f5 #3d7fd6 #1b3f7a #80b497 #60a17b",
          {"top": "snow_block", "under": "snow_block", "wet": "gravel", "steep": "packed_ice",
           "patches": [("blue_ice", "ice", 0.35, 10), ("packed_ice", "ice", 0.1, 0.35), ("powder_snow", "powder_snow", 0.45, 0.58)]},
          "cold", "ice_spire ice_spike ice_patch snow_drift", "Slippery routes between ice spires, powder snow traps and blizzards",
          signature=True, particle="snowflake", chance=0.035, temperature=-0.7, downfall=0.9),
        T("glassfrost_summit", "Glassfrost Summit", 1.0, {"base": 138, "ridge": 105, "jag": 18, "factor": 2.6, "hills": 10},
          "#b9d6ff #d9ebff #3d57d6 #1c2d6b #80b497 #60a17b",
          {"top": "snow_block", "under": "packed_ice", "wet": "gravel", "steep": "blue_ice", "patches": [("blue_ice", "ice", 0.2, 10)]},
          "peaks", "ice_spire_rare ice_patch", "Ice glazed peaks for climbers", particle="snowflake", temperature=-0.6, downfall=0.7),
        T("skybreaker_range", "Skybreaker Range", 1.0, {"base": 142, "ridge": 150, "jag": 40, "factor": 2.1, "hills": 14},
          "#8fb6ff #c2d8ff #3f76e4 #0b1c4d #80b497 #60a17b",
          {"top": "snow_block", "under": "stone", "wet": "gravel", "steep": "stone", "low": (150, "grass_block[snowy=false]"),
           "patches": [("andesite", "gravel", 0.1, 10)]},
          "peaks", "trees_grove andesite_boulder snow_drift ore_emerald patch_grass_taiga", "The highest alpine peaks of the world", temperature=-0.2, downfall=0.8),
    ]),
    # Cool.
    (1.0, [
        T("blackwater_marshlands", "Blackwater Marshlands", 1.0, {"base": 62, "hills": 3.5, "factor": 8},
          "#6f7f8a #5b6a66 #1c2a24 #0d1613 #4c5a3a #46543a",
          ground(GRASS, wet="mud", patches=[("mud", "surface_swamp", 0.05, 10), ("podzol[snowy=false]", "surface", 0.4, 10)]),
          "swamp", "drowned_tree trees_swamp patch_waterlily patch_firefly_bush_swamp flower_swamp moss_drop seagrass_swamp patch_tall_grass_2 ore_clay",
          "Dark water and drowned trees, slow to cross and easy to be ambushed in", downfall=0.9),
        T("mistfall_valley", "Mistfall Valley", 1.0, {"base": [(0.15, 66), (0.5, 72), (0.85, 104)], "canyon": 40, "hills": 22, "terrace": 22, "factor": 3},
          "#b8c7cc #c4d2d3 #4f8f9b #274d55 #5f8a5a #4f7a4c", ground(GRASS, steep="stone", patches=[("moss_block", "surface", 0.35, 10)]),
          "forest", "trees_old_growth_spruce_taiga patch_large_fern fern_carpet waterfall mossy_boulder clear_pool patch_berry_common",
          "A foggy valley full of cascades, where landmarks are hard to see", temperature=0.4, downfall=1.0, particle="white_ash", chance=0.008),
        T("sunken_highlands", "Sunken Highlands", 1.0, {"base": 126, "sink": 62, "hills": 16, "factor": 5},
          "#82a8ff #bed3f5 #3f76e4 #0b2050 #7fae62 #6b9b4e", ground(GRASS, steep="stone"),
          "plains", "trees_windswept_hills patch_grass_plain flower_meadow mossy_boulder patch_tall_grass_2 waterfall", "Wide highlands with collapsed basins that shelter ruins", temperature=0.4),
        T("moonlit_chalk_cliffs", "Moonlit Chalk Cliffs", 1.0, {"base": 94, "terrace": 62, "canyon": 48, "factor": 1.5, "hills": 8},
          "#a8b7e6 #dfe3f2 #7f9bd6 #34466f #a3b58f #93a883",
          ground(GRASS, under="calcite", steep="calcite", deep="calcite", patches=[("calcite", "surface", 0.3, 10), ("diorite", "gravel", 0.35, 10)]),
          "plains", "chalk_needle trees_birch pale_flowers calcite_boulder patch_grass_plain", "Pale cliffs and arches above narrow ravines"),
        T("thunderhead_highlands", "Thunderhead Highlands", 1.0, {"base": 158, "canyon": 92, "hills": 8, "terrace": 24, "factor": 6},
          "#5c6b85 #6d7a90 #3a5a8c #182a47 #66806b #59735c", ground(GRASS, under="stone", steep="tuff", patches=[("tuff", "surface", 0.35, 10), ("gravel", "gravel", 0.45, 10)]),
          "storm", "storm_rod patch_grass_taiga patch_berry_common andesite_boulder", "Storm exposed plateaus with sheer walls between them", temperature=0.35, downfall=1.0),
        T("tempest_crown", "The Tempest Crown", 1.5, {"base": 146, "ridge": 118, "needle": 46, "canyon": 40, "jag": 24, "factor": 1.8},
          "#3c4660 #4b5570 #2f4d86 #131f3d #5d7466 #526859",
          {"top": "stone", "under": "stone", "wet": "gravel", "steep": "deepslate[axis=y]",
           "patches": [("grass_block[snowy=false]", "surface", -10, 0.05), ("tuff", "surface", 0.35, 10)]},
          "storm", "storm_rod azure_crystal patch_grass_taiga andesite_boulder rich_copper", "Exposed ridges, timed storm windows and copper monoliths",
          signature=True, temperature=0.3, downfall=1.0, particle="white_ash", chance=0.02),
        T("crownspine_peaks", "Crownspine Peaks", 1.0, {"base": 128, "ridge": 62, "needle": 128, "jag": 14, "factor": 3.2},
          "#93b2ff #c7d7fa #3f76e4 #0b2050 #7d9b77 #6f8f6a", {"top": "stone", "under": "stone", "wet": "gravel", "steep": "stone", "low": (150, "grass_block[snowy=false]"), "high": (205, "snow_block"),
                                                              "patches": [("andesite", "gravel", 0.2, 10)]},
          "peaks", "trees_windswept_hills andesite_boulder ore_emerald patch_grass_taiga", "A crown of stone needles that guards the way to the summit", temperature=0.25),
    ]),
    # Temperate.
    (1.35, [
        T("scarlet_tide", "The Scarlet Tide", 2.4, {"base": [(0.2, 34), (0.6, 40), (0.85, 54)], "needle": 58, "hills": 12, "canyon": 18, "factor": 4},
          "#e0a0a0 #d99a96 #b3202c #5a0c14 #8aa05a #7a9350",
          {"top": "red_sand", "under": "sandstone", "wet": "red_sand", "steep": "granite", "patches": [("coarse_dirt", "surface", 0.3, 10), ("grass_block[snowy=false]", "surface", -10, -0.35)]},
          "sea", "red_coral kelp_warm seagrass_deep sea_pickle patch_dead_bush disk_gravel", "A red sea with small islands, for diving, sailing and island hopping",
          signature=True, particle="crimson_spore", chance=0.004, temperature=0.8),
        T("leviathan_coast", "Leviathan Coast", 1.0, {"base": [(0.15, 50), (0.45, 66), (0.62, 112), (0.9, 100)], "canyon": 52, "needle": 26, "factor": 1.7},
          "#7ba4ff #c0d8ff #2f86c9 #10395c #7fb267 #6ba24f", ground(GRASS, steep="stone", wet="gravel", low=(66, "gravel"), patches=[("stone", "surface", 0.45, 10)]),
          "plains", "patch_grass_plain flower_default trees_windswept_hills kelp_cold seagrass_cold andesite_boulder waterfall", "Monumental sea cliffs with arches and coves"),
        T("golden_prairie_waves", "Golden Prairie Waves", 1.1, {"base": 74, "hills": 13, "factor": 9},
          "#8ab4ff #f2e3b8 #3f9fe4 #15406b #d8b84a #c4a63f", ground(GRASS, patches=[("coarse_dirt", "surface", 0.6, 10)]),
          "plains", "wheat_waves patch_sunflower sun_flowers trees_plains", "Rolling plains with a wide view, good for camps and caravans", temperature=0.9, downfall=0.3),
        T("elderwood_expanse", "Elderwood Expanse", 1.1, {"base": 80, "hills": 20, "canyon": 14, "factor": 5},
          "#7ea2e0 #9fb8a4 #3a6f5a #18382c #4f7a35 #3f6a2c", ground(GRASS, patches=[("podzol[snowy=false]", "surface", 0.1, 10), ("moss_block", "surface", -10, -0.45)]),
          "forest", "elder_tree dark_forest_vegetation patch_large_fern fern_carpet mossy_boulder brown_mushroom_old_growth patch_leaf_litter", "An old forest whose trees are as wide as houses", downfall=0.8),
        T("titans_staircase", "Titan's Staircase", 1.0, {"base": 78, "terrace": 168, "factor": 8, "hills": 3},
          "#7ba4ff #c0d8ff #3f76e4 #0b2050 #86b45c #74a34a", ground(GRASS, steep="stone", patches=[("stone", "surface", 0.4, 10)]),
          "peaks", "trees_windswept_hills patch_grass_plain flower_meadow andesite_boulder waterfall", "Steps as high as towers. Every level is a camp site and a view point", temperature=0.5),
        T("windcarved_needles", "Windcarved Needles", 1.0, {"base": 88, "needle": 122, "hills": 8, "factor": 4},
          "#9cc0ff #e0dcc8 #3f8fe4 #15406b #a5ad63 #95a056", ground(GRASS, steep="terracotta", under="packed_mud", patches=[("packed_mud", "surface", 0.25, 10)]),
          "plains", "trees_savanna patch_grass_savanna patch_dry_grass_badlands", "A maze of narrow rock towers shaped by wind", temperature=1.2, downfall=0.2),
        T("floating_crown_isles", "Floating Crown Isles", 1.2, {"base": 72, "hills": 14, "isle": 1.0, "factor": 6},
          "#6fa4ff #cfe2ff #37a4e4 #12506b #6cc24a #5bb33a", ground(GRASS, steep="stone"),
          "plains", "trees_flower_forest garden_flowers patch_grass_forest waterfall flower_meadow", "Large islands in the sky above calm meadows"),
        T("cloudsea_plateaus", "Cloudsea Plateaus", 1.0, {"base": 122, "terrace": 82, "canyon": 34, "factor": 6, "hills": 4},
          "#d3e2ff #f2f6ff #6fb4e8 #2a5b80 #8fc48a #80b87b", ground(GRASS, steep="diorite", under="diorite", patches=[("moss_block", "surface", 0.3, 10)]),
          "peaks", "trees_cherry flower_cherry pale_flowers patch_grass_meadow", "High plateaus above a sea of pale fog", temperature=0.5, particle="white_ash", chance=0.015),
    ]),
    # Strange.
    (1.3, [
        T("luminous_mycelium_wilds", "Luminous Mycelium Wilds", 1.0, {"base": 68, "hills": 15, "factor": 5},
          "#5f7fb8 #6f8fb0 #2fa8a0 #0f4a47 #4fa08a #429079", {"top": "mycelium[snowy=false]", "under": "dirt", "wet": "clay", "patches": [("moss_block", "surface", 0.3, 10)]},
          "fungus", "glow_mushroom glow_growth mushroom_island_vegetation clear_pool", "Glowing groves that stay bright at night", particle="glow", chance=0.0015, downfall=0.9),
        T("mycelial_abyss", "The Mycelial Abyss", 1.4, {"base": 86, "sink": 52, "hills": 22, "terrace": 16, "factor": 2.6},
          "#3f3a6b #4a4580 #2a6f8f #10303f #3f7f86 #357078", {"top": "mycelium[snowy=false]", "under": "dirt", "wet": "mud", "steep": "warped_wart_block",
                                                              "patches": [("warped_nylium", "surface", 0.25, 10), ("moss_block", "surface", -10, -0.5)]},
          "fungus", "abyss_mushroom glow_mushroom glow_growth ink_pool glow_floor", "Valleys between mushroom towers, with spores that hurt and spores that heal",
          signature=True, particle="warped_spore", chance=0.02, music="music.overworld.lush_caves", downfall=1.0),
        T("echoing_deep", "The Echoing Deep", 1.4, {"base": 90, "sink": 74, "canyon": 62, "hills": 10, "factor": 2.8},
          "#0a1418 #0c1a1f #0f2a33 #050f12 #35524f #2d4845",
          {"top": "sculk", "under": "deepslate[axis=y]", "wet": "deepslate[axis=y]", "steep": "deepslate[axis=y]", "deep": "deepslate[axis=y]",
           "patches": [("cobbled_deepslate", "surface", 0.15, 10), ("tuff", "surface", -10, -0.4)]},
          "sculk", "sculk_pillar sculk_surface sculk_vein deepslate_boulder ink_pool", "Silent valleys where sound wakes a Warden",
          signature=True, particle="sculk_soul", chance=0.0012, music="music.overworld.deep_dark", temperature=0.4),
        T("void_wastes", "The Void Wastes", 1.4, {"base": 94, "canyon": 66, "terrace": 28, "sink": 24, "isle": 0.45, "factor": 3},
          "#120a1f #1d1230 #2b1a47 #0b0614 #4a4058 #3d3350",
          {"top": "blackstone", "under": "blackstone", "wet": "blackstone", "steep": "blackstone", "deep": "blackstone",
           "patches": [("cobbled_deepslate", "surface", 0.25, 10), ("obsidian", "surface", -10, -0.62), ("smooth_basalt", "gravel", 0.3, 10)]},
          "void", "void_spire void_growth blackstone_boulder ink_pool", "Broken plateaus and floating shards with little safe ground",
          signature=True, particle="ash", chance=0.03, rain=False, downfall=0.0, music="music.overworld.deep_dark"),
        T("crystal_reverie", "The Crystal Reverie", 1.4, {"base": 92, "terrace": 58, "canyon": 44, "ridge": 26, "factor": 4},
          "#c9a8ff #dcc7ff #7a5cff #2f1f7a #a58fd6 #9a83cf",
          {"top": "calcite", "under": "calcite", "wet": "calcite", "steep": "amethyst_block", "deep": "calcite",
           "patches": [("grass_block[snowy=false]", "surface", -10, -0.1), ("amethyst_block", "surface", 0.42, 10), ("smooth_quartz", "gravel", 0.4, 10)]},
          "crystal", "crystal_spire azure_crystal crystal_growth mineral_pool hidden_geodes", "Crystal ridges with resonance puzzles and rich veins",
          signature=True, particle="end_rod", chance=0.0015),
        T("crystalback_range", "Crystalback Range", 1.0, {"base": 120, "ridge": 118, "jag": 16, "factor": 2.8, "hills": 10},
          "#9fb0ff #cfd2f5 #5c7ae4 #21306b #86a08a #78927c", {"top": "stone", "under": "stone", "wet": "gravel", "steep": "calcite", "low": (140, "grass_block[snowy=false]"),
                                                              "patches": [("calcite", "surface", 0.2, 10), ("tuff", "gravel", 0.2, 10)]},
          "crystal", "crystal_spire_rare azure_crystal trees_windswept_hills patch_grass_taiga hidden_geodes ore_emerald rich_iron", "Ridges with crystals on their backs, rich in ore", temperature=0.4),
        T("celestial_monolith_fields", "Celestial Monolith Fields", 1.0, {"base": 76, "hills": 9, "mono": 1.0, "factor": 7},
          "#6f8bff #b8c4ff #4a7ae8 #1a2f6b #76b48f #66a37f", ground(GRASS, patches=[("moss_block", "surface", 0.35, 10), ("stone", "surface", -10, -0.6)]),
          "plains", "patch_grass_plain pale_flowers trees_meadow patch_tall_grass_2 calcite_boulder", "Columns of rock that hang above the meadows"),
        T("shattered_sky_archipelago", "Shattered Sky Archipelago", 1.1, {"base": 58, "hills": 12, "isle": 0.72, "web": 1.0, "factor": 5},
          "#7fb0ff #d0e4ff #2f9fd0 #10465c #7cc06a #6bb158", ground(GRASS, steep="andesite", wet="gravel", patches=[("andesite", "surface", 0.4, 10)]),
          "plains", "trees_windswept_hills patch_grass_plain waterfall garden_flowers", "Broken islands in the sky, connected by natural bridges"),
    ]),
    # Warm and wet.
    (1.0, [
        T("shattered_coral_shelf", "Shattered Coral Shelf", 1.1, {"base": [(0.15, 42), (0.6, 47), (0.92, 56)], "terrace": 9, "needle": 30, "factor": 4},
          "#7be0ff #c0f0ff #32d6d0 #0f6a70 #8fc84a #7ab83a", {"top": "sand", "under": "sandstone", "wet": "sand", "patches": [("gravel", "gravel", 0.4, 10)]},
          "sea", "reef_coral warm_ocean_vegetation seagrass_warm sea_pickle kelp_warm", "A bright reef in steps, broken by deeper channels", temperature=1.0),
        T("emerald_sinkhole_fields", "Emerald Sinkhole Fields", 1.0, {"base": 98, "sink": 66, "hills": 10, "factor": 4},
          "#77c0ff #b8e4c8 #2fb88a #0f4f3a #3fbf4a #33ad3e", ground(GRASS, steep="moss_block", patches=[("moss_block", "surface", 0.1, 10)]),
          "jungle", "trees_sparse_jungle patch_grass_jungle vines waterfall clear_pool fern_carpet ore_emerald", "Overgrown sinkholes with ponds and cave mouths at the bottom", temperature=0.95, downfall=0.9),
        T("thornveil_jungle", "Thornveil Jungle", 1.0, {"base": 78, "hills": 20, "canyon": 22, "factor": 4},
          "#77a8ff #9fc4a0 #3f9f6a #15402c #3f9a2f #348a26", ground(GRASS, patches=[("podzol[snowy=false]", "surface", 0.25, 10)]),
          "jungle", "thorn_vine trees_jungle bamboo_light patch_grass_jungle vines patch_melon", "A dense jungle with walls of thorns around its clearings", temperature=0.95, downfall=0.9),
        T("elderwild_reach", "The Elderwild Reach", 1.5, {"base": 90, "hills": 24, "canyon": 48, "terrace": 24, "factor": 3.4},
          "#a8c86a #c3d28a #3fa86a #154a2c #6fbf2f #7fb52a", ground(GRASS, steep="moss_block", patches=[("moss_block", "surface", 0.0, 10), ("podzol[snowy=false]", "surface", -10, -0.5)]),
          "forest", "world_tree trees_flower_forest garden_flowers fern_carpet clear_pool waterfall rooted_azalea_tree mossy_boulder", "Colossal trees with roots to climb and hidden clearings",
          signature=True, particle="spore_blossom_air", chance=0.012, downfall=0.9),
        T("verdant_giant_steps", "Verdant Giant Steps", 1.0, {"base": 82, "terrace": 140, "hills": 6, "factor": 6},
          "#77b8ff #c0e8d0 #3fb0a4 #15504a #4fc04a #42b03e", ground(GRASS, steep="moss_block", patches=[("moss_block", "surface", 0.2, 10)]),
          "forest", "trees_flower_forest patch_grass_jungle waterfall fern_carpet garden_flowers clear_pool", "Green terraces with a waterfall on every step", temperature=0.8, downfall=0.8),
        T("hanging_garden_isles", "Hanging Garden Isles", 1.2, {"base": 76, "hills": 16, "isle": 1.0, "factor": 5},
          "#8fd0ff #d8f2e4 #37c4b4 #125a50 #5fd04a #50c03c", ground(GRASS, steep="moss_block", patches=[("moss_block", "surface", 0.0, 10)]),
          "jungle", "trees_cherry garden_flowers waterfall vines fern_carpet flower_flower_forest clear_pool", "Floating gardens with waterfalls that end in the air", temperature=0.9, downfall=0.8),
    ]),
    # Hot.
    (1.15, [
        T("ancient_impact_basin", "Ancient Impact Basin", 1.2, {"base": [(0.2, 78), (0.42, 58), (0.62, 66), (0.78, 136), (0.95, 92)], "hills": 6, "factor": 5},
          "#c8b48a #d8c4a0 #6f8f6a #2f3f2c #a89a5a #988a4c", {"top": "coarse_dirt", "under": "packed_mud", "wet": "clay", "steep": "tuff",
                                                              "patches": [("tuff", "surface", 0.2, 10), ("gravel", "gravel", 0.2, 10), ("brown_terracotta", "surface", -10, -0.4)]},
          "desert", "meteor patch_dead_bush patch_dry_grass_badlands blackstone_boulder rich_iron rich_gold", "A crater with a high rim and metal from the sky", temperature=1.6, downfall=0.1, rain=False),
        T("petrified_colossus_fields", "Petrified Colossus Fields", 1.0, {"base": 76, "hills": 12, "factor": 6},
          "#b8b8b0 #c8c4b8 #6a7f86 #2c383c #98967a #88866c", {"top": "gravel", "under": "stone", "wet": "gravel", "steep": "stone",
                                                              "patches": [("tuff", "surface", 0.15, 10), ("coarse_dirt", "surface", -10, -0.15)]},
          "desert", "petrified_tree andesite_boulder patch_dead_bush patch_dry_grass_desert", "A forest of stone trees, silent and without shade", temperature=1.4, downfall=0.1, rain=False),
        T("redstone_badlands", "Redstone Badlands", 1.1, {"base": 82, "terrace": 84, "canyon": 46, "factor": 7},
          "#e8b088 #f0c8a0 #b06a4a #4a2418 #a88a4a #9a7c3e", {"top": "red_sand", "under": "red_sandstone", "wet": "red_sand", "steep": "orange_terracotta", "bands": True,
                                                              "patches": [("terracotta", "surface", 0.3, 10)]},
          "desert", "red_spire patch_cactus_decorated patch_dead_bush_badlands patch_dry_grass_badlands ore_gold_extra", "Layered red mesas above deep canyons", music="music.overworld.badlands", **HOT),
        T("obsidian_divide", "Obsidian Divide", 1.0, {"base": 126, "canyon": 98, "ridge": 58, "jag": 12, "factor": 3},
          "#4a3f55 #5a4c62 #3a2f5c #140f24 #6a6a5a #5c5c4e", {"top": "blackstone", "under": "blackstone", "wet": "blackstone", "steep": "obsidian", "deep": "smooth_basalt",
                                                              "patches": [("basalt[axis=y]", "surface", 0.2, 10), ("obsidian", "surface", -10, -0.4)]},
          "fire", "obsidian_shard blackstone_boulder lava_pool lavafall ember", "Black ravines that divide the land, with lava at the bottom", particle="ash", chance=0.01, **HOT),
        T("embercrag_mountains", "Embercrag Mountains", 1.0, {"base": 128, "ridge": 112, "jag": 18, "factor": 2.4},
          "#8a5a4a #9a6a58 #6a3a2c #2c140f #6f6048 #61533e", {"top": "blackstone", "under": "basalt[axis=y]", "wet": "gravel", "steep": "basalt[axis=y]",
                                                              "patches": [("magma_block", "surface", 0.55, 10), ("gravel", "gravel", 0.1, 10), ("smooth_basalt", "surface", -10, -0.3)]},
          "fire", "fire_vent lavafall ember magma_boulder small_columns", "Dark volcanic ridges with open vents", particle="ash", chance=0.015, **HOT),
        T("sunscar_caldera", "The Sunscar Caldera", 1.7, {"base": [(0.03, 118), (0.14, 210), (0.21, 226), (0.31, 104), (0.38, 80), (0.42, 76), (0.95, 76)], "ridge": [(0.03, 20), (0.28, 20), (0.36, 0), (0.95, 0)], "jag": [(0.03, 14), (0.24, 14), (0.3, 0), (0.95, 0)], "factor": [(0.03, 3), (0.3, 3), (0.4, 12), (0.95, 12)]},
          "#d86a30 #e08a50 #8a3a1c #3a1408 #7a5a3a #6c4e32",
          {"top": "basalt[axis=y]", "under": "blackstone", "wet": "magma_block", "steep": "basalt[axis=y]", "deep": "blackstone", "low": (78, "lava[level=0]"),
           "patches": [("magma_block", "surface", 0.4, 10), ("gravel", "gravel", 0.25, 10), ("blackstone", "surface", -10, -0.25)]},
          "fire", "fire_vent obsidian_shard lava_pool lavafall ember large_columns small_columns magma_boulder", "A colossal volcano. Its crater holds a lake of lava",
          signature=True, particle="ash", chance=0.03, music="music.nether.basalt_deltas", **HOT),
    ]),
]

CAVES = [
    (1.0, [
        T("abyssal_cavern_network", "Abyssal Cavern Network", 1, {"limit": 0.12, "middle": -8, "reach": 44, "maze": 0, "flood": 0.0},
          "#78a7ff #c0d8ff #2a4a8f #0b1430 #7fae62 #6b9b4e", None, "cave", "dripstone_pillars pointed_dripstone glow_lichen black_blob", "Chambers on several levels with drops between them", cave=True),
        T("cathedral_caverns", "Cathedral Caverns", 1, {"limit": 0.05, "middle": -14, "reach": 36, "maze": 0, "flood": -0.4},
          "#78a7ff #c0d8ff #4f8fd0 #1a3a5c #7fae62 #6b9b4e", None, "cave", "dripstone_pillars dripstone_cluster pointed_dripstone calcite_blob glow_lichen", "Vaulted halls that stand on natural pillars", cave=True, music="music.overworld.dripstone_caves"),
        T("underground_sea", "Underground Sea", 1, {"limit": -0.08, "middle": -20, "reach": 15, "maze": 0, "flood": 0.62},
          "#78a7ff #c0d8ff #1fb0c4 #0a4a58 #7fae62 #6b9b4e", None, "cave", "prismarine_blob sea_floor glow_lichen pointed_dripstone ore_clay", "A dark sea with beaches below the ground", cave=True, particle="glow", chance=0.0008),
        T("crystalheart_geodes", "Crystalheart Geodes", 1, {"limit": 0.17, "middle": -22, "reach": 28, "maze": 0, "flood": -0.2},
          "#78a7ff #c0d8ff #7a5cff #2f1f7a #7fae62 #6b9b4e", None, "cave", "many_geodes crystal_floor crystal_ceiling crystal_column crystal_stalk amethyst_blob calcite_blob", "Crystal chambers with veins of ore", cave=True, particle="end_rod", chance=0.0008),
        T("rootbound_depths", "Rootbound Depths", 1, {"limit": 0.16, "middle": 4, "reach": 30, "maze": 0, "flood": 0.0},
          "#78a7ff #c0d8ff #3f8f5c #154a2c #6fbf2f #5fae24", None, "cave", "root_floor root_ceiling root_column mud_blob lush_caves_ceiling_vegetation glow_lichen", "Caves pierced by the roots of the forest above", cave=True, music="music.overworld.lush_caves", particle="spore_blossom_air", chance=0.006),
    ]),
    (1.0, [
        T("magmafall_chasms", "Magmafall Chasms", 1, {"limit": 0.06, "middle": -40, "reach": 26, "maze": 0, "flood": -0.6},
          "#78a7ff #c0d8ff #6a3a2c #2c140f #7fae62 #6b9b4e", None, "cave", "magma_blob basalt_blob basalt_floor basalt_drop basalt_stalk spring_lava lake_lava_underground", "Deep ravines with lava lakes and basalt shelves", cave=True, particle="ash", chance=0.01),
        T("fossil_graveyard", "Fossil Graveyard", 1, {"limit": 0.14, "middle": -4, "reach": 32, "maze": 0, "flood": -0.4},
          "#78a7ff #c0d8ff #6a7f86 #2c383c #7fae62 #6b9b4e", None, "cave", "bone_blob bone_floor calcite_blob pointed_dripstone cobweb_drop", "Colossal bones between the layers of rock", cave=True),
        T("echoing_labyrinth", "Echoing Labyrinth", 1, {"limit": 0.62, "middle": -16, "reach": 40, "maze": 1, "flood": -0.6},
          "#78a7ff #c0d8ff #0f2a33 #050f12 #7fae62 #6b9b4e", None, "cave", "sculk_vein sculk_patch_deep_dark sculk_blob glow_lichen", "Winding corridors that listen", cave=True, music="music.overworld.deep_dark"),
        T("blindstone_hollows", "Blindstone Hollows", 1, {"limit": 0.27, "middle": -26, "reach": 34, "maze": 0, "flood": -0.6},
          "#000000 #050505 #101418 #050505 #7fae62 #6b9b4e", None, "cave", "dark_floor cobweb_drop black_blob basalt_blob", "Closed black caves without any light", cave=True),
        T("ancient_worldtree_roots", "Ancient Worldtree Roots", 1, {"limit": 0.12, "middle": -10, "reach": 40, "maze": 0, "flood": 0.0},
          "#78a7ff #c0d8ff #3fa86a #154a2c #7fbf2f #6fae24", None, "cave", "root_blob root_column root_ceiling root_floor cave_vines spore_blossom hanging_chain", "The roots of a tree older than the world, with ruins between them", cave=True, music="music.overworld.lush_caves", particle="spore_blossom_air", chance=0.008),
    ]),
]

NETHER_MAP = [
    (1.0, [
        T("magma_ocean_shelves", "Magma Ocean Shelves", 1.2, {"base": 18, "terrace": 62, "factor": 5},
          "#330808 #4a1408 #6a3a2c #2c140f #8a6a4a #7c5c3e", {"top": "netherrack", "under": "netherrack", "low": (40, "magma_block"), "patches": [("magma_block", "surface", 0.5, 10), ("blackstone", "surface", -10, -0.3)]},
          "nether", "ore_magma patch_fire glowstone_cluster", "Layered cliffs above a sea of lava"),
        T("ashen_titan_fields", "Ashen Titan Fields", 1.0, {"base": 52, "hills": 7, "factor": 6},
          "#4a4648 #5c5658 #5a5a5a #2a2a2a #6a6a6a #5c5c5c", {"top": "gravel", "under": "smooth_basalt", "steep": "basalt[axis=y]", "deep": "basalt[axis=y]", "patches": [("light_gray_concrete_powder", "surface", 0.0, 10), ("blackstone", "surface", -10, -0.4)]},
          "basalt", "ash_pillar large_columns small_columns", "Grey plains of ash with pillars of titans", particle="white_ash", chance=0.12, music="music.nether.basalt_deltas"),
        T("withered_bone_wastes", "Withered Bone Wastes", 1.0, {"base": 56, "hills": 10, "canyon": 18, "factor": 5},
          "#3a332a #4d4436 #5a5a4a #2a2a20 #7a7258 #6c644c", {"top": "soul_soil", "under": "soul_soil", "patches": [("soul_sand", "surface", 0.1, 10), ("bone_block[axis=y]", "surface", -10, -0.62)]},
          "bones", "giant_ribs giant_skull bone_scatter soul_ember ore_soul_sand", "The remains of creatures larger than ships", particle="ash", chance=0.02, music="music.nether.soul_sand_valley"),
        T("infernal_crown_caldera", "Infernal Crown Caldera", 1.4, {"base": [(0.03, 70), (0.14, 150), (0.22, 158), (0.32, 52), (0.4, 24), (0.95, 22)], "ridge": [(0.03, 16), (0.28, 16), (0.36, 0), (0.95, 0)], "factor": 3},
          "#5a1204 #7a1c06 #8a3a1c #3a1408 #8a5a3a #7c4e32", {"top": "blackstone", "under": "netherrack", "steep": "basalt[axis=y]", "low": (38, "magma_block"), "patches": [("magma_block", "surface", 0.42, 10), ("netherrack", "surface", -10, -0.2)]},
          "nether", "fire_vent patch_fire ore_magma ember glowstone_cluster", "A crown of peaks around a boiling crater", particle="crimson_spore", chance=0.01),
    ]),
    (1.0, [
        T("warped_sky_bridges", "Warped Sky Bridges", 1.1, {"base": 12, "hills": 6, "needle": 60, "web": 1.0, "factor": 4},
          "#0f2f33 #1a4a4a #1f8f86 #0a3a36 #2f8f86 #278078", {"top": "warped_nylium", "under": "netherrack", "low": (36, "soul_sand")},
          "warped", "warped_forest nether_growth_blue twisting_vines nether_sprouts", "Natural bridges above a sea of lava", particle="warped_spore", chance=0.02, music="music.nether.warped_forest"),
        T("crimson_spirelands", "Crimson Spirelands", 1.0, {"base": 58, "needle": 78, "hills": 12, "factor": 4},
          "#330303 #4f0a0a #8a1c1c #3a0808 #8a2f2f #7c2727", {"top": "crimson_nylium", "under": "netherrack", "steep": "netherrack", "patches": [("nether_wart_block", "nether_wart", 0.9, 10)]},
          "crimson", "crimson_spire crimson_forest nether_growth_red", "Red towers of fungus above thick undergrowth", particle="crimson_spore", chance=0.025, music="music.nether.crimson_forest"),
        T("soulfire_chasm", "Soulfire Chasm", 1.0, {"base": 100, "canyon": 86, "hills": 10, "factor": 4},
          "#0f3a4a #1b5563 #2fb0c4 #0f4a58 #4a8f96 #3f8088", {"top": "soul_sand", "under": "soul_soil", "steep": "blackstone", "low": (44, "soul_soil"), "patches": [("soul_soil", "surface", 0.1, 10)]},
          "soul", "soul_ember basalt_stalk patch_soul_fire ore_soul_sand glowstone_cluster", "Ravines with blue fire at the bottom", particle="soul_fire_flame", chance=0.002, music="music.nether.soul_sand_valley"),
        T("blackglass_inferno_peaks", "Blackglass Inferno Peaks", 1.1, {"base": 98, "ridge": 104, "needle": 26, "factor": 3},
          "#1c1420 #2c2030 #3a2f5c #140f24 #5a4a5a #4e404e", {"top": "blackstone", "under": "basalt[axis=y]", "steep": "obsidian", "patches": [("obsidian", "surface", 0.35, 10), ("smooth_basalt", "surface", -10, -0.2)]},
          "basalt", "blackglass_shard small_columns ember lavafall", "Mountains of obsidian and basalt", particle="ash", chance=0.03, music="music.nether.basalt_deltas"),
    ]),
]

END_MAP = [
    (1.0, [
        T("silent_expanse", "The Silent Expanse", 1.0, {"base": 64, "land": 0.32, "hills": 4, "factor": 8},
          "#000000 #0c0a10 #3f3f76 #101020 #8a8a70 #7c7c62", {"top": "end_stone", "under": "end_stone"}, "end", "end_boulder", "Vast empty land. Landmarks are far away, and nothing moves"),
        T("pale_endstone_barrens", "Pale Endstone Barrens", 1.0, {"base": 66, "land": 0.16, "canyon": 34, "hills": 8, "factor": 4},
          "#0a080c #1c1820 #4f4f8f #181830 #a8a890 #98987f", {"top": "end_stone", "under": "sandstone", "patches": [("sandstone", "surface", 0.2, 10), ("white_terracotta", "surface", -10, -0.35)]},
          "end", "end_shard end_boulder", "Eroded pale plateaus cut by ravines"),
        T("voidfall_cliffs", "Voidfall Cliffs", 1.0, {"base": 92, "land": 0.2, "terrace": 72, "factor": 9},
          "#050308 #100a18 #3a2f7a #100c28 #8a80a0 #7c7290", {"top": "end_stone", "under": "end_stone", "steep": "end_stone_bricks", "patches": [("end_stone_bricks", "surface", 0.4, 10)]},
          "end", "end_shard", "Vertical walls that end in the void"),
        T("obsidian_starfall_craters", "Obsidian Starfall Craters", 1.0, {"base": 74, "land": 0.18, "sink": 30, "hills": 5, "factor": 5},
          "#0a0412 #180a28 #4a2f8f #140c30 #8a70a0 #7c6290", {"top": "end_stone", "under": "end_stone", "low": (56, "obsidian"), "patches": [("obsidian", "surface", 0.42, 10), ("crying_obsidian", "surface", 0.36, 0.42)]},
          "end", "star_meteor obsidian_shard", "Craters of fallen stars with rare metal"),
    ]),
    (1.0, [
        T("astral_shard_archipelago", "Astral Shard Archipelago", 1.0, {"base": 78, "land": -0.16, "isle": 1.0, "hills": 8, "factor": 4},
          "#0a0a24 #14143c #3f4fbf #10143c #7a7ab0 #6c6ca0", {"top": "end_stone", "under": "end_stone", "patches": [("purpur_block", "surface", 0.5, 10)]},
          "end", "star_crystal end_shard", "Many small islands with crystals", particle="end_rod", chance=0.001),
        T("chorus_cathedral_groves", "Chorus Cathedral Groves", 1.0, {"base": 70, "land": 0.14, "hills": 14, "factor": 5},
          "#120618 #240c30 #7a3fbf #240f3c #a06ab0 #925ca0", {"top": "end_stone", "under": "end_stone", "patches": [("purpur_block", "surface", 0.45, 10)]},
          "end", "chorus_pillar chorus_field", "Chorus plants as high as cathedrals"),
        T("gravity_broken_islands", "Gravity-Broken Islands", 1.0, {"base": 104, "land": -0.04, "needle": 54, "sink": 44, "isle": 0.8, "factor": 1.6},
          "#08040f #160a24 #5a3fbf #180f3c #8a7ab0 #7c6ca0", {"top": "end_stone", "under": "end_stone", "steep": "purpur_block"},
          "end", "end_shard chorus_field", "Land that broke apart and never fell"),
        T("astral_skyreach", "The Astral Skyreach", 1.5, {"base": 96, "land": 0.0, "terrace": 34, "isle": 1.0, "hills": 10, "factor": 4},
          "#14103c #241c5c #4f5fff #14184a #6f8fd0 #a07fd0", {"top": "grass_block[snowy=false]", "under": "end_stone", "steep": "end_stone_bricks", "patches": [("moss_block", "surface", 0.35, 10), ("end_stone", "surface", -10, -0.35)]},
          "astral", "astral_tree star_crystal star_flowers garden_flowers patch_grass_plain", "Floating islands with glowing trees and ruins of an old empire",
          signature=True, particle="end_rod", chance=0.003, dry="#8f7fd0"),
    ]),
]

VOID = T("outer_void", "The Outer Void", 1, {}, "#000000 #0a080c #3f3f76 #101020 #8a8a70 #7c7c62", {"top": "end_stone", "under": "end_stone"}, "end", "", "The nothing between the islands")


def listed(rows):
    return [cell for _, cells in rows for cell in cells]


def everywhere():
    """What the ground of the whole Overworld has."""
    return CAVES_BELOW + ORES + ["glow_lichen", "spring_water", "spring_lava", "freeze_top_layer"]
