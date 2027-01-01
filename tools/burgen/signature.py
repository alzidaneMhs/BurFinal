"""The structures that belong to the ten signature biomes."""

import math

from .architecture import AIR, AROUND
from .buildings import *
from .catalog import register

structure = register("overworld")
sky = register("end")


# The Void Wastes

@structure("Rift Obelisk", "uncommon", "void_wastes", "black", "The crack in the stone is not a crack in the stone.", theme="void", boss="null_herald", weight=14)
def rift_obelisk(b):
    plaza(b, 8, {"polished_blackstone_bricks": 5, "cracked_polished_blackstone_bricks": 3, "gilded_blackstone": 1}, "obsidian", 20)
    for y in range(1, 20):
        size = 2 if y < 6 else 1
        for x in range(-size, size + 1):
            for z in range(-size, size + 1):
                corner = abs(x) == size and abs(z) == size
                if not (corner and y > 13):
                    crack = not corner and (x == 0 or z == 0) and (y % 5 in (2, 3) or y > 15)
                    b.set(x, y, z, "crying_obsidian" if crack else {"polished_blackstone_bricks": 5, "cracked_polished_blackstone_bricks": 2, "gilded_blackstone": 1})
    b.box(0, 20, 0, 0, 22, 0, "obsidian"), b.set(0, 23, 0, "end_rod[facing=up]")
    for (x, z), top in zip(((-5, -5), (5, -5), (-5, 5), (5, 5)), (8, 4, 5, 9)):
        b.box(x, 1, z, x, top, z, "polished_basalt[axis=y]")
        if top > 5:
            b.set(x, top + 1, z, "chiseled_polished_blackstone"), b.set(x, top + 2, z, "soul_lantern")
    b.altar(0, 1, 5, "altar", 0), b.mark("boss", 0, 1, 7), b.chest(0, 1, -4, "north")


@structure("Null Temple", "legendary", "void_wastes", "voidglass", "Inside, your shadow is the only thing that has a color.", theme="void", boss="hollow_sovereign", mobs=("enderman", 3))
def null_temple(b):
    b.box(-17, 0, -22, 17, 0, 22, "floor"), temple(b, 14, 19, 14, y=3, gap=4, inner=False, roof="flat")
    b.ball(0, 27, 0, 6, {"obsidian": 4, "crying_obsidian": 2}, 1.3), b.ball(0, 27, 0, 4, AIR, 1.3)
    for index in range(4):
        angle = math.pi / 4 + index * math.pi / 2
        b.line((math.cos(angle) * 12, 18, math.sin(angle) * 12), (math.cos(angle) * 3, 24, math.sin(angle) * 3), "obsidian", 1.1)
    b.box(-13, 4, -18, 13, 17, -18, "wall"), b.disc_wall(0, 11, -18, 4, "crying_obsidian"), b.ring(0, 0, 8, 3, 3, "crying_obsidian")
    for x in (-9, 9):
        for z in (-12, -4, 4, 12):
            b.box(x, 4, z, x, 16, z, "pillar"), b.set(x + (1 if x < 0 else -1), 8, z, "light")
    b.altar(0, 4, -12, "altar"), b.mark("boss", 0, 4, 0), b.mark("entrance", 0, 4, 14)
    b.chest(6, 4, -16, "south"), b.chest(-6, 4, -16, "south"), b.chest(11, 4, 0, "west"), b.chest(-11, 4, 0, "east")


@structure("Shattered Watchers' Tower", "rare", "void_wastes", "black", "All windows look inwards.", theme="void", mobs=("skeleton", 3))
def shattered_watchers_tower(b):
    b.tower(0, 0, 6, 32, floor=8, roof="flat")
    for index in range(7):
        angle = index * math.tau / 7
        x, z = math.cos(angle), math.sin(angle)
        b.ball(x * 10, 20 + index * 7 % 13, z * 10, 1.6, {"polished_blackstone_bricks": 3, "crying_obsidian": 1})
    floating = {pos: block for pos, block in b.blocks.items() if math.hypot(pos[0], pos[2]) > 7.6 and pos[1] > 3}
    b.chest(3, 9, 2, "north"), b.chest(-3, 17, -1, "east"), b.chest(2, 1, -3, "south")
    b.ruin(0.4, 14)
    b.blocks.update(floating)


@structure("Void Gate Ruins", "uncommon", "void_wastes", "voidglass", "It was closed from the other side.", theme="void")
def void_gate_ruins(b):
    plaza(b, 13, {"polished_blackstone_bricks": 4, "obsidian": 1, "blackstone": 2})
    round_gate(b, 9, 9, {"obsidian": 4, "crying_obsidian": 2, "polished_blackstone_bricks": 2}, None)
    b.ball(0, 9, 0, 3, "purple_stained_glass", hollow=1)
    for x in (-10, 10):
        for z in (-6, 6):
            b.column(x, z, 1, 6 + (x + z) % 5)
    b.altar(0, 1, 7, "relic"), b.chest(-6, 1, -5, "south"), b.chest(6, 1, -5, "south")
    b.ruin(0.22, 8)


# The Sunscar Caldera

@structure("Sunken Forge", "epic", "sunscar_caldera", "solar", "The metal here was never cold.", theme="fire", boss="solforged_colossus", mobs=("magma_cube", 4))
def sunken_forge(b):
    b.founded = False
    b.box(-17, -13, -17, 17, -1, 17, "wall"), b.box(-15, -12, -15, 15, -2, 15, AIR), b.box(-17, 0, -17, 17, 0, 17, {"basalt": 3, "blackstone": 3, "smooth_basalt": 2})
    b.disc(0, 0, 9, 0, AIR), b.disc(0, 0, 9, -1, AIR), b.ring(0, 0, 10, 0, 1, "trim")
    b.box(-15, -13, -15, 15, -13, 15, "floor"), b.ring(0, 0, 6, -13, -13, "lava", 1.4), b.ring(0, 0, 6, -14, -14, "wall", 1.6)
    for x in (-12, 12):
        for z in (-12, 0, 12):
            b.box(x - 1, -12, z - 1, x + 1, -2, z + 1, "pillar"), b.set(x + (2 if x < 0 else -2), -8, z, "light")
    colossus(b, 11, x=0, z=-12, y=-12), b.box(-2, -12, 3, 2, -12, 4, "smithing_table"), b.box(-6, -12, 12, -4, -10, 14, "blast_furnace[facing=north]")
    b.flight(-14, -12, 1, "south", 13, 3), b.box(-15, 1, 13, -13, 4, 17, AIR)
    b.altar(0, -12, 10, "altar"), b.mark("boss", 0, -12, 0)
    b.chest(13, -12, -14, "south"), b.chest(-13, -12, -14, "south"), b.chest(14, -12, 14, "north")


