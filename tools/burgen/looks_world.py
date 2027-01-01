"""How the world bosses look with the resource pack."""

import math

from .figures import NONE, belt, bracers, burst, cape, greaves, hold, human, moves, petals, skirt, spin, sway, sword, tassets, turned
from .looks import look
from .sculpt import blaze, bone, cloth, crystal, fins, flat, flesh, lava, plain, plate, scales, stars, stone, veins


@look("astral_regent", 5.8, 64, "The last ruler of the Skyreach. The night hangs from his shoulders, and two moons follow him.")
def astral_regent(s):
    night, silver, gold = stars("#10133a", share=0.05, cloud="#3a2f7a"), plate("#aeb9dc", contrast=1.25), plate("#e2bd62", rivets=False)
    deep, light = cloth("#1a1c4a"), crystal("#ffe9a6")
    f = human(s, legs=25, torso=19, head=9.6, wide=14, deep=8, arm=5, leg=5.6, neck=1.4, chest=silver.trim("#e2bd62", "tb"), belly=night, sleeve=night, glove=silver, thigh=night, boot=silver.trim("#e2bd62", "t"), face=night,
              blocks=("blue_concrete", "gold_block", "lapis_block", "lapis_block"), rest=((4, 0, 11), (-30, 0, 0)))
    # A mask, half sun and half moon.
    s.box("head", (-5.8, f.chin - 0.4, -5.8), (11.6, 11, 9), night)
    s.box("head", (-6.2, f.top - 2, -6), (12.4, 3.4, 12), silver.trim("#e2bd62", "b"))
    mask = s.box("head", (-4.8, f.chin - 0.6, 4.6), (9.6, 9.6, 1.4), plate("#eef0ff", rivets=False), left=plate("#eef0ff", rivets=False))
    s.box("head", (-4.8, f.chin - 0.6, 4.7), (4.8, 9.6, 1.4), gold)
    for side in s.both():
        s.draw("head", mask, "front", ["DDDD", "DWWD", ".DD."], {"D": "#141638", "W": "#fff3c0"}, at=(5.4, 3), lift=0.2)
        s.box("head", (4.4, f.top + 0.6, -1.4), (2, 8, 2.8), silver, turn=(0, 0, -26))
        s.box("head", (7.6, f.top + 6.6, -1.2), (1.6, 7, 2.4), silver, turn=(0, 0, -4))
        s.box("head", (7.8, f.top + 13, -0.8), (1.6, 1.6, 1.6), light, turn=(45, 0, 45), glow=15)
    s.draw("head", mask, "front", ["DDDD"], {"D": "#141638"}, at=(2.8, 7.6), lift=0.2, glow=0)
    s.box("head", (-1.4, f.top - 1.6, 5.4), (2.8, 2.8, 1), light, turn=(0, 0, 45), glow=15)
    # Shoulders like the tiers of an observatory.
    for side in s.both():
        for number, (wide, y) in enumerate(((10, -1.6), (8.4, 1.4), (6, 4))):
            s.box(f"arm_{side}", (f.side - 3.4 + number * 0.6, f.shoulder + y, -wide / 2 - 0.6), (wide, 3.4, wide + 1.2), (silver if number % 2 == 0 else night).trim("#e2bd62", "b"), turn=(0, 0, -12))
        s.box(f"arm_{side}", (f.side + 0.6, f.shoulder + 7.4, -1.4), (2.8, 2.8, 2.8), light, turn=(45, 0, 45), glow=15)
        s.box("chest", (4, f.neck - 1, -5.4), (1.6, 8, 8), deep.trim("#e2bd62", "tlr"), turn=(-8, 0, -20), origin=(4, f.neck - 1, 0))
    s.box("chest", (-4.6, f.neck - 1.4, -4.8), (9.2, 2.6, 9.6), gold)
    s.draw("chest", f.chest, "front", ["....Y....", ".Y..Y..Y.", "..Y.W.Y..", "...WWW...", "YYWWWWWYY", "...WWW...", "..Y.W.Y..", ".Y..Y..Y.", "....Y...."], {"Y": "#ffd66b", "W": "#fffbe6"}, glow=13, at=(2.5, 1.2))
    belt(s, f, gold, light)
    tassets(s, f, silver.trim("#e2bd62", "b"), 10)
    s.box("body", (-3, f.hip - 16, f.deep / 2 + 0.3), (6, 17, 0.7), deep.trim("#e2bd62", "blr").dots("#ffe9a6", 0.03))
    greaves(s, f, silver, gold)
    bracers(s, f, silver, gold)
    cape(s, f, (night.trim("#e2bd62", "lr"), night.trim("#e2bd62", "lr").torn(0.25)), long=44, wide=19, block="blue_wool")
    # The halo: a ring of stars behind his head.
    s.bone("halo", (0, f.top - 4, -8), "chest", zoom=1.6, block="gold_block", light=15)
    for number in range(16):
        angle = 22.5 * number
        around = math.radians(angle)
        x, y = math.sin(around), math.cos(around)
        s.box("halo", (x * 17 - 3.4, f.top - 4 + y * 17 - 0.8, -8.8), (6.8, 1.6, 1.6), gold, turn=(0, 0, -angle))
        if number % 2 == 0:
            long = 9 if number % 4 == 0 else 6
            s.box("halo", (x * (18 + long / 2) - 1.2, f.top - 4 + y * (18 + long / 2) - long / 2, -8.8), (2.4, long, 1.6), light, turn=(0, 0, -angle), glow=15)
    held = hold(s, f, zoom=2, block="gold_block", turn=(100, 0, 0))
    sword(s, held, 36, 5, night, gold, deep, 1.6, glow=9, guard=3, edge=plate("#fff3c0", rivets=False))
    # Two moons, and what comes with the later phases.
    s.bone("moons", (0, 34, 0), "body", (10, 0, 14), zoom=2)
    for x, size, skin in ((30, 9, stone("#dfe3f2")), (-30, 6.6, stone("#c98a6a"))):
        s.box("moons", (x - size / 2, 34 - size / 2, -size / 2), (size, size, size), skin)
        s.box("moons", (x - size * 0.36, 34 - size * 0.62, -size * 0.36), (size * 0.72, size * 1.24, size * 0.72), skin)
        s.box("moons", (x - size * 0.62, 34 - size * 0.36, -size * 0.36), (size * 1.24, size * 0.72, size * 0.72), skin)
        s.box("moons", (x - size * 0.36, 34 - size * 0.36, -size * 0.62), (size * 0.72, size * 0.72, size * 1.24), skin)
    s.bone("zodiac", (0, 14, 0), "body", (4, 0, -4), zoom=2, states=["zodiac", "eclipse"], light=15)
    s.ring("zodiac", (0, 14, 0), 28, 12, (12, 1.6, 1.6), gold)
    s.ring("zodiac", (0, 14, 0), 28, 12, (3.6, 3.6, 3.6), light, lean=(45, 0, 45), first=0.5, glow=15)
    s.bone("eclipse", (0, f.top - 4, -11), "chest", zoom=2, states=["eclipse"], light=15)
    disc = plain("#05040c")
    for wide, high in ((26, 10), (22, 18), (18, 22), (10, 26)):
        s.box("eclipse", (-wide / 2, f.top - 4 - high / 2, -12), (wide, high, 2), disc)
        s.box("eclipse", (-wide / 2 - 1.6, f.top - 5.6 - high / 2, -13), (wide + 3.2, high + 3.2, 1), flat("#ffcf5a"), glow=15)
    s.bone("starless", (0, 34, 0), "body", (-8, 0, 0), zoom=2, states=["starless"], light=15)
    s.ring("starless", (0, 34, 0), 32, 11, (5, 12, 4), stone("#0a0816").cracks("#b48bff", 2), lean=(16, 20, 12), sink=16)
    burst(s, f, "#c9a2ff", ["starless"], 3)
    moves(s, f, heavy=1.35)
    spin(s, ("moons", 2), ("zodiac", 12), ("starless", 11), seconds=16)


