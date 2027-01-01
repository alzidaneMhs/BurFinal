"""The 30 structures of the End catalog."""

import math

from .architecture import AIR, AROUND
from .buildings import *
from .catalog import register

structure = register("end")
LAND = "silent_expanse pale_endstone_barrens voidfall_cliffs obsidian_starfall_craters chorus_cathedral_groves"
ISLES = "astral_shard_archipelago gravity_broken_islands"
PALE = "silent_expanse pale_endstone_barrens"


@structure("Endwatch Spire", "common", f"{LAND} {ISLES}", "end", "It watches the one direction from which nothing can come.", theme="war", mobs=("enderman", 2))
def endwatch_spire(b):
    b.tower(0, 0, 4, 26, roof="cone", floor=7)
    for dx, dz, _ in AROUND:
        b.line((dx * 8, 0, dz * 8), (dx * 4, 12, dz * 4), "trim", 0.9)
    b.chest(2, 8, 2, "north"), b.chest(-2, 22, 0, "east")


@structure("Voidwalker Shrine", "common", f"{LAND} {ISLES}", "purpur", "Footprints lead over the edge, and go on.", theme="faith")
def voidwalker_shrine(b):
    plaza(b, 8)
    round_gate(b, 5, 6, "wall", "black_stained_glass"), b.altar(0, 1, 5, "relic"), b.chest(4, 1, -4, "south")
    for x in (-7, 7):
        b.column(x, 0, 1, 8), b.set(x, 9, 0, "light")


@structure("Astral Observatory", "rare", "astral_shard_archipelago silent_expanse voidfall_cliffs", "astral", "The map on the ceiling is of somewhere else.", theme="lore")
def astral_observatory(b):
    observatory(b, 9, 18)
    for tilt, radius in ((5, 13), (-5, 14)):
        round_gate(b, radius, 15, "wall", None, 0, tilt)
    b.box(-14, 0, -1, 14, 0, 1, "floor"), b.chest(5, 1, -5, "south"), b.chest(-4, 19, 3, "east"), b.chest(0, 13, -6, "south")


@structure("Shattered End Cathedral", "epic", "pale_endstone_barrens chorus_cathedral_groves voidfall_cliffs", "purpur", "Its other half fell. It has not landed yet.", theme="faith", mobs=("enderman", 4))
def shattered_end_cathedral(b):
    cathedral(b, 8, 44, 18)
    b.altar(0, 1, -20, "relic"), b.chest(5, 1, -21, "west"), b.chest(-5, 1, -21, "east"), b.chest(10, 1, 4, "west")
    b.ruin(0.34, 6, "end_stone", 0.08)


@structure("Chorus Palace", "epic", "chorus_cathedral_groves", "purpur", "Someone taught the chorus to grow into rooms.", theme="treasure", mobs=("endermite", 4))
def chorus_palace(b):
    palace(b, 14, 12)
    for x in (-19, 19):
        for z in (-16, 16):
            b.box(x, 0, z, x, 18, z, "purpur_pillar"), b.ball(x, 19, z, 4, {"purpur_block": 3, "magenta_stained_glass": 2}, 0.7, low=-1)
            b.line((x, 12, z), (x * 0.8, 15, z * 1.2), "purpur_pillar"), b.line((x, 9, z), (x * 1.15, 13, z * 0.85), "purpur_pillar")
    b.chest(4, 1, -13, "south"), b.chest(-4, 1, -13, "south"), b.chest(22, 1, 0, "west"), b.chest(-22, 1, 0, "east"), b.altar(0, 1, 5, "relic")


@structure("Endstone Colosseum", "rare", f"{PALE} obsidian_starfall_craters", "end", "The crowd left in the middle of the fight.", theme="war", boss="endstone_gladiator")
def endstone_colosseum(b):
    arena(b, 16, 4)
    for x, z in ((-9, -9), (9, 9), (-9, 9), (9, -9)):
        b.box(x - 1, 1, z - 1, x + 1, 5, z + 1, "purpur_pillar"), b.set(x, 6, z, "light")
    b.altar(0, 1, 0, "altar"), b.mark("boss", 0, 1, -7), b.chest(-6, 1, -12, "south"), b.chest(6, 1, -12, "south")


