"""What grows, lies and hangs in the biomes."""

import re

STEPS = 11


def state(text):
    """Turns "basalt[axis=y]" into the form of the datapack."""
    match = re.fullmatch(r"(?:minecraft:)?([a-z0-9_]+)(?:\[(.*)])?", text)
    result = {"Name": f"minecraft:{match[1]}"}
    if match[2]:
        result["Properties"] = dict(part.split("=") for part in match[2].split(","))
    return result


def provider(blocks):
    if isinstance(blocks, str):
        return {"type": "minecraft:simple_state_provider", "state": state(blocks)}
    return {"type": "minecraft:weighted_state_provider",
            "entries": [{"data": state(block), "weight": weight} for block, weight in blocks.items()]}


def modifier(kind, **fields):
    return {"type": f"minecraft:{kind}", **fields}


SQUARE, HERE = modifier("in_square"), modifier("biome")


def count(number):
    return modifier("count", count=number)


def rarity(chance):
    return modifier("rarity_filter", chance=chance)


def on(heightmap):
    return modifier("heightmap", heightmap=heightmap)


def between(low, high):
    return modifier("height_range", height={"type": "minecraft:uniform", "min_inclusive": {"absolute": low},
                                            "max_inclusive": {"absolute": high}})


def below(steps):
    """4 to 16 blocks further down with every step. The biome is asked at the surface, because further down is already that of a cave."""
    down = modifier("random_offset", xz_spread=0, y_spread={"type": "minecraft:uniform", "min_inclusive": -16, "max_inclusive": -4})
    return [on("OCEAN_FLOOR_WG"), HERE, *[down] * steps]