@structure("Solar Crucible", "legendary", "sunscar_caldera", "solar", "They tried to pour a second sun.", theme="fire", boss="dying_sun")
def solar_crucible(b):
    for level, size in enumerate((22, 19, 16)):
        b.cylinder(0, 0, size, level, level, "floor"), b.ring(0, 0, size, level, level, "trim")
        for up in range(1, 22):
            b.disc(0, 0, size, level + up, AIR)
    for index in range(8):
        angle = index * math.pi / 4
        x, z = math.cos(angle), math.sin(angle)
        b.line((x * 19, 1, z * 19), (x * 14, 18, z * 14), "wall", 1.5), b.set(x * 14, 20, z * 14, "light")
        b.line((x * 14, 18, z * 14), (x * 6, 22, z * 6), "trim", 1.0)
        b.line((x * 11, 2, z * 11), (x * 6, 2, z * 6), "gold_block")
    b.ring(0, 0, 6, 21, 23, "gold_block"), b.ball(0, 21, 0, 4, {"shroomlight": 3, "ochre_froglight": 3, "magma_block": 2})
    b.disc(0, 0, 5, 2, "lava"), b.ring(0, 0, 5, 2, 3, "trim"), b.disc(0, 0, 5, 1, "wall")
    b.altar(0, 3, 12, "altar"), b.mark("boss", 0, 4, 8), b.mark("entrance", 0, 3, 15)
    for dx, dz, facing in AROUND:
        for step in range(3):
            b.box(dx * (22 - step * 3) - abs(dz) * 2, step, dz * (22 - step * 3) - abs(dx) * 2, dx * (24 - step * 3) + abs(dz) * 2, step, dz * (24 - step * 3) + abs(dx) * 2, "floor")
    b.chest(-9, 3, -10, "south"), b.chest(9, 3, -10, "south"), b.chest(0, 3, -13, "south")


@structure("Ember Crown Fortress", "epic", "sunscar_caldera", "ember", "It was built on a crater, because no enemy would be so stupid.", theme="fire", mobs=("blaze", 4))
def ember_crown_fortress(b):
    walls(b, 22, 9, 4, 9, roof="cone")
    b.tower(0, -5, 8, 24, floor=8, roof="flat")
    for index in range(8):
        angle = index * math.pi / 4
        x, z = math.cos(angle) * 8, -5 + math.sin(angle) * 8
        b.line((x, 24, z), (x * 1.3, 33, -5 + math.sin(angle) * 10.4), {"gold_block": 1, "magma_block": 2, "polished_blackstone_bricks": 3}, 1.0)
    b.disc(0, -5, 4, 25, "magma_block"), b.set(0, 26, -5, "campfire")
    b.chest(4, 1, -9, "south"), b.chest(-4, 9, -9, "south"), b.chest(4, 17, -9, "south"), b.chest(-17, 1, 0, "east"), b.altar(0, 1, 11, "relic")


@structure("Caldera Sanctum", "epic", "sunscar_caldera", "basalt", "The mountain has a pulse, and this is where you can feel it.", theme="fire", boss="magma_tyrant")
def caldera_sanctum(b):
    b.dome(0, 0, 0, 19, "wall", 0.8, open_=True), b.disc(0, 0, 19, 0, "floor"), b.ring(0, 0, 14, 0, 0, "magma_block", 1.3), b.ring(0, 0, 8, 0, 0, "accent")
    for dx, dz, _ in AROUND:
        b.arch(dx * 18, dz * 18, 5, 7, 1, "x" if dz else "z", "trim", 4)
    for index in range(8):
        angle = math.pi / 8 + index * math.pi / 4
        x, z = math.cos(angle) * 12, math.sin(angle) * 12
        b.box(x, 1, z, x, 7, z, "pillar"), b.set(x, 8, z, "light")
    b.altar(0, 1, 0, "altar"), b.mark("boss", 0, 1, -7), b.chest(10, 1, -10, "west"), b.chest(-10, 1, -10, "east"), b.chest(10, 1, 10, "west")


# The Echoing Deep

@structure("Echo Monastery", "rare", "echoing_deep", "sculk", "They took a vow of silence. It kept them alive for eleven years.", theme="echo")
def echo_monastery(b):
    walls(b, 18, 6, 3, 4, roof="flat")
    cathedral(b, 5, 24, 9, spires=False, aisles=False)
    for x in (-12, 12):
        house(b, x, 6, 3, 5, 4, "z", "east" if x < 0 else "west", "barracks" if x < 0 else "library", name="dark_oak")
    b.altar(0, 1, -10, "relic"), b.chest(3, 1, -11, "west"), b.chest(-12, 1, 3, "south"), b.chest(12, 1, 10, "north")
    for x, z in ((-8, -12), (9, -4), (7, 13)):
        b.disc(x, z, 2, 0, "sculk"), b.set(x, 1, z, "sculk_sensor")
    b.ruin(0.18, 5, "sculk")


@structure("Sculkbound City", "legendary", "echoing_deep", "sculk", "The city did not fall. It fell asleep.", theme="echo", mobs=("silverfish", 3))
def sculkbound_city(b):
    b.box(-30, 0, -30, 30, 0, 30, {"deepslate_tiles": 4, "cobbled_deepslate": 3, "sculk": 3})
    for x in (-10, 10):
        path(b, x, -30, x, 30, "floor", 2)
    for index, (x, z) in enumerate(((-22, -20), (0, -22), (22, -20), (-22, 0), (22, 0), (-22, 21), (0, 22), (22, 21))):
        house(b, x, z, 5, 5, 6 + index % 3 * 2, "x" if index % 2 else "z", ("south", "south", "south", "east", "west", "north", "north", "north")[index],
              ("library", "chapel", "store", "barracks", "forge", "dining", None, "crypt")[index], roof=("flat", "hip")[index % 2])
        if index % 2 == 0:
            b.chest(x + 2, 1, z + 2, "west")
    b.box(-4, 1, -2, 4, 18, 2, "trim"), b.box(-3, 2, -2, 3, 15, 2, "reinforced_deepslate")
    b.box(-2, 3, -2, 2, 14, 2, AIR), b.altar(0, 1, 6, "relic")
    for x, z in ((-14, -10), (14, 10), (-13, 12), (13, -11)):
        b.disc(x, z, 2, 0, "sculk"), b.set(x, 1, z, "sculk_shrieker[can_summon=true]"), b.set(x + 1, 1, z + 1, "sculk_sensor")
    b.ruin(0.2, 7, "sculk"), b.scatter(-29, -29, 29, 29, 1, "sculk_sensor", 0.003)