@structure("Voidglass Citadel", "legendary", "voidfall_cliffs gravity_broken_islands obsidian_starfall_craters", "voidglass", "You can see through every wall. That is the trap.", theme="war",
           boss="voidglass_sentinel", mobs=("enderman", 3))
def voidglass_citadel(b):
    walls(b, 23, 9, 4, 12, roof="cone")
    b.tower(0, -6, 9, 30, floor=10, roof="cone"), b.disc(0, 11, 9, 0, "accent"), b.ring(0, 11, 9, 0, 0, "trim")
    for index, (x, z) in enumerate(((-16, -14), (16, -14), (-16, 12), (16, 12))):
        b.cone(x, z, 3, 0, 14 + index * 2, {"obsidian": 3, "purple_stained_glass": 2}, False)
    b.altar(0, 1, 15, "altar"), b.mark("boss", 0, 1, 9)
    b.chest(5, 1, -11, "south"), b.chest(-5, 11, -11, "south"), b.chest(5, 21, -11, "south"), b.chest(-18, 1, 0, "east")


@structure("Starless Library", "rare", f"silent_expanse voidfall_cliffs astral_shard_archipelago", "voidglass", "Every page is black. Some of them are blacker.", theme="lore")
def starless_library(b):
    b.dome(0, 0, 0, 15, "wall", 1.0), b.disc(0, 0, 15, 0, "floor")
    for ring in (6, 10):
        for index in range(ring * 3):
            angle = index * math.tau / (ring * 3)
            x, z = math.cos(angle) * ring, math.sin(angle) * ring
            if abs(x) > 1.5 and abs(z) > 1.5:
                b.box(x, 1, z, x, 4 if ring == 10 else 3, z, "bookshelf")
    for dx, dz, _ in AROUND:
        b.arch(dx * 14, dz * 14, 3, 5, 1, "x" if dz else "z", "trim", 2)
    b.set(0, 1, 0, "lectern[facing=south]"), b.hang(0, 15, 0, 6), b.chest(3, 1, 3, "north"), b.chest(-8, 1, -8, "south"), b.chest(8, 1, -8, "south")


@structure("Fallen Endship", "uncommon", f"{PALE} obsidian_starfall_craters {ISLES}", "purpur", "The head on the bow is still turning.", theme="treasure", mobs=("shulker", 2), deep=0)
def fallen_endship(b):
    ship(b, 19, 5, 2, "purple", 0.85, y=4, wood="crimson")
    for pos, block in list(b.blocks.items()):
        if "crimson_planks" in block:
            b.blocks[pos] = "purpur_block" if b.pick.random() < 0.8 else "end_stone_bricks"
        elif "stripped_crimson_stem" in block:
            b.blocks[pos] = "purpur_pillar"
        elif "crimson" in block:
            b.blocks[pos] = AIR if "fence" in block and b.pick.random() < 0.5 else "purpur_slab"
    gangway(b, 1, 4, 5), b.set(26, 8, 0, "dragon_head[rotation=4]"), b.chest(-15, 7, 0, "east"), b.chest(-15, 7, 2, "east"), b.chest(2, 1, 0, "north")
    b.ruin(0.2, 4, "end_stone")


@structure("Astral Dockyard", "rare", ISLES, "astral", "Berths for ships that do not need water.", theme="sea")
def astral_dockyard(b):
    b.box(-16, 0, -14, 16, 0, -4, "floor")
    for x in (-12, 0, 12):
        b.box(x - 1, 0, -4, x + 1, 0, 18, "floor")
        for z in range(0, 19, 6):
            b.box(x - 1, 1, z, x - 1, 3, z, "quartz_pillar"), b.set(x - 1, 4, z, "light")
    house(b, -9, -9, 5, 4, 5, "x", kind="store", name="quartz"), house(b, 8, -9, 5, 4, 5, "x", kind="forge", name="quartz")
    b.box(6, 1, 8, 6, 14, 8, "quartz_pillar"), b.box(6, 14, 8, 6, 14, 16, "waxed_cut_copper"), b.box(6, 7, 15, 6, 13, 15, "iron_chain[axis=y]")
    b.chest(-13, 1, -12, "south"), b.chest(12, 1, -12, "south"), b.chest(0, 1, 17, "north")


