"""The 30 structures of the Nether catalog."""

import math

from .architecture import AIR, AROUND
from .buildings import *
from .catalog import register

structure = register("nether")
ASH = "ashen_titan_fields withered_bone_wastes"
FIRE = "infernal_crown_caldera magma_ocean_shelves"
ALL = f"{ASH} {FIRE} soulfire_chasm blackglass_inferno_peaks crimson_spirelands warped_sky_bridges"


@structure("Ashen Watchfort", "common", f"{ASH} blackglass_inferno_peaks", "basalt", "Ash settles on the shoulders of guards who are not there.", theme="war",
           mobs=("wither_skeleton", 2))
def ashen_watchfort(b):
    walls(b, 11, 6, 2, 5)
    b.tower(0, -3, 4, 18, square=True, roof="flat"), b.lamps((-7, 1, 5), (7, 1, 5))
    b.chest(1, 7, -5, "south"), b.chest(-8, 1, -8, "east"), b.ruin(0.2, 6, "blackstone")


@structure("Infernal Warcamp", "rare", f"crimson_spirelands magma_ocean_shelves {ASH}", "crimson", "The drums stop when you arrive.", theme="war", boss="infernal_warlord",
           mobs=("piglin", 5))
def infernal_warcamp(b):
    plaza(b, 19, {"soul_soil": 3, "netherrack": 5, "blackstone": 2}, "blackstone", 7)
    for x, z in b.rim(0, 0, 19):
        if not (abs(x) < 4 and z > 0) and (x + z) % 2 == 0:
            b.box(x, 1, z, x, b.pick.randint(3, 6), z, "crimson_stem")
    for index in range(6):
        angle = index * math.tau / 6 + 0.5
        tent(b, round(math.cos(angle) * 12), round(math.sin(angle) * 12), "x" if index % 2 else "z", "red" if index % 2 else "black")
    fire(b, 0, 0, soul=True), b.ring(0, 0, 5, 0, 0, "polished_blackstone_bricks")
    for x in (-6, 6):
        b.box(x, 1, -14, x, 8, -14, "crimson_stem"), b.box(x - 1, 7, -14, x + 1, 7, -14, "crimson_slab"), b.set(x, 6, -14, "wither_skeleton_skull")
    house(b, 0, -14, 4, 3, 5, "x", kind="throne"), b.altar(0, 1, -7, "altar"), b.mark("boss", 0, 1, 5)
    b.chest(3, 1, -15, "west"), b.chest(-3, 1, -15, "east"), b.chest(9, 1, 7, "west", kind="barrel")


@structure("Piglin Emperor's Court", "legendary", "crimson_spirelands magma_ocean_shelves infernal_crown_caldera", "rednether", "Bow, or bring gold.", theme="treasure",
           mobs=("piglin_brute", 2), boss="piglin_emperor")
def piglin_emperors_court(b):
    palace(b, 15, 13)
    for x in (-10, 10):
        for z in (-10, 0, 10):
            b.box(x, 1, z, x, 12, z, "gold_block" if z == 0 else "gilded_blackstone")
    b.box(-3, 0, -13, 3, 0, 15, "gilded_blackstone"), b.altar(0, 1, 7, "altar"), b.mark("boss", 0, 1, -3)
    furnish(b, "treasury", -13, -13, -6, -9), furnish(b, "treasury", 6, -13, 13, -9)
    for x, facing in ((-12, "east"), (12, "west"), (-24, "east"), (24, "west")):
        b.chest(x, 1, -4, facing)
    path(b, 0, 16, 0, 26, "floor", 2), b.lamps((-4, 1, 22), (4, 1, 22), (-4, 1, 27), (4, 1, 27))


@structure("Crimson Bastion", "epic", "crimson_spirelands", "rednether", "Roots grow through its walls, and it grows through them.", theme="war", mobs=("piglin", 5))
def crimson_bastion(b):
    walls(b, 21, 10, 4, 8)
    for x in (-10, 10):
        keep(b, x, -9, 6, 20, 6, "flat")
    bridge_y = 13
    b.box(-4, bridge_y, -11, 4, bridge_y, -7, "floor")
    for x in (-4, 4):
        b.box(x, bridge_y + 1, -9, x, bridge_y + 3, -9, AIR)
    for x, z in ((-9, 9), (9, 9)):
        b.box(x, 0, z, x, 14, z, "crimson_stem"), b.ball(x, 14, z, 4, {"nether_wart_block": 9, "shroomlight": 1}, 0.6, low=-1)
    b.chest(10, 1, -13, "south"), b.chest(-10, 7, -13, "south"), b.chest(10, 13, -13, "south"), b.altar(0, 1, 5, "relic")
    b.ruin(0.1, 10, "nether_wart_block")