@structure("Silent Bell Sanctum", "epic", "echoing_deep", "sculk", "Four bells. Ring them in the wrong order and something else rings back.", theme="echo", boss="resonant_matriarch")
def silent_bell_sanctum(b):
    b.cylinder(0, 0, 18, 0, 0, "floor"), b.ring(0, 0, 18, 1, 9, "wall", 1.6)
    for up in range(1, 14):
        b.disc(0, 0, 16.4, up, AIR)
    for dx, dz, _ in AROUND:
        b.arch(dx * 17, dz * 17, 5, 7, 1, "x" if dz else "z", "trim", 3)
    for index in range(4):
        angle = math.pi / 4 + index * math.pi / 2
        x, z = round(math.cos(angle) * 10), round(math.sin(angle) * 10)
        for side in (-2, 2):
            b.box(x + side, 1, z, x + side, 6 + index, z, "pillar")
        b.box(x - 2, 7 + index, z, x + 2, 7 + index, z, "trim"), b.altar(x, 1, z, "bell", 0), b.set(x, 6 + index, z, "bell[attachment=ceiling]")
        b.ring(x, z, 3, 0, 0, ("light_blue_concrete", "cyan_concrete", "blue_concrete", "white_concrete")[index])
    b.ring(0, 0, 4, 0, 0, "sculk"), b.altar(0, 1, 0, "altar"), b.mark("boss", 0, 1, 4)
    b.chest(5, 1, -13, "south"), b.chest(-5, 1, -13, "south"), b.chest(-13, 1, 3, "east")
    b.scatter(-14, -14, 14, 14, 1, "sculk_sensor", 0.01)


@structure("Buried Echo Vault", "epic", "echoing_deep", "sculk", "Listen to the wall. Now stop listening.", theme="echo", mobs=("silverfish", 3))
def buried_echo_vault(b):
    places = crypt(b, 3, -11, 6)
    b.box(-4, 0, 0, 4, 0, 6, "floor"), b.arch(0, 1, 3, 4, 1, "x", "trim", 2)
    for x, y, z in places:
        b.box(x - 1, y - 1, z, x + 1, y - 1, z, "sculk")
    x, y, z = places[-1]
    b.chest(x + 4, y, z, "west"), b.chest(x - 4, y, z, "east"), b.chest(x, y, z - 4, "south")
    b.set(places[1][0], y, places[1][2], "sculk_shrieker[can_summon=true]"), b.altar(x, y, z, "relic")


# The Frostfang Expanse

@structure("Frostbound Cathedral", "legendary", "frostfang_expanse", "frost", "The choir froze in the middle of the last note.", theme="frost", boss="winter_sovereign", mobs=("stray", 4))
def frostbound_cathedral(b):
    cathedral(b, 8, 48, 20)
    for index in range(12):
        side = -1 if index % 2 else 1
        z = -22 + index * 4
        b.line((side * 14, 0, z), (side * 16, 9 + index * 3 % 8, z + 2), {"blue_ice": 2, "packed_ice": 3}, 1.0)
    b.box(-1, 0, -20, 1, 0, 23, "blue_ice"), b.altar(0, 1, -21, "altar"), b.mark("boss", 0, 1, -8)
    b.chest(5, 1, -23, "west"), b.chest(-5, 1, -23, "east"), b.chest(10, 1, 2, "west"), b.chest(-10, 1, 10, "east")


@structure("Glacial Prison", "rare", "frostfang_expanse", "ice", "The ice kept them fresh for their trial.", theme="frost", mobs=("stray", 5))
def glacial_prison(b):
    prison(b, 20, 6, 5)
    b.tower(-9, 20, 4, 14, roof="flat"), b.tower(9, 20, 4, 14, roof="flat"), b.arch(0, 20, 3, 4, 1, "x", "trim")
    b.chest(0, 1, -18, "south"), b.chest(-9, 7, 22, "north"), b.chest(4, 1, 4, "west"), b.spawner(0, 1, -8, "stray")
    for x in (-3, 0, 3):
        b.line((x, 7, -15), (x, 4, -15), "packed_ice")


@structure("Frozen Skywatch", "uncommon", "frostfang_expanse", "frost", "The last watch was never relieved.", theme="frost")
def frozen_skywatch(b):
    observatory(b, 6, 20)
    for index in range(5):
        angle = index * math.tau / 5
        b.line((math.cos(angle) * 9, 0, math.sin(angle) * 9), (math.cos(angle) * 7, 12 + index * 2, math.sin(angle) * 7), {"packed_ice": 3, "blue_ice": 1}, 1.1)
    b.chest(3, 1, 3, "north"), b.chest(-3, 13, 1, "east"), b.chest(2, 21, -2, "south")


@structure("Winter King's Tomb", "epic", "frostfang_expanse", "ice", "He asked to be buried where nothing would ever wake him.", theme="frost", boss="winter_sovereign", mobs=("stray", 4), weight=6)
def winter_kings_tomb(b):
    stepped(b, 15, 4, 3, False, "none")
    b.founded = False
    b.box(-11, -14, -11, 11, -1, 11, "wall"), b.box(-9, -13, -9, 9, -2, 9, AIR), b.box(-9, -14, -9, 9, -14, 9, "floor"), b.ring(0, 0, 7, -14, -14, "accent")
    for x in (-7, 7):
        for z in (-7, 7):
            b.box(x - 1, -13, z - 1, x + 1, -2, z + 1, "pillar"), b.set(x, -8, z + (2 if z < 0 else -2), "light")
    b.box(-1, -13, -7, 1, -12, -4, "blue_ice"), b.box(-1, -11, -7, 1, -11, -4, "packed_ice")
    b.box(-2, 1, 9, 2, 4, 16, AIR), b.flight(6, -13, 4, "south", 13, 3), b.box(5, 0, 14, 7, 5, 18, AIR)
    b.altar(0, -13, 2, "altar"), b.mark("boss", 0, -13, -2), b.chest(4, -13, -8, "south"), b.chest(-4, -13, -8, "south"), b.chest(-8, -13, 3, "east")


# The Scarlet Tide

@structure("Drowned Armada", "epic", "scarlet_tide", "oak", "Eleven ships left the harbor. Eleven are here.", theme="sea", boss="drowned_admiral", place="water", mobs=("drowned", 5), deep=0)
def drowned_armada(b):
    b.founded = False
    ship(b, 19, 5, 3, "red", 0.45, y=-3)
    first, b.blocks, data, b.data = b.blocks, {}, b.data, {}
    ship(b, 13, 4, 2, "black", 0.9, y=-5, wood="dark_oak")
    second = {(x * -1 + 4, y, z - 17): block.replace("facing=east", "facing=WEST").replace("facing=west", "facing=east").replace("facing=WEST", "facing=west")
              for (x, y, z), block in b.blocks.items()}
    b.blocks = {}
    ship(b, 12, 4, 2, "white", 1.0, y=-6, wood="spruce")
    third = {(x - 6, y, z + 17): block for (x, y, z), block in b.blocks.items()}
    b.blocks, b.data = {**second, **third, **first}, data
    deck = max(y for (x, y, z), block in b.blocks.items() if (x, z) == (4, 2) and "planks" in block and y < 6)
    b.altar(6, deck + 1, 0, "altar", 0), b.mark("boss", 0, deck + 1, 0)
    b.chest(-12, deck + 1, 2, "east"), b.chest(-12, deck + 1, -2, "east", kind="barrel"), b.chest(11, deck + 1, 0, "west", kind="barrel")