@structure("Ender Dragon Reliquary", "legendary", "obsidian_starfall_craters voidfall_cliffs chorus_cathedral_groves", "voidglass", "It is not the dragon. It is what the dragon was afraid of losing.", theme="treasure",
           boss="relic_guardian", mobs=("enderman", 3))
def ender_dragon_reliquary(b):
    temple(b, 14, 18, 14, y=2, gap=4, inner=False)
    b.box(-13, 3, -17, 13, 16, -17, "wall")
    b.ball(0, 7, -13, 3.2, {"obsidian": 3, "crying_obsidian": 2}, 1.3)
    b.box(-2, 3, -15, 2, 3, -11, "trim")
    for x in (-9, 9):
        for z in (-9, 0, 9):
            b.box(x, 3, z, x, 6, z, "obsidian"), b.set(x, 7, z, "crying_obsidian"), b.set(x, 8, z, "light")
    for x in (-5, 5):
        b.set(x, 3, -14, "trim"), b.set(x, 4, -14, "dragon_head[rotation=0]")
    b.altar(0, 3, -6, "altar"), b.mark("boss", 0, 3, 4), b.chest(8, 3, -15, "south"), b.chest(-8, 3, -15, "south"), b.chest(11, 3, 5, "west"), b.chest(-11, 3, 5, "east")


@structure("Dragonbone Graveyard", "uncommon", f"{PALE} obsidian_starfall_craters", "bone", "This is where they went, before there was only one.", theme="treasure", deep=2)
def dragonbone_graveyard(b):
    skeleton(b, 22, 13, True, half_buried=2)
    for x, z in ((-14, -17), (6, 19), (18, -14)):
        b.line((x, 0, z), (x + 5, 7, z + 3), "bone_block", 0.9), b.line((x + 4, 0, z + 5), (x + 7, 5, z + 5), "bone_block", 0.9), b.ball(x - 2, 1, z, 2, "bone_block")
    b.chest(0, 1, 0, "south"), b.chest(-13, 1, -14, "south"), b.box(-2, 0, -2, 2, 0, 2, "end_stone")


@structure("Voidfall Monastery", "uncommon", "voidfall_cliffs gravity_broken_islands pale_endstone_barrens", "end", "They practised letting go.", theme="faith", mobs=("enderman", 2))
def voidfall_monastery(b):
    b.box(-16, 0, -10, 16, 0, 12, "floor")
    house(b, 0, -5, 9, 5, 7, "x", kind="chapel"), house(b, -11, 6, 4, 5, 4, "z", "east", "library"), house(b, 11, 6, 4, 5, 4, "z", "west", "barracks")
    b.box(-1, 0, 13, 1, 0, 24, "floor"), b.set(0, 1, 24, "light")
    b.chest(6, 1, -8, "west"), b.chest(-13, 1, 3, "east"), b.altar(0, 1, 9, "relic")