@structure("Warped Grove Sanctuary", "uncommon", "warped_sky_bridges", "warped", "Endermen look at the ground here.", theme="nature", mobs=("enderman", 2))
def warped_grove_sanctuary(b):
    plaza(b, 12, {"warped_nylium": 5, "warped_wart_block": 1}, "warped_stem")
    for index in range(7):
        angle = index * math.tau / 7
        x, z, high = math.cos(angle) * 10, math.sin(angle) * 10, 9 + index % 3 * 2
        b.box(x, 0, z, x, high, z, "warped_stem"), b.ball(x, high, z, 3, {"warped_wart_block": 9, "shroomlight": 1}, 0.7, low=-1)
        b.line((x, high - 2, z), (0, 12, 0), "warped_hyphae")
    b.ball(0, 13, 0, 3, "shroomlight", 0.6), b.altar(0, 1, 0, "relic"), b.chest(4, 1, -4, "south"), b.scatter(-10, -10, 10, 10, 1, "warped_roots", 0.2)


@structure("Soulfire Cathedral", "legendary", "soulfire_chasm", "soul", "Every candle is somebody.", theme="faith", boss="soulflame_hierophant", mobs=("skeleton", 4))
def soulfire_cathedral(b):
    cathedral(b, 8, 46, 18)
    for z in range(-16, 18, 7):
        for x in (-6, 6):
            b.set(x, 1, z, "soul_soil"), b.set(x, 2, z, "soul_fire")
    b.box(-1, 0, -20, 1, 0, 22, "soul_soil"), b.altar(0, 1, -21, "altar"), b.mark("boss", 0, 1, -8)
    b.chest(5, 1, -23, "west"), b.chest(-5, 1, -23, "east"), b.chest(10, 1, 0, "west"), b.chest(-10, 1, 8, "east")


@structure("Bonefire Colosseum", "epic", f"withered_bone_wastes soulfire_chasm", "bone", "The last champion is still in the ring.", theme="war", boss="bonefire_champion")
def bonefire_colosseum(b):
    arena(b, 15, 5)
    for index in range(4):
        angle = math.pi / 4 + index * math.pi / 2
        x, z = math.cos(angle) * 11, math.sin(angle) * 11
        b.box(x, 0, z, x, 0, z, "soul_soil"), b.box(x - 1, 1, z - 1, x + 1, 1, z + 1, "bone_block"), b.set(x, 1, z, "soul_soil"), b.set(x, 2, z, "soul_fire")
    b.altar(0, 1, 0, "altar"), b.mark("boss", 0, 1, -6)
    for x in (-8, 8):
        b.room(x - 3, -28, x + 3, -20, 0, 4, ceiling="wall"), b.door(x, 1, -28, 1, 3, "x"), b.chest(x, 1, -22, "north")


@structure("Wither Reliquary", "epic", f"soulfire_chasm withered_bone_wastes blackglass_inferno_peaks", "soul", "Three skulls. One is missing.", theme="treasure",
           mobs=("wither_skeleton", 4), boss="reliquary_wither")
def wither_reliquary(b):
    b.room(-11, -11, 11, 11, 0, 11, ceiling="wall"), b.pyramid_roof(-11, -11, 11, 11, 13)
    b.arch(0, 11, 5, 7, 1, "x", "trim")
    for x in (-7, 7):
        for z in (-7, 0, 7):
            b.column(x, z, 1, 11)
    b.box(-2, 1, -8, 2, 1, -8, "soul_sand"), b.box(-1, 2, -8, 1, 2, -8, "soul_sand"), b.box(0, 1, -8, 0, 2, -8, "soul_sand")
    b.set(-1, 3, -8, "wither_skeleton_skull"), b.set(1, 3, -8, "wither_skeleton_skull")
    b.altar(0, 1, 0, "altar"), b.mark("boss", 0, 1, -4), b.chest(9, 1, -9, "west"), b.chest(-9, 1, -9, "east"), b.chest(9, 1, 5, "west"), b.spawner(-9, 1, 5, "wither_skeleton")