def scan(direction, back):
    """Moves to the next floor or ceiling of a cave."""
    return [modifier("environment_scan", direction_of_search=direction, max_steps=12,
                     allowed_search_condition={"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
                     target_condition={"type": "minecraft:solid"}),
            modifier("random_offset", xz_spread=0, y_spread=back)]


FLOOR, CEILING = scan("down", 1), scan("up", -1)
AIR = {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}


def spread(number):
    """Whole numbers are per chunk, and 1/n stands for every n-th chunk."""
    return [count(number)] if number >= 1 else [rarity(round(1 / number))]


def keep_off(tag):
    """Lets a template leave the blocks of a tag as they are."""
    return {"processor_type": "minecraft:protected_blocks", "value": f"#burfinal:{tag}"}


class Features:
    """Collects the features. The order in which they are added is the order in which they are placed."""

    def __init__(self):
        self.configured, self.placed, self.steps, self.landmarks = {}, {}, {}, {}
        for step, names in VANILLA.items():
            for name in names.split():
                self.steps[f"minecraft:{name}"] = step

    def add(self, name, step, kind, config, placement):
        feature = kind if ":" in kind else f"burfinal:{name}"
        if feature.startswith("burfinal:"):
            self.configured[name] = {"type": f"minecraft:{kind}", "config": config}
        self.placed[name] = {"feature": feature, "placement": placement}
        self.steps[f"burfinal:{name}"] = step

    def again(self, name, step, feature, placement):
        """Places a feature that already exists in another way."""
        self.placed[name] = {"feature": feature, "placement": placement}
        self.steps[f"burfinal:{name}"] = step

    def landmark(self, name, family, forms, number, water=0, under_water=0, cracks=0.55):
        self.landmarks[family] = forms
        structures = [f"burfinal:landmark/{family}_{index + 1}" for index in range(len(forms))]
        overlays = [f"burfinal:landmark/{family}_{index + 1}_veins" if form[1] else "burfinal:landmark/nothing"
                    for index, form in enumerate(forms)]
        self.configured[family] = {"type": "minecraft:fossil", "config": {
            "fossil_structures": structures, "overlay_structures": overlays, "fossil_processors": {"processors": [keep_off("building")]},
            "overlay_processors": {"processors": [{"processor_type": "minecraft:block_rot", "integrity": cracks}, keep_off("building_only")]},
            "max_empty_corners_allowed": 5}}
        placement = [*spread(number), SQUARE, modifier("surface_water_depth_filter", max_water_depth=water), on("OCEAN_FLOOR_WG"), HERE]
        if under_water:
            # Corals outside of water die.
            placement[-3:] = [on("OCEAN_FLOOR_WG"), modifier("block_predicate_filter", predicate=modifier(
                "matching_fluids", offset=[0, under_water, 0], fluids="minecraft:water")), HERE]
        self.placed[name] = {"feature": f"burfinal:{family}", "placement": placement}
        self.steps[f"burfinal:{name}"] = 2

    def patch(self, name, blocks, number, tries=32, wide=7, high=3, where=None, below=None, step=9):
        ground = {"type": "minecraft:matching_blocks", "offset": [0, -1, 0], "blocks": [f"minecraft:{b}" for b in below]} if below else None
        predicate = {"type": "minecraft:all_of", "predicates": [AIR, ground]} if ground else AIR
        self.add(name, step, "random_patch", {"tries": tries, "xz_spread": wide, "y_spread": high, "feature": {
            "feature": {"type": "minecraft:simple_block", "config": {"to_place": provider(blocks)}},
            "placement": [modifier("block_predicate_filter", predicate=predicate)]}},
            [*spread(number), SQUARE, *(where or [on("WORLD_SURFACE_WG")]), HERE])

    def blob(self, name, block, size, number, low, high, tag="base_stone_overworld", step=6):
        self.add(name, step, "ore", {"discard_chance_on_air_exposure": 0.0, "size": size, "targets": [
            {"state": state(block), "target": {"predicate_type": "minecraft:tag_match", "tag": f"minecraft:{tag}"}}]},
            [*spread(number), SQUARE, between(low, high), HERE])

    def boulder(self, name, block, number):
        # The boulder of Minecraft sinks until it finds dirt or stone, so on snow, basalt or end stone nobody would ever see it.
        # A tree of rock with a very short trunk stands on every ground.
        rock = provider(block)
        self.add(name, 2, "tree", {
            "trunk_provider": rock, "foliage_provider": rock, "dirt_provider": rock, "force_dirt": False, "ignore_vines": True, "decorators": [],
            "trunk_placer": {"type": "minecraft:straight_trunk_placer", "base_height": 1, "height_rand_a": 1, "height_rand_b": 0},
            "foliage_placer": {"type": "minecraft:blob_foliage_placer", "radius": {"type": "minecraft:uniform", "min_inclusive": 1, "max_inclusive": 2},
                               "offset": 0, "height": 3},
            "minimum_size": {"type": "minecraft:two_layers_feature_size", "limit": 1, "lower_size": 0, "upper_size": 1}},
            [*spread(number), SQUARE, modifier("surface_water_depth_filter", max_water_depth=0), on("OCEAN_FLOOR"), HERE])

    def rich(self, name, block, size, number):
        """Blocks of raw metal, 8 to 32 blocks below the surface."""
        self.add(name, 6, "ore", {"discard_chance_on_air_exposure": 0.0, "size": size, "targets": [
            {"state": state(block), "target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:base_stone_overworld"}}]},
            [*spread(number), SQUARE, *below(2)])

    def iceberg(self, name, feature, number):
        # Minecraft places them at the bottom of the world, where the biome is that of a cave. So nothing would come of it here.
        water = modifier("matching_fluids", offset=[0, 0, 0], fluids="minecraft:water")
        self.again(name, 2, feature, [*spread(number), SQUARE, between(62, 62), modifier("block_predicate_filter", predicate=water), HERE])

    def column(self, name, blocks, tip, longest, number, up=False, where=None, step=7):
        layers = [{"height": {"type": "minecraft:biased_to_bottom", "min_inclusive": 1, "max_inclusive": longest}, "provider": provider(blocks)}]
        if tip:
            layers.append({"height": 1, "provider": provider(tip)})
        self.add(name, step, "block_column", {"direction": "up" if up else "down", "allowed_placement": AIR, "prioritize_tip": True,
                                              "layers": layers},
                 [*spread(number), SQUARE, *(where or [between(-60, 200), *(FLOOR if up else CEILING)]), HERE])

    def ground_patch(self, name, block, plants, chance, number, replace, ceiling=False, where=None, radius=(4, 7), step=7):
        self.add(name, step, "vegetation_patch", {
            "depth": {"type": "minecraft:uniform", "min_inclusive": 1, "max_inclusive": 2}, "extra_bottom_block_chance": 0.0,
            "extra_edge_column_chance": 0.3, "ground_state": provider(block), "replaceable": f"#minecraft:{replace}",
            "surface": "ceiling" if ceiling else "floor", "vegetation_chance": chance,
            "vegetation_feature": {"feature": {"type": "minecraft:simple_block", "config": {"to_place": provider(plants)}}, "placement": []},
            "vertical_range": 5, "xz_radius": {"type": "minecraft:uniform", "min_inclusive": radius[0], "max_inclusive": radius[1]}},
            [*spread(number), SQUARE, *(where or [between(-60, 120), *(CEILING if ceiling else FLOOR)]), HERE])

    def disk(self, name, block, targets, number, radius=(3, 6)):
        self.add(name, 6, "disk", {"half_height": 1, "radius": {"type": "minecraft:uniform", "min_inclusive": radius[0], "max_inclusive": radius[1]},
                                   "state_provider": {"fallback": provider(block), "rules": []},
                                   "target": {"type": "minecraft:matching_blocks", "blocks": [f"minecraft:{t}" for t in targets]}},
                 [*spread(number), SQUARE, on("OCEAN_FLOOR_WG"), HERE])

    def lake(self, name, fluid, rim, number):
        # A lake reaches 16 blocks further and then asks whether its water freezes. Without the step back, that question can
        # concern a chunk that does not exist yet, which stops the server. Minecraft itself only has lakes of lava.
        back = modifier("random_offset", xz_spread=-8, y_spread=0)
        self.add(name, 1, "lake", {"barrier": provider(rim), "fluid": provider(f"{fluid}[level=0]")},
                 [*spread(number), SQUARE, back, on("WORLD_SURFACE_WG"), HERE])

    def pillars(self, name, most):
        # Like the large dripstone of Minecraft, but thinner and straighter. The original can reach into chunks that it must not
        # touch, and then writes an error to the console for every block.
        def uniform(low, high):
            return {"type": "minecraft:uniform", "min_inclusive": low, "max_exclusive": high}
        self.add(name, 2, "large_dripstone", {
            "column_radius": {"type": "minecraft:uniform", "min_inclusive": 3, "max_inclusive": 12}, "floor_to_ceiling_search_range": 30,
            "height_scale": uniform(0.4, 2.0), "max_column_radius_to_cave_height_ratio": 0.33, "min_bluntness_for_wind": 0.6,
            "min_radius_for_wind": 4, "stalactite_bluntness": uniform(0.3, 0.9), "stalagmite_bluntness": uniform(0.4, 1.0),
            "wind_speed": uniform(0.0, 0.05)},
            [modifier("count", count={"type": "minecraft:uniform", "min_inclusive": 10, "max_inclusive": most}), SQUARE, between(-64, 256), HERE])

    def spring(self, name, fluid, rocks, number, low, high):
        self.add(name, 8, "spring_feature", {"hole_count": 1, "requires_block_below": True, "rock_count": 4,
                                             "state": state(f"{fluid}[falling=true]"), "valid_blocks": [f"minecraft:{rock}" for rock in rocks]},
                 [*spread(number), SQUARE, between(low, high), HERE])

    def ordered(self, names):
        """The features of a biome, by step. Minecraft wants the same order in every biome."""
        rank = {name: index for index, name in enumerate(self.steps)}
        unknown = [name for name in names if name not in rank]
        if unknown:
            raise ValueError(f"unknown features: {unknown}")
        result = [[] for _ in range(STEPS)]
        for name in sorted(set(names), key=rank.get):
            result[self.steps[name]].append(name)
        return result