@structure("Gravity Anomaly Station", "rare", "gravity_broken_islands astral_shard_archipelago", "copper", "Instruments fall upwards on Tuesdays.", theme="lore", place="sky")
def gravity_anomaly_station(b):
    b.founded = False
    for index, (x, y, z, size) in enumerate(((0, 0, 0, 7), (15, 6, 3, 4), (-14, -5, 5, 5), (3, 11, -15, 4))):
        b.room(x - size, z - size, x + size, z + size, y, 5, ceiling="wall", windows=3), b.door(x, y + 1, z + size, 1, 3, "x")
        for step in range(size):
            b.box(x - size + step, y - 1 - step, z - size + step, x + size - step, y - 1 - step, z + size - step, {"end_stone": 3, "tuff": 1})
        furnish(b, ("lab", "store", "library", "forge")[index], x - size + 1, z - size + 1, x + size - 1, z + size - 1, y + 1)
        b.chest(x + size - 1, y + 1, z + 1, "west"), b.box(x - 2, y, z + size + 1, x + 2, y, z + size + 3, "waxed_cut_copper"), b.box(x - 1, y + 1, z + size - 1, x + 1, y + 3, z + size + 3, AIR)
    for start, end in (((7, 1, 0), (11, 7, 3)), ((-7, -1, 0), (-9, -4, 5)), ((0, 1, -7), (3, 12, -11))):
        for step in range(9):
            b.box(*[round(p + (q - p) * step / 8) for p, q in zip(start, end)], *[round(p + (q - p) * step / 8) for p, q in zip(start, end)], "waxed_cut_copper")
    round_gate(b, 11, 4, "waxed_oxidized_cut_copper", None, 0, 8)


@structure("Floating End Bastion", "epic", f"{ISLES} voidfall_cliffs", "end", "It came up from below.", theme="war", place="sky", mobs=("shulker", 4))
def floating_end_bastion(b):
    walls(b, 16, 8, 3, 6), keep(b, 0, -5, 6, 22, 7, "cone")
    b.chest(4, 1, -9, "south"), b.chest(-4, 8, -9, "south"), b.chest(4, 15, -9, "south"), b.spawner(-10, 1, 8, "shulker"), b.altar(0, 1, 8, "relic")
    b.island(25, 26, "end_stone", "end_stone", "end_stone")


@structure("Shardkeeper Tower", "uncommon", "astral_shard_archipelago obsidian_starfall_craters gravity_broken_islands", "crystal", "It sorts them by the sound they make.", theme="mine")
def shardkeeper_tower(b):
    b.tower(0, 0, 5, 22, floor=7, roof="flat")
    for index in range(6):
        angle = index * math.tau / 6
        x, z = math.cos(angle), math.sin(angle)
        b.line((x * 5, 22, z * 5), (x * 9, 31 + index % 2 * 4, z * 9), {"amethyst_block": 3, "purple_stained_glass": 2}, 0.9)
        b.line((x * 8, 0, z * 8), (x * 10, 6 + index % 3 * 2, z * 10), {"amethyst_block": 3, "purple_stained_glass": 2}, 0.9)
    b.chest(2, 8, 3, "north"), b.chest(-3, 15, 1, "east"), b.set(0, 24, 0, "beacon")


@structure("Pale Endstone Temple", "uncommon", PALE, "pale", "So clean that it must be cleaned by someone.", theme="faith")
def pale_endstone_temple(b):
    temple(b, 9, 13, 8, y=2)
    b.altar(0, 3, -6, "relic"), b.chest(4, 3, -8, "south"), b.chest(-4, 3, -8, "south"), b.lamps((-12, 0, 17), (12, 0, 17))


@structure("The Silent Archive", "epic", "silent_expanse", "pale", "Please do not speak. Please do not breathe.", theme="lore", boss="silent_archivist")
def the_silent_archive(b):
    b.room(-18, -12, 18, 12, 0, 14, windows=6), b.box(-18, 15, -12, 18, 15, 12, "floor"), b.battlement(b.edge(-18, -12, 18, 12), 16)
    for level in (5, 10):
        b.box(-17, level, -11, 17, level, -7, "floor"), b.box(-17, level, 7, 17, level, 11, "floor"), b.box(-17, level, -6, -13, level, 6, "floor"), b.box(13, level, -6, 17, level, 6, "floor")
    for level in (1, 6, 11):
        for x in range(-16, 17, 3):
            for z in (-10, -9, 9, 10):
                if abs(x) > 2:
                    b.box(x, level, z, x, level + 2, z, "bookshelf")
    b.arch(0, 12, 5, 7, 1, "x", "trim"), b.box(15, 1, 0, 15, 10, 0, "scaffolding"), b.set(15, 11, 0, AIR)
    b.altar(0, 1, -4, "altar"), b.mark("boss", 0, 1, 2), b.chest(16, 6, -10, "west"), b.chest(-16, 11, 10, "east"), b.chest(-16, 1, 0, "east")