@look("crimson_leviathan", 4.8, 60, "The heart of the Red Sea: a serpent with a jaw like a gate and one eye like a lamp.")
def crimson_leviathan(s):
    red, belly, dark = scales("#8f1f2c", 5), bone("#d9a890"), plate("#4a1220", rivets=False, contrast=1.3)
    ivory, eye = bone("#efe0c0"), "#ffb52e"
    fin = fins("#c93a45")
    y = 31
    s.bone("body", (0, y, 0), block="red_nether_bricks")
    s.box("body", (-15, y - 14, -14), (30, 28, 26), red)
    s.box("body", (-12.6, y - 16.4, -13), (25.2, 5, 24), belly)
    for number, z in enumerate((-10, -2, 6)):
        s.box("body", (-13, y + 12 + number, z - 4), (26, 4.4, 9), dark, turn=(-12, 0, 0))
        s.box("body", (-1.4, y + 14, z - 4), (2.8, 14 - number * 2, 5), ivory, turn=(-34, 0, 0))
    s.bone("head", (0, y, 11), "body", zoom=1.4, block="red_nether_bricks")
    face = s.box("head", (-14, y - 3, 9), (28, 18, 24), red)
    s.box("head", (-15.4, y + 9, 8), (30.8, 8, 21), dark)
    s.box("head", (-10, y - 2, 32), (20, 13, 8), red)
    s.box("head", (-11, y + 6.6, 31), (22, 5.6, 7), dark, turn=(10, 0, 0))
    # The eye on its forehead, where the beam comes from.
    s.box("head", (-6, y + 8, 27), (12, 12, 7), dark, turn=(0, 0, 45))
    lamp = s.box("head", (-4.4, y + 9.6, 33), (8.8, 8.8, 1.6), plain("#3a0a10"), turn=(0, 0, 45))
    s.draw("head", lamp, "front", ["OOOOOO", "OYYYYO", "OYKYYO", "OYYKYO", "OYYYYO", "OOOOOO"], {"O": "#ff6a1e", "Y": "#ffd257", "K": "#2a0508"}, at=(0, 0), lift=0.2)
    for side in s.both():
        s.draw("head", face, "left" if side == "left" else "right", ["OOOO", "OYKO", "OOOO"], {"O": "#ff7a1e", "Y": "#ffe08a", "K": "#2a0508"}, at=(3 if side == "left" else 14, 6))
        for number, (x, z, long) in enumerate(((8.4, 37.4, 11), (4, 38.4, 7), (11.4, 32, 9), (12.4, 25, 7), (12.6, 18, 6))):
            s.box("head", (x - 1.3, y - 2 - long, z - 1.3), (2.6, long, 2.6), ivory, turn=(-6, 0, 5))
        # Horns that point backward, and fins like ears.
        s.box("head", (9, y + 13, 2), (4.4, 4.4, 16), ivory, turn=(24, 14, 0))
        s.box("head", (13, y + 18, -10), (3, 3, 14), ivory, turn=(40, 20, 0))
        s.box("head", (13, y - 4, 2), (1.6, 19, 16), fin, turn=(0, 42, -10), origin=(14, y + 4, 16))
        s.box("head", (6, y - 4, 38), (1.2, 1.2, 18), plain("#c93a45"), turn=(26, 34, 0), origin=(8, y - 2, 38))
        s.bone(f"fin_{side}", (14, y - 7, 0), "body", (0, 0, -26), zoom=1.6, block="crimson_planks")
        s.box(f"fin_{side}", (13, y - 9, -2), (26, 3.4, 6), dark)
        s.box(f"fin_{side}", (14, y - 8.2, -18), (24, 1.6, 18), fin.torn(0.2), turn=(0, 14, 0), origin=(14, y - 8, 0))
        for number in range(3):
            s.box(f"fin_{side}", (20 + number * 7.6, y - 8.8, -14 + number * 3), (2, 2.8, 16 - number * 2), dark, turn=(0, 14, 0))
    s.bone("jaw", (0, y - 4, 12), "head", (12, 0, 0), zoom=1.4, block="red_nether_bricks")
    s.box("jaw", (-12, y - 11, 11), (24, 6, 21), dark)
    s.box("jaw", (-9, y - 10.4, 31), (18, 5.4, 7), dark)
    s.box("jaw", (-9, y - 6, 12), (18, 1.6, 24), flesh("#b53a4a"))
    s.box("jaw", (-10, y - 12.4, 12), (20, 2.4, 22), belly)
    for side in s.both():
        for x, z, long in ((7.4, 36, 8), (3, 36.6, 5), (10.4, 29, 7), (10.6, 22, 5)):
            s.box("jaw", (x - 1.2, y - 6, z - 1.2), (2.4, long, 2.4), ivory, turn=(6, 0, -6))
    # The body behind it, in pieces that follow each other.
    above, z = "body", -12
    for number, (size, piece) in enumerate(((25, 17), (20, 16), (15.4, 15), (11, 14), (7, 12)), 1):
        name = f"tail_{number}"
        s.bone(name, (0, y, z), above, (0, 0, 0), zoom=1.4, block="red_nether_bricks" if number < 5 else "crimson_planks")
        s.box(name, (-size / 2, y - size / 2, z - piece), (size, size, piece + 2), red)
        s.box(name, (-size * 0.4, y - size / 2 - 1.4, z - piece), (size * 0.8, 3, piece + 1), belly)
        s.box(name, (-size * 0.44, y + size / 2 - 1.6, z - piece + 1), (size * 0.88, 3, piece - 3), dark)
        s.box(name, (-1.2, y + size / 2, z - piece * 0.8), (2.4, size * 0.44, 4.4), ivory, turn=(-34, 0, 0))
        above, z = name, z - piece
    for side in s.both():
        s.box("tail_5", (0, y - 1, z - 20), (15, 2, 24), fin.torn(0.3), turn=(0, 34, 0), origin=(1, y, z + 2))
    for x, y2, z2, size in ((-11, y + 13, -9, 4), (10, y + 14, -12, 3.4), (12.6, y + 2, -11, 3), (-13.4, y - 5, 4, 3.6)):
        s.box("body", (x, y2, z2), (size, size, size), stone("#cfc4ae"))
    s.bone("blood", (0, y, 0), "body", zoom=1.4, states=["coils", "red_sea"], light=15)
    one = s.bones["body"].boxes[0]
    s.box("blood", one.low - 0.4, one.size + 0.8, veins("#ff5030", 5), glow=15, without=("front",))
    s.bone("water", (0, 22, 0), "body", zoom=2, states=["red_sea"], light=15)
    s.ring("water", (0, 22, 0), 40, 12, (16, 5, 5), blaze("#ff9a8a", "#d3283a", "#7a0f20").clear(190), lean=(14, 0, 0), sink=8, glow=8)
    tails = [f"tail_{number}" for number in range(1, 6)]
    fin_moves = lambda time, angle: {f"fin_{side}": sway(time, turned(0, 0, angle * sign), turned(0, 12 * sign, -angle * sign)) for side, sign in (("left", 1), ("right", -1))}
    late = lambda time, angle, number: sway(time, *[turned(0, round(angle * math.sin(math.radians(90 * step - 50 * number)), 2)) for step in range(4)])
    s.move("idle", 100, {"body": sway(100, {"position": (0, 0, 0)}, {"position": (0, 2, 0)}, {"position": (0, 0, 0)}, {"position": (0, -2, 0)}), "head": sway(100, turned(0), turned(4, 5), turned(0), turned(4, -5)), "jaw": sway(100, turned(0), turned(9)),
                         **{name: late(100, 11, number) for number, name in enumerate(tails)}, **fin_moves(100, 10)}, loop=True)
    s.move("walk", 40, {"body": sway(40, turned(0, 4), turned(0, 0, 4), turned(0, -4), turned(0, 0, -4)), "head": sway(40, turned(0, -6), turned(0), turned(0, 6), turned(0)), "jaw": sway(40, turned(4), turned(8)), **{name: late(40, 17, number) for number, name in enumerate(tails)}, **fin_moves(40, 20)}, loop=True)
    s.move("attack", 24, {"body": [(0, turned(-8, position=(0, 2, -7))), (6, turned(6, position=(0, -1, 14))), (24, NONE)], "head": [(0, turned(-24)), (6, turned(14)), (24, NONE)], "jaw": [(0, turned(46)), (5, turned(44)), (7, turned(-10)), (24, NONE)],
                          **{name: [(0, turned(0, 14 * (-1) ** number)), (6, turned(-6)), (24, NONE)] for number, name in enumerate(tails)}})
    s.move("cast", 34, {"body": [(0, NONE), (24, turned(-14, position=(0, 6, 0))), (34, turned(-15, position=(0, 6, 0)))], "head": [(0, NONE), (24, turned(-12)), (34, turned(-14))], "jaw": [(0, NONE), (24, turned(38)), (34, turned(42))], **{name: [(0, NONE), (24, turned(16, 10 * (-1) ** number)), (34, turned(18, 11 * (-1) ** number))] for number, name in enumerate(tails)}})
    s.move("hurt", 8, {"head": [(0, NONE), (3, turned(-6, 10, 5)), (8, NONE)], "jaw": [(0, NONE), (3, turned(12)), (8, NONE)]})
    s.move("phase-transition", 50, {"body": [(0, NONE), (14, turned(12, position=(0, -6, 0))), (30, turned(-20, position=(0, 8, 0))), (50, NONE)], "head": [(0, NONE), (14, turned(18)), (30, turned(-30)), (50, NONE)], "jaw": [(0, NONE), (14, turned(-8)), (30, turned(50)), (40, turned(48)), (50, NONE)],
                                    **{name: [(0, NONE), (14, turned(0, 34)), (30, turned(12, -34)), (50, NONE)] for name in tails}})
    s.move("death", 40, {"body": [(0, NONE), (16, turned(-10, 0, 30, position=(0, 5, 0))), (40, turned(8, 0, 150, position=(0, -14, 0)))], "head": [(0, NONE), (16, turned(-28)), (40, turned(20))], "jaw": [(0, NONE), (16, turned(50)), (40, turned(34))], **{name: [(0, NONE), (16, turned(14, 20 * (-1) ** number)), (40, turned(-14, 0))] for number, name in enumerate(tails)}})
    spin(s, ("water", 12), seconds=12)


