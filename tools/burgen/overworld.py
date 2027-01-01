"""The 50 structures of the Overworld catalog."""

import math

from .architecture import AIR, AROUND
from .buildings import *
from .catalog import register

structure = register("overworld")
MEADOWS = "golden_prairie_waves sunken_highlands celestial_monolith_fields floating_crown_isles titans_staircase"
WOODS = "elderwood_expanse mistfall_valley verdant_giant_steps elderwild_reach"
PEAKS = "skybreaker_range crownspine_peaks glassfrost_summit crystalback_range"


@structure("Abandoned Watchtower", "common", f"{MEADOWS} {WOODS} windcarved_needles thunderhead_highlands leviathan_coast", "stone",
           "Its fire went out long ago. Nobody came to ask why.", theme="war")
def abandoned_watchtower(b):
    b.tower(0, 0, 4, 22, roof="flat")
    b.lamps((6, 1, 6))
    b.chest(1, 13, 2, "north")
    b.ruin(0.28, 13, "mossy_stone_bricks")


@structure("Ranger's Outpost", "common", f"{WOODS} hanging_garden_isles luminous_mycelium_wilds", "timber",
           "Maps, dried herbs, and a bed that is still warm.", theme="camp")
def rangers_outpost(b):
    plaza(b, 10, {"coarse_dirt": 3, "grass_block": 4, "podzol": 2}, "coarse_dirt")
    for x in (-3, 3):
        for z in (-3, 3):
            b.box(x, 1, z, x, 8, z, "pillar")
    b.box(-4, 8, -4, 4, 8, 4, "floor")
    house(b, 0, -1, 3, 2, 3, "x", kind="barracks", y=8)
    for x, z in b.edge(-4, -4, 4, 4):
        b.fill(x, 9, z, "spruce_fence")
    b.box(2, 9, 4, 2, 10, 4, AIR), b.ladder(2, 1, 9, 5, "south"), b.box(2, 1, 4, 2, 8, 4, "pillar")
    fire(b, -6, 4), b.chest(-2, 9, 2, "south"), b.chest(6, 1, -5, "west", kind="barrel")
    b.lamps((7, 1, 3), (-7, 1, -3))


@structure("Ruined Caravan Camp", "common", "golden_prairie_waves redstone_badlands petrified_colossus_fields windcarved_needles ancient_impact_basin", "oak",
           "The wheels are broken, and the wares were never delivered.", theme="camp")
def ruined_caravan_camp(b):
    plaza(b, 13, {"coarse_dirt": 5, "sand": 2, "gravel": 2}, "coarse_dirt", 5)
    tent(b, -7, -5, "x", "orange"), tent(b, 6, -7, "z", "brown"), tent(b, 7, 6, "x", "yellow")
    cart(b, -6, 6), cart(b, 0, -9, "barrel"), fire(b, 0, 1)
    b.chest(6, 1, -7, "south"), b.chest(-7, 1, -5, "east", kind="barrel")
    b.scatter(-10, -10, 10, 10, 1, "dead_bush", 0.02)
    b.ruin(0.12, 2)


@structure("Bandit Hideout", "common", "redstone_badlands windcarved_needles golden_prairie_waves thornveil_jungle blackwater_marshlands thunderhead_highlands", "timber",
           "Somebody sharpened every one of these stakes by hand.", theme="war", mobs=("pillager", 4))
def bandit_hideout(b):
    plaza(b, 14, {"coarse_dirt": 5, "gravel": 2}, "coarse_dirt")
    for x, z in b.rim(0, 0, 14):
        if not (abs(x) < 3 and z > 0):
            high = b.pick.randint(4, 6)
            b.box(x, 0, z, x, high, z, "spruce_log")
    for x in (-4, 4):
        b.box(x, 0, 13, x, 8, 13, "spruce_log"), b.set(x, 9, 13, "lantern")
    house(b, -5, -5, 4, 3, 4, "x", kind="barracks"), house(b, 6, -4, 3, 4, 4, "z", kind="store", door="west")
    tent(b, -6, 6, "x", "black"), fire(b, 1, 3)
    b.chest(6, 1, -7, "south"), b.chest(-8, 1, -7, "south"), b.spawner(-6, 1, 9, "pillager")


@structure("Mossbound Shrine", "common", f"{WOODS} thornveil_jungle emerald_sinkhole_fields hanging_garden_isles blackwater_marshlands", "moss",
           "The stone hums when it rains.", theme="faith")
def mossbound_shrine(b):
    plaza(b, 8)
    for index in range(6):
        angle = index * math.tau / 6
        b.column(math.cos(angle) * 7, math.sin(angle) * 7, 1, 5 + index % 3)
    b.altar(0, 1, 0, "relic")
    b.set(0, 3, 0, "light")
    b.scatter(-7, -7, 7, 7, 1, "plant", 0.25)
    b.chest(0, 1, -4, "south")
    b.ruin(0.25, 3, "moss_block")


@structure("Forgotten Chapel", "rare", "mistfall_valley elderwood_expanse sunken_highlands moonlit_chalk_cliffs blackwater_marshlands", "stone",
           "Something ancient stirs beneath the stone.", theme="faith", boss="chapel_warden")
def forgotten_chapel(b):
    cathedral(b, 5, 26, 10, spires=False, aisles=False)
    b.tower(0, 14, 3, 18, square=True, roof="cone", door="south", stairs=False)
    b.door(0, 1, 11, 3, 4, "x", 2)
    b.altar(0, 1, -12, "altar"), b.mark("boss", 0, 1, -4)
    b.chest(3, 1, -12, "west"), b.chest(-3, 1, -12, "east")
    for x, z in ((-9, -6), (-9, 0), (-9, 6), (9, -4), (9, 3)):
        b.box(x, 0, z, x + 1, 0, z + 2, "podzol"), b.set(x, 1, z, "mossy_stone_brick_wall"), b.set(x, 2, z, "stone_brick_slab")
    b.ruin(0.22, 5, "mossy_stone_bricks")


@structure("Sunken Chapel", "rare", "blackwater_marshlands scarlet_tide shattered_coral_shelf", "prismarine",
           "The bell still moves with the current.", theme="faith", place="sea", mobs=("drowned", 4))
def sunken_chapel(b):
    cathedral(b, 5, 24, 9, spires=False, aisles=False, furniture=None)
    b.tower(-8, 6, 3, 16, square=True, roof="cone", door="east", stairs=False)
    b.altar(0, 1, -11, "relic"), b.chest(2, 1, -11, "south"), b.chest(-8, 1, 6, "east"), b.spawner(0, 1, 2, "drowned")
    b.ruin(0.3, 4, "prismarine")


@structure("Ancient Observatory", "uncommon", f"{PEAKS} sunken_highlands thunderhead_highlands cloudsea_plateaus", "copper",
           "The lens still follows a star that no longer exists.", theme="lore")
def ancient_observatory(b):
    observatory(b, 7, 14)
    for x in (-11, 11):
        b.room(x - 4, -4, x + 4, 4, 0, 5, windows=3)
        b.pyramid_roof(x - 4, -4, x + 4, 4, 6)
        b.door(x - (4 if x > 0 else -4), 1, 0, 1, 3, "z", 1), b.door(7 if x > 0 else -7, 1, 0, 1, 3, "z")
    furnish(b, "library", 8, -3, 14, 3), furnish(b, "lab", -14, -3, -8, 3)
    b.chest(13, 1, 0, "west"), b.chest(-3, 15, 0, "east")