@structure("Forgotten Portal Chamber", "uncommon", f"{LAND}", "end", "The frame is complete. The world on the other side is not.", theme="treasure", mobs=("endermite", 3))
def forgotten_portal_chamber(b):
    b.room(-9, -9, 9, 9, 0, 9, windows=6), b.dome(0, 10, 0, 8), b.box(-9, 10, -9, 9, 10, 9, "floor"), b.disc(0, 0, 7, 10, AIR), b.arch(0, 9, 3, 5, 1, "x", "trim")
    for x, z in b.edge(-3, -3, 3, 3):
        b.set(x, 1, z, "end_portal_frame[eye=false]" if abs(x) != abs(z) else "trim")
    b.box(-2, 0, -2, 2, 0, 2, "black_concrete"), b.chest(7, 1, -7, "west"), b.chest(-7, 1, -7, "east")
    for x in (-7, 7):
        b.column(x, 0, 1, 9)


@structure("Enderman Sovereign Court", "legendary", "silent_expanse chorus_cathedral_groves obsidian_starfall_craters", "purpur", "Lower your eyes.", theme="treasure", mobs=("enderman", 6), boss="enderman_sovereign")
def enderman_sovereign_court(b):
    b.box(-17, 0, -26, 17, 0, 22, "floor")
    for z in range(-20, 21, 8):
        for x in (-15, 15):
            b.box(x - 1, 1, z - 1, x + 1, 20, z + 1, "pillar"), b.set(x, 21, z, "light")
        b.line((-15, 20, z), (0, 26, z), "trim", 0.9), b.line((15, 20, z), (0, 26, z), "trim", 0.9)
    for x in (-10, 10):
        for z in (-8, 6):
            colossus(b, 15, x=x, z=z, weapon=False)
    furnish(b, "throne", -7, -25, 7, 20), b.box(-3, 1, -26, 3, 16, -26, "wall"), b.box(-1, 6, -26, 1, 14, -26, "magenta_stained_glass")
    b.altar(0, 1, 12, "altar"), b.mark("boss", 0, 1, -8), b.chest(9, 1, -24, "south"), b.chest(-9, 1, -24, "south"), b.chest(12, 1, -20, "west")


@structure("Nullstone Vault", "rare", f"obsidian_starfall_craters {PALE}", "voidglass", "It was built around an absence.", theme="treasure", mobs=("shulker", 3))
def nullstone_vault(b):
    vault(b, 9), b.ball(0, 7, 0, 2.2, "black_concrete"), b.altar(0, 1, 4, "relic"), b.chest(5, 1, 0, "west"), b.chest(-5, 1, 0, "east"), b.chest(0, 1, -6, "south")


@structure("Celestial Prison", "epic", "astral_shard_archipelago gravity_broken_islands voidfall_cliffs", "astral", "What do you lock up in a place without a floor?", theme="war", mobs=("shulker", 3),
           boss="shackled_star")
def celestial_prison(b):
    prison(b, 17, 5, 5)
    b.room(-10, -35, 10, -17, 0, 12, ceiling="wall", windows=5), b.arch(0, -17, 3, 5, 1, "x", "trim"), b.arch(0, 17, 3, 4, 1, "x", "trim")
    for dx, dz in ((-8, -8), (8, -8), (-8, 8), (8, 8)):
        b.line((dx, 12, -26 + dz), (0, 5, -26), "iron_chain[axis=y]")
    b.ring(0, -26, 5, 0, 0, "accent"), b.altar(0, 1, -20, "altar"), b.mark("boss", 0, 1, -26), b.chest(8, 1, -33, "south"), b.chest(-8, 1, -33, "south"), b.chest(4, 1, 3, "west")