@structure("Scarlet Observatory", "rare", "scarlet_tide", "scarlet", "The tides were measured here until they began to measure back.", theme="sea", place="sea", mobs=("drowned", 3))
def scarlet_observatory(b):
    b.wet = False
    observatory(b, 8, 17), b.ring(0, 0, 12, 0, 3, "wall")
    for index in range(6):
        angle = index * math.tau / 6
        b.box(math.cos(angle) * 12, 4, math.sin(angle) * 12, math.cos(angle) * 12, 8, math.sin(angle) * 12, "pillar"), b.set(math.cos(angle) * 12, 9, math.sin(angle) * 12, "light")
    b.box(-1, 1, 11, 1, 3, 13, AIR), b.chest(5, 1, -4, "west"), b.chest(-4, 13, -3, "east"), b.chest(0, 18, 5, "north")


@structure("Sunken Palace", "epic", "scarlet_tide", "prismarine", "The queen held court until the water reached her chin.", theme="sea", place="sea", mobs=("drowned", 5), boss="coral_abomination")
def sunken_palace(b):
    palace(b, 14, 11)
    b.altar(0, 1, 5, "altar"), b.mark("boss", 0, 1, -3)
    for index in range(16):
        angle = index * math.tau / 16
        far = 20 + index % 3 * 3
        x, z = round(math.cos(angle) * far), round(math.sin(angle) * far)
        b.set(x, 0, z, "prismarine"), b.set(x, 1, z, ("fire_coral_block", "tube_coral_block", "brain_coral_block")[index % 3]), b.set(x, 2, z, ("fire_coral_block", "horn_coral_block")[index % 2])
    b.chest(5, 1, -12, "south"), b.chest(-5, 1, -12, "south"), b.chest(21, 1, 0, "west"), b.chest(-21, 1, 0, "east"), b.ruin(0.14, 7, "fire_coral_block")


@structure("Broken Tide Citadel", "epic", "scarlet_tide", "scarlet", "The sea needed three hundred years to open the gate.", theme="sea", place="sea", mobs=("drowned", 5))
def broken_tide_citadel(b):
    walls(b, 21, 12, 5, 9, roof="flat"), keep(b, 0, -6, 7, 26, 7, "flat")
    b.chest(4, 1, -11, "south"), b.chest(-4, 8, -11, "south"), b.chest(4, 15, -11, "south"), b.altar(0, 1, 9, "relic"), b.spawner(-10, 1, 8, "drowned")
    b.ruin(0.24, 8, "fire_coral_block")


@structure("Redwater Catacombs", "rare", "scarlet_tide", "scarlet", "The dead are stacked by the tide that brought them.", theme="sea", place="sea", mobs=("drowned", 4))
def redwater_catacombs(b):
    b.founded = False
    places = crypt(b, 4, -8, 5)
    b.dome(0, 0, 0, 6, "wall", 1.0), b.arch(0, 5, 3, 4, 1, "x", "trim", 3), b.box(-1, 0, -1, 1, 0, 2, AIR)
    for index, (x, y, z) in enumerate(places):
        b.chest(x + 3, y, z, "west") if index != 1 else b.spawner(x, y, z, "drowned")


@structure("The Drowned Dominion", "mythic", "scarlet_tide", "scarlet", "Four doors, three keys, and one that should have stayed closed.", theme="sea", place="sea", boss="crimson_leviathan", mobs=("drowned", 6), weight=6)
def the_drowned_dominion(b):
    b.wet = False
    b.box(-13, 0, 14, 13, 0, 40, "floor")
    # The entrance hall. Its tower reaches out of the water.
    b.room(-9, 18, 9, 38, 0, 12, ceiling="wall"), b.tower(0, 28, 5, 40, y=13, floor=8, roof="cone", door="south"), b.disc(0, 28, 3, 13, AIR), b.arch(0, 38, 5, 6, 1, "x", "trim", 3)
    b.ladder(3, 1, 13, 28, "west"), b.box(4, 1, 28, 4, 13, 28, "wall")
    for x in (-6, 6):
        for z in (21, 28, 35):
            b.column(x, z, 1, 11), b.set(x, 5, z + 1, "light")
    # The middle, with the closed gate to the last chamber.
    b.room(-13, -13, 13, 13, 0, 14, ceiling="wall"), b.box(-3, 1, 13, 3, 5, 18, AIR), b.box(-4, 0, 13, 4, 0, 18, "floor"), b.box(-4, 1, 14, -4, 6, 17, "wall"), b.box(4, 1, 14, 4, 6, 17, "wall"), b.box(-4, 6, 14, 4, 6, 17, "wall")
    b.ring(0, 0, 9, 0, 0, "accent"), b.ring(0, 0, 4, 0, 0, "water"), b.ring(0, 0, 4, -1, -1, "wall")
    for x, z in ((-9, -9), (9, -9), (-9, 9), (9, 9)):
        b.box(x - 1, 1, z - 1, x + 1, 13, z + 1, "pillar"), b.set(x, 7, z + (2 if z < 0 else -2), "light")
    # Three wings with a keeper in each: the drowned one, the reef, and the chains.
    for index, (dx, facing) in enumerate(((-1, "east"), (1, "west"))):
        near, far = dx * 13, dx * 22
        b.box(min(near, far), 0, -3, max(near, far), 6, 3, "wall"), b.box(min(near, far), 1, -2, max(near, far), 5, 2, "water"), b.box(min(near, far), 0, -2, max(near, far), 0, 2, "floor")
        x = dx * 31
        b.room(x - 9, -10, x + 9, 10, 0, 10, ceiling="wall"), b.box(dx * 22, 1, -2, dx * 22, 5, 2, "water"), b.box(dx * 23, 1, -2, dx * 24, 2, 2, "trim")
        furnish(b, "treasury" if index else "library", x - 8, -9, x + 8, 9), b.box(x - 4, 1, -6, x + 4, 4, 6, AIR)
        b.mark("room", x, 1, 0), b.altar(x + dx * 5, 1, 0, "key", 0), b.chest(x, 1, -8, "south"), b.chest(x, 1, 8, "north")
    # The deep: a flooded shaft below the middle with the third key.
    b.box(-10, -16, -10, 10, -3, 10, "wall"), b.box(-8, -15, -8, 8, -4, 8, "water"), b.box(-1, -3, 6, 1, 0, 8, "water")
    for x in (-6, 6):
        b.box(x, -15, -6, x, -4, -6, "pillar"), b.box(x, -15, 6, x, -4, 6, "pillar"), b.set(x, -10, -5, "sea_lantern")
    b.altar(0, -15, -6, "key", 0), b.mark("room", 0, -15, 0), b.chest(5, -15, 0, "west")
    for pos in ((0, -13, -6), (0, -12, -6), (0, -11, -6), (5, -14, 0)):
        b.set(*pos, "water")
    # The chamber of the Leviathan.
    b.box(-3, 1, -18, 3, 6, -13, AIR), b.box(-4, 0, -18, 4, 0, -13, "floor"), b.box(-4, 1, -18, -4, 7, -14, "wall"), b.box(4, 1, -18, 4, 7, -14, "wall"), b.box(-4, 7, -18, 4, 7, -14, "wall")
    b.box(-3, 1, -16, 3, 6, -16, "iron_bars"), b.mark("gate", 0, 1, -16)
    b.dome(0, 0, -38, 20, {"red_stained_glass": 3, "dark_prismarine": 4, "red_nether_bricks": 3}, 0.9), b.disc(0, -38, 20, 0, "floor"), b.ring(0, -38, 15, 0, 0, "water", 3), b.ring(0, -38, 15, -2, -1, "water", 3), b.ring(0, -38, 15, -3, -3, "wall", 3.6)
    b.ring(0, -38, 9, 0, 0, "accent"), b.box(-3, 1, -21, 3, 6, -18, AIR), b.box(-3, 0, -30, 3, 0, -18, "floor")
    for index in range(6):
        angle = index * math.tau / 6
        b.box(math.cos(angle) * 11, 1, -38 + math.sin(angle) * 11, math.cos(angle) * 11, 9, -38 + math.sin(angle) * 11, "pillar"), b.set(math.cos(angle) * 11, 10, -38 + math.sin(angle) * 11, "light")
    b.altar(0, 1, -38, "altar"), b.mark("boss", 0, 1, -44), b.mark("entrance", 0, 1, 22)
    b.chest(4, 1, -54, "south"), b.chest(-4, 1, -54, "south"), b.chest(0, 1, -55, "south"), b.chest(-7, 1, 20, "south")