@structure("Starfall Observatory", "rare", "ancient_impact_basin celestial_monolith_fields moonlit_chalk_cliffs", "astral",
           "They built it around the stone that fell, not under the sky it fell from.", theme="lore")
def starfall_observatory(b):
    plaza(b, 16)
    observatory(b, 8, 20)
    stones(b, 14, 8, 6)
    for x, z in ((12, 0), (-12, 0)):
        b.ball(x, 1, z, 2.2, {"blackstone": 3, "magma_block": 1, "raw_iron_block": 1})
    b.chest(4, 1, -4, "south"), b.chest(-4, 13, 0, "east"), b.chest(0, 21, 4, "north")


@structure("Mountain Monastery", "uncommon", f"{PEAKS} cloudsea_plateaus tempest_crown", "royal",
           "Forty monks climbed up here. Their prayers came down again without them.", theme="faith")
def mountain_monastery(b):
    walls(b, 17, 5, 2, 4, roof="cone")
    b.box(-15, 0, -15, 15, 0, 15, {"stone_bricks": 3, "andesite": 2})
    house(b, 0, -9, 9, 4, 7, "x", kind="chapel", name="dark_oak")
    house(b, -10, 4, 4, 6, 4, "z", door="east", kind="barracks", name="dark_oak"), house(b, 10, 4, 4, 6, 4, "z", door="west", kind="library", name="dark_oak")
    b.ring(0, 5, 3, 1, 1, "stone_brick_wall"), b.disc(0, 5, 2, 0, "water")
    b.box(-1, 1, 12, -1, 6, 12, "dark_oak_log"), b.box(1, 1, 12, 1, 6, 12, "dark_oak_log"), b.box(-2, 7, 12, 2, 7, 12, "dark_oak_slab"), b.set(0, 6, 12, "bell[attachment=ceiling]")
    b.chest(0, 1, -12, "south"), b.chest(-12, 1, 0, "east"), b.chest(12, 1, 8, "west")


@structure("Cliffside Fortress", "rare", "leviathan_coast thunderhead_highlands moonlit_chalk_cliffs sunken_highlands crownspine_peaks embercrag_mountains obsidian_divide", "stone",
           "Its walls were never taken. They were abandoned from the inside.", theme="war", mobs=("pillager", 5))
def cliffside_fortress(b):
    walls(b, 20, 8, 4, 7)
    keep(b, 0, -8, 7, 24)
    house(b, -12, 6, 4, 5, 4, "z", door="east", kind="barracks"), house(b, 12, 6, 4, 5, 4, "z", door="west", kind="forge")
    b.lamps((-4, 1, 12), (4, 1, 12)), cart(b, 0, 8)
    b.chest(4, 1, -13, "south"), b.chest(-4, 13, -13, "south"), b.chest(12, 1, 2, "south"), b.spawner(-12, 1, 9, "vindicator")
    b.ruin(0.12, 8)


@structure("Crownspine Citadel", "epic", "crownspine_peaks skybreaker_range", "deepslate",
           "Three seals keep the mountain asleep.", theme="war", boss="crownspine_guardian", mobs=("skeleton", 5))