@structure("Broken Moon Shrine", "uncommon", f"{PALE} {ISLES}", "pale", "Half of it still pulls at the tide.", theme="faith")
def broken_moon_shrine(b):
    plaza(b, 12)
    b.ball(0, 9, -2, 6, {"smooth_quartz": 4, "calcite": 3, "end_stone": 1}, hollow=2)
    for pos in [pos for pos, block in b.blocks.items() if pos[1] > 2 and pos[0] + pos[1] * 0.4 > 6 and block != AIR]:
        b.blocks[pos] = AIR
    for x, y, z in ((8, 3, 2), (9, 7, -4), (6, 14, 1)):
        b.ball(x, y, z, 1.7, "smooth_quartz")
    b.box(0, 1, -2, 0, 4, -2, "quartz_pillar"), b.altar(0, 1, 6, "relic"), b.chest(-6, 1, 3, "east"), stones(b, 11, 7, 4, False)


@structure("Void Observatory", "rare", "voidfall_cliffs gravity_broken_islands silent_expanse", "voidglass", "The telescope points down.", theme="lore", mobs=("enderman", 2))
def void_observatory(b):
    b.tower(0, 0, 8, 12, floor=6, roof="dome")
    b.cylinder(0, 0, 3, -12, 0, AIR), b.ring(0, 0, 4, -12, 0, "wall"), b.disc(0, 0, 3, -12, "purple_stained_glass"), b.disc(0, 0, 3, 0, "purple_stained_glass")
    b.line((0, 3, 0), (0, 10, 0), "waxed_oxidized_copper", 1.2), b.chest(5, 1, -4, "west"), b.chest(-5, 7, 0, "east")
    for index in range(5):
        angle = index * math.tau / 5
        b.line((math.cos(angle) * 8, 0, math.sin(angle) * 8), (math.cos(angle) * 14, -6, math.sin(angle) * 14), "obsidian", 1.0)


@structure("Echoing Labyrinth Gate", "rare", f"{PALE} obsidian_starfall_craters", "end", "You will hear yourself walking behind you.", theme="treasure", mobs=("endermite", 3))
def echoing_labyrinth_gate(b):
    ends = labyrinth(b, 9, 5)
    for index, (x, z) in enumerate(ends[:3]):
        b.chest(x, 1, z, "south")
    half = 18
    b.box(-half + 0, 0, -half - 6, -half + 4, 0, -half, "floor")
    for x in (-half - 1, -half + 5):
        b.box(x, 0, -half - 4, x, 12, -half - 2, "trim"), b.set(x, 13, -half - 3, "light")
    b.box(-half - 1, 11, -half - 3, -half + 5, 12, -half - 3, "trim"), b.altar(0, 1, 0, "relic", 0)


@structure("Shattered Crown Palace", "epic", "obsidian_starfall_craters chorus_cathedral_groves gravity_broken_islands", "voidglass", "Whoever wore it broke it first.", theme="treasure", mobs=("enderman", 4))
def shattered_crown_palace(b):
    palace(b, 13, 11, dome=False)
    for index in range(9):
        angle = index * math.tau / 9
        x, z = math.cos(angle) * 8, math.sin(angle) * 8
        b.line((x, 12, z), (x * 1.3, 20 + index * 5 % 9, z * 1.3), "gold_block" if index % 3 == 0 else "crying_obsidian", 1.1)
    b.chest(4, 1, -12, "south"), b.chest(-4, 1, -12, "south"), b.chest(20, 1, 2, "west"), b.chest(-20, 1, 2, "east"), b.altar(0, 1, 5, "relic")
    b.ruin(0.2, 7, "end_stone")


@structure("The Last Pilgrim Camp", "common", f"{LAND} {ISLES}", "timber", "The tea is cold, but there is tea.", theme="camp")
def the_last_pilgrim_camp(b):
    plaza(b, 8, {"end_stone": 5, "end_stone_bricks": 1}, "end_stone", 5)
    tent(b, -3, -3, "x", "magenta"), tent(b, 4, 3, "z", "purple"), fire(b, 0, 2, soul=True), b.chest(-3, 1, -3, "south"), b.chest(4, 1, 3, "south", kind="barrel"), b.lamps((5, 1, -4), high=2)
    b.set(-1, 1, 4, "candle[candles=3,lit=true]"), b.set(2, 1, 4, "candle[candles=2,lit=true]")