@structure("Ancient Blaze Foundry", "rare", f"{FIRE} blackglass_inferno_peaks", "ember", "The bellows are breathing.", theme="mine", mobs=("blaze", 3))
def ancient_blaze_foundry(b):
    forge(b, 13, 9, 10, chimneys=3)
    for x in (-9, 9):
        b.cylinder(x, 4, 2, 1, 4, "blast_furnace[facing=south]"), b.box(x, 4, 4, x, 4, 4, "lava"), b.set(x, 5, 4, AIR)
    b.spawner(0, 1, 5, "blaze"), b.chest(11, 1, 7, "west"), b.chest(-11, 1, 7, "east")


@structure("Magma King's Forge", "legendary", FIRE, "ember", "Light the forge, and he comes to see who did.", theme="mine", boss="magma_king")
def magma_kings_forge(b):
    b.cylinder(0, 0, 19, 0, 0, "floor"), b.ring(0, 0, 19, 1, 11, "wall", 2)
    for up in range(1, 12):
        b.disc(0, 0, 17, up, AIR)
    b.ring(0, 0, 15, 0, 0, "lava", 2), b.ring(0, 0, 15, -1, -1, "wall", 2)
    for dx, dz, _ in AROUND:
        b.box(dx * 12 - abs(dz) * 2, 0, dz * 12 - abs(dx) * 2, dx * 17 + abs(dz) * 2, 0, dz * 17 + abs(dx) * 2, "floor")
        b.arch(dx * 18, dz * 18, 5, 7, 1, "x" if dz else "z", "trim", 3)
    for index in range(8):
        angle = math.pi / 8 + index * math.pi / 4
        x, z = math.cos(angle) * 18, math.sin(angle) * 18
        b.box(x - 1, 0, z - 1, x + 1, 19, z + 1, "wall"), b.set(x, 20, z, "campfire"), b.box(x, 17, z, x, 19, z, "magma_block")
    b.box(-3, 1, -8, 3, 2, -5, "trim"), b.box(-2, 3, -7, 2, 3, -6, "accent"), b.set(0, 4, -6, "anvil[facing=east]")
    b.altar(0, 1, 6, "altar"), b.mark("boss", 0, 1, 0), b.chest(6, 1, -9, "south"), b.chest(-6, 1, -9, "south"), b.chest(0, 1, -10, "south")


@structure("Obsidian Chain Fortress", "epic", "blackglass_inferno_peaks infernal_crown_caldera", "voidglass", "It is chained to the ground, so that it cannot leave.", theme="war",
           mobs=("wither_skeleton", 4), place="sky")
def obsidian_chain_fortress(b):
    b.cylinder(0, 0, 14, -2, 0, "wall"), b.ring(0, 0, 14, 1, 6, "wall", 2)
    for up in range(1, 9):
        b.disc(0, 0, 12, up, AIR)
    keep(b, 0, 0, 5, 18, 6, "cone")
    for index in range(4):
        angle = math.pi / 4 + index * math.pi / 2
        x, z = math.cos(angle), math.sin(angle)
        b.tower(round(x * 14), round(z * 14), 3, 14, roof="cone", door=None, stairs=False)
        b.line((x * 14, -2, z * 14), (x * 26, -30, z * 26), "obsidian", 1.2)
    b.arch(0, 12, 3, 4, 1, "x", "trim", 3), b.cone(0, 0, 13, -14, 12, "wall")
    for step in range(12):
        b.disc(0, 0, 2 + step, -14 + step, "wall")
    b.chest(3, 1, -3, "west"), b.chest(-3, 7, -3, "east"), b.chest(3, 13, 3, "west"), b.altar(0, 1, 9, "relic")
    b.founded = False