# The Elderwild Reach

@structure("Worldroot Shrine", "uncommon", "elderwild_reach", "root", "Do not pull at it. It is attached to everything.", theme="nature", boss="rootbound_guardian")
def worldroot_shrine(b):
    plaza(b, 11, {"moss_block": 4, "rooted_dirt": 2, "podzol": 2}, "mossy_cobblestone")
    for index in range(7):
        angle = index * math.tau / 7
        x, z = math.cos(angle), math.sin(angle)
        b.line((x * 11, 0, z * 11), (x * 7, 7 + index % 3, z * 7), "dark_oak_wood", 1.2), b.line((x * 7, 7 + index % 3, z * 7), (0, 10, 0), "dark_oak_wood", 0.9)
        b.set(x * 7, 5, z * 7, "shroomlight")
    b.ball(0, 10, 0, 3, {"flowering_azalea_leaves[persistent=true]": 2, "moss_block": 1}), b.altar(0, 1, 0, "altar"), b.mark("boss", 0, 1, 5), b.chest(-4, 1, -4, "south")
    b.scatter(-9, -9, 9, 9, 1, "plant", 0.2)


@structure("Elderwood Observatory", "rare", "elderwild_reach", "oak", "The branches were trained to point at the same star.", theme="lore")
def elderwood_observatory(b):
    trunk(b, 5, 26, leaf="oak_leaves", crown=8, rooms=2)
    top = 30
    b.disc(0, 0, 8, top, "spruce_planks"), b.spiral(0, 0, 2.5, 1, top), b.ring(0, 0, 8, top + 1, top + 1, "spruce_fence")
    for up in range(1, 9):
        b.disc(0, 0, 7, top + up, AIR)
    b.dome(0, top + 1, 0, 6, "green_stained_glass", 1.0, open_=True), b.set(0, top + 1, 0, "lectern[facing=south]"), b.line((0, top + 2, -1), (0, top + 6, -5), "waxed_copper_block")
    b.chest(3, top + 1, 1, "west"), b.chest(1, 1, 2, "north"), b.chest(-2, 15, 0, "east")


@structure("Overgrown Royal Court", "epic", "elderwild_reach", "moss", "The forest wears the crown now.", theme="nature", mobs=("zombie", 4))
def overgrown_royal_court(b):
    b.box(-18, 0, -14, 18, 0, 18, {"mossy_stone_bricks": 4, "moss_block": 3, "stone_bricks": 2})
    b.room(-10, -14, 10, 2, 0, 11, windows=5), b.dome(0, 12, -6, 8, "green_stained_glass"), b.box(-10, 12, -14, 10, 12, 2, "trim"), b.disc(0, -6, 7, 12, AIR)
    b.arch(0, 2, 5, 7, 1, "x", "trim"), furnish(b, "throne", -4, -13, 4, 0)
    for z in range(6, 18, 5):
        for x in (-14, -7, 7, 14):
            b.column(x, z, 1, 7)
    b.line((-14, 8, 6), (-14, 8, 16), "trim"), b.line((14, 8, 6), (14, 8, 16), "trim")
    b.chest(6, 1, -12, "south"), b.chest(-6, 1, -12, "south"), b.chest(0, 1, 12, "south"), b.altar(0, 1, 7, "relic")
    b.ruin(0.24, 6, "moss_block"), b.scatter(-17, -13, 17, 17, 1, "plant", 0.2)


@structure("Verdant Reliquary", "legendary", "elderwild_reach", "moss", "The first flower opened here, before there were eyes to see it.", theme="nature", boss="first_bloom")
def verdant_reliquary(b):
    b.dome(0, 0, 0, 18, {"green_stained_glass": 3, "mossy_stone_bricks": 4, "moss_block": 2}, 1.0), b.disc(0, 0, 18, 0, {"moss_block": 5, "grass_block": 3, "podzol": 1}), b.ring(0, 0, 12, 0, 0, "trim"), b.ring(0, 0, 5, 0, 0, "trim")
    for index in range(8):
        angle = index * math.pi / 4
        x, z = math.cos(angle), math.sin(angle)
        b.line((x * 18, 0, z * 18), (x * 10, 15, z * 10), "dark_oak_wood", 1.0)
        b.box(x * 10, 1, z * 10, x * 10, 3, z * 10, "pillar"), b.set(x * 10, 4, z * 10, "flowering_azalea"), b.set(x * 10, 3, z * 10, "moss_block")
    b.arch(0, 17, 5, 7, 1, "x", "trim", 4)
    b.box(0, 13, 0, 0, 17, 0, "oak_wood"), b.ball(0, 13, 0, 4, {"cherry_leaves[persistent=true]": 4, "flowering_azalea_leaves[persistent=true]": 2, "pearlescent_froglight": 1}, 0.6)
    b.altar(0, 1, 9, "altar"), b.mark("boss", 0, 1, 0), b.chest(5, 1, -13, "south"), b.chest(-5, 1, -13, "south"), b.chest(0, 1, -14, "south"), b.scatter(-15, -15, 15, 15, 1, "plant", 0.18)


# The Tempest Crown