@structure("Astral Forge", "epic", "obsidian_starfall_craters astral_shard_archipelago", "astral", "Stars are only metal that nobody has claimed.", theme="mine", boss="astral_smith")
def astral_forge(b):
    forge(b, 14, 10, 11, chimneys=2)
    for pos, block in list(b.blocks.items()):
        if block == "lava":
            b.blocks[pos] = "lava" if pos[0] % 3 else "sea_lantern"
    b.ball(0, 9, 0, 2.6, {"sea_lantern": 2, "gold_block": 1, "lapis_block": 1}), b.altar(0, 1, 5, "altar"), b.mark("boss", 6, 1, 4)
    b.chest(12, 1, 8, "west"), b.chest(-12, 1, 8, "east"), b.chest(12, 1, 2, "west")


@structure("Heart of the End Sanctum", "legendary", "gravity_broken_islands astral_shard_archipelago silent_expanse", "purpur", "It beats in the ground, and the ground beats back.", theme="treasure",
           boss="heart_of_the_end", place="sky")
def heart_of_the_end_sanctum(b):
    b.disc(0, 0, 17, 0, "floor"), b.ring(0, 0, 17, 0, 1, "trim"), b.ring(0, 0, 9, 0, 0, "accent"), b.disc(0, 0, 3, 0, "crying_obsidian")
    for index in range(6):
        angle = index * math.tau / 6
        x, z, y = math.cos(angle) * 27, math.sin(angle) * 27, (index % 3 - 1) * 3
        b.disc(x, z, 5, y, "floor"), b.ring(x, z, 5, y, y, "trim")
        for step in range(4):
            b.disc(x, z, 4 - step, y - 1 - step, "end_stone")
        b.box(x, y + 1, z, x, y + 5, z, "purpur_pillar"), b.set(x, y + 6, z, "light"), b.mark("pylon", x, y + 6, z)
        for step in range(5):
            part = 0.63 + step * 0.05
            b.box(x * part - 1, y * step / 4, z * part - 1, x * part + 1, y * step / 4, z * part + 1, "end_stone_bricks")
        b.line((x * 0.6, 0, z * 0.6), (x * 0.3, 21, z * 0.3), "purpur_pillar", 0.9)
    b.ball(0, 21, 0, 4.5, {"magenta_stained_glass": 3, "crying_obsidian": 2, "sea_lantern": 1}, 1.2)
    b.altar(0, 1, 11, "altar"), b.mark("boss", 0, 1, 0), b.mark("entrance", 0, 1, 0), b.chest(4, 1, -13, "south"), b.chest(-4, 1, -13, "south"), b.chest(0, 1, -14, "south")
    b.island(17, 20, "end_stone_bricks", "end_stone", "end_stone")


@structure("The Outer Dark Citadel", "mythic", "voidfall_cliffs silent_expanse", "black", "Behind it there is nothing. It guards the nothing.", theme="war", boss="outer_dark", mobs=("wither_skeleton", 5))
def the_outer_dark_citadel(b):
    walls(b, 30, 12, 5, 14, roof="cone")
    for x in (-15, 15):
        b.tower(x, -16, 5, 36, floor=9, roof="cone")
    keep(b, 0, -15, 10, 44, 9, "cone")
    b.disc(0, 11, 14, 0, "accent"), b.ring(0, 11, 14, 0, 0, "trim"), b.ring(0, 11, 8, 0, 0, "obsidian")
    for index in range(6):
        angle = index * math.tau / 6
        b.altar(round(math.cos(angle) * 11), 1, round(11 + math.sin(angle) * 11), "seal", 0)
    b.altar(0, 1, 11, "altar"), b.mark("boss", 0, 1, 6), b.mark("entrance", 0, 1, 26)
    for level in (1, 10, 19, 28):
        b.chest(6, level, -22, "south")
    b.chest(-6, 1, -22, "south"), b.chest(-6, 10, -22, "south")