@structure("Lavafall Citadel", "epic", f"{FIRE} blackglass_inferno_peaks", "basalt", "The curtains are liquid.", theme="war", mobs=("magma_cube", 4))
def lavafall_citadel(b):
    walls(b, 19, 9, 4, 8)
    keep(b, 0, -5, 8, 26, 7, "flat")
    for x in (-5, 5):
        # Only the source at the top and the one in the ground are full. What falls between them does not spread.
        b.box(x - 1, 27, 4, x + 1, 27, 5, "wall"), b.set(x, 27, 4, "lava"), b.box(x, 1, 4, x, 26, 4, "lava[level=8]"), b.box(x - 1, 0, 3, x + 1, 0, 6, "wall"), b.box(x, -1, 4, x, 0, 4, "lava"), b.box(x, -2, 4, x, -2, 4, "wall")
    b.chest(6, 1, -11, "south"), b.chest(-6, 8, -11, "south"), b.chest(6, 15, -11, "south"), b.chest(0, 22, -11, "south"), b.altar(0, 1, 11, "relic")


@structure("Infernal Observatory", "rare", f"blackglass_inferno_peaks {ASH} infernal_crown_caldera", "black", "There are no stars in the Nether. They were watching something else.", theme="lore")
def infernal_observatory(b):
    observatory(b, 8, 16)
    for index in range(6):
        angle = index * math.tau / 6
        x, z = math.cos(angle) * 13, math.sin(angle) * 13
        b.box(x, 0, z, x, 3 + index, z, "pillar"), b.set(x, 4 + index, z, "light")
    b.chest(-4, 1, -4, "south"), b.chest(4, 17, 2, "west"), b.chest(0, 7, -5, "south")


@structure("Nether Rail Terminus", "uncommon", f"{ASH} magma_ocean_shelves crimson_spirelands", "nether", "Next departure: never.", theme="mine")
def nether_rail_terminus(b):
    b.box(-22, 0, -7, 22, 0, 7, "floor")
    for z in (-3, 3):
        b.box(-22, 0, z, 22, 0, z, "polished_blackstone")
        for x in range(-22, 23):
            b.set(x, 1, z, "powered_rail[shape=east_west]" if x % 6 == 0 else "rail[shape=east_west]")
    b.room(-9, -11, 9, 11, 0, 9, windows=4), b.dome(0, 10, 0, 8), b.box(-9, 10, -11, 9, 10, 11, "floor"), b.disc(0, 0, 6, 10, AIR)
    for side in (-9, 9):
        for z in (-3, 3):
            b.box(side, 1, z - 1, side, 4, z + 1, AIR)
    for z in (-3, 3):
        for x in range(-8, 9):
            b.set(x, 0, z, "polished_blackstone"), b.set(x, 1, z, "rail[shape=east_west]")
    b.chest(7, 1, -9, "west"), b.chest(-7, 1, 9, "east", kind="barrel"), b.lamps((-15, 1, 0), (15, 1, 0)), cart(b, 6, 8, "nether_wart_block"), b.arch(0, 11, 3, 5, 1, "x", "trim")
    b.ruin(0.12, 6)


@structure("Lost Expedition Station", "common", ALL, "timber", "They drew the way back on the floor. It ends at the wall.", theme="camp")
def lost_expedition_station(b):
    plaza(b, 9, {"cobblestone": 4, "netherrack": 3, "gravel": 2}, "cobblestone", 5)
    house(b, 0, -3, 4, 3, 4, "x", kind="barracks", name="cobblestone"), tent(b, -5, 4, "x", "light_gray"), fire(b, 3, 4)
    portal_x = 6
    b.box(portal_x, 1, -7, portal_x + 1, 4, -7, "obsidian"), b.set(portal_x + 1, 5, -7, "crying_obsidian")
    b.chest(3, 1, -5, "west"), b.chest(-5, 1, 4, "east", kind="barrel"), b.ruin(0.18, 3)


@structure("Ghast Nest Complex", "rare", f"{ASH} soulfire_chasm infernal_crown_caldera", "bone", "Something white and wet hangs between the ribs.", theme="treasure", mobs=("ghast", 1), deep=3)
def ghast_nest_complex(b):
    for index in range(5):
        angle = index * math.tau / 5
        x, z = math.cos(angle) * 11, math.sin(angle) * 11
        b.line((x, 0, z), (x * 0.5, 15, z * 0.5), "bone_block", 1.2), b.line((x * 0.5, 15, z * 0.5), (0, 19, 0), "bone_block", 0.9)
    b.ball(0, 15, 0, 5, {"white_wool": 5, "bone_block": 2, "cobweb": 1}, 0.8, hollow=1.4), b.disc(0, 0, 12, 0, {"soul_sand": 4, "soul_soil": 3, "bone_block": 1})
    for _ in range(60):
        angle, far = b.pick.uniform(0, math.tau), b.pick.uniform(2, 5)
        for down in range(b.pick.randint(2, 7)):
            b.fill(math.cos(angle) * far, 12 - down, math.sin(angle) * far, "iron_chain[axis=y]" if down < 3 else AIR)
    for x, z in ((3, 2), (-3, 1), (0, -4)):
        b.ball(x, 2, z, 1.6, "white_wool", 1.2)
    b.chest(0, 1, 0, "south"), b.chest(6, 1, -5, "west")