def crownspine_citadel(b):
    walls(b, 26, 9, 4, 10, roof="cone")
    keep(b, 0, -13, 8, 34, 7, "cone")
    for x in (-11, 11):
        b.tower(x, -13, 4, 26, roof="cone", door=None, floor=7)
        b.box(min(x, x // 11 * 8), 8, -14, max(x, x // 11 * 8), 12, -12, "wall"), b.box(min(x, 0), 9, -13, max(x, 0), 11, -13, AIR)
    b.disc(0, 8, 11, 0, "accent"), b.ring(0, 8, 11, 0, 0, "trim")
    for index, (x, z) in enumerate(((-18, 14), (18, 14), (0, 20))):
        b.altar(x, 1, z, "seal"), b.lamps((x + 3, 1, z), (x - 3, 1, z))
    b.mark("boss", 0, 1, 6)
    b.chest(5, 1, -19, "south"), b.chest(-5, 8, -19, "south"), b.chest(5, 15, -19, "south"), b.chest(0, 29, -18, "south")


@structure("Skybridge Bastion", "rare", "mistfall_valley crownspine_peaks verdant_giant_steps cloudsea_plateaus tempest_crown", "stone",
           "Two towers and a road between them that nobody dares to walk at night.", theme="war", mobs=("skeleton", 4))
def skybridge_bastion(b):
    bridge(b, 26, 3, 18, 3)
    for x in (-26, 26):
        b.lamps((x, 29, 0)), b.box(x - 4, 18, -4, x + 4, 18, 4, "floor")
        b.lamps((x, 1, 8), high=2)
    b.chest(-26, 19, 3, "north"), b.chest(26, 19, 3, "north"), b.spawner(26, 19, -3, "skeleton")
    b.ruin(0.08, 18)


@structure("Floating Keep", "legendary", "floating_crown_isles hanging_garden_isles shattered_sky_archipelago", "stone",
           "The ground below remembers where it stood.", theme="war", place="sky", boss="aerial_sentinel")
def floating_keep(b):
    walls(b, 17, 6, 3, 5, roof="cone")
    keep(b, 0, -5, 7, 28, 7, "cone")
    b.disc(0, 9, 5, 0, "accent"), b.altar(0, 1, 9, "altar"), b.mark("boss", 0, 1, 5)
    for x in (-11, 11):
        b.altar(x, 1, 9, "seal")
    b.chest(4, 1, -10, "south"), b.chest(-4, 8, -10, "south"), b.chest(4, 15, -10, "south"), b.chest(0, 22, -10, "south")
    b.island(27, 24)


@structure("Sky Temple", "epic", "floating_crown_isles celestial_monolith_fields hanging_garden_isles shattered_sky_archipelago", "royal",
           "The steps end in the clouds, and so did those who climbed them.", theme="faith", place="sky")
def sky_temple(b):
    temple(b, 10, 14, 8, y=2)
    b.altar(0, 3, -6, "relic"), b.chest(4, 3, -9, "south"), b.chest(-4, 3, -9, "south"), b.chest(0, 3, 8, "north")
    b.set(0, 3, 0, "light"), b.lamps((-13, 1, 17), (13, 1, 17), (-13, 1, -17), (13, 1, -17))
    for x, z in ((17, 6), (-17, -6)):
        b.ball(x, 4, z, 2.5, "flowering_azalea_leaves[persistent=true]"), b.box(x, 1, z, x, 3, z, "oak_log")
    b.island(23, 20)


@structure("Cloudpiercer Tower", "rare", "cloudsea_plateaus celestial_monolith_fields titans_staircase golden_prairie_waves", "royal",
           "Whoever built it wanted to be closer to something.", theme="lore")
def cloudpiercer_tower(b):
    plaza(b, 11)
    b.tower(0, 0, 6, 30, floor=7, roof="flat"), b.tower(0, 0, 4, 28, y=30, floor=7, roof="cone"), b.spiral(0, 0, 2.8, 27, 30, first=26)
    for level in (14, 29):
        b.ring(0, 0, 8, level, level, "floor", 2.4)
        b.ring(0, 0, 8, level + 1, level + 1, "stone_brick_wall")
    for dx, dz, _ in AROUND:
        b.line((dx * 11, 0, dz * 11), (dx * 6, 16, dz * 6), "trim", 0.9)
    for level in (8, 22, 45):
        b.chest(0, level, 3, "north")
    furnish(b, "library", -4, -4, 4, -2, 15)


@structure("Hanging Garden Sanctuary", "epic", "hanging_garden_isles verdant_giant_steps emerald_sinkhole_fields floating_crown_isles", "moss",
           "Every terrace grows a flower that is found nowhere else.", theme="nature")
def hanging_garden_sanctuary(b):
    for level, half in enumerate((18, 14, 10, 6)):
        y = level * 6
        b.box(-half, y, -half, half, y, half, "floor")
        b.box(-half + 1, y + 1, -half + 1, half - 1, y + 5, half - 1, AIR)
        for x, z in b.edge(-half, -half, half, half):
            if (x + z) % 4 == 0:
                b.box(x, y + 1, z, x, y + 5, z, "pillar")
        if level:
            for x, z in b.edge(-half, -half, half, half):
                b.set(x, y + 1, z, "oak_leaves[persistent=true]" if b.pick.random() < 0.6 else "flowering_azalea_leaves[persistent=true]")
                for down in range(b.pick.randint(0, 4)):
                    b.fill(x, y - 1 - down, z + (1 if z == half else -1 if z == -half else 0), "oak_leaves[persistent=true]")
        furnish(b, "garden", half - 4, -half + 1, half - 1, half - 1, y + 1), furnish(b, "garden", -half + 1, -half + 1, -half + 4, half - 1, y + 1)
    b.box(-6, 24, -6, 6, 24, 6, "trim"), b.dome(0, 24, 0, 6, "green_stained_glass")
    for level, x in enumerate((-4, 4, -2)):
        b.flight(x, level * 6 + 1, 7 - level * 2, "north", 6, 2)
    b.box(1, 24, 2, 3, 24, 4, "trim"), b.set(2, 24, 3, "water"), b.box(2, 19, 3, 2, 23, 3, "water[level=8]"), b.box(1, 18, 2, 3, 18, 4, "floor"), b.set(2, 18, 3, "water"), b.set(2, 17, 3, "trim")
    b.chest(3, 19, 0, "west"), b.chest(-8, 1, 0, "east"), b.chest(6, 13, -6, "south")


@structure("Broken Airship Wreck", "uncommon", "golden_prairie_waves redstone_badlands windcarved_needles glacierfall_basin petrified_colossus_fields shattered_sky_archipelago",
           "timber", "It flew. Once.", theme="camp", deep=0)
def broken_airship_wreck(b):
    ship(b, 17, 4, 2, "red", 1.0, y=5), gangway(b, 1, 5, 4)
    for index in range(9):
        x, z = b.pick.randint(-20, 14), b.pick.choice((-1, 1)) * b.pick.randint(7, 13)
        for step in range(7):
            b.set(x + step, round(2.5 - abs(step - 3) * 0.8), z, "red_wool" if index % 3 else "white_wool")
    for x, z in ((-12, 9), (9, -10)):
        b.ring(x, z, 2, 1, 1, "copper_block")
    b.box(-24, 0, 6, -20, 0, 9, "coarse_dirt"), b.chest(-13, 8, 0, "east"), b.chest(4, 1, 0, "north", kind="barrel"), b.chest(-22, 1, 8, "north", kind="barrel")
    b.ruin(0.25, 3)


@structure("Aerial Trading Post", "rare", "cloudsea_plateaus floating_crown_isles hanging_garden_isles shattered_sky_archipelago", "oak",
           "Prices are high up here.", theme="treasure", place="sky")
def aerial_trading_post(b):
    b.disc(0, 0, 9, 0, {"spruce_planks": 3, "oak_planks": 3})
    for x, z, axis, kind, door in ((-5, -8, "x", "store", "south"), (7, -4, "z", "forge", "west"), (6, 7, "x", "dining", "north")):
        house(b, x, z, 4, 3, 4, axis, door, kind)
    for index, (x, z) in enumerate(((-8, 3), (-5, 7), (0, 9))):
        for px, pz in ((x - 1, z - 1), (x + 1, z - 1), (x - 1, z + 1), (x + 1, z + 1)):
            b.box(px, 1, pz, px, 3, pz, "oak_fence")
        b.box(x - 2, 4, z - 2, x + 2, 4, z + 2, ("red_wool", "yellow_wool", "blue_wool")[index]), b.set(x, 1, z, "barrel[facing=up]")
    b.box(10, 0, -1, 22, 0, 1, "spruce_planks")
    for x in range(10, 23, 4):
        b.set(x, 1, -1, "lantern"), b.set(x, 1, 1, "lantern")
    b.chest(-7, 1, -10, "south"), b.chest(7, 1, -7, "south"), b.chest(8, 1, 8, "west")
    b.island(19, 16)


@structure("Windcaller Altar", "uncommon", "windcarved_needles thunderhead_highlands crownspine_peaks golden_prairie_waves tempest_crown", "sand",
           "Speak, and the wind answers.", theme="faith")
def windcaller_altar(b):
    for level, size in enumerate((10, 7, 4)):
        b.cylinder(0, 0, size, level, level, "floor"), b.ring(0, 0, size, level, level, "trim")
        for up in range(1, 6):
            b.disc(0, 0, size, level + up, AIR)
    for index in range(4):
        angle = math.pi / 4 + index * math.pi / 2
        x, z = math.cos(angle) * 8, math.sin(angle) * 8
        b.line((x, 1, z), (x * 0.4, 11, z * 0.4), "wall", 1.1), b.set(x * 0.4, 12, z * 0.4, "light")
        b.line((x * 0.4, 10, z * 0.4), (0, 9, 0), "iron_chain[axis=y]")
    b.altar(0, 3, 0, "relic"), b.chest(0, 2, -5, "south")


@structure("Giant's Stair Hall", "epic", "titans_staircase verdant_giant_steps sunken_highlands", "stone",
           "Each step is as high as a man. It was not built for men.", theme="lore", mobs=("zombie", 4))
def giants_stair_hall(b):
    for step in range(9):
        z = 16 - step * 4
        b.box(-13, 0, z - 3, 13, step * 3, z, "wall"), b.box(-9, step * 3, z - 3, 9, step * 3, z, "floor")
        b.box(-9, step * 3 + 1, z - 3, 9, step * 3 + 14, z, AIR)
        for x in (-11, 11):
            b.box(x - 1, step * 3, z - 2, x + 1, step * 3 + 13, z - 1, "pillar" if step % 2 else "wall")
            if step % 2 == 0:
                b.set(x, step * 3 + 14, z - 2, "light")
        if step:
            b.box(-1, step * 3 - 2, z + 2, 1, step * 3 - 2, z + 2, "wall"), b.box(-1, step * 3 - 2, z + 1, 1, step * 3 - 1, z + 1, "wall")
    b.room(-13, -27, 13, -17, 24, 12, windows=5), b.arch(0, -17, 7, 9, 25, "x", "trim")
    b.gable(-13, -27, 13, -17, 37, "x"), b.altar(0, 25, -23, "relic"), b.chest(8, 25, -23, "west"), b.chest(-8, 25, -23, "east"), b.chest(0, 13, 1, "south")
    b.ruin(0.1, 26)


@structure("Titan Burial Ground", "rare", "titans_staircase petrified_colossus_fields celestial_monolith_fields sunken_highlands embercrag_mountains", "moss",
           "The mounds are too long. Do not think about what lies in them.", theme="treasure", mobs=("skeleton", 4))
def titan_burial_ground(b):
    for x, z in ((-14, -6), (14, -6), (0, 12)):
        for step in range(-9, 10):
            size = 4.5 * math.sqrt(max(0, 1 - (step / 9.5) ** 2))
            for side in range(-5, 6):
                if abs(side) <= size:
                    for y in range(0, round(math.sqrt(max(0, size * size - side * side)) * 0.9) + 1):
                        b.set(x + side, y, z + step, "grass_block" if y >= size * 0.6 else "coarse_dirt")
        b.room(x - 2, z - 6, x + 2, z + 6, 0, 2, pillars=False), b.box(x, 1, z + 6, x, 2, z + 10, AIR), b.chest(x, 1, z - 4, "south")
    for x in (-7, 7):
        b.box(x - 1, 0, 0, x + 1, 9, 1, "wall"), b.box(x - 2, 10, 0, x + 2, 11, 1, "trim")
    b.altar(0, 1, -4, "relic")


@structure("Colossal Skeleton Site", "uncommon", "petrified_colossus_fields redstone_badlands ancient_impact_basin golden_prairie_waves glacierfall_basin", "timber",
           "Scholars dug it out. Then they covered half of it again.", theme="lore", deep=2)
def colossal_skeleton_site(b):
    skeleton(b, 20, 11, half_buried=1)
    for x, z in ((-12, 13), (4, 14)):
        tent(b, x, z, "x", "light_gray")
    for x in (-8, 0, 8):
        b.box(x, 1, -10, x, 7, -10, "spruce_fence"), b.box(x - 2, 8, -11, x + 2, 8, -9, "spruce_slab")
    b.box(-10, 0, -12, 10, 0, -9, "coarse_dirt"), b.box(-15, 0, 10, 8, 0, 16, "coarse_dirt")
    b.chest(4, 1, 14, "north"), b.chest(-12, 1, 13, "north", kind="barrel"), b.lamps((-4, 1, 11), (10, 1, 11))


@structure("Dragon's Rest", "legendary", "embercrag_mountains obsidian_divide skybreaker_range crystalback_range", "basalt",
           "It sleeps on what it took. Tread softly.", theme="treasure", boss="hoard_dragon")
def dragons_rest(b):
    b.ball(0, 0, 0, 22, "wall", 0.75, low=0, hollow=2.5)
    b.ball(0, 0, 0, 19.5, AIR, 0.75, low=1)
    b.disc(0, 0, 22, 0, {"blackstone": 4, "smooth_basalt": 3, "gilded_blackstone": 1})
    b.arch(0, 19, 11, 11, 1, "x", None, 5)
    for index in range(9):
        angle = math.pi * 0.72 + index * math.pi * 1.56 / 8
        x, z = math.cos(angle) * 15, math.sin(angle) * 15
        b.cone(x, z, 2.6, 1, 8 + index % 3 * 3, "wall", False)
    for _ in range(170):
        angle, far = b.pick.uniform(0, math.tau), b.pick.uniform(0, 7)
        b.set(math.cos(angle) * far, 1, math.sin(angle) * far - 6, b.pick.choice(("raw_gold_block", "raw_copper_block", "gilded_blackstone", "gold_block", "cut_copper", "decorated_pot")) if b.pick.random() < 0.55 else "gilded_blackstone")
    skeleton_x = 11
    b.line((skeleton_x, 1, 8), (skeleton_x + 4, 1, 3), "bone_block"), b.line((-12, 1, 9), (-8, 1, 11), "bone_block")
    b.altar(0, 1, 6, "altar"), b.mark("boss", 0, 2, -2)
    b.chest(5, 1, -12, "south"), b.chest(-5, 1, -12, "south"), b.chest(0, 1, -14, "south")


@structure("Wyvern Roost", "rare", f"{PEAKS} windcarved_needles leviathan_coast tempest_crown embercrag_mountains obsidian_divide", "stone",
           "Feathers, scales, and boots.", theme="treasure", mobs=("phantom", 2), deep=8)
def wyvern_roost(b):
    b.cone(0, 0, 10, 0, 13, {"stone": 4, "andesite": 2, "cobblestone": 2}, False)
    for up in range(12, 20):
        b.disc(0, 0, 9, up, AIR)
    for pos in [pos for pos in b.blocks if pos[1] > 9]:
        del b.blocks[pos]
    shift = 10
    before = dict(b.blocks)
    b.blocks = {}
    nest(b, 8)
    raised = {(x, y + shift, z): block for (x, y, z), block in b.blocks.items()}
    b.blocks = {**before, **raised}
    b.cylinder(0, 0, 6, 1, 9, "cobblestone")
    b.ladder(0, 1, 12, 11, "south"), b.box(0, 0, 10, 0, 12, 10, "cobblestone"), b.box(-1, 13, 4, 1, 16, 12, AIR), b.box(0, 10, 5, 0, 12, 9, "cobblestone")
    b.chest(3, 11, -3, "south"), b.chest(-3, 11, 2, "east"), b.spawner(0, 8, 0, "silverfish")
    b.scatter(-6, -6, 6, 6, 11, "bone_block", 0.06)


@structure("Crystal Quarry", "uncommon", "crystalback_range moonlit_chalk_cliffs crystal_reverie", "timber",
           "The workers left their tools. The crystals grew over them.", theme="mine")
def crystal_quarry(b):
    low = pit(b, 15, 12)
    for index in range(9):
        angle, far = index * 2.4, 3 + index % 4 * 3
        x, z = math.cos(angle) * far, math.sin(angle) * far
        level = max(y for (px, y, pz), block in b.blocks.items() if (px, pz) == (round(x), round(z)) and block != AIR) if (round(x), low, round(z)) in b.blocks else low
        b.line((x, level, z), (x + b.pick.uniform(-2, 2), level + b.pick.randint(3, 7), z + b.pick.uniform(-2, 2)), {"amethyst_block": 4, "purple_stained_glass": 2}, 0.9)
    for x in (-14, 14):
        b.box(x, 0, 0, x, 11, 0, "spruce_log")
    b.box(-14, 11, 0, 14, 11, 0, "spruce_log[axis=x]"), b.box(0, low + 5, 0, 0, 10, 0, "iron_chain[axis=y]"), b.box(-1, low + 4, -1, 1, low + 4, 1, "spruce_slab")
    b.flight(0, low + 1, 4, "south", 11, 3, name="cobblestone")
    house(b, 0, -19, 4, 3, 4, "x", kind="store")
    b.chest(3, 1, -20, "west"), b.chest(0, low + 1, -3, "south")


@structure("Abandoned Mine Complex", "uncommon", "abyssal_cavern_network cathedral_caverns fossil_graveyard rootbound_depths blindstone_hollows echoing_labyrinth", "timber",
           "The canary cage is open.", theme="mine", place="cave", mobs=("cave_spider", 3))
def abandoned_mine_complex(b):
    mine(b, 24, 4)
    b.room(-6, -6, 6, 6, 0, 6, floor="cobblestone", wall={"cobblestone": 3, "spruce_planks": 2})
    for dx, dz, facing in AROUND:
        b.door(dx * 6, 1, dz * 6, 3, 3, "x" if dz else "z")
    furnish(b, "store", -5, -5, 5, 5)
    b.chest(4, 1, 0, "west"), b.chest(-22, 1, 1, "east", kind="barrel"), b.chest(22, 1, -1, "west", kind="barrel"), b.spawner(-4, 1, -4, "cave_spider")
    b.scatter(-24, -14, 24, 16, 1, "cobweb", 0.02)


@structure("Deep Delver Station", "uncommon", "abyssal_cavern_network magmafall_chasms underground_sea crystalheart_geodes blindstone_hollows echoing_labyrinth", "copper",
           "The gauges still point at something below.", theme="mine", place="cave")
def deep_delver_station(b):
    b.room(-9, -6, 9, 6, 0, 6, ceiling="wall", windows=4), b.tower(0, 0, 4, 13, y=0, roof="dome", floor=7, door=None)
    for dx in (-4, 4):
        b.door(dx, 1, 0, 1, 3, "z")
    for z in (-6, 6):
        b.arch(-6, z, 3, 4, 1, "x", "trim")
    for x in (-8, 8):
        b.box(x, 1, -5, x, 5, -5, "waxed_copper_block"), b.box(x, 5, -5, x, 5, 5, "waxed_cut_copper")
    furnish(b, "forge", -8, -5, -5, 5), furnish(b, "lab", 5, -5, 8, 5)
    b.chest(7, 1, 0, "west"), b.chest(0, 8, 2, "north")


@structure("Underground Dwarven Hall", "epic", "abyssal_cavern_network cathedral_caverns magmafall_chasms crystalheart_geodes", "deepslate",
           "Carved by hands that never saw the sun.", theme="mine", place="cave", mobs=("zombie", 4), boss="halls_forgekeeper")
def underground_dwarven_hall(b):
    b.room(-14, -24, 14, 24, 0, 16, ceiling="wall")
    for z in range(-20, 21, 8):
        for x in (-8, 8):
            b.box(x - 1, 1, z - 1, x + 1, 16, z + 1, "pillar"), b.box(x - 2, 1, z - 2, x + 2, 1, z + 2, "trim"), b.box(x - 2, 15, z - 2, x + 2, 16, z + 2, "trim")
            b.set(x + (2 if x < 0 else -2), 6, z, "light")
    b.box(-2, 0, -22, 2, 0, 22, "accent"), colossus(b, 13, x=-11, z=-21, weapon=False), colossus(b, 13, x=11, z=-21, weapon=False)
    for x in range(-12, 13):
        if abs(x) > 2:
            b.set(x, 0, 0, "lava"), b.set(x, -1, 0, "wall")
    b.arch(0, 24, 5, 7, 1, "x", "trim"), b.altar(0, 1, -19, "altar"), b.mark("boss", 0, 1, -10)
    b.chest(4, 1, -22, "south"), b.chest(-4, 1, -22, "south"), b.chest(12, 1, 10, "west"), b.chest(-12, 1, 10, "east")


@structure("Crystalheart Sanctum", "legendary", "crystalheart_geodes", "crystal",
           "The heart beats once for every heart that enters.", theme="treasure", place="cave", boss="crystalheart_sovereign")
def crystalheart_sanctum(b):
    b.ball(0, 8, 0, 21, {"calcite": 4, "amethyst_block": 3, "smooth_basalt": 3}, 0.75, hollow=2.2)
    b.ball(0, 8, 0, 18.8, AIR, 0.75), b.cylinder(0, 0, 18, -2, 0, "floor"), b.ring(0, 0, 12, 0, 0, "accent"), b.ring(0, 0, 6, 0, 0, "trim")
    for index in range(4):
        angle = math.pi / 4 + index * math.pi / 2
        x, z = math.cos(angle) * 12, math.sin(angle) * 12
        b.disc(x, z, 2, 1, "trim"), b.box(x, 2, z, x, 6, z, "accent"), b.set(x, 7, z, "amethyst_block"), b.mark("pylon", x, 7, z)
    for index in range(14):
        angle = index * math.tau / 14 + 0.2
        x, z = math.cos(angle) * 16, math.sin(angle) * 16
        b.line((x, 1, z), (x * 0.93, 4 + index * 5 % 7, z * 0.93), {"amethyst_block": 3, "purple_stained_glass": 2}, 0.9)
    b.ball(0, 13, 0, 3, {"amethyst_block": 2, "magenta_stained_glass": 2, "sea_lantern": 1}, 1.3)
    b.box(-2, 1, 14, 2, 5, 23, AIR), b.box(-3, 0, 17, 3, 0, 23, "floor"), b.altar(0, 1, 9, "altar"), b.mark("boss", 0, 1, 0), b.mark("entrance", 0, 1, 14)
    b.chest(4, 1, -15, "south"), b.chest(-4, 1, -15, "south"), b.chest(0, 1, -16, "south")


@structure("Cathedral of Roots", "epic", "rootbound_depths ancient_worldtree_roots", "root",
           "Nobody planted these pillars.", theme="nature", place="cave", boss="cathedral_colossus")
def cathedral_of_roots(b):
    b.room(-13, -20, 13, 20, 0, 18, wall={"dark_oak_log": 4, "moss_block": 3, "rooted_dirt": 2}, ceiling={"rooted_dirt": 3, "moss_block": 2, "dark_oak_log": 2}, pillars=False)
    for z in range(-16, 17, 8):
        for x in (-7, 7):
            b.line((x, 0, z), (x + b.pick.uniform(-2, 2), 18, z + b.pick.uniform(-2, 2)), "dark_oak_log", 1.6)
            for _ in range(3):
                b.line((x, 12, z), (x * b.pick.uniform(-0.4, 1.7), 18, z + b.pick.uniform(-6, 6)), "dark_oak_log")
            b.set(x + (2 if x < 0 else -2), 5, z, "shroomlight")
    b.disc_wall(0, 11, -20, 4), b.arch(0, 20, 5, 8, 1, "x", "trim"), b.scatter(-12, -19, 12, 19, 1, "plant", 0.3)
    b.altar(0, 1, -15, "altar"), b.mark("boss", 0, 1, -4), b.chest(5, 1, -17, "south"), b.chest(-5, 1, -17, "south"), b.chest(10, 1, 6, "west")


@structure("Worldtree Hollow", "epic", "elderwood_expanse elderwild_reach thornveil_jungle", "root",
           "It is older than the ground it stands on.", theme="nature")
def worldtree_hollow(b):
    trunk(b, 8, 44, leaf="oak_leaves", crown=13, rooms=3)
    b.chest(3, 1, -3, "south"), b.chest(-4, 15, 0, "east"), b.chest(3, 30, 2, "west"), b.lamps((3, 1, 3), (-3, 1, -4), high=1)
    b.altar(-3, 1, 0, "relic", 0)


@structure("Mycelium Research Lab", "uncommon", "luminous_mycelium_wilds mycelial_abyss blackwater_marshlands", "copper",
           "Subject 14 grew through the door.", theme="lore")
def mycelium_research_lab(b):
    b.room(-10, -7, 10, 7, 0, 6, windows=4), b.box(-10, 7, -7, 10, 7, 7, "floor"), b.box(0, 1, -6, 0, 6, 6, "wall"), b.door(0, 1, 3, 1, 3, "z")
    b.door(0, 1, 3, 1, 3, "z"), b.arch(-6, 7, 3, 4, 1, "x", "trim"), furnish(b, "lab", -9, -6, -1, 5)
    b.dome(5, 7, 0, 6, "light_blue_stained_glass"), b.box(1, 7, -4, 9, 7, 4, AIR)
    b.box(1, 0, -6, 9, 0, 6, "mycelium"), b.box(5, 1, 0, 5, 9, 0, "mushroom_stem"), b.ball(5, 9, 0, 3.6, "red_mushroom_block", 0.7, low=0)
    b.scatter(1, -6, 9, 6, 1, "brown_mushroom", 0.12), b.chest(-9, 1, 0, "east"), b.chest(9, 1, -5, "south")
    b.hang(-5, 7, 0, 1)


@structure("Fungal Cathedral", "rare", "luminous_mycelium_wilds mycelial_abyss", "fungus",
           "The congregation breathes as one.", theme="faith", mobs=("zombie", 4))
def fungal_cathedral(b):
    b.dome(0, 0, 0, 15, {"mushroom_stem": 5, "brown_mushroom_block": 2, "shroomlight": 0.4}, 1.2), b.disc(0, 0, 15, 0, "floor")
    for index in range(8):
        angle = index * math.pi / 4 + 0.39
        x, z = math.cos(angle) * 17, math.sin(angle) * 17
        b.box(x, 0, z, x, 12 + index % 3 * 3, z, "mushroom_stem"), b.ball(x, 12 + index % 3 * 3, z, 4, ("red_mushroom_block", "brown_mushroom_block", "warped_wart_block")[index % 3], 0.6, low=0)
    for dx, dz, _ in AROUND:
        b.arch(dx * 14, dz * 14, 4, 6, 1, "x" if dz else "z", None, 3)
    b.altar(0, 1, 0, "relic"), b.box(0, 17, 0, 0, 24, 0, "mushroom_stem"), b.ball(0, 24, 0, 6, "purple_stained_glass", 0.6, low=0)
    for x in (-6, 6):
        b.column(x, 0, 1, 12)
    b.chest(8, 1, -8, "west"), b.chest(-8, 1, 8, "east"), b.scatter(-13, -13, 13, 13, 1, "brown_mushroom", 0.08)


@structure("Overgrown Palace", "epic", "thornveil_jungle emerald_sinkhole_fields hanging_garden_isles verdant_giant_steps", "moss",
           "The vines hold it up now.", theme="treasure", mobs=("zombie", 5))
def overgrown_palace(b):
    palace(b, 13, 10)
    b.chest(3, 1, -12, "south"), b.chest(-3, 1, -12, "south"), b.chest(19, 1, 0, "west"), b.chest(-19, 1, 5, "east"), b.spawner(8, 1, 8, "zombie")
    b.ruin(0.16, 6, "moss_block"), b.scatter(-12, -12, 12, 12, 1, "plant", 0.25)


@structure("Thornveil Labyrinth", "rare", "thornveil_jungle", "moss",
           "The walls were lower when you came in.", theme="nature", mobs=("creeper", 2))
def thornveil_labyrinth(b):
    ends = labyrinth(b, 11, 6, wall={"mangrove_wood": 2, "jungle_leaves[persistent=true]": 5, "mossy_cobblestone": 2, "flowering_azalea_leaves[persistent=true]": 1})
    for index, (x, z) in enumerate(ends[:4]):
        b.chest(x, 1, z, "south") if index < 3 else b.spawner(x, 1, z, "cave_spider")
    b.box(-5, 1, -5, 5, 6, 5, AIR), b.disc(0, 0, 5, 0, "trim"), b.altar(0, 1, 0, "relic"), b.scatter(-22, -22, 22, 22, 1, "sweet_berry_bush[age=2]", 0.06)


@structure("Ancient Battlefield", "common", "golden_prairie_waves sunken_highlands petrified_colossus_fields celestial_monolith_fields ancient_impact_basin glacierfall_basin", "timber",
           "Both sides are still here.", theme="war", mobs=("skeleton", 4), deep=2)
def ancient_battlefield(b):
    plaza(b, 17, {"coarse_dirt": 5, "gravel": 3, "podzol": 2}, "coarse_dirt", 4)
    for _ in range(26):
        x, z = b.pick.randint(-14, 14), b.pick.randint(-14, 14)
        kind = b.pick.randint(0, 3)
        if kind == 0:
            b.box(x, 1, z, x, b.pick.randint(2, 4), z, "spruce_fence")
        elif kind == 1:
            b.set(x, 1, z, "skeleton_skull[rotation=5]")
        elif kind == 2:
            b.set(x, 1, z, "bone_block[axis=x]"), b.set(x + 1, 1, z, "bone_block[axis=x]")
        else:
            b.set(x, 1, z, "spruce_fence"), b.set(x, 2, z, b.pick.choice(("red_banner[rotation=3]", "blue_banner[rotation=11]")))
    for x, z in ((-9, -9), (9, 7)):
        b.box(x - 3, 1, z, x + 3, 2, z, {"cobblestone": 3, "spruce_log": 2})
    cart(b, 4, -8, "cobblestone"), b.chest(-9, 1, -7, "south"), b.chest(9, 1, 5, "north"), b.spawner(0, 1, 0, "skeleton")


@structure("Fallen Hero Memorial", "common", f"{MEADOWS} moonlit_chalk_cliffs cloudsea_plateaus shattered_sky_archipelago", "stone",
           "The name was scratched out. The flowers are fresh.", theme="faith")
def fallen_hero_memorial(b):
    plaza(b, 9)
    for level in range(3):
        b.box(-4 + level, level, -4 + level, 4 - level, level, 4 - level, "trim" if level == 1 else "floor")
    colossus(b, 17, y=2)
    for x, z in ((-7, 0), (7, 0), (0, -7)):
        b.lamps((x, 1, z), high=2)
    b.scatter(-8, -8, 8, 8, 1, "poppy", 0.06), b.chest(0, 1, -6, "north"), b.altar(0, 1, 7, "relic", 0)


@structure("Royal Ruins", "uncommon", f"{MEADOWS} mistfall_valley moonlit_chalk_cliffs verdant_giant_steps", "royal",
           "A crown was made here, and lost here.", theme="treasure")
def royal_ruins(b):
    b.room(-11, -8, 11, 8, 0, 9, windows=4), b.tower(-11, -8, 3, 15, roof="flat", door=None), b.tower(11, -8, 3, 15, roof="flat", door=None)
    for x in range(-7, 8, 7):
        for z in (-3, 3):
            b.column(x, z, 1, 8)
    b.arch(0, 8, 5, 6, 1, "x", "trim"), furnish(b, "throne", -4, -7, 4, 6), b.box(-9, 1, -6, -8, 3, -5, AIR)
    b.chest(5, 1, -6, "south"), b.chest(-9, 1, 5, "east")
    b.ruin(0.42, 3, "mossy_stone_bricks", 0.1)


@structure("Lost King's Palace", "legendary", "sunken_highlands golden_prairie_waves titans_staircase cloudsea_plateaus", "royal",
           "He is not lost. He is waiting.", theme="treasure", mobs=("vindicator", 4), boss="lost_king")
def lost_kings_palace(b):
    b.box(-30, 0, -20, 30, 0, 30, {"grass_block": 6, "gravel": 1})
    palace(b, 15, 13)
    for z in range(18, 30, 4):
        for x in (-5, 5):
            b.column(x, z, 1, 6), b.set(x, 7, z, "light")
    path(b, 0, 16, 0, 30, "floor", 2), b.disc(-15, 23, 4, 0, "water"), b.ring(-15, 23, 4, 0, 1, "trim"), b.disc(15, 23, 4, 0, "water"), b.ring(15, 23, 4, 0, 1, "trim")
    b.altar(0, 1, 6, "altar"), b.mark("boss", 0, 1, -2)
    b.chest(4, 1, -14, "south"), b.chest(-4, 1, -14, "south"), b.chest(23, 1, 0, "west"), b.chest(-23, 1, 0, "east"), b.chest(12, 1, -12, "south")


@structure("Sunken City", "legendary", "shattered_coral_shelf scarlet_tide leviathan_coast", "prismarine",
           "The streets are still lit. By what, nobody has reported.", theme="sea", place="sea", mobs=("drowned", 6), boss="drowned_monarch")
def sunken_city(b):
    b.disc(0, 0, 32, 0, {"prismarine": 4, "gravel": 2, "sand": 2})
    for index in range(10):
        angle = index * math.tau / 10
        x, z = round(math.cos(angle) * 24), round(math.sin(angle) * 24)
        house(b, x, z, 4, 4, 5 + index % 3, "x" if index % 2 else "z", ("south", "north", "east", "west")[index % 4], roof=("flat", "hip", "dome")[index % 3])
        if index % 3 == 0:
            b.chest(x + 2, 1, z + 2, "west")
    temple(b, 9, 9, 9, y=3, roof="dome", inner=False)
    b.altar(0, 4, 0, "altar"), b.mark("boss", 0, 4, 5), b.chest(5, 4, -5, "south"), b.chest(-5, 4, -5, "south")
    for index in range(12):
        angle = index * math.tau / 12 + 0.2
        b.box(math.cos(angle) * 15, 1, math.sin(angle) * 15, math.cos(angle) * 15, 5, math.sin(angle) * 15, "pillar"), b.set(math.cos(angle) * 15, 6, math.sin(angle) * 15, "light")
    b.spawner(12, 1, 12, "drowned"), b.ruin(0.14, 5)


@structure("Drowned Archive", "epic", "underground_sea shattered_coral_shelf scarlet_tide", "prismarine",
           "Ink does not wash off as easily as people think.", theme="lore", place="sea", mobs=("drowned", 4), boss="abyssal_archivist")
def drowned_archive(b):
    b.wet = False
    b.room(-10, -14, 10, 14, 0, 9, ceiling="wall", windows=5), b.box(-9, 5, -13, -4, 5, 13, "floor"), b.box(4, 5, -13, 9, 5, 13, "floor"), b.box(-9, 5, -13, 9, 5, -12, "floor")
    furnish(b, "library", -9, -13, 9, 12), furnish(b, "library", 4, -13, 9, 13, 6), furnish(b, "library", -9, -13, -4, 13, 6), b.box(-8, 6, -12, 9, 8, -12, AIR)
    b.flight(-6, 1, 12, "north", 5, 2), b.dome(0, 10, 0, 7), b.disc(0, 0, 6, 10, AIR)
    b.room(-3, 14, 3, 20, 0, 5, ceiling="wall"), b.door(0, 1, 14, 3, 4, "x"), b.box(-1, 0, 16, 1, 0, 18, "water"), b.box(-1, -3, 16, 1, -1, 18, "water")
    b.box(-2, -4, 15, 2, -1, 23, "wall"), b.box(-1, -3, 16, 1, -1, 22, "water"), b.box(-1, 0, 21, 1, 0, 22, "water")
    b.altar(0, 1, -10, "altar"), b.mark("boss", 0, 1, -3), b.chest(7, 6, 0, "west"), b.chest(-7, 6, 0, "east"), b.chest(3, 1, -13, "south")


@structure("Leviathan Lighthouse", "uncommon", "leviathan_coast scarlet_tide shattered_coral_shelf", "stone",
           "It does not warn ships. It calls something else.", theme="sea")
def leviathan_lighthouse(b):
    b.tower(0, 0, 6, 34, floor=8, roof="flat"), b.cylinder(0, 0, 3, 35, 35, "trim")
    for x, z in b.rim(0, 0, 3):
        b.box(x, 36, z, x, 39, z, "orange_stained_glass")
    b.box(0, 36, 0, 0, 38, 0, "shroomlight"), b.cone(0, 0, 5, 40, 5, "waxed_oxidized_cut_copper")
    for level in (9, 10, 11, 20, 21, 22):
        b.ring(0, 0, 6, level, level, "red_terracotta" if level < 15 else "white_terracotta")
    house(b, 11, 0, 4, 4, 4, "x", "west", "dining"), b.disc(5, 0, 1, 1, AIR), b.door(6, 1, 0, 1, 3, "z")
    b.chest(13, 1, 2, "west"), b.chest(0, 25, 4, "north")


@structure("Coastal Smuggler Den", "common", "leviathan_coast shattered_coral_shelf scarlet_tide blackwater_marshlands", "oak",
           "No tax was ever paid on any of this.", theme="sea", mobs=("pillager", 3))
def coastal_smuggler_den(b):
    b.box(-8, 0, -6, 8, 0, 6, "floor")
    house(b, -3, -1, 5, 4, 4, "x", kind="store")
    for z in range(6, 20):
        b.box(-1, 0, z, 1, 0, z, "oak_planks")
        if z % 4 == 0:
            b.box(-1, -6, z, -1, 1, z, "oak_log"), b.box(1, -6, z, 1, 1, z, "oak_log"), b.set(1, 2, z, "lantern")
    for x, z in ((5, -4), (6, -4), (6, -3), (5, 2), (6, 3)):
        b.set(x, 1, z, "barrel[facing=up]" if x == 6 else "hay_block")
    b.chest(-7, 1, -4, "south"), b.chest(5, 1, -3, "west", kind="barrel"), b.box(3, 0, 1, 5, 0, 3, "oak_trapdoor[half=top]")


@structure("Tidebound Temple", "rare", "scarlet_tide shattered_coral_shelf leviathan_coast", "prismarine",
           "The tide goes around it.", theme="faith", place="sea", mobs=("guardian", 3))
def tidebound_temple(b):
    high = stepped(b, 15, 5, 3, True, "temple")
    b.altar(0, high, 0, "relic"), b.chest(3, 1, -4, "south"), b.chest(-3, 1, -4, "south"), b.chest(4, high, -1, "west")
    for x in (-13, 13):
        for z in (-13, 13):
            b.tower(x, z, 2, 13, roof="cone", door=None, stairs=False, windows=False)


@structure("Desert Glass Pyramid", "epic", "redstone_badlands windcarved_needles ancient_impact_basin", "sand",
           "Lightning struck the sand here a thousand times, always in the same place.", theme="treasure", mobs=("husk", 5), boss="glass_pharaoh")
def desert_glass_pyramid(b):
    for level in range(21):
        size = 21 - level
        b.frame(-size, -size, size, size, level, level, "orange_stained_glass" if level % 5 in (3, 4) else "wall")
        if level:
            b.box(-size + 1, level, -size + 1, size - 1, level, size - 1, AIR)
    b.box(-21, 0, -21, 21, 0, 21, "floor"), b.set(0, 21, 0, "gold_block"), b.set(0, 20, 0, "light")
    b.box(-10, 7, -10, 10, 7, 10, "floor"), b.box(-3, 7, -3, 3, 7, 3, "orange_stained_glass")
    for x in (-8, 8):
        for z in (-8, 8):
            b.box(x, 1, z, x, 7, z, "pillar"), b.set(x, 8, z, "light")
    b.arch(0, 19, 5, 6, 1, "x", "trim", 4), b.flight(12, 1, 6, "north", 7, 3), b.box(9, 7, -1, 12, 7, 1, "floor")
    b.altar(0, 8, -6, "altar"), b.mark("boss", 0, 1, 0), b.chest(4, 8, -8, "south"), b.chest(-4, 8, -8, "south"), b.chest(0, 1, -16, "south"), b.spawner(-12, 1, -12, "husk")


@structure("Buried Sandstone City", "epic", "redstone_badlands petrified_colossus_fields windcarved_needles", "redsand",
           "The roofs are where the ground is now.", theme="treasure", mobs=("husk", 6), deep=0)
def buried_sandstone_city(b):
    b.founded = False
    b.box(-24, -11, -24, 24, -11, 24, "floor"), b.box(-24, -10, -24, 24, -1, 24, {"red_sandstone": 4, "red_sand": 2}), b.box(-24, 0, -24, 24, 0, 24, "red_sand")
    for x in (-16, 0, 16):
        for y in range(-10, -1):
            b.box(x - 2, y, -22, x + 2, y, 22, AIR), b.box(-22, y, x - 2, 22, y, x + 2, AIR)
    for index, (x, z) in enumerate([(x, z) for x in (-8, 8) for z in (-8, 8)]):
        b.room(x - 5, z - 5, x + 5, z + 5, -11, 7, ceiling="wall"), b.door(x, -10, z + (5 if z < 0 else -5), 3, 4, "x"), b.door(x + (5 if x < 0 else -5), -10, z, 3, 4, "z")
        furnish(b, ("library", "treasury", "crypt", "store")[index], x - 4, z - 4, x + 4, z + 4, -10), b.chest(x, -10, z - 4 if z < 0 else z + 4, "south" if z < 0 else "north")
    for x in (-16, 16):
        b.lamps((x, -10, 0), (x, -10, 16), (x, -10, -16))
    b.flight(0, -10, 10, "south", 11, 3), b.box(-3, 1, 20, 3, 4, 24, AIR), b.dome(-16, 0, -16, 4), b.dome(16, 0, -16, 4), b.dome(-16, 0, 16, 3)
    b.tower(17, 17, 3, 12, y=-10, roof="dome", door=None), b.spawner(0, -10, -16, "husk"), b.altar(0, -10, 0, "relic")


@structure("Canyon Colossus Gate", "epic", "redstone_badlands obsidian_divide ancient_impact_basin", "redsand",
           "Two guards. Neither of them looks at the other.", theme="war")
def canyon_colossus_gate(b):
    b.box(-20, 0, -6, 20, 0, 6, "floor"), b.box(-9, 1, -3, 9, 22, 3, "wall"), b.arch(0, -3, 9, 14, 1, "x", "trim", 7), b.box(-10, 23, -4, 10, 25, 4, "trim")
    for x, z in b.edge(-10, -4, 10, 4):
        b.set(x, 26, z, "red_sandstone_wall" if x % 2 else "trim")
    colossus(b, 30, x=-15, z=2), colossus(b, 30, x=15, z=2)
    b.chest(0, 26, 0, "south"), b.chest(-6, 1, -5, "north"), b.ladder(8, 1, 26, -4, "north"), b.box(8, 1, -3, 8, 25, -3, "wall"), b.set(8, 26, -4, AIR), b.altar(0, 1, 0, "relic")


@structure("Frozen Expedition Camp", "common", "glacierfall_basin glassfrost_summit frostfang_expanse skybreaker_range", "timber",
           "The last entry in the journal is only a number.", theme="camp", mobs=("stray", 3))
def frozen_expedition_camp(b):
    plaza(b, 11, {"snow_block": 5, "packed_ice": 1}, "snow_block", 5)
    tent(b, -5, -4, "x", "orange"), tent(b, 5, -5, "z", "orange"), tent(b, 5, 5, "x", "white"), fire(b, 0, 0, soul=True)
    cart(b, -6, 5, "spruce_log"), b.chest(-5, 1, -4, "south"), b.chest(5, 1, 5, "south", kind="barrel"), b.lamps((0, 1, 7), (0, 1, -8), high=2)
    b.scatter(-9, -9, 9, 9, 1, "snow[layers=2]", 0.35)


@structure("Glacierheart Vault", "epic", "glacierfall_basin glassfrost_summit", "ice",
           "What is kept cold does not age.", theme="treasure", mobs=("stray", 5), boss="glacierheart_keeper")
def glacierheart_vault(b):
    crypt(b, 1, -12, 5)
    for pos in [pos for pos in b.blocks if pos[2] < -13]:
        del b.blocks[pos]
    b.room(-13, -40, 13, -13, -12, 12, ceiling="wall"), b.box(-1, -11, -13, 1, -8, -12, AIR)
    for x in (-8, 8):
        for z in (-34, -26, -18):
            b.box(x - 1, -11, z - 1, x + 1, 0, z + 1, "pillar"), b.set(x + (2 if x < 0 else -2), -6, z, "light")
    b.ball(0, -5, -30, 3.4, "blue_ice", 1.5), b.disc(0, -30, 6, -12, "accent")
    b.altar(0, -11, -22, "altar"), b.mark("boss", 0, -11, -26), b.chest(5, -11, -38, "south"), b.chest(-5, -11, -38, "south"), b.chest(11, -11, -26, "west")
    for x in (-3, 3):
        b.box(x, 1, 1, x, 6, 1, "blue_ice"), b.set(x, 7, 1, "light")
    b.box(-3, 7, 1, 3, 7, 1, "packed_ice")