@look("first_flame", 5.8, 64, "It burned before the Nether had walls. First an ember, then a flame, a wildfire, and in the end blue.")
def first_flame(s):
    coal, melt, horn = stone("#241a1c", 6).cracks("#ff7a1e", 2), lava("#ffb02e", "#4a1a14", 0.62), stone("#1a1416")
    fire, blue = blaze("#fff6c8", "#ff9a28", "#d23c14"), blaze("#f2ffff", "#4fe0ff", "#1f6fd0")
    f = human(s, legs=22, torso=21, head=10, wide=17, deep=10, arm=6, leg=6, neck=0, long=30, chest=coal, belly=melt, sleeve=melt, glove=coal, face=melt,
              blocks=("magma_block", "shroomlight", "magma_block", "magma_block"), rest=((-4, 0, 16), (-34, 0, 0)), robe=True, stoop=8)
    # Ribs of cooled stone around a heart of fire.
    s.box("chest", (-6, f.waist + 1, 3), (12, 9, 2.6), fire, glow=15)
    for number, y in enumerate((f.waist + 1, f.waist + 4.4, f.waist + 7.8)):
        for side in s.both():
            s.box("chest", (1.6, y, 4.6), (8.4, 1.8, 2), horn, turn=(0, 14, 10))
    s.box("chest", (-1, f.waist, 5.4), (2, 11, 1.6), horn)
    # A skull with horns like branches.
    s.box("head", (-6, f.top - 3.4, -6), (12, 4, 12), horn.cracks("#ff7a1e", 1))
    s.box("head", (-5.6, f.chin - 1, -5.6), (11.2, 10, 5), horn)
    s.box("head", (-4, f.chin - 2.4, 1), (8, 3, 5.4), horn)
    for side in s.both():
        s.draw("head", f.face, "front", ["WWW.", "YWWW", ".YYY"], {"W": "#ffffff", "Y": "#fff0a0"}, at=(5.6, 3.6))
        s.box("head", (0.6, f.chin + 5.4, 4.8), (5, 1.8, 1.4), horn, turn=(0, 0, 18))
        s.box("head", (4.6, f.top - 1, -2), (9, 3.6, 3.6), horn, turn=(0, 0, 22), origin=(4.6, f.top, 0))
        s.box("head", (11.6, f.top + 2.4, -1.6), (3.2, 11, 3.2), horn, turn=(0, 0, -10))
        s.box("head", (12.4, f.top + 13, -1), (2, 5, 2), fire, turn=(0, 0, 6), glow=15)
        s.box("head", (7, f.top + 3, -1.2), (2.2, 6, 2.2), horn, turn=(-10, 0, 14))
        # Rocks on the shoulders and fists too large for it.
        s.box(f"arm_{side}", (f.side - 4, f.shoulder - 2, -5.4), (10.4, 7, 10.8), coal, turn=(0, 0, -14))
        s.box(f"arm_{side}", (f.side + 0.6, f.shoulder + 4, -2), (4, 8, 4), horn, turn=(0, 0, -24))
        s.box(f"arm_{side}", (f.side - 2.6, f.shoulder + 4, -3.6), (3, 6, 3), horn, turn=(-8, 0, -6))
        s.box(f"fore_{side}", (f.side - 4.4, f.hand - 2, -4.4), (8.8, 11, 8.8), coal)
        for finger in (-3.2, 0, 3.2):
            s.box(f"fore_{side}", (f.side - 3, f.hand - 6, finger - 1.3), (5, 4.6, 2.6), horn, turn=(10, 0, 0))
        s.box(f"fore_{side}", (f.side - 3.4, f.hand + 9, -3.4), (6.8, 2, 6.8), fire, glow=15)
    s.bone("skirt", (0, f.hip + 2, 0), "body", block="magma_block")
    s.box("skirt", (-6.4, 12, -4.6), (12.8, 13, 9.2), melt)
    s.box("skirt", (-4.8, 5, -3.6), (9.6, 8, 7.2), melt)
    s.box("skirt", (-3, 0, -2.4), (6, 6, 4.8), fire, glow=15)
    s.ring("skirt", (0, 17, 0), 7.4, 9, (5.4, 14, 2.4), coal, lean=(-10, 0, 0), sink=4)
    # The fire, which grows with every phase.
    def burning(name, skin, states, sizes, y=f.top - 1):
        s.bone(name, (0, y, -1), "head", zoom=1.3, states=states, light=15)
        for open, many, wide, long in sizes:
            petals(s, name, (0, y, -1), 3, many, (wide, long, 2), skin, open, first=0.5 * (many % 2), glow=15)
    burning("hair_1", fire, ["ember"], ((10, 6, 4, 7), (-6, 5, 3, 10)))
    burning("hair_2", fire, ["flame", "wildfire"], ((20, 8, 5, 12), (4, 7, 4.4, 18), (-8, 4, 3.4, 23)))
    burning("hair_3", blue, ["soulfire"], ((24, 8, 5, 14), (6, 7, 4.4, 21), (-8, 4, 3.4, 27)))
    for name, skin, states in (("wings_1", fire, ["wildfire"]), ("wings_2", blue, ["soulfire"])):
        s.bone(name, (0, f.neck - 6, -6), "chest", zoom=2, states=states, light=15)
        for side in s.both():
            for number, (angle, long) in enumerate(((-28, 34), (-52, 38), (-76, 34), (-100, 26))):
                s.box(name, (3, f.neck - 6, -8 - number * 0.3), (6, long, 1.6), skin.torn(0.1), turn=(0, 0, angle), origin=(4, f.neck - 6, -7), glow=15)
    for name, skin, states, more in (("rods_1", blaze("#ffe9a0", "#ffb02e", "#c2611b"), ["ember", "flame", "wildfire"], 0), ("rods_2", blaze("#f2ffff", "#6fe6ff", "#2a7ad8"), ["soulfire"], 1)):
        s.bone(name, (0, 16, 0), "body", (5, 0, 4), zoom=2, states=states, block="gold_block" if more == 0 else None, light=15)
        s.ring(name, (0, 16, 0), 22, 6, (3.4, 15, 3.4), skin, lean=(0, 0, 8), sink=7, glow=15)
    s.bone("cracks", (0, f.waist, 0), "chest", states=["soulfire"], light=15)
    s.box("cracks", f.chest.low - 0.3, f.chest.size + 0.6, veins("#6fe6ff", 4), glow=15, without=("top", "bottom"))
    s.box("cracks", (-6.3, f.waist + 0.8, 3.4), (12.6, 9.4, 2.6), blue, glow=15, only=("front",))
    moves(s, f, heavy=1.35, hover=2, two=True, reach=-140)
    for name, ticks in (("idle", None), ("walk", None)):
        ticks = int(s.moves[name]["length"][:-1])
        s.move(name, ticks, {hair: sway(ticks, {"scale": 1}, {"scale": 1.1}, {"scale": 0.95}, {"scale": 1.06}) for hair in ("hair_1", "hair_2", "hair_3")}, loop=True)
        s.move(name, ticks, {wing: sway(ticks, turned(0), {"rotation": (-8, 0, 0), "scale": 1.08}) for wing in ("wings_1", "wings_2")}, loop=True)
    spin(s, ("rods_1", 6), ("rods_2", 6), seconds=8)