@structure("Hoglin Hunting Grounds", "common", "crimson_spirelands", "crimson", "The tracks go in. Only the wide ones come out.", theme="camp", mobs=("hoglin", 3))
def hoglin_hunting_grounds(b):
    plaza(b, 15, {"crimson_nylium": 6, "netherrack": 2}, "crimson_stem", 5)
    for x, z in b.edge(-7, -7, 7, 7):
        b.set(x, 1, z, "crimson_fence")
        if (x + z) % 7 == 0:
            b.box(x, 1, z, x, 3, z, "crimson_stem")
    b.box(-1, 1, 7, 1, 2, 7, AIR), b.scatter(-6, -6, 6, 6, 1, "bone_block", 0.05)
    for x, z in ((-11, 0), (11, 2)):
        b.box(x - 1, 1, z - 1, x - 1, 7, z - 1, "crimson_stem"), b.box(x + 1, 1, z + 1, x + 1, 7, z + 1, "crimson_stem"), b.box(x - 2, 7, z - 2, x + 2, 7, z + 2, "crimson_planks")
        b.box(x, 1, z, x, 7, z, "scaffolding"), b.chest(x - 2, 8, z, "south", kind="barrel")
    b.chest(0, 1, 0, "south"), b.lamps((-9, 1, 9), (9, 1, 9))