@structure("Stormglass Spire", "legendary", "tempest_crown", "storm", "It was struck so often that it began to strike back.", theme="storm", boss="crown_of_the_tempest", mobs=("breeze", 1))
def stormglass_spire(b):
    plaza(b, 15), b.tower(0, 0, 7, 28, floor=7, roof="flat", windows=False)
    for up in range(29, 49):
        size = 6 * (1 - (up - 29) / 21)
        b.disc(0, 0, size, up, {"light_blue_stained_glass": 3, "tinted_glass": 2, "waxed_oxidized_copper": 2})
    b.set(0, 49, 0, "lightning_rod[facing=up]")
    for index in range(6):
        angle = index * math.tau / 6
        x, z = math.cos(angle), math.sin(angle)
        b.line((x * 14, 0, z * 14), (x * 9, 17, z * 9), "waxed_oxidized_copper", 0.9), b.set(x * 9, 18, z * 9, "lightning_rod[facing=up]"), b.line((x * 14, 4, z * 14), (x * 7, 10, z * 7), "waxed_oxidized_cut_copper")
    b.altar(0, 1, 11, "altar"), b.mark("boss", 0, 1, 13)
    b.chest(4, 1, -3, "west"), b.chest(-4, 8, 3, "east"), b.chest(4, 15, -3, "west"), b.chest(-4, 22, 3, "east")


@structure("Thunder Bastion", "epic", "tempest_crown", "storm", "The knight at the gate has not lowered the sword since the first storm.", theme="storm", boss="thunderbound_knight", mobs=("skeleton", 4))
def thunder_bastion(b):
    walls(b, 20, 9, 4, 8, roof="flat"), keep(b, 0, -7, 7, 22, 7, "flat")
    for x in (-20, 20):
        for z in (-20, 20):
            b.box(x, 18, z, x, 22, z, "waxed_copper_block"), b.set(x, 23, z, "lightning_rod[facing=up]")
    b.ring(0, 9, 6, 0, 0, "accent"), b.altar(0, 1, 9, "altar"), b.mark("boss", 0, 1, 4), b.chest(4, 1, -12, "south"), b.chest(-4, 8, -12, "south"), b.chest(4, 15, -12, "south")