@look("outer_dark", 7.5, 76, "What is left when all lights are out. It only looks like somebody because somebody is looking.")
def outer_dark(s):
    void, dark, edge = stars("#07050f", share=0.028, cloud="#1d1240"), plain("#0b0812", contrast=1.3), "#5b2fa8"
    white = flat("#ffffff")
    f = human(s, legs=34, torso=22, head=9, wide=13, deep=7, arm=4, leg=4, neck=2, long=38, chest=void, belly=dark, sleeve=dark, glove=void, face=dark,
              blocks=("black_concrete", "black_concrete", "black_concrete", "black_concrete"), rest=((-4, 0, 10), (-16, 0, 0)), robe=True, stoop=10)
    # Large enough to cover the eyes of the Enderman below it, also when it is angry.
    s.box("head", (-7.4, f.top - 3.6, -7.4), (14.8, 15, 14.8), dark)
    s.box("head", (-6, f.chin - 4, -5.6), (12, 9, 11.2), void)
    s.box("head", (-4, f.chin - 8, -2), (8, 6, 6), dark.torn(0.6))
    face = s.box("head", (-6.4, f.top - 3, 7.2), (12.8, 14, 0.8), plain("#050308"))
    # No face, only a ring of light around nothing.
    s.draw("head", face, "front", ["....WWWWW....", "..WWVVVVVWW..", ".WV.......VW.", ".WV.......VW.", "WV.........VW", "WV.........VW", "WV.........VW", ".WV.......VW.", ".WV.......VW.", "..WWVVVVVWW..", "....WWWWW...."], {"W": "#ffffff", "V": "#9a6bff"}, at=(0, 1.4))
    for side in s.both():
        for number, (x, y, high, lean, back) in enumerate(((4, 10, 16, -16, -14), (6.6, 6, 14, -40, -8), (7, 0, 11, -66, 0))):
            s.box("head", (x - 1, f.top + y - 2, -2), (2.4, high, 2.4), dark.fade(edge, 0, 0.7, 0.8), turn=(back, 0, lean), origin=(x, f.top + y - 2, -1))
        s.box(f"arm_{side}", (f.side - 3.2, f.shoulder - 5, -4), (7, 9, 8), dark.trim(edge, "b").torn(0.5), turn=(0, 0, -14))
        s.box(f"fore_{side}", (f.side - 2.8, f.hand + 5, -2.8), (5.6, 5, 5.6), dark.torn(0.6))
        for number, z in enumerate((-2, 0, 2)):
            s.box(f"fore_{side}", (f.side - 1.4 + (number == 1) * 0.4, f.hand - 8, z - 0.6), (1.4, 9, 1.4), dark, turn=(-6 + number * 6, 0, 4))
            s.box(f"fore_{side}", (f.side - 1.2, f.hand - 13, z * 1.3 - 0.4), (1, 6, 1), plain(edge), turn=(8 - number * 6, 0, -6), glow=6)
    # A small light in its chest: the one that everybody looks for.
    s.box("chest", (-3.6, f.waist + 3, 3), (7.2, 7.2, 1), plain("#050308"), turn=(0, 0, 45))
    s.box("chest", (-1.2, f.waist + 5.4, 3.7), (2.4, 2.4, 0.8), white, turn=(0, 0, 45), glow=15)
    skirt(s, f, void, 5, 4, 2, torn=void.fade("#050308", 0.2).torn(0.7), block="black_concrete")
    cape(s, f, (void.trim(edge, "lr"), void.fade("#050308", 0.2).torn(0.7)), long=52, wide=20, block="black_wool", lean=9)
    # More arms, when it stops pretending.
    for number, (y, lean, states) in enumerate(((f.neck - 4, 58, ["midnight", "the_outer_dark"]), (f.neck - 12, 96, ["the_outer_dark"])), 1):
        for side in s.both():
            s.bone(f"limb_{number}_{side}", (4, y, -4), "chest", (0, 26, lean), zoom=1.6, states=states)
            s.box(f"limb_{number}_{side}", (2.4, y - 22, -5.6), (3.2, 23, 3.2), dark.fade(edge, 0.7))
            s.bone(f"claw_{number}_{side}", (4, y - 21, -4), f"limb_{number}_{side}", (-70, 0, 0), zoom=1.6, states=states)
            s.box(f"claw_{number}_{side}", (2.8, y - 44, -5.2), (2.4, 24, 2.4), dark)
            for z in (-6, -4, -2):
                s.box(f"claw_{number}_{side}", (3.4, y - 53, z - 0.5), (1.2, 11, 1.2), plain(edge), turn=(-(z + 4) * 5, 0, 0), glow=6)
    s.bone("eyes", (0, 48, 0), "body", (4, 0, -6), zoom=2, states=["night", "midnight", "the_outer_dark"], light=15)
    for number in range(9):
        around = math.radians(40 * number)
        x, y, z = math.sin(around) * 24, 48 + (number * 7 % 5 - 2) * 6, math.cos(around) * 24
        s.box("eyes", (x - 3.4, y - 1.8, z - 0.6), (6.8, 3.6, 1.2), dark, turn=(0, 40 * number, 0))
        s.box("eyes", (x - 2.4 + math.sin(around) * 0.5, y - 1, z - 0.6 + math.cos(around) * 0.5), (4.8, 2, 1.2), flat("#d9c2ff"), turn=(0, 40 * number, 0), glow=15)
    s.bone("horizon", (0, 40, 0), "body", (16, 0, 10), zoom=2, states=["the_outer_dark"], light=15)
    s.ring("horizon", (0, 40, 0), 40, 20, (13, 1.4, 1.4), white, glow=15)
    moves(s, f, heavy=1.5, hover=2.4, reach=-125, two=True)
    for number in (1, 2):
        for name, ticks, change in (("idle", None, 7), ("walk", None, 12)):
            ticks = int(s.moves[name]["length"][:-1])
            s.move(name, ticks, {f"limb_{number}_{side}": sway(ticks, turned(0), turned(change, 0, change * sign), turned(0), turned(-change, 0, -change * sign)) for side, sign in (("left", 1), ("right", -1))}, loop=True)
        for name, frames in (("cast", ((0, 0), (0.75, 1), (1, 1.1))), ("attack", ((0, 1), (0.25, -0.8), (1, 0)))):
            ticks = int(s.moves[name]["length"][:-1])
            s.move(name, ticks, {f"limb_{number}_{side}": [(round(at * ticks), turned(-46 * value, 0, 30 * value * sign)) for at, value in frames] for side, sign in (("left", 1), ("right", -1))})
            s.move(name, ticks, {f"claw_{number}_{side}": [(round(at * ticks), turned(40 * value)) for at, value in frames] for side in ("left", "right")})
    spin(s, ("eyes", 1), ("horizon", 20), seconds=5)