@structure("Basalt Titan Grave", "rare", ASH, "basalt", "They covered it with a mountain, and it was not enough.", theme="treasure", mobs=("wither_skeleton", 3))
def basalt_titan_grave(b):
    b.box(-9, 0, -20, 9, 2, 20, "wall"), b.box(-7, 3, -18, 7, 4, 18, {"smooth_basalt": 4, "polished_basalt": 2})
    # The figure that lies on the lid.
    b.box(-3, 5, -6, 3, 7, 6, "wall"), b.ball(0, 6, -11, 3.6, "wall"), b.box(-2, 5, 7, -1, 6, 16, "wall"), b.box(1, 5, 7, 2, 6, 16, "wall")
    b.box(-1, 8, -6, 1, 8, 10, "trim"), b.box(-4, 8, -4, 4, 8, -3, "trim")
    b.box(-4, 0, -10, 4, 3, 10, AIR), b.box(-4, -1, -10, 4, -1, 10, "floor"), b.box(-4, 4, -10, 4, 4, 10, "wall"), b.box(-1, 0, 10, 1, 2, 21, AIR)
    for z in (-7, 0, 7):
        b.set(-3, 1, z, "light"), b.set(3, 1, z, "light")
    b.chest(0, 0, -9, "south"), b.chest(3, 0, -9, "west"), b.spawner(0, 0, 0, "wither_skeleton")
    for x in (-12, 12):
        for z in (-16, 0, 16):
            b.cone(x, z, 2, 0, 9 + abs(z) // 4, "wall", False)


@structure("Fossilized Dragon Shrine", "epic", "withered_bone_wastes blackglass_inferno_peaks", "bone", "The bones are warm.", theme="faith", mobs=("skeleton", 4))
def fossilized_dragon_shrine(b):
    skeleton(b, 24, 14, True)
    b.box(-8, 0, -5, 8, 0, 5, "floor")
    for x in (-7, 7):
        for z in (-4, 4):
            b.column(x, z, 1, 6), b.set(x, 7, z, "light")
    b.altar(0, 1, 0, "relic"), b.chest(3, 1, -4, "south"), b.chest(-3, 1, 4, "north"), b.chest(30, 1, 0, "west")


@structure("Bloodroot Temple", "rare", "crimson_spirelands", "crimson", "It drinks.", theme="faith", mobs=("zombified_piglin", 4))
def bloodroot_temple(b):
    high = stepped(b, 14, 4, 3, True, "temple")
    for index in range(7):
        angle = index * math.tau / 7 + 0.2
        x, z = math.cos(angle), math.sin(angle)
        b.line((x * 18, 0, z * 18), (x * 9, high + 1, z * 9), "crimson_hyphae", 1.1), b.line((x * 9, high + 1, z * 9), (0, high + 9, 0), "crimson_hyphae")
    b.altar(0, 1, -1, "relic"), b.chest(3, 1, -4, "south"), b.chest(-3, 1, -4, "south"), b.chest(3, high, 0, "west")


@structure("Cinder Crypt", "common", f"{ASH} {FIRE} blackglass_inferno_peaks", "nether", "Do not blow. They are only resting.", theme="treasure", mobs=("wither_skeleton", 2), deep=3)
def cinder_crypt(b):
    places = crypt(b, 3, -7, 5)
    b.box(-3, 0, 1, 3, 0, 4, "floor"), b.box(-3, 1, 1, -3, 4, 1, "pillar"), b.box(3, 1, 1, 3, 4, 1, "pillar"), b.box(-3, 5, 0, 3, 5, 2, "trim")
    x, y, z = places[2]
    b.chest(3, y, z, "west"), b.chest(-3, y, z, "east"), b.spawner(*places[1], "wither_skeleton")


@structure("Ashen Library", "rare", ASH, "soul", "The books do not burn. They have tried.", theme="lore")
def ashen_library(b):
    b.room(-14, -10, 14, 10, 0, 11, windows=4), b.gable(-14, -10, 14, 10, 12, "x"), b.arch(0, 10, 5, 7, 1, "x", "trim")
    b.box(-13, 6, -9, 13, 6, -5, "floor"), b.box(-13, 6, 5, 13, 6, 9, "floor")
    furnish(b, "library", -13, -9, 13, 9), furnish(b, "library", -13, -9, 13, -5, 7), b.box(-2, 1, -4, 2, 3, 4, AIR)
    b.box(10, 6, -9, 13, 6, 9, "floor"), b.box(9, 1, 0, 9, 6, 0, "scaffolding"), b.box(10, 7, -5, 12, 9, 9, AIR)
    b.chest(12, 7, -8, "west"), b.chest(-12, 7, 8, "east"), b.chest(4, 1, -9, "south"), b.scatter(-13, -9, 13, 9, 1, "light_gray_carpet", 0.1)


@structure("Soul Archive", "uncommon", "soulfire_chasm warped_sky_bridges", "soul", "Names are filed under what they regretted.", theme="lore", mobs=("skeleton", 3))
def soul_archive(b):
    b.tower(0, 0, 8, 20, floor=6, roof="cone")
    for level in (0, 6, 12):
        for index in range(12):
            angle = index * math.tau / 12 + 0.13
            x, z = math.cos(angle) * 6.6, math.sin(angle) * 6.6
            if not (z > 5 and level == 0):
                b.box(x, level + 1, z, x, level + 3, z, "bookshelf"), b.fill(x, level + 4, z, "soul_lantern" if index % 3 == 0 else AIR)
    b.chest(3, 7, 3, "north"), b.chest(-4, 13, 0, "east")


@structure("Ember Vault", "epic", f"{FIRE} blackglass_inferno_peaks", "ember", "Hot metal, cold patience.", theme="treasure", mobs=("blaze", 3), boss="ember_warden")
def ember_vault(b):
    b.box(-14, 0, -14, 14, 0, 14, "floor"), b.box(-14, 1, -14, 14, 10, 14, "wall"), b.box(-11, 1, -11, 11, 9, 11, AIR), b.box(-8, 1, -8, 8, 9, 8, "wall"), b.box(-6, 1, -6, 6, 8, 6, AIR)
    b.arch(0, 12, 3, 4, 1, "x", "trim", 3), b.arch(0, -8, 3, 4, 1, "x", "trim", 3)
    for x, z in b.edge(-10, -10, 10, 10):
        if (x + z) % 5 == 0 and abs(z - 10) > 1:
            b.set(x, 0, z, "magma_block")
    for x, z in b.edge(-14, -14, 14, 14):
        b.set(x, 11, z, "trim" if (x + z) % 2 else AIR)
    furnish(b, "treasury", -5, -5, 5, 5), b.altar(0, 1, 0, "altar"), b.mark("boss", 0, 1, 10)
    b.chest(5, 1, 5, "west"), b.chest(-5, 1, 5, "east"), b.chest(5, 1, -5, "west")


@structure("Magma Reservoir", "uncommon", f"{FIRE} blackglass_inferno_peaks ashen_titan_fields", "basalt", "Someone saved it for later.", theme="mine", mobs=("magma_cube", 3))
def magma_reservoir(b):
    for x in (-10, 10):
        b.ring(x, 0, 8, 0, 8, "wall", 1.6), b.disc(x, 0, 7, 0, "floor")
        for level in range(1, 6):
            b.disc(x, 0, 6.4, level, "lava")
        for level in range(6, 9):
            b.disc(x, 0, 6.4, level, AIR)
        for px, pz in b.rim(x, 0, 8)[::4]:
            b.box(px, 9, pz, px, 10, pz, "pillar")
    b.box(-3, 0, -5, 3, 0, 5, "floor"), b.room(-3, -5, 3, 5, 8, 4, ceiling="wall"), b.box(-3, 1, -5, 3, 7, -5, "wall"), b.box(-3, 1, 5, 3, 7, 5, "wall")
    b.box(0, 1, 0, 0, 8, 0, "scaffolding"), b.door(-3, 9, 0, 1, 2, "z"), b.door(3, 9, 0, 1, 2, "z"), b.door(0, 1, 5, 1, 3, "x")
    b.chest(2, 9, -4, "south"), b.chest(2, 1, 0, "west"), b.box(-4, 4, 2, 4, 4, 2, "waxed_copper_block")


@structure("Furnace Cathedral", "epic", f"{FIRE} ashen_titan_fields", "ember", "Its hymn is one long exhale.", theme="faith", mobs=("blaze", 4), boss="furnace_hierarch")
def furnace_cathedral(b):
    cathedral(b, 7, 40, 16, furniture=None)
    for z in range(-14, 15, 7):
        for x in (-9, 9):
            b.box(x, 1, z, x, 3, z, "blast_furnace[facing=south]"), b.box(x, 4, z, x, 24, z, "polished_basalt"), b.set(x, 25, z, "campfire")
    b.box(-2, 0, -17, -1, 0, 16, "magma_block"), b.box(1, 0, -17, 2, 0, 16, "magma_block"), b.altar(0, 1, -18, "altar"), b.mark("boss", 0, 1, -6)
    b.ball(0, 11, -20, 3, {"shroomlight": 2, "magma_block": 2}), b.chest(4, 1, -19, "west"), b.chest(-4, 1, -19, "east"), b.chest(0, 1, 15, "north")


@structure("Broken Portal Nexus", "uncommon", ALL, "black", "Seven doors. None of them leads home.", theme="treasure")
def broken_portal_nexus(b):
    plaza(b, 16)
    portal(b, 5, 13, fill="purple_stained_glass", broken=0.35)
    for index in range(6):
        angle = math.pi / 6 + index * math.tau / 6
        x, z = round(math.cos(angle) * 12), round(math.sin(angle) * 12)
        high = 4 + index % 3
        b.box(x - 2, 0, z, x - 2, high, z, "obsidian"), b.box(x + 2, 0, z, x + 2, high - 1, z, "obsidian"), b.box(x - 2, high + 1, z, x + (index % 4) - 1, high + 1, z, "crying_obsidian")
    b.chest(3, 1, 4, "south"), b.chest(-3, 1, -4, "north"), b.altar(0, 1, 7, "relic")


@structure("Nether Prison Pits", "rare", f"soulfire_chasm {ASH} magma_ocean_shelves", "black", "The locks are on the inside.", theme="war", mobs=("piglin_brute", 1))
def nether_prison_pits(b):
    low = pit(b, 14, 15, 5)
    for level in (-5, -10):
        for index in range(8):
            angle = index * math.pi / 4 + 0.39
            far = 15 + level // 5 * 3
            x, z = round(math.cos(angle) * far), round(math.sin(angle) * far)
            b.box(x - 1, level, z - 1, x + 1, level + 2, z + 1, AIR), b.box(x - 1, level - 1, z - 1, x + 1, level - 1, z + 1, "floor")
            inner = math.cos(angle) * (far - 2), math.sin(angle) * (far - 2)
            b.box(round(inner[0]), level, round(inner[1]), round(inner[0]), level + 2, round(inner[1]), "iron_bars")
    b.box(0, low + 1, 0, 0, 4, 0, "iron_chain[axis=y]"), b.box(-15, 5, 0, 15, 5, 0, "polished_blackstone_bricks")
    for x in (-15, 15):
        b.box(x, 0, -1, x, 6, 1, "wall")
    b.ladder(5, low + 1, 0, 6, "north"), b.box(5, low, 7, 5, 0, 7, "wall")
    b.chest(3, low + 1, 2, "west"), b.chest(-3, low + 1, -2, "east"), b.spawner(0, low + 1, 3, "piglin_brute")


@structure("Crimson Throne Hall", "legendary", "crimson_spirelands infernal_crown_caldera", "rednether", "The guards fall first. That is the rule.", theme="treasure",
           boss="crimson_throne", mobs=("piglin", 4))
def crimson_throne_hall(b):
    b.room(-12, -28, 12, 20, 0, 17, windows=6), b.gable(-12, -28, 12, 20, 18, "z", steep=2)
    for z in range(-20, 17, 6):
        for x in (-7, 7):
            b.box(x - 1, 1, z, x + 1, 17, z, "pillar"), b.box(x, 1, z - 1, x, 17, z + 1, "pillar"), b.set(x, 7, z + 2, "light")
    b.arch(0, 20, 7, 10, 1, "x", "trim"), furnish(b, "throne", -6, -26, 6, 18), b.box(-1, 5, -27, 1, 13, -27, "gold_block"), b.disc_wall(0, 12, -28, 3, "red_stained_glass")
    b.altar(0, 1, 10, "altar"), b.mark("boss", 0, 1, -14), b.mark("guard", -5, 1, 0), b.mark("guard", 5, 1, 0)
    for x in (-10, 10):
        b.chest(x, 1, -26, "south"), b.tower(x * 1.2, 20, 3, 26, roof="cone", door=None, stairs=False)


@structure("The First Flame Sanctum", "mythic", "infernal_crown_caldera", "ember", "Before there was fire, there was the will to burn.", theme="treasure", boss="first_flame", mobs=("blaze", 4))
def the_first_flame_sanctum(b):
    for level, size in enumerate((26, 22, 18)):
        b.cylinder(0, 0, size, level * 2, level * 2 + 1, "wall"), b.ring(0, 0, size, level * 2 + 1, level * 2 + 1, "trim")
    for up in range(6, 30):
        b.disc(0, 0, 18, up, AIR)
    b.disc(0, 0, 18, 5, "floor"), b.ring(0, 0, 13, 5, 5, "magma_block", 1.4), b.ring(0, 0, 7, 5, 5, "accent")
    for index in range(8):
        angle = index * math.pi / 4
        x, z = math.cos(angle), math.sin(angle)
        b.line((x * 17, 5, z * 17), (x * 21, 20, z * 21), "wall", 1.9), b.line((x * 21, 20, z * 21), (x * 9, 33, z * 9), "wall", 1.5)
        b.set(x * 17, 7, z * 17, "light"), b.line((x * 9, 33, z * 9), (0, 35, 0), "trim", 0.9)
    b.ball(0, 27, 0, 4, {"shroomlight": 3, "magma_block": 2, "orange_stained_glass": 2}), b.box(0, 31, 0, 0, 35, 0, "iron_chain[axis=y]")
    for dx, dz, facing in AROUND:
        for step in range(6):
            for side in range(-2, 3):
                x, z = dx * (28 - step * 2) + abs(dz) * side, dz * (28 - step * 2) + abs(dx) * side
                b.box(x, 0, z, x - dx, step - 1, z - dz, "wall"), b.box(x, step, z, x - dx, step, z - dz, "floor"), b.box(x, step + 1, z, x - dx, step + 4, z - dz, AIR)
    b.altar(0, 6, 9, "altar"), b.mark("boss", 0, 6, 0), b.mark("entrance", 0, 6, 15)
    for index in range(4):
        angle = math.pi / 4 + index * math.pi / 2
        b.altar(round(math.cos(angle) * 11), 6, round(math.sin(angle) * 11), "seal", 0)
    for x in (-3, 0, 3):
        b.chest(x, 6, -14, "south")