@structure("Skybreaker Monastery", "rare", "tempest_crown", "royal", "Between two thunderclaps there is exactly enough time for one prayer.", theme="storm")
def skybreaker_monastery(b):
    b.box(-16, 0, -12, 16, 0, 14, "floor")
    for level in range(3):
        half = 9 - level * 2
        b.room(-half, -8 - half // 2 - 1, half, -8 + half // 2 + 3, level * 7, 6, windows=4), b.pyramid_roof(-half, -8 - half // 2 - 1, half, -8 + half // 2 + 3, level * 7 + 7) if level == 2 else b.box(-half - 1, level * 7 + 7, -9 - half // 2 - 1, half + 1, level * 7 + 7, -7 + half // 2 + 3, "trim")
    b.door(0, 1, -1, 3, 4, "x"), b.box(4, 1, -11, 4, 14, -11, "wall"), b.ladder(4, 1, 14, -10, "south")
    house(b, -11, 8, 4, 4, 4, "z", "east", "barracks", name="dark_oak"), house(b, 11, 8, 4, 4, 4, "z", "west", "dining", name="dark_oak")
    b.altar(0, 1, 8, "relic"), b.set(0, 1, -9, "bell[attachment=floor]"), b.chest(-6, 1, -10, "south"), b.chest(4, 8, -8, "west"), b.chest(0, 15, -9, "south"), b.chest(-13, 1, 6, "east")


@structure("Tempest Beacon", "rare", "tempest_crown", "storm", "Light it, and it will be seen by the one who hunts above the clouds.", theme="storm", boss="storm_roc")
def tempest_beacon(b):
    high = stepped(b, 13, 4, 4, False, "none")
    for index in range(4):
        angle = math.pi / 4 + index * math.pi / 2
        x, z = math.cos(angle), math.sin(angle)
        b.line((x * 6, high - 1, z * 6), (x * 9, high + 14, z * 9), "waxed_oxidized_copper", 1.0), b.set(x * 9, high + 15, z * 9, "lightning_rod[facing=up]"), b.line((x * 9, high + 13, z * 9), (0, high + 10, 0), "iron_chain[axis=y]")
    b.ball(0, high + 10, 0, 2.4, {"sea_lantern": 2, "light_blue_stained_glass": 3}), b.altar(0, high, 0, "altar"), b.mark("boss", 0, high, 3)
    b.chest(4, high, -2, "west"), b.chest(-4, high, -2, "east")


# The Mycelial Abyss

@structure("Spore Cathedral", "legendary", "mycelial_abyss", "fungus", "Breathe in. Now it is part of the choir.", theme="spore", boss="blooming_horror", mobs=("zombie", 4))
def spore_cathedral(b):
    cathedral(b, 7, 42, 15)
    for index, (x, z, high) in enumerate(((-16, -15, 26), (16, -8, 31), (-15, 8, 21), (16, 14, 18), (0, -27, 35))):
        b.box(x - 1, 0, z - 1, x + 1, high, z + 1, "mushroom_stem"), b.ball(x, high, z, 7, ("purple_wool", "warped_wart_block", "red_mushroom_block", "warped_wart_block", "purple_wool")[index], 0.55, low=0), b.disc(x, z, 5, high - 1, "shroomlight" if index % 2 else "mushroom_stem")
    b.altar(0, 1, -18, "altar"), b.mark("boss", 0, 1, -6), b.chest(4, 1, -20, "west"), b.chest(-4, 1, -20, "east"), b.chest(9, 1, 6, "west"), b.scatter(-6, -18, 6, 18, 1, "brown_mushroom", 0.07)


@structure("Mycelium Research Station", "uncommon", "mycelial_abyss", "copper", "The notes end with: it is polite. It waits until we sleep.", theme="spore")
def mycelium_research_station(b):
    for x, z, size, high in ((0, 0, 7, 7), (-14, 2, 5, 5), (13, -3, 5, 5)):
        b.dome(x, 0, z, size, "light_blue_stained_glass" if x else "wall", 1.1), b.disc(x, z, size, 0, "floor"), b.ring(x, z, size, 1, 1, "waxed_cut_copper")
    b.box(-10, 0, 0, -6, 3, 4, "wall"), b.box(-10, 1, 1, -5, 2, 3, AIR), b.box(6, 0, -5, 9, 3, -1, "wall"), b.box(5, 1, -4, 9, 2, -2, AIR), b.arch(0, 5, 3, 4, 1, "x", "trim", 5)
    furnish(b, "lab", -4, -4, 4, 3), b.box(-14, 0, 2, -14, 4, 2, "mushroom_stem"), b.ball(-14, 4, 2, 2, "brown_mushroom_block", 0.5, low=0)
    for dx, dz in ((-1, -1), (1, -1), (0, 1)):
        b.set(13 + dx * 2, 1, -3 + dz * 2, "brewing_stand"), b.set(13 + dx * 2, 0, -3 + dz * 2, "waxed_copper_block")
    b.chest(3, 1, 4, "north"), b.chest(13, 1, -6, "south"), b.chest(-16, 1, 1, "east")


@structure("Rotting Pilgrim City", "epic", "mycelial_abyss", "timber", "They came to be healed. In a way, they were.", theme="spore", boss="rotmire_abomination", mobs=("zombie", 6))
def rotting_pilgrim_city(b):
    b.disc(0, 0, 28, 0, {"mycelium": 5, "coarse_dirt": 3, "podzol": 2, "mud": 1})
    for index in range(9):
        angle = index * math.tau / 9 + 0.2
        x, z = round(math.cos(angle) * 21), round(math.sin(angle) * 21)
        house(b, x, z, 4, 3 + index % 2, 4 + index % 2, "x" if index % 3 else "z", ("west", "north", "north", "east", "east", "south", "south", "south", "west")[index], ("barracks", "dining", "chapel", "store", None, "barracks", "lab", None, "store")[index], roof="gable")
        if index % 3 == 0:
            b.box(x + 2, 1, z, x + 2, 9 + index % 4, z, "mushroom_stem"), b.ball(x + 2, 10 + index % 4, z, 3.4, ("brown_mushroom_block", "warped_wart_block", "red_mushroom_block")[index // 3], 0.6, low=0)
        if index in (1, 3, 6):
            b.chest(x + 1, 1, z + 1, "south")
    b.ring(0, 0, 6, 0, 1, "mossy_cobblestone"), b.disc(0, 0, 5, 0, "mud"), b.altar(0, 1, 11, "altar"), b.mark("boss", 0, 1, 0), b.box(0, 0, 0, 0, 9, 0, "mushroom_stem"), b.ball(0, 9, 0, 5, {"warped_wart_block": 5, "shroomlight": 1}, 0.5, low=0)
    b.ruin(0.2, 5, "moss_block"), b.scatter(-26, -26, 26, 26, 1, "red_mushroom", 0.03)


@structure("Fungus King's Court", "epic", "mycelial_abyss", "fungus", "All rise. No, that is the floor.", theme="spore", boss="spore_matriarch", mobs=("zombie", 4))
def fungus_kings_court(b):
    b.disc(0, 0, 20, 0, "floor"), b.ring(0, 0, 12, 0, 0, "accent")
    for index in range(9):
        angle = math.pi * 0.72 + index * math.pi * 1.56 / 8
        x, z, high = math.cos(angle) * 17, math.sin(angle) * 17, 9 + index * 5 % 8
        b.box(x - 1, 0, z - 1, x + 1, high, z + 1, "mushroom_stem"), b.ball(x, high, z, 6, ("red_mushroom_block", "warped_wart_block", "brown_mushroom_block")[index % 3], 0.6, low=0), b.disc(x, z, 4, high - 1, {"shroomlight": 1, "mushroom_stem": 4})
    b.box(-5, 1, -16, 5, 1, -9, "trim"), b.box(-3, 2, -15, 3, 2, -11, "floor"), b.box(-1, 3, -14, 1, 8, -14, "mushroom_stem"), b.ball(0, 9, -14, 4, "purple_wool", 0.6, low=0), b.stair(0, 3, -13, "north")
    b.altar(0, 1, 9, "altar"), b.mark("boss", 0, 1, -2), b.chest(3, 3, -13, "south"), b.chest(-3, 3, -13, "south"), b.chest(-9, 1, 6, "east"), b.scatter(-15, -15, 15, 15, 1, "brown_mushroom", 0.06)


# The Crystal Reverie

@structure("Resonance Observatory", "legendary", "crystal_reverie", "crystal", "Every crystal has a note. Somebody wrote a song for this room.", theme="crystal", boss="resonant_architect")
def resonance_observatory(b):
    plaza(b, 19, {"calcite": 4, "polished_diorite": 3, "amethyst_block": 1}, "smooth_basalt", 10)
    for index in range(4):
        angle = math.pi / 4 + index * math.pi / 2
        x, z = round(math.cos(angle) * 12), round(math.sin(angle) * 12)
        b.altar(x, 1, z, "bell", 1), b.ring(x, z, 3, 0, 0, ("magenta_concrete", "light_blue_concrete", "lime_concrete", "orange_concrete")[index])
        for turn in range(3):
            around = turn * math.tau / 3 + index
            b.line((x + math.cos(around) * 4, 0, z + math.sin(around) * 4), (x + math.cos(around) * 4.5, 6 + turn * 2, z + math.sin(around) * 4.5), {"amethyst_block": 3, "purple_stained_glass": 2}, 0.8)
    for index in range(8):
        angle = index * math.pi / 4
        x, z = math.cos(angle) * 17, math.sin(angle) * 17
        b.line((x, 0, z), (x * 0.55, 21, z * 0.55), "calcite", 0.9)
    b.dome(0, 20, 0, 9, "purple_stained_glass", 0.6), b.ring(0, 0, 9, 20, 20, "smooth_basalt"), b.ball(0, 20, 0, 3, {"amethyst_block": 3, "sea_lantern": 1}, 1.3), b.line((0, 23, 0), (0, 25, 0), "iron_chain[axis=y]")
    b.altar(0, 1, 0, "altar"), b.mark("boss", 0, 1, 5), b.chest(0, 1, -15, "south"), b.chest(3, 1, -15, "south"), b.chest(-3, 1, -15, "south")


@structure("Prism Bastion", "epic", "crystal_reverie", "crystal", "Light goes in white and comes out armed.", theme="crystal", boss="prism_golem", mobs=("skeleton", 4))
def prism_bastion(b):
    walls(b, 19, 8, 4, 7, roof="flat")
    for index, (x, z) in enumerate(((-19, -19), (19, -19), (-19, 19), (19, 19))):
        b.cone(x, z, 3, 16, 12, ("magenta_stained_glass", "light_blue_stained_glass", "lime_stained_glass", "orange_stained_glass")[index], False), b.box(x, 16, z, x, 24, z, "sea_lantern")
    keep(b, 0, -6, 6, 20, 7, "cone"), b.ring(0, 9, 6, 0, 0, "accent"), b.altar(0, 1, 9, "altar"), b.mark("boss", 0, 1, 4)
    b.chest(4, 1, -10, "south"), b.chest(-4, 8, -10, "south"), b.chest(4, 15, -10, "south")


@structure("Shardheart Vault", "epic", "crystal_reverie", "crystal", "It opens for those who can hear it.", theme="crystal", mobs=("silverfish", 3))
def shardheart_vault(b):
    b.founded = False
    places = crypt(b, 2, -10, 6)
    x, y, z = places[-1]
    b.ball(x, y + 5, z - 14, 10, {"calcite": 3, "amethyst_block": 3, "smooth_basalt": 2}, 0.9, hollow=1.8), b.ball(x, y + 5, z - 14, 8.3, AIR, 0.9), b.disc(x, z - 14, 8, y - 1, "floor")
    for up in range(y - 6, y - 1):
        b.disc(x, z - 14, 8, up, "calcite")
    b.box(x - 1, y, z - 8, x + 1, y + 2, z - 4, AIR), b.box(x - 1, y - 1, z - 8, x + 1, y - 1, z - 4, "floor")
    for index in range(7):
        angle = index * math.tau / 7 + 0.4
        b.line((x + math.cos(angle) * 6, y, z - 14 + math.sin(angle) * 6), (x + math.cos(angle) * 5, y + 3 + index % 3, z - 14 + math.sin(angle) * 5), {"amethyst_block": 2, "magenta_stained_glass": 1})
    b.altar(x, y, z - 14, "relic"), b.chest(x + 3, y, z - 17, "south"), b.chest(x - 3, y, z - 17, "south"), b.chest(x + 4, y, z, "west")
    for side in (-3, 3):
        b.line((side, 0, 3), (side * 1.6, 8, 2), {"amethyst_block": 3, "purple_stained_glass": 2}, 0.9)


@structure("Crystal Choir Temple", "rare", "crystal_reverie", "crystal", "If you hum, the pillars answer in thirds.", theme="crystal")
def crystal_choir_temple(b):
    temple(b, 9, 14, 10, y=2, roof="dome")
    for index in range(10):
        side, z = (-1 if index % 2 else 1), -14 + index * 3
        b.line((side * 14, 0, z), (side * 15, 5 + index * 3 % 7, z + 1), {"amethyst_block": 3, "magenta_stained_glass": 1, "light_blue_stained_glass": 1}, 0.9)
    b.altar(0, 3, -7, "relic"), b.chest(4, 3, -9, "south"), b.chest(-4, 3, -9, "south"), b.chest(0, 3, 7, "north")


# The Astral Skyreach

@sky("Astral Archive", "epic", "astral_skyreach", "astral", "Every star that ever died has a drawer here.", theme="astral", mobs=("enderman", 2))
def astral_archive(b):
    b.room(-13, -13, 13, 13, 0, 16, windows=5), b.dome(0, 17, 0, 12, "blue_stained_glass"), b.box(-13, 17, -13, 13, 17, 13, "trim"), b.disc(0, 0, 11, 17, AIR), b.arch(0, 13, 5, 8, 1, "x", "trim")
    for level in (0, 5, 10):
        if level:
            b.box(-12, level, -12, 12, level, 12, "floor"), b.box(-7, level, -7, 7, level, 7, AIR)
        for x, z in b.edge(-12, -12, 12, 12):
            if (x + z) % 5 and not (z == 12 and abs(x) < 4 and level < 10):
                b.box(x, level + 1, z, x, level + 3, z, "bookshelf")
    b.box(10, 1, 0, 10, 10, 0, "scaffolding"), b.ball(0, 9, 0, 3, {"lapis_block": 3, "gold_block": 1, "sea_lantern": 2}), b.altar(0, 1, 0, "relic")
    b.chest(9, 6, -10, "west"), b.chest(-9, 11, 10, "east"), b.chest(-10, 1, -10, "south")


@sky("Celestial Bridgeworks", "epic", "astral_skyreach", "astral", "The bridge was finished. The other side was not.", theme="astral", boss="starforged_sentinel", place="sky")
def celestial_bridgeworks(b):
    b.founded = False
    b.box(-30, 0, -3, 30, 0, 3, "floor"), b.box(-30, -1, -2, 30, -1, 2, "wall"), b.box(-30, 1, -3, 30, 1, -3, "end_stone_brick_wall"), b.box(-30, 1, 3, 30, 1, 3, "end_stone_brick_wall")
    for x in (-20, 0, 20):
        for z in (-4, 4):
            b.box(x - 1, -6, z, x + 1, 11, z, "wall"), b.set(x, 12, z, "light")
        b.box(x - 1, 9, -4, x + 1, 11, 4, "trim")
        for step in range(5):
            b.box(x - 2 + step // 2, -2 - step, -3 + step // 2, x + 2 - step // 2, -2 - step, 3 - step // 2, "wall")
    for x in (-32, 32):
        b.disc(x, 0, 7, 0, "floor"), b.ring(x, 0, 7, 0, 0, "trim")
        for step in range(6):
            b.disc(x, 0, 6 - step, -1 - step, "end_stone")
    b.box(-7, 0, -7, 7, 0, 7, "floor"), b.ring(0, 0, 7, 0, 0, "accent"), b.altar(-32, 1, 0, "altar"), b.mark("boss", 0, 1, 0), b.chest(32, 1, 4, "north"), b.chest(32, 1, -4, "south"), b.chest(36, 1, 0, "west")


@sky("Starfall Sanctuary", "rare", "astral_skyreach", "astral", "It has been falling since the beginning. Here you can see it from the side.", theme="astral", boss="astral_warden")
def starfall_sanctuary(b):
    plaza(b, 16)
    for index in range(10):
        angle = index * math.tau / 10
        x, z = math.cos(angle) * 14, math.sin(angle) * 14
        b.column(x, z, 1, 9), b.set(x, 10, z, "light" if index % 2 else "trim")
    b.ring(0, 0, 14, 11, 11, "trim"), b.ball(0, 13, 0, 3, {"sea_lantern": 2, "lapis_block": 2, "gold_block": 1})
    for index in range(6):
        b.set(3 + index, 15 + index * 1.2, index * 0.5, "blue_stained_glass"), b.set(3 + index, 16 + index * 1.2, index * 0.5, "light_blue_stained_glass")
    b.box(0, 11, 0, 0, 11, 14, "trim"), b.box(0, 11, -14, 0, 11, 0, "trim"), b.altar(0, 1, 0, "altar"), b.mark("boss", 0, 1, -7), b.chest(8, 1, -8, "west"), b.chest(-8, 1, -8, "east")


@sky("Skygrave Citadel", "mythic", "astral_skyreach", "astral", "Kings were not buried here. They were launched.", theme="astral", boss="astral_regent", mobs=("enderman", 5))
def skygrave_citadel(b):
    walls(b, 25, 10, 4, 14, roof="cone"), b.tower(0, -9, 10, 40, floor=10, roof="cone")
    for x in (-13, 13):
        b.tower(x, -14, 4, 28, floor=8, roof="cone")
    b.disc(0, 12, 11, 0, "accent"), b.ring(0, 12, 11, 0, 0, "trim"), b.ring(0, 12, 6, 0, 0, "gold_block")
    for index in range(4):
        angle = math.pi / 4 + index * math.pi / 2
        b.altar(round(math.cos(angle) * 9), 1, round(12 + math.sin(angle) * 9), "seal", 0)
    for x in (-18, 18):
        for z in (-6, 2, 10):
            b.box(x - 1, 0, z - 1, x + 1, 1, z + 2, "trim"), b.set(x, 2, z, "light")
    b.altar(0, 1, 12, "altar"), b.mark("boss", 0, 1, 7), b.mark("entrance", 0, 1, 22)
    b.chest(6, 1, -14, "south"), b.chest(-6, 11, -14, "south"), b.chest(6, 21, -14, "south"), b.chest(-6, 31, -14, "south"), b.chest(-13, 9, -16, "south")