# The step of every feature of Minecraft that is used here.
VANILLA = {
    1: "lake_lava_underground lake_lava_surface",
    2: "amethyst_geode",
    3: "monster_room monster_room_deep",
    4: "ice_spike ice_patch blue_ice desert_well delta small_basalt_columns large_basalt_columns",
    6: "ore_dirt ore_gravel ore_granite_upper ore_granite_lower ore_diorite_upper ore_diorite_lower ore_andesite_upper "
       "ore_andesite_lower ore_tuff ore_coal_upper ore_coal_lower ore_iron_upper ore_iron_middle ore_iron_small ore_gold "
       "ore_gold_lower ore_redstone ore_redstone_lower ore_diamond ore_diamond_medium ore_diamond_large ore_diamond_buried "
       "ore_lapis ore_lapis_buried ore_copper ore_copper_large underwater_magma ore_gold_extra ore_emerald ore_clay disk_sand "
       "disk_clay disk_gravel",
    7: "dripstone_cluster pointed_dripstone sculk_vein sculk_patch_deep_dark basalt_blobs blackstone_blobs spring_open patch_fire "
       "patch_soul_fire glowstone_extra glowstone patch_crimson_roots ore_magma spring_closed ore_soul_sand ore_gravel_nether "
       "ore_blackstone ore_gold_nether ore_quartz_nether ore_ancient_debris_large ore_debris_small brown_mushroom_nether "
       "red_mushroom_nether",
    8: "spring_water spring_lava",
    9: "glow_lichen lush_caves_ceiling_vegetation cave_vines lush_caves_clay lush_caves_vegetation rooted_azalea_tree spore_blossom "
       "classic_vines_cave_feature trees_taiga trees_snowy trees_grove trees_old_growth_spruce_taiga trees_windswept_hills "
       "trees_plains trees_meadow trees_birch trees_flower_forest trees_cherry trees_savanna trees_jungle trees_sparse_jungle "
       "trees_swamp trees_mangrove trees_badlands dark_forest_vegetation bamboo_light bamboo mushroom_island_vegetation "
       "pale_garden_vegetation pale_moss_patch pale_garden_flowers flower_default flower_meadow flower_flower_forest "
       "flower_forest_flowers flower_plains flower_swamp flower_cherry wildflowers_meadow patch_grass_plain patch_grass_forest "
       "patch_grass_jungle patch_grass_savanna patch_grass_badlands patch_grass_taiga patch_grass_meadow patch_tall_grass "
       "patch_tall_grass_2 patch_large_fern patch_dry_grass_badlands patch_dry_grass_desert patch_dead_bush patch_dead_bush_badlands "
       "patch_leaf_litter patch_sunflower patch_waterlily patch_sugar_cane patch_cactus patch_cactus_decorated patch_berry_common "
       "patch_firefly_bush_swamp patch_melon patch_pumpkin brown_mushroom_normal red_mushroom_normal brown_mushroom_old_growth "
       "vines kelp_warm kelp_cold seagrass_warm seagrass_deep seagrass_cold seagrass_swamp warm_ocean_vegetation sea_pickle "
       "crimson_fungi crimson_forest_vegetation warped_fungi warped_forest_vegetation nether_sprouts twisting_vines weeping_vines "
       "chorus_plant",
    10: "freeze_top_layer",
}
