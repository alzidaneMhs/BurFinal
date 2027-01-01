"""How the dungeon bosses look with the resource pack."""

import math

from .figures import (NONE, axe, ball, beast, belt, bracers, burst, cape, drift, greaves, hammer, helmet, hold, human, moves, pauldrons, petals, shaft, shield,
    skirt, spear, spin, stalk, sway, tassets, turned)
from .looks import look
from .sculpt import bands, bark, blaze, bone, bricks, cloth, crystal, flat, flesh, fins, fur, lava, mail, pane, plain, plate, stars, stone, veins


@look("abyssal_archivist", 3.1, 46, "He reads what sank. His beard has suckers, and his book never dries.")
def abyssal_archivist(s):
    robe, skin, brass = cloth("#14505c"), flesh("#4f9a94"), plate("#b98f4a").fade("#3f8f7a", 0.5, 1.2, 0.5)
    glow, page = "#6ffff0", bone("#cfe0cf")
    f = human(s, legs=18, torso=14, head=8.4, wide=10.4, deep=6.4, arm=3.8, leg=4, chest=robe.trim("#b98f4a", "tb"), belly=robe, sleeve=robe, glove=skin, face=skin,
              blocks=("dark_prismarine", "prismarine", "dark_prismarine", "dark_prismarine"), rest=((-10, 0, 12), (-40, 0, -8)), robe=True, stoop=10)
    # A long, soft head like that of an octopus.
    s.box("head", (-5, f.top - 2, -7), (10, 5.4, 11), skin.dots("#2f6f70", 0.05))
    s.box("head", (-4.2, f.top + 1, -11), (8.4, 6, 9), skin.dots("#2f6f70", 0.07), turn=(-16, 0, 0))
    for side in s.both():
        s.draw("head", f.face, "front", ["KKK", "KCC", ".CW"], {"K": "#123c40", "C": glow, "W": "#ffffff"}, at=(5.4, 2.6))
        for number, (x, long, lean) in enumerate(((0.2, 9, -2), (1.8, 11, -7), (3.3, 8, -15))):
            s.box("head", (x, f.chin + 1.6 - long, 3.6 - number * 0.7), (1.5, long, 1.6), skin, turn=(-8, 0, lean), origin=(x, f.chin + 1.6, 4))
            s.box("head", (x + 0.1 - lean * 0.08, f.chin - long * 0.9, 4.6 - number * 0.7), (1.3, 1.4, 2.6), skin, turn=(-20, 0, lean))
        s.box("head", (4, f.chin + 1, -4), (1, 6, 5), fins("#2f8f8a"), turn=(0, 36, 0), origin=(4.2, f.chin + 3, 1))
        s.box(f"fore_{side}", (f.side - 2.8, f.hand + 1.4, -3), (5.6, 7, 6), robe.trim("#b98f4a", "b"))
        s.box("chest", (1, f.waist - 3, 3.2), (2.6, 12, 0.8), cloth("#0c2f3a").trim(glow, "r").dots(glow, 0.06))
    # Lenses in brass, a collar of shells.
    s.box("head", (-0.6, f.chin + 4.4, 4.2), (1.2, 1, 1), brass)
    s.box("chest", (-6.4, f.neck - 2, -4.6), (12.8, 3, 9.2), brass)
    for number in range(5):
        s.box("chest", (-5.4 + number * 2.4, f.neck - 3.4, 3.6), (1.8, 2.4, 1), plain("#e8d3c0").trim("#c98a78", "b"))
    belt(s, f, brass, crystal(glow))
    skirt(s, f, robe, 5, 3, 1, front=cloth("#0c2f3a").trim("#b98f4a", "blr"), torn=robe.fade("#2f8f7a", 0.4, 1.3).torn(0.35), block="dark_prismarine")
    for x, y, z in ((-7, 8, 5), (6.8, 12, 3.4), (7.4, 4, -3)):
        s.box("skirt", (x - 1.2, y, z - 1.2), (2.4, 2.4, 2.4), stone("#c9c2ae"))
    # The open book in his left hand.
    s.bone("book", (f.side, f.hand + 1, 3), "fore_left", (50, 0, 8), zoom=1.2, block="bookshelf")
    x, y, z = f.side, f.hand + 1, 3
    s.box("book", (x - 7, y - 1, z - 5), (14, 1, 10), plain("#5b2f2a").trim("#b98f4a", "tblr"))
    for sign in (-1, 1):
        s.box("book", (x + (0.2 if sign > 0 else -6.4), y - 0.2, z - 4.4), (6.2, 1.8, 8.8), page.dots("#2f5f5a", 0.2, sides=("up",)), turn=(0, 0, -7 * sign))
    s.bone("pages", (0, 25, 0), "body", (8, 0, 6), zoom=1.2)
    s.ring("pages", (0, 25, 0), 15, 5, (4, 5.4, 0.4), page.dots("#2f5f5a", 0.22), lean=(14, 24, 10), sink=7)
    s.bone("tide", (0, 6, 0), "body", zoom=1.4, states=["overdue"], light=12)
    s.ring("tide", (0, 3, 0), 13, 8, (3, 13, 3), flesh("#2f7f80").dots(glow, 0.06), lean=(26, 0, 0), sink=3)
    s.ring("tide", (0, 12.4, 0), 17.4, 8, (2, 7, 2), flesh("#3f9a94"), lean=(-24, 0, 0), sink=3)
    moves(s, f, hover=1.2, reach=-110)
    spin(s, ("pages", 5), ("tide", 8), seconds=12)


@look("astral_smith", 3.5, 46, "He forges constellations. The anvil on his back is older than some of them.")
def astral_smith(s):
    skin, leather, metal = plain("#2c3566", contrast=1.1).dots("#dfe6ff", 0.02), plain("#6a4630"), plate("#5e6b94")
    gold, star = plate("#e3b655", rivets=False), crystal("#fff0a8")
    f = human(s, legs=15, torso=17, head=9, wide=15, deep=9, arm=5.6, leg=5.4, neck=0, chest=skin, belly=leather, sleeve=skin, glove=skin, thigh=cloth("#1f2750"), boot=plate("#3a4164"), face=skin,
              blocks=("blue_terracotta", "smithing_table", "blue_terracotta", "blue_terracotta"), rest=((4, 0, 12), (-34, 0, 0)), stoop=9)
    # A welding mask with stars on it, and a beard from sparks.
    mask = s.box("head", (-5.2, f.chin + 1.4, 3.8), (10.4, 8.4, 1.8), metal.trim("#e3b655", "tblr"))
    s.draw("head", mask, "front", ["CCCCCC", "CWCCWC"], {"C": "#6fb8ff", "W": "#ffffff"}, at=(2.2, 2))
    s.draw("head", mask, "front", ["Y...Y", "..Y..", ".Y..Y"], {"Y": "#ffe08a"}, at=(2.6, 5), glow=11)
    s.box("head", (-5.4, f.top - 1.4, -5.4), (10.8, 2.4, 10.8), leather.trim("#e3b655", "b"))
    s.box("head", (-4, f.chin - 4.6, 2.8), (8, 6.4, 2.4), blaze("#fff6c8", "#ffc94a", "#7a86d8"), glow=11)
    s.box("head", (-2.4, f.chin - 7.4, 3), (4.8, 3, 1.8), blaze("#ffc94a", "#a88ad8", "#5e6bd8"), glow=9)
    for side in s.both():
        s.box("head", (4.8, f.chin + 4, 0), (1.4, 3, 3), gold)
        s.box(f"fore_{side}", (f.side - 3.4, f.hand - 0.6, -3.4), (6.8, 8.4, 6.8), leather.trim("#e3b655", "t"))
        s.box(f"arm_{side}", (f.side - 3.2, f.shoulder - 1.4, -4.2), (7.4, 4.6, 8.4), metal.trim("#e3b655", "b"), turn=(0, 0, -12))
    # The apron with a constellation burned into it.
    apron = s.box("chest", (-6, f.waist - 0.6, 4.2), (12, 9.6, 0.9), leather.trim("#e3b655", "tlr"))
    s.draw("chest", apron, "front", ["W......Y", ".b....b.", "..Y..b..", "...bW...", "..b..b..", ".Y....W."], {"W": "#ffffff", "Y": "#ffe08a", "b": "#8a6a52"}, at=(2, 1.6), glow=12)
    s.box("body", (-6.2, f.hip - 9, 4.3), (12.4, 11, 0.9), leather.trim("#e3b655", "blr"))
    belt(s, f, plain("#3b2618"), gold)
    for x, high in ((-6.4, 5), (5, 6)):
        s.box("body", (x, f.hip - high + 1, 3), (1.6, high, 1.6), metal)
        s.box("body", (x - 0.6, f.hip - high, 2.6), (2.8, 1.8, 2.4), metal)
    greaves(s, f, plate("#3a4164"), gold)
    s.bone("anvil", (0, f.neck - 5, -6), "chest", (4, 0, 0), zoom=1.2, block="anvil")
    s.box("anvil", (-7, f.neck - 1.6, -11), (14, 5, 6), metal.trim("#e3b655", "t"))
    s.box("anvil", (-10, f.neck - 0.4, -10), (4, 3, 4), metal)
    s.box("anvil", (-3, f.neck - 7, -10.4), (6, 6, 4.6), metal)
    s.box("anvil", (-5, f.neck - 10, -11), (10, 3.4, 6), metal.trim("#e3b655", "b"))
    for number, x in enumerate((-4, 0, 4)):
        s.box("anvil", (x - 1, f.neck + 4 + number % 2, -9), (2, 2, 2), star, turn=(45, 0, 45), glow=15)
    held = hold(s, f, zoom=1.6, block="anvil", turn=(82, 0, 0))
    hammer(s, held, 19, (7, 8, 13), metal, bark("#5a3b2a"), gold, flat("#ffe9a0"))
    s.bone("sparks", (0, 24, 0), "body", (8, 0, 8), zoom=1.4, light=15)
    s.ring("sparks", (0, 24, 0), 17, 7, (2.2, 2.2, 2.2), star, lean=(45, 0, 45), sink=8, glow=15)
    s.bone("figure", (0, 26, 0), "body", (-10, 0, -6), zoom=1.6, states=["disturbed"], light=15)
    s.ring("figure", (0, 26, 0), 23, 9, (3.4, 3.4, 3.4), crystal("#a8d4ff"), lean=(45, 0, 45), sink=9, glow=15)
    s.ring("figure", (0, 21.4, 0), 23, 9, (15, 0.7, 0.7), flat("#7fa8ff"), lean=(0, 0, 30), first=0.5, glow=12)
    moves(s, f, heavy=1.2)
    spin(s, ("sparks", 1), ("figure", 9), seconds=10)


@look("bonefire_champion", 4.1, 52, "Undefeated for a thousand fights, most of them after his death. The fire in his skull is the prize.")
def bonefire_champion(s):
    ivory, iron, red = bone("#dccfa8"), plate("#4a4240"), cloth("#a3331f")
    fire = blaze("#fff6c8", "#ffa52e", "#d84a14")
    gourd = plain("#d9761e").trim("#a34f12", "lr")
    f = human(s, legs=21, torso=16, head=8.6, wide=12, deep=6, arm=3, leg=3.2, neck=1.6, chest=flat("#1c1210"), belly=ivory, sleeve=ivory, glove=ivory, thigh=ivory, boot=ivory, face=fire,
              blocks=("bone_block", "jack_o_lantern", "bone_block", "bone_block"), rest=((4, 0, 14), (-34, 0, 0)))
    # Ribs around a fire.
    s.box("chest", (-3, f.waist + 1, -1.6), (6, 7.6, 3.2), fire, glow=15)
    for number in range(4):
        y, wide = f.waist + 0.4 + number * 2.5, 11.4 + number * 0.6
        s.box("chest", (-wide / 2, y, 2.4), (wide, 1.3, 1.4), ivory)
        s.box("chest", (-wide / 2, y, -3.8), (wide, 1.3, 1.4), ivory)
        for side in s.both():
            s.box("chest", (wide / 2 - 1.2, y, -3.2), (1.3, 1.3, 6.4), ivory)
    s.box("chest", (-1, f.waist, 2.8), (2, 10.4, 1.4), ivory)
    # The pumpkin that he won in his first fight.
    s.box("head", (-6, f.chin - 0.4, -6), (12, 10.6, 12), gourd, front=gourd, top=plain("#e08a2e"))
    face = s.bones["head"].boxes[-1]
    s.draw("head", face, "front", ["Y........Y", "YYY....YYY", ".YYY..YYY.", "....YY....", "Y.Y....Y.Y", "YYYYYYYYYY", ".YY.YY.YY."], {"Y": "#ffdf6a"}, at=(1, 2))
    s.box("head", (-1.2, f.top + 1.4, -1.2), (2.4, 3, 2.4), bark("#5c6b2a"), turn=(0, 0, 12))
    petals(s, "head", (0, f.top + 1, -1), 1.4, 6, (3, 9, 1.4), fire, 16, glow=15)
    for side in s.both():
        s.box("head", (5.2, f.top - 4, -1.4), (5, 2.8, 2.8), ivory, turn=(0, 0, 16))
        s.box("head", (8.8, f.top - 3, -1.1), (2.4, 7, 2.2), ivory, turn=(0, 0, -8))
        # Broken armor: medals from every round.
        s.box(f"arm_{side}", (f.side - 2.8, f.shoulder - 1.4, -3.8), (7, 4.4, 7.6), iron.trim("#d9a43a", "b"), turn=(0, 0, -12))
        s.box(f"arm_{side}", (f.side + 1.4, f.shoulder + 2.4, -1), (2, 6, 2), ivory, turn=(0, 0, -30))
        s.box(f"leg_{side}", (f.foot - 1.2, f.hip - 0.6, -2.2), (3, 2.4, 4.4), ivory)
        s.box(f"shin_{side}", (f.foot - 2.3, 1.4, -2.3), (4.6, 7, 4.8), iron.trim("#d9a43a", "t"))
        s.box(f"fore_{side}", (f.side - 2.2, f.hand + 3, -2.2), (4.4, 4.4, 4.4), plain("#6b3f26").trim("#d9a43a", "tb"))
    belt(s, f, plain("#6b3f26"), plate("#d9a43a", rivets=False))
    s.box("body", (-2, f.hip + 0.4, 3), (4, 3.6, 1.2), plate("#d9a43a", rivets=False), turn=(0, 0, 45))
    s.box("body", (-3.6, f.hip - 10, 2.6), (7.2, 11, 0.7), red.trim("#d9a43a", "lr").torn(0.4))
    s.box("body", (-4.6, f.hip - 9, -3.4), (9.2, 10, 0.7), red.torn(0.5))
    cape(s, f, (red.trim("#d9a43a", "lr"), red.fade("#ffa52e", 0.6, 1.3, 0.7).torn(0.5)), long=28, wide=11, block="red_wool")
    held = hold(s, f, zoom=1.8, block="iron_block", turn=(96, 0, 0))
    axe(s, held, 24, 13, plate("#8a8078", rivets=False).cracks("#ffa52e", 1), ivory, True, iron)
    name, front = shield(s, f, iron, plate("#d9a43a", rivets=False), 13, 13, block="iron_block")
    s.draw(name, front, "left", ["..IIIII..", ".IIIIIII.", ".IDDIDDI.", ".IDDIDDI.", ".IIIDIII.", "..IIIII..", "..I.I.I.."], {"I": "#e8dcb8", "D": "#ff9a2e"}, at=(2, 2.6), glow=5)
    s.bone("inferno", (0, 3, 0), "body", zoom=1.6, states=["final_round"], light=15)
    s.ring("inferno", (0, 4, 0), 13, 9, (4, 13, 1.6), fire.torn(0.1), lean=(-12, 0, 8), sink=4, glow=15)
    moves(s, f, heavy=1.1)
    spin(s, ("inferno", 9), seconds=10)


@look("cathedral_colossus", 5.1, 58, "One of the pillars that carried the cathedral. Roots taught it to walk, and a window became its heart.")
def cathedral_colossus(s):
    grey, dark, root = stone("#8a8f8c", 6), bricks("#6f7672", 7, 4), bark("#5e4a33")
    moss, light = plain("#5f7f3f").torn(0.4), "#ffd27a"
    f = human(s, legs=20, torso=22, head=9, wide=21, deep=13, arm=8, leg=8, neck=0, long=34, chest=dark, belly=grey, sleeve=grey, glove=dark, thigh=grey, boot=dark, face=grey,
              blocks=("mossy_stone_bricks", "chiseled_stone_bricks", "stone_bricks", "stone_bricks"), rest=((2, 0, 8), (-16, 0, 0)), stoop=6)
    # A rose window in the chest.
    frame = s.box("chest", (-7.4, f.waist - 0.6, 5.8), (14.8, 14, 1.8), grey.trim("#b4b9b4", "tblr"))
    s.draw("chest", frame, "front", ["....RRR....", "..BBDRDYY..", ".BBBDRDYYY.", ".BBDDDDDYY.", "DDDD.W.DDDD", "GGGDWWWDPPP", "DDDD.W.DDDD", ".YYDDDDDGG.", ".YYYDBDGGG.", "..YYDBDGG..", "....BBB...."],
           {"R": "#ff5a4a", "B": "#4a9aff", "Y": "#ffd24a", "G": "#5ad87a", "P": "#c86aff", "D": "#3a3f3d", "W": "#ffffff"}, at=(1.9, 1.4), glow=13)
    s.box("chest", (-3, f.neck - 3, 5.6), (6, 4, 2.6), grey, turn=(0, 0, 45))
    # The head is a saint without a face, under a pointed arch.
    s.draw("head", f.face, "front", ["DDDD.DDDD", "DYYD.DYYD", "DDDD.DDDD"], {"D": "#3f4442", "Y": light}, at=(0, 3.4), glow=12)
    s.box("head", (-6, f.chin - 1, -5.6), (12, 11, 4), dark)
    s.box("head", (-6.4, f.top - 1, -5.6), (12.8, 2.6, 11), grey.trim("#b4b9b4", "b"))
    for side in s.both():
        s.box("head", (4.4, f.chin - 1, -4), (1.8, 10, 8), dark)
        s.box("head", (0.4, f.top + 1, -4.8), (6, 2.2, 9), grey, turn=(0, 0, -32), origin=(6, f.top + 1.4, 0))
        # A pinnacle on each shoulder, like on a roof.
        s.box(f"arm_{side}", (f.side - 5.6, f.shoulder - 3, -6.6), (13, 7.4, 13.2), dark.trim("#b4b9b4", "tb"), turn=(0, 0, -6))
        s.box(f"arm_{side}", (f.side - 1.4, f.shoulder + 4, -3), (6, 7, 6), grey.trim("#b4b9b4", "b"), turn=(0, 0, -6))
        s.box(f"arm_{side}", (f.side + 0.4, f.shoulder + 10.6, -1.8), (3.6, 6, 3.6), grey, turn=(0, 0, -6))
        s.box(f"arm_{side}", (f.side + 1.6, f.shoulder + 16, -0.8), (1.6, 4.4, 1.6), plate("#c9a24a", rivets=False), turn=(0, 0, -6))
        s.box(f"arm_{side}", (f.side - 5.8, f.shoulder + 3.6, -6.8), (13.4, 1.6, 13.6), moss, turn=(0, 0, -6))
        s.box(f"fore_{side}", (f.side - 5.4, f.hand - 2, -5.4), (10.8, 13, 10.8), dark.trim("#b4b9b4", "t"))
        for z in (-4, -0.4, 3.2):
            s.box(f"fore_{side}", (f.side - 4.4, f.hand - 5.4, z - 1.4), (5.4, 4, 2.8), grey)
        for number, (x, z, lean) in enumerate(((-4.6, 4.4, 8), (4, 4.6, -10), (4.6, -4, -4))):
            s.box(f"arm_{side}", (f.side + x - 0.9, f.elbow - 2, z - 0.9), (1.8, 14, 1.8), root, turn=(4, 0, lean))
        s.box(f"shin_{side}", (f.foot - 5, -0.2, -5), (10, 4, 11), dark.trim("#b4b9b4", "t"))
        for x, z, turn in ((3, 4.6, (-50, 0, -18)), (-2.4, 5, (-56, 0, 14)), (4, -3.4, (40, 0, -46))):
            s.box(f"shin_{side}", (f.foot + x - 1, -0.6, z - 1), (2, 9, 2), root, turn=turn)
    s.box("body", (-9, f.hip - 1, -6), (18, 4, 12), dark.trim("#b4b9b4", "tb"))
    for number, (x, high) in enumerate(((-7, 9), (-3.6, 13), (0.4, 10), (4, 14), (7, 8))):
        s.box("body", (x - 0.9, f.hip - high + 2, 5.6), (1.8, high, 1.6), root if number % 2 else moss, turn=(-5, 0, number * 2 - 4))
    s.box("chest", (-9, f.neck - 1.6, -7), (18, 3, 14), moss)
    s.box("chest", (-6, f.waist, -9), (12, 16, 4), grey, turn=(6, 0, 0))
    for x in (-6, -1, 4):
        s.box("chest", (x, f.waist - 4, -8.6), (2, 22, 2), root, turn=(5, 0, x))
    # Rubble that floats when it breaks.
    s.bone("rubble", (0, 28, 0), "body", (4, 0, -6), zoom=1.8, states=["rubble"])
    s.ring("rubble", (0, 28, 0), 27, 8, (6, 5, 5), dark, lean=(24, 30, 14), sink=17)
    burst(s, f, light, ["rubble"], 5)
    moves(s, f, heavy=1.6, two=True, reach=-140)
    spin(s, ("rubble", 8), seconds=18)


@look("coral_abomination", 2.2, 36, "What a reef becomes when something heavy dies in it.")
def coral_abomination(s):
    reef = [plain(color).dots(dot, 0.08) for color, dot in (("#d8557a", "#ffb0c4"), ("#e08a3a", "#ffd9a0"), ("#8a5ad0", "#d0b0ff"), ("#3a86d8", "#a8dcff"), ("#d8c83a", "#fff6b0"))]
    rock, flesh_, ivory = stone("#5e6f6a"), flesh("#b8606a"), bone("#efe6cc")
    y = 18
    s.bone("body", (0, y, 0), block="horn_coral_block")
    ball(s, "body", (0, y, 0), 13, rock.dots("#3f9a8a", 0.06), 3)
    # One large eye above a mouth that is open too wide.
    s.bone("head", (0, y, 8), "body", block="brain_coral_block")
    s.box("head", (-7.6, y - 1, 8), (15.2, 11, 6), flesh_)
    eye = s.box("head", (-5, y + 0.6, 13), (10, 8, 2), plain("#f2ead6"))
    s.draw("head", eye, "front", ["..CCCC..", ".CCKKCC.", ".CKKKKC.", ".CKWKKC.", ".CCKKCC.", "..CCCC.."], {"C": "#4fe6d0", "K": "#0c2a30", "W": "#ffffff"}, at=(1, 1))
    s.box("head", (-6, y + 7.6, 12.4), (12, 2.4, 3.4), rock, turn=(-10, 0, 0))
    s.bone("jaw", (0, y - 2, 7), "body", (8, 0, 0), block="tube_coral_block")
    s.box("jaw", (-7.4, y - 9, 6), (14.8, 4, 9.4), rock)
    s.box("jaw", (-6, y - 5.6, 6), (12, 1, 8.4), flesh("#8a2f42"))
    s.box("body", (-7, y - 5, 8), (14, 5, 4), plain("#2a0f1a"))
    for number in range(6):
        x = -5.8 + number * 2.3
        s.box("head", (x - 0.7, y - 4.2 + number % 2, 13), (1.4, 4, 1.4), ivory)
        s.box("jaw", (x + 0.4, y - 5.4, 13.6), (1.4, 3.4 + number % 2, 1.4), ivory)
    # Corals in all colors: branches, fans, tubes, brains.
    def branch(x, y2, z, turn, skin, long):
        s.box("body", (x - 1, y2, z - 1), (2, long, 2), skin, turn=turn, origin=(x, y2, z))
        s.box("body", (x - 1, y2 + long * 0.5, z - 1), (5, 1.8, 1.8), skin, turn=turn, origin=(x, y2, z))
        s.box("body", (x + 2.6, y2 + long * 0.5, z - 1), (1.8, long * 0.5, 1.8), skin, turn=turn, origin=(x, y2, z))
        s.box("body", (x - 4, y2 + long * 0.34, z - 0.9), (3.6, 1.6, 1.6), skin, turn=turn, origin=(x, y2, z))
        s.box("body", (x - 4, y2 + long * 0.34, z - 0.9), (1.6, long * 0.44, 1.6), skin, turn=turn, origin=(x, y2, z))
    branch(-6, y + 9, 3, (8, 20, 16), reef[0], 13)
    branch(6.4, y + 9, 0, (-6, -30, -20), reef[1], 12)
    branch(0, y + 11, -5, (-22, 60, 4), reef[2], 14)
    branch(-9, y + 6, -6, (-24, 0, 44), reef[4], 11)
    branch(9, y + 5, -7, (-30, 40, -46), reef[3], 11)
    for x, y2, z, size, skin in ((11, y - 2, 4, 6, reef[2]), (-12.4, y, 3, 6.6, reef[3]), (-9, y - 8, 7, 5, reef[1]), (8, y - 9, 6, 5.4, reef[0]), (3, y + 9, 5, 5, reef[4])):
        s.box("body", (x - size / 2, y2 - size / 2, z - size / 2), (size, size, size), skin, turn=(10, 30, 8))
        s.box("body", (x - size * 0.36, y2 - size * 0.62, z - size * 0.36), (size * 0.72, size * 1.24, size * 0.72), skin, turn=(10, 30, 8))
    for side in s.both():
        s.bone(f"arm_{side}", (11, y - 1, 1), "body", (0, 0, 14), block="tube_coral_block")
        s.box(f"arm_{side}", (10, y - 8, -7), (2, 13, 14), fins(("#d8557a")).torn(0.2), turn=(0, 24, -20), origin=(11, y, 6))
        s.box(f"arm_{side}", (10, y - 12, 0), (4, 11, 4), rock, turn=(-14, 0, 8))
        s.box(f"arm_{side}", (10.6, y - 18, 1.4), (2.8, 7.6, 2.8), reef[1], turn=(-30, 0, 4))
    s.bone("tail_1", (0, y - 2, -10), "body", block="tube_coral_block")
    s.box("tail_1", (-5, y - 7, -19), (10, 10, 11), rock)
    s.bone("tail_2", (0, y - 2, -18), "tail_1")
    s.box("tail_2", (-3, y - 5, -28), (6, 6, 11), rock.dots("#3f9a8a", 0.1))
    s.box("tail_2", (-1, y - 11, -38), (2, 18, 12), fins("#e08a3a").torn(0.25))
    s.bone("bloom", (0, y, 0), "body", states=["blooming_reef"], light=15, zoom=1.3)
    for x, y2, z, turn, skin in ((-5, y + 11, 6, (30, 0, 14), reef[1]), (6, y + 11, 5, (26, 0, -16), reef[2]), (0, y + 13, 0, (0, 0, 0), reef[0]), (11, y + 3, -2, (0, 0, -70), reef[4]), (-12, y + 4, -2, (0, 0, 70), reef[0]), (0, y + 9, -10, (-60, 0, 0), reef[3])):
        for number in range(6):
            around = 60 * number
            s.box("bloom", (x - 1.4, y2, z - 0.4), (2.8, 6.4, 1), skin, turn=(turn[0] + 44 * math.cos(math.radians(around)), around, turn[2] - 44 * math.sin(math.radians(around)) * 0.4), origin=(x, y2, z))
        s.box("bloom", (x - 1.4, y2 + 0.6, z - 1.4), (2.8, 2.8, 2.8), crystal("#fff6b0"), turn=turn, origin=(x, y2, z), glow=15)
    drift(s, hover=1.4, time=64, arms=("arm_left", "arm_right"))
    for name, ticks, wave in (("idle", 64, 8), ("walk", 32, 18)):
        s.move(name, ticks, {"jaw": sway(ticks, turned(0), turned(12)), "tail_1": sway(ticks, turned(0, wave), turned(0, -wave)), "tail_2": sway(ticks, turned(0), turned(0, wave), turned(0), turned(0, -wave)), "head": sway(ticks, turned(0), turned(0, 6), turned(0), turned(0, -6))}, loop=True)
    s.move("attack", 18, {"jaw": [(0, turned(44)), (4, turned(-14)), (18, NONE)]})
    s.move("cast", 26, {"jaw": [(0, NONE), (18, turned(30)), (26, turned(36))]})


@look("crownspine_guardian", 5.7, 62, "The oath of the mountain. Three seals hold it back, and it breaks them one after another.")
def crownspine_guardian(s):
    rock, dark, snow = stone("#6d7480", 7), stone("#474d59", 6), plain("#eef4fa")
    gold, rune = plate("#cfa24a", rivets=False), "#5fe0ff"
    f = human(s, legs=20, torso=23, head=9.4, wide=23, deep=15, arm=8.6, leg=8.6, neck=0, long=36, chest=rock, belly=dark, sleeve=dark, glove=rock, thigh=dark, boot=rock, face=dark,
              blocks=("stone", "deepslate", "stone", "deepslate"), rest=((2, 0, 9), (-18, 0, 0)), stoop=12)
    # The crown is a mountain range that begins on its back.
    s.box("chest", (-13, f.neck - 9, -9), (26, 9, 17), rock)
    spines = ((0, 0, 21, 7), (-7, -2, 15, 6), (7, -2, 16, 6), (-12, 1, 10, 5), (12, 1, 11, 5), (-4, -7, 13, 5), (5, -7, 12, 5))
    for x, z, high, wide in spines:
        for step in range(3):
            size, y = wide * (1 - step * 0.28), f.neck - 2 + high * step / 3
            s.box("chest", (x * (1 + step * 0.1) - size / 2, y, z - 5 - step - size / 2), (size, high / 3 + 1, size), snow if step == 2 else rock, turn=(-6, 0, -x * 0.9))
    # A face in the rock, with a beard from icicles.
    s.box("head", (-6, f.top - 3, -4), (12, 5, 10.6), rock)
    s.box("head", (-6.4, f.top - 4, 4), (12.8, 3, 2.6), dark, turn=(12, 0, 0))
    s.box("head", (-1.4, f.chin + 2, 4.4), (2.8, 4.6, 2.4), rock)
    for side in s.both():
        s.draw("head", f.face, "front", ["CCC", "WWC"], {"C": rune, "W": "#ffffff"}, at=(6, 3.6))
        for number, x in enumerate((0.2, 2, 3.8)):
            s.box("head", (x - 0.2, f.chin - 5 + number * 1.6, 3.4), (1.6, 6.6 - number * 1.4, 1.8), crystal("#bfe8ff"))
        s.box(f"arm_{side}", (f.side - 6.4, f.shoulder - 4, -7.4), (14.6, 10, 14.8), rock, turn=(0, 0, -10))
        s.box(f"arm_{side}", (f.side - 5.6, f.shoulder + 5.4, -6.6), (13, 2, 13.2), snow.torn(0.3), turn=(0, 0, -10))
        s.box(f"arm_{side}", (f.side + 1, f.shoulder + 5, -3), (5, 9, 5), rock, turn=(0, 0, -26))
        s.box(f"arm_{side}", (f.side + 5, f.shoulder + 11, -2), (3, 6, 3), snow, turn=(0, 0, -26))
        s.box(f"fore_{side}", (f.side - 6.4, f.hand - 3, -6.4), (12.8, 15, 12.8), rock)
        rim = s.box(f"fore_{side}", (f.side - 6.8, f.hand + 6, -6.8), (13.6, 4, 13.6), gold)
        s.draw(f"fore_{side}", rim, "front", ["C.CC.C.CC", "CC.C.CC.C"], {"C": rune}, at=(2, 1))
        for z in (-4.4, 0, 4.4):
            s.box(f"fore_{side}", (f.side - 5, f.hand - 7, z - 1.8), (7, 5, 3.6), dark)
        s.box(f"shin_{side}", (f.foot - 5.4, -0.2, -5.4), (10.8, 5, 12), rock)
        s.box(f"leg_{side}", (f.foot - 5, f.knee + 1, -5), (10, 7, 10.4), rock)
    s.box("body", (-10, f.hip - 2, -7), (20, 5, 14), rock)
    s.box("body", (-10.4, f.hip + 1, -7.4), (20.8, 3, 14.8), gold)
    # The seals: round plates over the chest, one less in every phase.
    s.bone("chains", (0, f.waist + 8, 0), "chest", zoom=1.2, states=["first_seal", "second_seal"], block="gold_block")
    for turn in (-28, 28):
        for number in range(9):
            s.box("chains", (-14.4 + number * 3.2, f.waist + 6, 7.4 if number % 2 else 7.8), (3, 1.8 if number % 2 else 3, 1.4), gold, turn=(0, 0, turn), origin=(0, f.waist + 7, 8))
    for number, (x, y, states) in enumerate(((0, 7, ["first_seal"]), (-6.6, 12, ["first_seal", "second_seal"]), (6.6, 12, ["first_seal", "second_seal", "third_seal"])), 1):
        name = f"seal_{number}"
        s.bone(name, (x, f.waist + y, 9), "chest", states=states, light=13)
        disc = s.box(name, (x - 4, f.waist + y - 4, 8), (8, 8, 2.4), gold.trim("#fff0b0", "tblr"))
        s.draw(name, disc, "front", (["..CC..", ".C..C.", "C.WW.C", "C.WW.C", ".C..C.", "..CC.."], ["C....C", ".C..C.", "..WW..", "..WW..", ".C..C.", "C....C"], ["CCCCCC", "C....C", "C.WW.C", "C.WW.C", "C....C", "CCCCCC"])[number - 1], {"C": rune, "W": "#ffffff"}, at=(1, 1))
    burst(s, f, rune, ["third_seal"], 6)
    s.bone("stones", (0, 34, 0), "body", (6, 0, 4), zoom=2, states=["second_seal", "third_seal"])
    s.ring("stones", (0, 34, 0), 31, 7, (7, 8, 6), rock.cracks(rune, 1), lean=(20, 34, 16), sink=18)
    moves(s, f, heavy=1.7, two=True, reach=-138)
    spin(s, ("stones", 7), seconds=18)


@look("drowned_admiral", 3.1, 46, "Still at his post, a hundred meters below it. The hat stayed on.")
def drowned_admiral(s):
    coat, gold, skin = cloth("#9c2430"), plate("#d8ae4a", rivets=False), flesh("#5f9a8c")
    white, dark = cloth("#d8d3bf"), plain("#23262e")
    f = human(s, legs=19, torso=14, head=8, wide=11, deep=6, arm=4, leg=4.4, chest=coat.trim("#d8ae4a", "t"), belly=white, sleeve=coat, glove=skin, thigh=white.fade("#5f7f6a", 0.5), boot=dark, face=skin,
              blocks=("red_concrete", "prismarine", "red_concrete", "red_concrete"), rest=((2, 0, 10), (-28, 0, 0)))
    # The hat, and a beard from kelp with a starfish in it.
    hat = dark.trim("#d8ae4a", "t")
    s.box("head", (-4.8, f.top - 0.8, -4.6), (9.6, 3.6, 9.2), dark)
    s.box("head", (-8.4, f.top - 0.6, 3), (16.8, 5, 1.6), hat, turn=(-10, 0, 0))
    s.box("head", (-5, f.top + 3, 2.6), (10, 2.6, 1.6), hat, turn=(-10, 0, 0))
    s.box("head", (-8.4, f.top - 0.6, -4.6), (16.8, 5, 1.6), hat, turn=(10, 0, 0))
    crest = s.box("head", (-2.2, f.top + 0.4, 4), (4.4, 4.4, 1), gold, turn=(-10, 0, 0))
    s.draw("head", crest, "front", ["D.D", ".D.", "D.D"], {"D": "#2a2018"}, glow=0, at=(0.7, 0.7))
    kelp = cloth("#2f6b45")
    for side in s.both():
        s.draw("head", f.face, "front", ["CC", "WC"] if side == "left" else ["CC", "WC"], {"C": "#6ff0d8", "W": "#ffffff"}, at=(4.8, 2.8))
        for number, x in enumerate((0.1, 1.6, 3)):
            s.box("head", (x, f.chin - 5 + number, 3.4 - number * 0.4), (1.3, 7 - number * 0.8, 1.4), kelp, turn=(-5, 0, -3 - number * 5))
        # Epaulettes with fringes, cuffs, tails of the coat.
        s.box(f"arm_{side}", (f.side - 2, f.shoulder + 0.4, -3), (6, 1.8, 6), gold, turn=(0, 0, -8))
        s.box(f"arm_{side}", (f.side + 2.6, f.shoulder - 2.4, -3), (1.4, 3.4, 6), cloth("#e8c76a").torn(0.6), turn=(0, 0, -8))
        s.box(f"fore_{side}", (f.side - 2.6, f.hand + 3.4, -2.6), (5.2, 3.4, 5.2), white.trim("#d8ae4a", "t"))
        s.box("chest", (1.4, f.waist - 0.6, 2.6), (4.4, 9.4, 1.2), coat.trim("#d8ae4a", "l" if side == "left" else "l"))
        for number in range(3):
            s.box("chest", (2, f.waist + 1 + number * 2.8, 3.5), (1.2, 1.2, 0.7), gold)
        s.box(f"leg_{side}", (f.foot - 1.4, f.hip - 11, -3.4), (4.4, 12.4, 6), coat.trim("#d8ae4a", "b").torn(0.15), turn=(0, 0, 5))
        s.box(f"shin_{side}", (f.foot - 2.6, f.knee - 3.4, -2.6), (5.2, 2.6, 5.4), plain("#3a3f4a").trim("#d8ae4a", "t"))
    s.box("chest", (-1.6, f.neck - 4.4, 3), (3.2, 5.4, 1.2), white)
    star = plain("#e8743a")
    for number in range(5):
        s.box("chest", (-5.6, f.neck - 6.4, 3.6), (1.4, 3.4, 0.9), star, turn=(0, 0, 72 * number), origin=(-4.9, f.neck - 6.4, 4))
    belt(s, f, dark, gold)
    s.box("chest", (-1, f.waist - 2, 2.9), (2, 13, 0.8), plain("#5f7fa8").trim("#d8ae4a", "lr"), turn=(0, 0, 36))
    for x, y, z in ((-5.8, f.waist + 1, 2), (4.6, f.neck - 1, -3), (5, f.hip + 1, 2.4)):
        s.box("chest", (x - 0.9, y, z - 0.9), (1.9, 1.9, 1.9), stone("#cfc8b4"))
    # An anchor on his back.
    s.bone("anchor", (0, f.neck - 4, -5), "chest", (4, 0, 24), zoom=1.2, block="iron_block")
    rust = plate("#6b5a50")
    s.box("anchor", (-1, f.neck - 18, -6), (2, 24, 2), rust)
    s.box("anchor", (-5, f.neck + 2, -5.8), (10, 1.8, 1.6), rust)
    s.box("anchor", (-1.8, f.neck + 5.6, -5.8), (3.6, 3.6, 1.6), rust, turn=(0, 0, 45))
    for side in s.both():
        s.box("anchor", (0, f.neck - 18, -6), (8, 2, 2), rust, turn=(0, 0, 24), origin=(0, f.neck - 17, -5))
        s.box("anchor", (6, f.neck - 15, -6), (1.8, 5, 2), rust, turn=(0, 0, 14))
    s.bone("wreck", (0, 20, 0), "body", (4, 0, 4), zoom=1.4, states=["going_down"], light=12)
    s.ring("wreck", (0, 20, 0), 16, 6, (3, 9, 1.4), bark("#4f5f4a"), lean=(20, 20, 30), sink=9)
    s.ring("wreck", (0, 14, 0), 16, 6, (2, 2, 2), crystal("#a8f4ff"), first=0.5, sink=-12, glow=12)
    held = hold(s, f, zoom=1.4, block="prismarine_bricks", turn=(56, 0, 0))
    spear(s, held, 19, plate("#8fd0c0", rivets=False), bark("#5f6b4a"), 3, down=-18, trim=gold)
    moves(s, f, heavy=1.1, hover=0.8, thrust=True)
    spin(s, ("wreck", 6), seconds=12)


@look("ember_warden", 3.4, 48, "Guard of the vault: a suit of black iron that a flame put on.")
def ember_warden(s):
    iron, gold, fire = plate("#3a3436", contrast=1.3), plate("#d99a34", rivets=False), blaze("#fff6c8", "#ffa52e", "#d8481a")
    f = human(s, legs=20, torso=15, head=8.6, wide=12, deep=7, arm=4.4, leg=4, neck=1, chest=iron.trim("#d99a34", "tb"), belly=fire, sleeve=fire, glove=iron, face=fire,
              blocks=("blackstone", "shroomlight", "magma_block", "magma_block"), rest=((2, 0, 14), (-34, 0, 0)), robe=True)
    s.box("head", (-5.4, f.top - 3.4, -5.4), (10.8, 5, 10.8), iron.trim("#d99a34", "b"))
    s.box("head", (-5.4, f.chin - 1, -5.4), (10.8, 8, 3), iron)
    s.box("head", (-3.2, f.chin - 1.6, 3.6), (6.4, 4, 2.2), iron.trim("#d99a34", "t"))
    for number in range(4):
        s.box("head", (-3 + number * 1.7, f.chin + 2, 4.6), (0.9, 4.6, 1), iron)
    for side in s.both():
        s.box("head", (4.2, f.chin - 1, -3), (1.4, 7.6, 6), iron)
        s.draw("head", f.face, "front", ["WW"], {"W": "#ffffff"}, at=(5.2, 3.4), lift=0.2)
        s.box("head", (4.4, f.top - 1, -1.4), (5, 2.6, 2.6), gold, turn=(0, 0, 30), origin=(4.4, f.top, 0))
        s.box("head", (7.4, f.top + 2, -1.1), (2, 6, 2), gold, turn=(0, 0, 6))
    petals(s, "head", (0, f.top + 1, 0), 1.6, 6, (3.4, 9, 1.6), fire, 14, glow=15)
    pauldrons(s, f, iron.trim("#d99a34", "b"), (8, 5.4, 9), gold, -14, gold)
    lock = s.box("chest", (-3.4, f.waist + 1.4, 3), (6.8, 6.8, 1.4), gold)
    s.draw("chest", lock, "front", [".KKK.", ".KOK.", "..K..", "..K..", ".KKK."], {"K": "#1c1412", "O": "#ff9a2e"}, at=(0.9, 0.9), glow=8)
    s.box("chest", (-5, f.neck - 0.8, -4.4), (10, 2.4, 8.8), gold)
    belt(s, f, iron.trim("#d99a34", "tb"), gold)
    for side in s.both():
        s.box(f"fore_{side}", (f.side - 3, f.hand - 0.4, -3), (6, 8.4, 6), iron.trim("#d99a34", "t"))
        s.box("body", (1.4, f.hip - 8, 2.6), (4.6, 9.4, 1.4), iron.trim("#d99a34", "b"), turn=(-8, 0, 8))
        s.box("body", (4.4, f.hip - 8, -3.4), (1.4, 9.4, 6.8), iron.trim("#d99a34", "b"), turn=(0, 0, 12))
        s.box("body", (0.4, f.hip - 8, -4.4), (5.4, 9.4, 1.4), iron.trim("#d99a34", "b"), turn=(8, 0, 6))
    s.bone("skirt", (0, f.hip + 1, 0), "body", block="shroomlight", light=15)
    for size, y, high in ((8, 13, 9), (6, 6.6, 7.4), (3.6, 1, 6.4)):
        s.box("skirt", (-size / 2, y, -size / 2), (size, high, size), fire, turn=(0, 20 * size, 0), glow=15)
    # Keys to every door of the vault.
    s.bone("keys", (0, 24, 0), "body", (6, 0, 6), zoom=1.4)
    s.ring("keys", (0, 24, 0), 16, 6, (1.4, 7, 1), gold, lean=(0, 0, 0), sink=5)
    s.ring("keys", (0, 28.4, 0), 16, 6, (3.6, 3, 1), gold, sink=5)
    s.ring("keys", (0, 21, 0), 16, 6, (3, 1.2, 1), gold, sink=5)
    s.bone("flames", (0, 16, 0), "body", zoom=1.6, states=["open_flame"], light=15)
    s.ring("flames", (0, 14, 0), 21, 8, (4, 14, 2), fire.torn(0.1), lean=(-10, 0, 10), sink=6, glow=15)
    burst(s, f, "#ffd25a", ["open_flame"], 3)
    held = hold(s, f, zoom=1.6, block="gold_block", turn=(58, 0, 0))
    x, y, z = held[1]
    shaft(s, held[0], held[1], -16, 22, iron, 1.5)
    s.box(held[0], (x - 0.9, y + 21, z - 4), (1.8, 8, 8), gold, turn=(45, 0, 0))
    s.box(held[0], (x - 1, y + 23, z - 2), (2, 4, 4), fire, turn=(45, 0, 0), glow=15)
    for near in (9, 13):
        s.box(held[0], (x - 0.8, y - near, z + 0.6), (1.6, 2.4, 5), gold)
    moves(s, f, hover=2, thrust=True)
    spin(s, ("keys", 6), ("flames", 8), seconds=10)


@look("furnace_hierarch", 3.5, 48, "The voice of the burning choir. When he sings, one sees the coal.")
def furnace_hierarch(s):
    brick, iron, robe = bricks("#6b5f5c", 5, 3), plate("#4a4a50"), cloth("#7a2418")
    gold, fire = plate("#d99a34", rivets=False), blaze("#fff6c8", "#ffa52e", "#d8481a")
    f = human(s, legs=20, torso=14, head=9, wide=11, deep=7, arm=4, leg=4, neck=0.6, chest=robe.trim("#d99a34", "tb"), belly=robe, sleeve=robe, glove=iron, face=brick,
              blocks=("red_nether_bricks", "blast_furnace", "red_nether_bricks", "red_nether_bricks"), rest=((-8, 0, 14), (-40, 0, 0)), robe=True)
    # A furnace for a head, with a mitre as its chimney.
    front = s.box("head", (-5.4, f.chin - 0.4, -5), (10.8, 10, 10.4), brick.trim("#9a8f8a", "tb"))
    s.draw("head", front, "front", ["IIIIIIII", "IOWIIWOI", "IIIIIIII", ".IIIIII.", "IYOYYOYI", "IYYYYYYI", "IOYOOYOI", "IIIIIIII"], {"I": "#2a2628", "O": "#ff7a1e", "Y": "#ffcf4a", "W": "#fff6c8"}, at=(1.4, 1.2))
    for number in range(4):
        s.box("head", (-3.4 + number * 2, f.chin + 0.8, 5.4), (0.8, 4.4, 0.7), iron)
    s.box("head", (-5.8, f.top, -5.4), (11.6, 1.8, 11.2), iron.trim("#d99a34", "b"))
    s.box("head", (-4.4, f.top + 1.6, -3.4), (8.8, 6, 6.8), robe.trim("#d99a34", "tblr"))
    s.box("head", (-2.8, f.top + 7.4, -2.6), (5.6, 4, 5.2), robe.trim("#d99a34", "tlr"))
    s.draw("head", s.bones["head"].boxes[-2], "front", ["..O..", ".OYO.", "OYWYO", ".OYO."], {"O": "#ff7a1e", "Y": "#ffcf4a", "W": "#ffffff"}, at=(1.9, 1))
    s.box("head", (-1.2, f.top + 11, -1.2), (2.4, 3, 2.4), fire, glow=15)
    for side in s.both():
        s.box("head", (5, f.chin + 1, -3), (3, 3, 3), iron)
        s.box("head", (6.2, f.chin + 3, -2.8), (2.4, 9, 2.4), iron.trim("#d99a34", "t"))
        s.box("head", (6.6, f.chin + 11.6, -2.4), (1.6, 0.8, 1.6), flat("#ffb02e"), glow=15)
        s.box("chest", (1, f.waist - 4, 3.5), (3, 13, 0.8), cloth("#e2c48a").trim("#d99a34", "lr"))
        s.box(f"fore_{side}", (f.side - 3, f.hand + 1.4, -3.2), (6, 7.4, 6.4), robe.trim("#d99a34", "b"))
        s.box(f"fore_{side}", (f.side - 2.4, f.hand - 1.4, -2.4), (4.8, 3.6, 4.8), iron)
    pauldrons(s, f, brick.trim("#9a8f8a", "b"), (6.4, 4, 8), gold, -12)
    s.box("chest", (-6, f.neck - 1.6, -4.6), (12, 2.6, 9.2), gold)
    belt(s, f, iron, gold)
    skirt(s, f, robe, 5, 3, 1.4, front=cloth("#e2c48a").trim("#d99a34", "blr"), torn=robe.fade("#ff8a22", 0.7, 1.4).trim("#d99a34", "b"), block="red_nether_bricks")
    # A censer that swings on its chain.
    held = hold(s, f, zoom=1.4, block="gold_block", turn=(44, 0, 0))
    x, y, z = held[1]
    shaft(s, held[0], held[1], -18, 20, iron, 1.4)
    s.box(held[0], (x - 0.8, y + 19, z - 0.8), (1.6, 1.6, 9), gold)
    s.bone("censer", (x, y + 19, z + 7.4), "weapon", (0, 0, 0), zoom=1.2, light=15)
    for number in range(4):
        s.box("censer", (x - 0.4, y + 17 - number * 2, z + 7), (0.8, 1.6, 0.8), gold)
    s.box("censer", (x - 2.6, y + 5.4, z + 4.8), (5.2, 5.4, 5.2), gold.dots("#ffcf4a", 0.2, 2), turn=(0, 45, 0))
    s.box("censer", (x - 1.8, y + 6.4, z + 5.6), (3.6, 6.4, 3.6), fire, glow=15)
    s.bone("choir", (0, 27, 0), "body", (4, 0, -4), zoom=1.5, states=["blaze"], light=15)
    s.ring("choir", (0, 27, 0), 18, 6, (5, 5, 4), brick, sink=7)
    s.ring("choir", (0, 27, 0), 20.2, 6, (3, 3, 0.6), fire, sink=7, glow=15)
    s.ring("choir", (0, 31.4, 0), 18, 6, (2, 4, 2), fire, sink=7, glow=15)
    moves(s, f, hover=1, reach=-115)
    for name in ("idle", "walk", "cast"):
        ticks = int(s.moves[name]["length"][:-1])
        s.move(name, ticks, {"censer": sway(ticks, turned(-14), turned(0, 0, 9), turned(14), turned(0, 0, -9))}, loop=name != "cast")
    spin(s, ("choir", 6), seconds=12)


@look("glacial_behemoth", 3.7, 54, "A mammoth that carries a glacier. When the ice melts, one sees how angry it is.")
def glacial_behemoth(s):
    coat, pale, ivory = fur("#6f86a3", 6), fur("#a9c0d6", 5), bone("#f0ead8")
    ice, skin = crystal("#a8e2ff", 7), flesh("#7d8ea8")
    f = beast(s, body=(26, 24, 34), legs=15, leg=8, neck=(17, 16, 6), head=(18, 17, 14), rise=5, skin=coat, limb=coat, hoof=pale, face=coat, blocks=("light_blue_wool", "packed_ice", "light_blue_wool"), tail=(2, 4, 7))
    # A curtain of hair, a hump, small ears, a trunk in four parts, tusks.
    s.box("body", (-13.8, 10, -16), (27.6, 9, 32), pale.torn(0.5))
    s.box("body", (-11, 37, -2), (22, 7, 18), coat)
    top = f.neck + 8.5
    s.box("head", (-8, top - 2, f.snout - 1), (16, 7, 12), pale)
    s.box("head", (-6, top + 3.4, f.snout), (12, 3.4, 9), pale)
    s.box("head", (-9.6, f.neck - 11, f.snout), (19.2, 8, 9), pale.torn(0.5))
    for side in s.both():
        s.draw("head", f.face, "front", ["CC", "WC"], {"C": "#6fe0ff", "W": "#ffffff"}, at=(13, 6))
        s.draw("head", f.face, "left" if side == "left" else "right", ["CCC", "CWC"], {"C": "#6fe0ff", "W": "#ffffff"}, at=(1.4 if side == "left" else 9.4, 6))
        s.box("head", (8.6, f.neck - 1, f.snout - 1), (7, 9, 2), coat, turn=(0, 34, -12), origin=(9, f.neck + 4, f.snout))
        s.box("head", (6, f.neck - 9, f.nose - 3), (4, 4, 8), ivory, turn=(20, 10, 0))
        s.box("head", (7.6, f.neck - 12.6, f.nose + 3), (3.6, 3.6, 10), ivory, turn=(-6, 6, 0))
        s.box("head", (8, f.neck - 12, f.nose + 11), (3, 3, 9), ivory, turn=(-36, -14, 0))
        s.box("head", (7, f.neck - 6.6, f.nose + 17), (2, 2, 7), ice, turn=(-62, -20, 0))
        for place, z in (("front", 12), ("back", -12)):
            s.box(f"{place}_{side}", (4.6, 7, z - 6), (12, 7, 12), pale.torn(0.5))
            for toe in (-2.6, 0, 2.6):
                s.box(f"{place}_shin_{side}", (9.4 + toe - 1.1, 0, z + 3), (2.2, 2.4, 2.4), ivory)
    above, y, z = "head", f.neck - 2, f.nose - 1
    for number, (size, long) in enumerate(((7, 9), (5.8, 9), (4.8, 8), (3.8, 7)), 1):
        name = f"trunk_{number}"
        s.bone(name, (0, y, z), above, ((-16, 0, 0), (8, 0, 0), (-14, 0, 0), (-34, 0, 0))[number - 1], block="light_blue_terracotta" if number < 3 else None)
        s.box(name, (-size / 2, y - long, z - size / 2), (size, long + 1, size), skin.trim("#66788f", "b"))
        above, y = name, y - long
    # The glacier on its back.
    s.bone("glacier", (0, 38, -4), "body", zoom=1.4, states=["wandering"], block="blue_ice", light=9)
    s.box("glacier", (-12, 38, -17), (24, 6, 24), plain("#eef6fc"))
    for x, z, high, wide, lean in ((0, -4, 24, 9, 2), (-8, -8, 17, 7, 12), (8, -7, 19, 7, -12), (-4, -14, 15, 7, 8), (5, -14, 13, 6, -8), (-9, 1, 11, 5, 16), (9, 2, 12, 5, -18), (1, 5, 10, 5, 0)):
        s.box("glacier", (x - wide / 2, 42, z - wide / 2), (wide, high * 0.7, wide), ice, turn=(-8, 0, lean), origin=(x, 42, z))
        s.box("glacier", (x - wide / 3, 42 + high * 0.6, z - wide / 3), (wide / 1.5, high * 0.4, wide / 1.5), crystal("#dff6ff"), turn=(-8, 0, lean), origin=(x, 42, z), glow=7)
    s.bone("melted", (0, 38, -4), "body", zoom=1.4, states=["thaw"], block="ice", light=12)
    for x, z, high, wide, lean in ((-5, -6, 9, 8, 14), (6, -9, 7, 7, -16), (1, 2, 6, 6, 4), (-8, 3, 5, 5, 20)):
        s.box("melted", (x - wide / 2, 41, z - wide / 2), (wide, high, wide), ice.cracks("#ffffff", 2), turn=(0, 0, lean), glow=8)
    s.box("melted", (-13.6, 26, -16.4), (27.2, 12, 32.8), veins("#7fe6ff", 5), glow=15, without=("top", "bottom"))
    s.bone("floes", (0, 30, 0), "body", zoom=2, states=["thaw"], light=12)
    s.ring("floes", (0, 30, 0), 36, 8, (7, 8, 5), ice, lean=(20, 30, 20), sink=14)
    stalk(s, f, heavy=1.6, rear=17, trunk=("trunk_1", "trunk_2", "trunk_3"))
    spin(s, ("floes", 8), seconds=14)


@look("glacierheart_keeper", 3.3, 47, "Warden of the frozen vault. The lock is in his chest, and he will not give you the key.")
def glacierheart_keeper(s):
    steel, fold, ice = plate("#7390a8"), cloth("#27405e"), crystal("#8fdcff")
    silver, white = plate("#dbe9f3", rivets=False), fur("#dfe9f0")
    f = human(s, legs=18, torso=15, head=8.4, wide=13, deep=8, arm=4.4, leg=5, neck=0.6, chest=steel.trim("#dbe9f3", "tb"), belly=fold, sleeve=fold, glove=steel, thigh=fold, boot=steel, face=ice,
              blocks=("packed_ice", "blue_ice", "blue_terracotta", "packed_ice"), rest=((4, 0, 11), (-30, 0, 0)))
    # A block of ice with something inside that looks out.
    s.box("head", (-5.2, f.chin - 0.2, -5.2), (10.4, 10, 10.4), crystal("#a8e4ff").clear(150))
    s.box("head", (-6, f.top - 1.6, -6), (12, 3.2, 12), steel.trim("#dbe9f3", "b"))
    s.box("head", (-1.2, f.top + 1.4, -6.4), (2.4, 5, 12.4), silver)
    for side in s.both():
        s.draw("head", f.face, "front", ["CC", "WC", ".C"], {"C": "#2f8fe6", "W": "#ffffff"}, at=(5.2, 3), lift=1.1)
        s.box("head", (5, f.chin - 1, -4), (1.4, 9, 7), steel)
        for x, y, z, high, lean in ((5.2, 1, 0, 7, -24), (3.6, 2, -3, 5, -12)):
            s.box("head", (x - 0.9, f.top + y, z - 0.9), (1.8, high, 1.8), ice, turn=(0, 0, lean), glow=6)
        s.box("chest", (1.4, f.waist - 1, 3.8), (3, 11, 0.9), white)
    pauldrons(s, f, steel.trim("#dbe9f3", "b"), (7.6, 5, 9), silver, -14)
    for side in s.both():
        for x, z, high, lean in ((0, -2, 6, -14), (2.4, 1.4, 5, -28), (-1, 2, 4, -6)):
            s.box(f"arm_{side}", (f.side + x - 0.9, f.shoulder + 2.6, z - 0.9), (1.8, high, 1.8), ice, turn=(0, 0, lean), glow=6)
    # The lock.
    s.bone("lock", (0, f.waist + 5, 4), "chest", states=["locked"], block="iron_block")
    plate_ = s.box("lock", (-3.6, f.waist + 1, 4), (7.2, 7.4, 2), silver.trim("#ffffff", "tl"))
    s.draw("lock", plate_, "front", ["..C..", ".CWC.", ".CWC.", "..C..", "..C..", ".CCC."], {"C": "#2f8fe6", "W": "#bff2ff"}, at=(1.1, 0.8))
    for side in s.both():
        for number in range(3):
            s.box("lock", (3.4 + number * 1.6, f.waist + 5 + number * 1.7, 4.2), (2, 2, 1.2), silver, turn=(0, 0, 45))
            s.box("lock", (3.4 + number * 1.6, f.waist + 2 - number * 1.7, 4.2), (2, 2, 1.2), silver, turn=(0, 0, 45))
    s.bone("heart", (0, f.waist + 5, 4), "chest", states=["broken_lock"], light=15)
    s.box("heart", (-2.6, f.waist + 2.4, 3), (5.2, 5.2, 3), crystal("#dffaff"), turn=(0, 0, 45), glow=15)
    for x, y, turn in ((-5.4, 1, 24), (3.6, 7.6, -30), (4, 0.4, 50)):
        s.box("heart", (x, f.waist + y, 4), (3, 2.4, 1.6), silver, turn=(0, 0, turn))
    belt(s, f, plain("#1c2c42"), silver)
    for number, x in enumerate((-5, -3.4, 3.6)):
        s.box("body", (x - 0.5, f.hip - 4 - number % 2, 4), (1, 5, 0.8), silver)
        s.box("body", (x - 0.4, f.hip - 4 - number % 2, 4), (2.2, 1.6, 0.8), silver)
    tassets(s, f, steel, 7, silver)
    greaves(s, f, steel, silver)
    bracers(s, f, steel, silver)
    cape(s, f, (fold.trim("#dbe9f3", "lr"), fold.fade("#cfeeff", 0.3, 1).torn(0.3)), wide=14, block="blue_wool")
    burst(s, f, "#8ff0ff", ["broken_lock"], 4)
    s.bone("shards", (0, 22, 0), "body", (6, 0, 6), zoom=1.4, states=["broken_lock"], light=14)
    s.ring("shards", (0, 22, 0), 19, 8, (2.6, 8, 2.6), ice, lean=(20, 0, 24), sink=9, glow=10)
    held = hold(s, f, zoom=1.6, block="blue_ice", turn=(92, 0, 0))
    axe(s, held, 22, 13, crystal("#b8ecff"), bark("#4a5a6e"), trim=silver)
    moves(s, f, heavy=1.2)
    spin(s, ("shards", 8), seconds=12)


@look("glass_pharaoh", 3.3, 47, "He wanted to rule the sun, and it melted his desert. What is left of him is glass and gold.")
def glass_pharaoh(s):
    gold, blue, linen = plate("#e2ae3e", rivets=False), plain("#2456a8"), cloth("#e6d8b4")
    glass, inner = pane("#ffd98a", 120), plain("#b8742e").dots("#ffd75a", 0.08)
    f = human(s, legs=19, torso=14, head=8, wide=10.4, deep=5.6, arm=3.4, leg=3.8, neck=1, chest=inner, belly=linen, sleeve=inner, glove=gold, thigh=linen, boot=inner, face=plate("#f0c552", rivets=False),
              blocks=("gold_block", "gold_block", "yellow_stained_glass", "smooth_sandstone"), rest=((-6, 0, 12), (-46, 0, -10)))
    # The mask with its striped cloth.
    stripes = bands("#e2ae3e", 2)
    nemes = bands("#2456a8", 4).trim("#ffd75a", "b")
    s.box("head", (-5.4, f.chin + 3, -5), (10.8, 7, 9), nemes)
    s.box("head", (-4.8, f.top + 1.4, -4.4), (9.6, 1.6, 8.6), nemes)
    s.box("head", (-4.6, f.top - 1.8, 3.6), (9.2, 1.8, 1.2), gold)
    for side in s.both():
        s.box("head", (3.8, f.chin - 6, 0.4), (3.2, 13, 3.4), nemes, turn=(0, 0, 8))
        s.box("head", (4.4, f.chin + 1, -4), (3, 8, 7), nemes, turn=(0, 0, 10))
        s.draw("head", f.face, "front", ["BBBB", "BWKB", ".BBB"], {"B": "#1a3f8a", "W": "#ffffff", "K": "#101820"}, at=(4.2, 2.8), glow=0)
        s.draw("head", f.face, "front", ["C"], {"C": "#8ff0ff"}, at=(6, 3.8), lift=0.12)
    s.box("head", (-1, f.chin - 4.6, 3.4), (2, 5.4, 1.8), stripes, turn=(8, 0, 0))
    # A cobra on the brow.
    s.box("head", (-0.8, f.top - 1, 4.6), (1.6, 3.6, 1.2), gold)
    s.box("head", (-1.4, f.top + 1.6, 4.4), (2.8, 2.4, 1), blue.trim("#ffd75a", "tblr"))
    s.box("head", (-0.7, f.top + 3.4, 4.6), (1.4, 1.4, 2.4), gold)
    # The broad collar in rows of color.
    for number, (wide, color) in enumerate(((14.6, "#e2ae3e"), (13, "#2456a8"), (11, "#d8452e"), (9, "#2ec4a6"))):
        s.box("chest", (-wide / 2, f.neck - 4.6 + number * 1.3, -3.8 + number * 0.3), (wide, 1.5, 7.6 - number * 0.6), gold if number == 0 else plain(color).dots("#ffe08a", 0.1))
    scarab = s.box("chest", (-2.4, f.waist + 1, 2.6), (4.8, 4, 1), blue.trim("#ffd75a", "tblr"))
    s.draw("chest", scarab, "front", ["R.R", ".O.", "R.R"], {"R": "#ffd75a", "O": "#8ff0ff"}, at=(0.9, 0.5), glow=10)
    for side in s.both():
        s.box("chest", (2.2, f.waist + 1.6, 2.7), (4, 1.6, 0.7), gold, turn=(0, 0, 24))
        s.box(f"arm_{side}", (f.side - 2.2, f.elbow + 3, -2.2), (4.4, 2.4, 4.4), gold)
        s.box(f"fore_{side}", (f.side - 2.3, f.hand + 3, -2.3), (4.6, 4, 4.6), gold.trim("#2456a8", "tb"))
        s.box(f"arm_{side}", (f.side - 2.3, f.elbow - 0.4, -2.3), (4.6, f.shoulder - f.elbow + 1, 4.6), glass)
        s.box(f"shin_{side}", (f.foot - 2.4, 2, -2.4), (4.8, 7, 4.8), glass)
        s.box(f"shin_{side}", (f.foot - 2.5, 1.2, -2.5), (5, 1.4, 6), gold)
        for x, z, high, lean in ((0.6, -1.4, 7, -18), (2.2, 1, 5.6, -34), (-1.2, 1, 5, -6)):
            s.box(f"arm_{side}", (f.side + x - 1, f.shoulder + 1, z - 0.6), (2, high, 1.2), glass, turn=(0, 20, lean))
    s.box("chest", (-5.6, f.waist - 0.2, -3.2), (11.2, 6, 6.4), glass)
    belt(s, f, gold, plain("#d8452e"))
    s.bone("skirt", (0, f.hip + 1, 0), "body", block="smooth_sandstone")
    s.box("skirt", (-5.6, f.hip - 7, -3.4), (11.2, 8.4, 6.8), linen.trim("#e2ae3e", "b"))
    s.box("skirt", (-2.6, f.hip - 11, 3), (5.2, 12.4, 1), bands("#2456a8", 3).trim("#ffd75a", "tblr"))
    s.bone("panes", (0, 24, 0), "body", (4, 0, 6), zoom=1.4)
    s.ring("panes", (0, 24, 0), 17, 4, (6, 11, 1), pane("#ffd98a", 90), lean=(0, 30, 14), sink=6)
    s.bone("shards", (0, 24, 0), "body", (-6, 0, -4), zoom=1.4, states=["shattered"], light=15)
    s.ring("shards", (0, 24, 0), 21, 11, (2, 6, 1), crystal("#ffe9b0"), lean=(30, 40, 30), sink=13, glow=11)
    burst(s, f, "#fff0b0", ["shattered"], 3)
    # The crook, with a sun in it.
    held = hold(s, f, zoom=1.5, block="gold_block", turn=(56, 0, 0))
    x, y, z = held[1]
    shaft(s, held[0], held[1], -17, 18, bands("#e2ae3e", 3), 1.5)
    for a, b, high, turn in ((0, 18, 5, 14), (1.6, 22, 5, 50), (5, 24.4, 4.4, 100), (8.4, 22.4, 4, 150)):
        s.box(held[0], (x - 0.75, y + b, z + a - 0.75), (1.5, high, 1.5), gold, turn=(turn, 0, 0), origin=(x, y + b, z + a))
    ball(s, held[0], (x, y + 20.6, z + 4.6), 2.2, crystal("#fff0b0"), 2, glow=15)
    moves(s, f, heavy=1.05, reach=-130)
    spin(s, ("panes", 4), ("shards", 11), seconds=14)


@look("halls_forgekeeper", 2.9, 40, "Dorrim, the last smith of the halls. Nobody told him that the shift is over.")
def halls_forgekeeper(s):
    skin, iron, leather = flesh("#8fa07a"), plate("#6e747c"), plain("#6b4228")
    copper, beard = plate("#c9743a", rivets=False), fur("#b8562a", 6)
    f = human(s, legs=10, torso=15, head=9.4, wide=16, deep=10, arm=5.4, leg=5.8, neck=0, long=18, chest=leather, belly=leather, sleeve=cloth("#8a7a5c"), glove=skin, thigh=cloth("#4a4038"), boot=iron, face=skin,
              blocks=("copper_block", "moss_block", "brown_terracotta", "iron_block"), rest=((2, 0, 14), (-34, 0, 0)))
    # A helmet with a lamp, thick brows, a beard down to the belt with copper rings.
    s.box("head", (-5.6, f.top - 2, -5.6), (11.2, 3.6, 11.2), iron.trim("#c9743a", "b"))
    s.box("head", (-4, f.top + 1.4, -4), (8, 2, 8), iron)
    s.box("head", (-1.8, f.top - 1.6, 5.4), (3.6, 3.6, 1.8), copper)
    s.box("head", (-1.1, f.top - 0.9, 7), (2.2, 2.2, 0.5), flat("#fff3b8"), glow=15)
    s.box("head", (-1.6, f.chin + 2.6, 4.4), (3.2, 3, 2.4), flesh("#a3b08a"))
    s.box("head", (-5.6, f.chin - 2, 2), (11.2, 5.4, 4.4), beard)
    s.box("head", (-4.6, f.chin - 7, 3.4), (9.2, 6, 3.4), beard)
    s.box("head", (-0.9, f.chin + 1, 6), (1.8, 0.9, 0.7), plain("#5e3a34"))
    for side in s.both():
        s.draw("head", f.face, "front", ["YYY", "WWY"], {"Y": "#ffb43a", "W": "#ffffff"}, at=(5.6, 3.6))
        s.box("head", (0.9, f.chin + 6.2, 4.4), (4, 1.2, 1.4), beard, turn=(0, 0, 14))
        s.box("head", (1, f.chin - 12, 4), (2.6, 6, 2.4), beard)
        s.box("head", (0.8, f.chin - 9.4, 3.8), (3, 1.6, 2.8), copper)
        s.box("head", (0.9, f.chin + 1.6, 6), (4, 1.6, 1.4), beard, turn=(0, 0, -16))
        s.box("head", (4.6, f.chin - 1, -3), (1.4, 5, 6), beard)
        s.box(f"arm_{side}", (f.side - 3.4, f.shoulder - 2, -4.4), (8, 5.4, 8.8), iron.trim("#c9743a", "tb"), turn=(0, 0, -10))
        s.box(f"arm_{side}", (f.side - 1, f.shoulder + 2.6, -2), (4, 2, 4), copper, turn=(0, 0, -10))
        s.box(f"fore_{side}", (f.side - 3.2, f.hand + 2.4, -3.2), (6.4, 4.6, 6.4), iron.trim("#c9743a", "t"))
        s.box(f"shin_{side}", (f.foot - 3.2, 0, -3.2), (6.4, 4.4, 8.4), iron.trim("#c9743a", "t"))
    s.box("chest", (-7, f.waist - 4, 4.6), (14, 10, 1), leather.trim("#c9743a", "tblr"))
    s.draw("chest", s.bones["chest"].boxes[-1], "front", ["..CC..", ".CCCC.", "C.CC.C", "..CC..", "..CC.."], {"C": "#e08a4a"}, glow=0, at=(4, 4.4))
    belt(s, f, plain("#3a2618"), copper)
    s.box("body", (-7, f.hip - 6, 5), (14, 8, 0.8), leather.trim("#c9743a", "blr"))
    for x, skin_ in ((-8, iron), (6.6, copper)):
        s.box("body", (x, f.hip - 3, 1), (1.6, 6, 1.6), bark("#5a3b2a"))
        s.box("body", (x - 0.8, f.hip + 2, 0), (3.2, 2, 3.8), skin_)
    # A boiler on his back that still works.
    s.bone("boiler", (0, f.waist + 4, -6), "chest", zoom=1.1, block="copper_block")
    s.box("boiler", (-5, f.waist - 1, -11), (10, 11, 6), copper.trim("#e8a06a", "tb"))
    s.box("boiler", (-3.4, f.waist + 1.4, -11.6), (6.8, 5, 1), iron)
    s.draw("boiler", s.bones["boiler"].boxes[-1], "back", ["OYYO", "YOOY"], {"O": "#ff8a22", "Y": "#ffd34a"}, at=(1.4, 1.4))
    for side in s.both():
        s.box("boiler", (2, f.waist + 9, -9.6), (2.6, 12, 2.6), iron.trim("#c9743a", "t"))
        s.box("boiler", (2.4, f.waist + 20.6, -9.2), (1.8, 0.8, 1.8), flat("#ff9a2e"), glow=15)
    s.bone("steam", (0, f.waist + 24, -8), "chest", states=["overtime"], light=15)
    for number, (x, y, size) in enumerate(((-3.4, 0, 3), (3.4, 1, 3.4), (-4.6, 5, 4), (4.8, 6.4, 4.4), (0, 9, 4))):
        s.box("steam", (x - size / 2, f.waist + 21 + y, -8.4 - size / 2), (size, size, size), plain("#e8e4dc").clear(170), turn=(0, 24 * number, 10))
    burst(s, f, "#ff9a2e", ["overtime"], 3)
    held = hold(s, f, zoom=1.4, block="iron_block", turn=(92, 0, 0))
    axe(s, held, 17, 13, plate("#a8b0b8", rivets=False).trim("#c9743a", "tb"), bark("#5a3b2a"), True, copper)
    moves(s, f, heavy=1.05)
    s.move("idle", int(s.moves["idle"]["length"][:-1]), {"steam": sway(int(s.moves["idle"]["length"][:-1]), {"scale": 1}, {"scale": 1.16, "position": (0, 1.4, 0)})}, loop=True)


@look("magma_tyrant", 3.6, 48, "Master of the caldera: layers of crust with a sea of fire between them.")
def magma_tyrant(s):
    crust, melt, glow = stone("#2b1a1c", 7).cracks("#ff7a1e", 3), lava("#ffd04a", "#c2411a", 0.6), blaze("#fff6c8", "#ffa52e", "#e2501a")
    rim = stone("#43282a", 6)
    s.bone("body", (0, 2, 0), block="magma_block", light=15)
    s.box("body", (-15, 1, -15), (30, 40, 30), melt, glow=15)
    # Slabs that lift when it breathes.
    for number, (y, wide, high) in enumerate(((0, 44, 11), (13, 48, 12), (27, 44, 11)), 1):
        s.bone(f"slab_{number}", (0, y, 0), "body", zoom=1.4, block="blackstone" if number != 2 else "magma_block")
        s.box(f"slab_{number}", (-wide / 2, y, -wide / 2), (wide, high, wide), crust)
        s.box(f"slab_{number}", (-wide / 2 - 1.4, y + high - 3.4, -wide / 2 - 1.4), (wide + 2.8, 2.6, wide + 2.8), rim)
    s.bone("head", (0, 27, 0), "slab_3", zoom=1.4, block="blackstone")
    s.box("head", (-18, 38, -18), (36, 9, 36), crust)
    face = s.bones["slab_2"].boxes[0]
    s.draw("slab_2", face, "front", ["Y..Y...Y..Y...Y..Y", "YY.YY.YYY.YY.YY.YY", "YYYYYYYYYYYYYYYYYY", "WYYYWWYYYWYYWWYYYW", "YYYYYYYYYYYYYYYYYY", "YY.YYY.YY.YYY.YY.Y", ".Y..Y...Y..Y...Y.."], {"Y": "#ffb02e", "W": "#fff3b8"}, at=(11.4, 2.2), lift=1.5)
    for side in s.both():
        s.box("slab_3", (4, 29.6, 21.6), (13, 7, 2.4), plain("#140a0c"), turn=(0, 0, 10))
        s.box("slab_3", (6.4, 30.6, 23.4), (8, 4, 1.2), glow, turn=(0, 0, 10), glow=15)
        s.box("slab_3", (10, 31.2, 24), (2.4, 3, 1), flat("#ffffff"), turn=(0, 0, 10), glow=15)
        s.box("slab_3", (2.4, 36, 21), (16, 4, 5), rim, turn=(0, 0, 14))
        # Horns, spikes and a pair of stone fists.
        s.box("head", (14, 44, 4), (8, 8, 8), crust, turn=(0, 0, -28))
        s.box("head", (19, 49, 5), (5.4, 12, 5.4), rim, turn=(8, 0, -14))
        s.box("head", (20.4, 60, 6), (3, 7, 3), glow, turn=(8, 0, 4), glow=15)
        s.bone(f"arm_{side}", (27, 20, 4), "slab_2", (0, 0, 8), zoom=1.4, block="blackstone")
        s.box(f"arm_{side}", (24, 13, -1), (12, 10, 12), crust)
        s.box(f"arm_{side}", (26, 5, 2), (13, 10, 13), rim.cracks("#ff7a1e", 2))
        for z in (3, 7.4, 11.8):
            s.box(f"arm_{side}", (27, 1.6, z), (10, 4.4, 3.4), crust)
        for x, y, z, turn in ((22, 10, -16, (0, 0, -60)), (22, 24, -10, (0, 0, -50))):
            s.box("body", (x, y, z), (5, 12, 5), rim, turn=turn)
    # A crown of small volcanoes.
    for number, (x, z, size, high) in enumerate(((0, -2, 13, 9), (-11, -9, 9, 6), (10, -10, 9, 7), (0, 12, 7, 4))):
        s.box("head", (x - size / 2, 46, z - size / 2), (size, high * 0.6, size), rim)
        s.box("head", (x - size * 0.34, 46 + high * 0.55, z - size * 0.34), (size * 0.68, high * 0.5, size * 0.68), crust)
        s.box("head", (x - size * 0.22, 46 + high * 0.98, z - size * 0.22), (size * 0.44, 0.8, size * 0.44), glow, glow=15)
    s.bone("eruption", (0, 50, -2), "head", zoom=1.6, states=["boiling", "bursting"], light=15)
    petals(s, "eruption", (0, 54, -2), 1, 7, (4, 15, 2.4), glow, 22, glow=15)
    petals(s, "eruption", (0, 54, -2), 0, 5, (3, 21, 2.4), glow, 6, glow=15)
    s.bone("bombs", (0, 30, 0), "body", (6, 0, 4), zoom=2, states=["bursting"], light=15)
    s.ring("bombs", (0, 34, 0), 41, 7, (7, 7, 7), crust, lean=(30, 30, 20), sink=20)
    s.ring("bombs", (0, 34, 0), 41, 7, (5, 8, 5), glow, lean=(30, 30, 20), sink=20, glow=15)
    lift = lambda ticks, *values: {f"slab_{number}": sway(ticks, *({"position": (0, value * number, 0)} for value in values)) for number in (1, 2, 3)}
    s.move("idle", 48, {**lift(48, 0, 1.1), "body": sway(48, {"scale": 1}, {"scale": 1.04}), "eruption": sway(48, {"scale": 1}, {"scale": 1.16}, {"scale": 0.92}, {"scale": 1.1}), "arm_left": sway(48, turned(0), turned(0, 0, 7)), "arm_right": sway(48, turned(0), turned(0, 0, -7))}, loop=True)
    s.move("walk", 24, {**lift(24, 0, 2.6, 0, -0.6), "body": sway(24, {"position": (0, 0, 0)}, {"position": (0, 7, 0)}, {"position": (0, 0, 0)}, {"position": (0, -0.5, 0)}), "arm_left": sway(24, turned(0), turned(0, 0, 34)), "arm_right": sway(24, turned(0), turned(0, 0, -34))}, loop=True)
    s.move("attack", 20, {**{f"slab_{number}": [(0, {"position": (0, 3.4 * number, 0)}), (5, {"position": (0, -0.8 * number, 0)}), (20, {"position": (0, 0, 0)})] for number in (1, 2, 3)}, "arm_left": [(0, turned(-140, 0, 20)), (5, turned(-30)), (20, NONE)], "arm_right": [(0, turned(-140, 0, -20)), (5, turned(-30)), (20, NONE)]})
    s.move("cast", 28, {**{f"slab_{number}": [(0, NONE), (20, {"rotation": (0, 14 * (-1) ** number, 0), "position": (0, 2.6 * number, 0)}), (28, {"rotation": (0, 16 * (-1) ** number, 0), "position": (0, 3 * number, 0)})] for number in (1, 2, 3)}, "arm_left": [(0, NONE), (20, turned(0, 0, 100)), (28, turned(0, 0, 108))], "arm_right": [(0, NONE), (20, turned(0, 0, -100)), (28, turned(0, 0, -108))]})
    s.move("hurt", 8, {"slab_3": [(0, NONE), (3, turned(-6, 8)), (8, NONE)], "slab_2": [(0, NONE), (3, turned(0, -6)), (8, NONE)]})
    s.move("phase-transition", 44, {**{f"slab_{number}": [(0, NONE), (14, {"position": (0, -0.9 * number, 0)}), (26, {"rotation": (0, 90 * (-1) ** number, 0), "position": (0, 5 * number, 0)}), (44, {"rotation": (0, 360 * (-1) ** number, 0), "position": (0, 0, 0)})] for number in (1, 2, 3)}})
    s.move("death", 40, {**{f"slab_{number}": [(0, NONE), (14, {"position": (0, 4 * number, 0)}), (40, {"rotation": (6 * (-1) ** number, 20 * number, 7), "position": (3 * (-1) ** number, -9.4 * (number - 1), 0)})] for number in (1, 2, 3)}, "body": [(0, {"scale": 1}), (14, {"scale": 1.1}), (40, {"scale": 0.1})], "arm_left": [(0, NONE), (40, turned(0, 0, 70, position=(4, -14, 0)))], "arm_right": [(0, NONE), (40, turned(0, 0, -70, position=(-4, -14, 0)))]})
    spin(s, ("bombs", 7), seconds=9)


@look("reliquary_wither", 3.1, 46, "The relic of an older war, set in gold by people who thought that this would hold it.")
def reliquary_wither(s):
    ivory, black, gold = bone("#4a4640"), bone("#2f2c2a"), plate("#d4a53e", rivets=False)
    blue, red = crystal("#5fc8ff"), cloth("#6b1f2a")
    s.bone("body", (0, 31, 0), block="polished_blackstone")
    s.box("body", (-2, 10, -2), (4, 22, 4), black)
    for number, y in enumerate((25.6, 21, 16.4)):
        wide = 21 - number * 2.6
        s.box("body", (-wide / 2, y, -2.4), (wide, 2.6, 2.4), ivory)
        for side in s.both():
            s.box("body", (wide / 2 - 2.4, y, -1), (2.4, 2.6, 7), ivory)
            s.box("body", (wide / 2 - 6.4, y, 4.6), (5, 2.6, 2), ivory)
    # A shrine in its ribs, with a heart behind glass.
    s.box("body", (-3.6, 17, 1.6), (7.2, 9.6, 5), gold.trim("#fff0b0", "tblr"))
    s.box("body", (-2.4, 18.4, 6), (4.8, 6.8, 1), blue, glow=13)
    s.box("body", (-0.5, 18, 6.6), (1, 7.6, 0.7), gold)
    s.box("body", (-2.8, 26, 2), (5.6, 2.6, 4.2), gold)
    s.box("body", (-2, 27.8, 3.2), (4, 4, 1.4), gold, turn=(0, 0, 45))
    s.bone("shoulders", (0, 30, 0), "body", block="polished_blackstone")
    s.box("shoulders", (-17, 27.8, -2.6), (34, 5.2, 5.2), ivory)
    for side in s.both():
        s.box("shoulders", (4.6, 27.2, -3.2), (2.4, 6.4, 6.4), gold)
        s.box("shoulders", (15, 27.2, -3.2), (2.4, 6.4, 6.4), gold)
        s.box("shoulders", (8, 19, -1.4), (6, 9.4, 1), red.trim("#d4a53e", "blr").torn(0.35))
        s.box("shoulders", (8, 21, 1.8), (6, 7.4, 1), red.trim("#d4a53e", "blr").torn(0.35))

    def skull(name, x, y, size, crown_):
        s.bone(name, (x, y, 0), "shoulders", block="chiseled_polished_blackstone")
        k = size / 14
        box = s.box(name, (x - size / 2, y, -size / 2), (size, size, size), black if crown_ else ivory)
        rows = [".KKKK..KKKK.", ".KCCK..KCCK.", ".KKCK..KCKK.", ".KKKK..KKKK.", "............", ".....KK.....", ".KKKKKKKKKK.", ".KWKWKWWKWKW", ".KKKKKKKKKK."] if crown_ else [".KKK..KKK.", ".KCK..KCK.", ".KKK..KKK.", "....KK....", ".KKKKKKKK.", ".KWKWKWKK.", ".KKKKKKKK."]
        s.draw(name, box, "front", rows, {"K": "#0c0a0a", "C": "#8fe0ff", "W": "#b8b0a0"}, at=(0.9 * k, 3 * k), glow=8)
        s.box(name, (x - size * 0.34, y - 1.6 * k, -size * 0.36), (size * 0.68, 2 * k, size * 0.84), ivory)
        s.box(name, (x - size / 2 - 0.5, y + size * 0.72, -size / 2 - 0.5), (size + 1, 1.8, size + 1), gold.trim("#fff0b0", "t"))
    skull("head", 0, 32.6, 13, True)
    s.ring("head", (0, 48.4, 0), 6, 8, (1.6, 6, 1.2), gold, lean=(10, 0, 0), sink=1.6)
    s.ring("head", (0, 45, 0), 7.2, 4, (2, 2, 1), crystal("#e8404a"), lean=(0, 0, 45), glow=10)
    for side in s.both():
        skull(f"skull_{side}", 14.6, 31.6, 9.4, False)
        s.box(f"skull_{side}", (14, 40, -0.6), (1.2, 3.6, 1.2), plain("#efe6cc"))
        s.box(f"skull_{side}", (14.2, 43.4, -0.4), (0.8, 1.8, 0.8), blaze("#ffffff", "#8fe0ff", "#2a7ad8"), glow=15)
    s.bone("tail_1", (0, 12, 0), "body", (14, 0, 0))
    s.box("tail_1", (-2.6, 4, -2), (5.2, 9, 4), ivory)
    s.bone("tail_2", (0, 5, 0), "tail_1", (18, 0, 0))
    s.box("tail_2", (-1.8, -3, -1.4), (3.6, 9, 2.8), black)
    s.bone("chains", (0, 24, 0), "body", (8, 0, 14), zoom=1.3, states=["in_chains"], block="gold_block")
    for number in range(16):
        around = math.radians(22.5 * number)
        s.box("chains", (math.sin(around) * 15 - 2.6, 24 - (0.5 if number % 2 else 1.2), math.cos(around) * 11 - 0.8), (5.2, 1.2 if number % 2 else 2.6, 1.6), gold, turn=(0, 22.5 * number, 0))
    s.bone("wrath", (0, 24, 0), "body", (-6, 0, -8), zoom=1.4, states=["unchained"], light=15)
    s.ring("wrath", (0, 24, 0), 22, 9, (2.6, 9, 2.6), blaze("#ffffff", "#8fe0ff", "#2a7ad8"), lean=(16, 0, 20), sink=8, glow=15)
    s.ring("wrath", (0, 34, 0), 22, 9, (4, 2, 1.4), gold, first=0.5, lean=(20, 30, 30), sink=22)
    drift(s, hover=1.6, time=64, spins=())
    for name, ticks, change in (("idle", 64, 5), ("walk", 32, 9)):
        s.move(name, ticks, {"tail_1": sway(ticks, turned(0), turned(change)), "tail_2": sway(ticks, turned(0), turned(change * 1.4), turned(0), turned(-change)), "head": sway(ticks, turned(0), turned(2, 5), turned(0), turned(2, -5)),
                             "skull_left": sway(ticks, turned(0), turned(6, -8), turned(-4), turned(4, 10)), "skull_right": sway(ticks, turned(4), turned(-4, 10), turned(6), turned(0, -8))}, loop=True)
    s.move("cast", 26, {name: [(0, NONE), (18, turned(-24, 0, lean)), (26, turned(-28, 0, lean))] for name, lean in (("head", 0), ("skull_left", -14), ("skull_right", 14))})
    s.move("attack", 18, {name: [(0, turned(-34)), (4, turned(22)), (18, NONE)] for name in ("head", "skull_left", "skull_right")})
    spin(s, ("wrath", 9), seconds=8)


@look("resonant_matriarch", 3.3, 47, "The mother of echoes. She has no eyes, and she does not need any.")
def resonant_matriarch(s):
    sculk, deep, ivory = plain("#0f2b33", contrast=1.3).dots("#2fd8d8", 0.035), plain("#0a1a20", contrast=1.2), bone("#cfd8c4")
    glow, robe = "#39e6e6", cloth("#123a44")
    f = human(s, legs=19, torso=14, head=8.6, wide=11, deep=7, arm=4.2, leg=4, neck=1, long=22, chest=sculk, belly=deep, sleeve=sculk, glove=deep, face=deep,
              blocks=("sculk", "sculk_catalyst", "sculk", "sculk"), rest=((-10, 0, 16), (-44, 0, -8)), robe=True, stoop=8)
    # A veil of bone, a mouth, and ears that hear a heartbeat.
    mask = s.box("head", (-4.8, f.chin + 3, 3.4), (9.6, 6.6, 1.6), ivory)
    s.draw("head", mask, "front", ["..D..D..", ".D.DD.D.", "D..DD..D", ".D.DD.D."], {"D": "#3a4a44"}, at=(0.8, 1), glow=0)
    s.draw("head", f.face, "front", [".TTTTTT.", "TCTCTCCT", "TCCCCCCT", ".TCTCTT."], {"T": "#0a1a20", "C": glow}, at=(0.3, 5), lift=0.2)
    s.box("head", (-5, f.top - 1.4, -4.8), (10, 3, 9.6), sculk)
    for side in s.both():
        ear = s.box("head", (4.4, f.chin + 4, -1), (10, 9, 1.2), sculk.trim(glow, "tr"), turn=(0, 16, 22), origin=(4.4, f.chin + 5, 0))
        s.draw("head", ear, "front", ["C......C", ".C....C.", "..C..C..", "...CC..."], {"C": glow}, at=(1, 2))
        s.box("head", (12.4, f.chin + 13, -2.4), (1.6, 7, 1.4), deep, turn=(0, 0, 14))
        s.box("head", (2.4, f.top + 1, -3), (2, 9, 2), ivory, turn=(-26, 0, -10))
        # Ribs outside of the robe, a heart that beats behind them.
        for number in range(4):
            s.box("chest", (0.8, f.waist + 0.4 + number * 2.2, 3.4), (5.4 - number * 0.3, 1.2, 1.4), ivory, turn=(0, 12, 14))
        s.box(f"arm_{side}", (f.side - 2.8, f.shoulder - 1, -3.4), (6.4, 4, 6.8), sculk.trim(glow, "b"), turn=(0, 0, -14))
        s.box(f"arm_{side}", (f.side + 0.6, f.shoulder + 2, -1), (2, 6, 2), ivory, turn=(0, 0, -30))
        for number, z in enumerate((-1.6, 0, 1.6)):
            s.box(f"fore_{side}", (f.side - 0.5, f.hand - 5, z - 0.5), (1.1, 6, 1.1), ivory, turn=(8 - number * 8, 0, 0))
        s.box(f"fore_{side}", (f.side - 2.8, f.hand + 2, -3), (5.6, 7, 6), robe.trim(glow, "b").torn(0.2))
    heart = s.box("chest", (-2.8, f.waist + 1.6, 2.6), (5.6, 5.6, 1), plain("#0a1a20"))
    s.draw("chest", heart, "front", [".C.C.", "CWCWC", "CCWCC", ".CCC.", "..C.."], {"C": glow, "W": "#e8ffff"}, at=(0.3, 0.3))
    s.box("chest", (-0.8, f.waist - 0.4, 3.8), (1.6, 10, 1.2), ivory)
    skirt(s, f, robe.dots(glow, 0.02), 6, 4, 1, front=deep.trim(glow, "lr"), torn=robe.fade("#0a1a20", 0.3).dots(glow, 0.05).torn(0.5), block="sculk")
    cape(s, f, (robe, robe.dots(glow, 0.05).torn(0.5)), wide=13, block="cyan_wool")
    # Tendrils that grow from her back.
    for number, (x, lean) in enumerate(((5, -34), (3, -14))):
        for side in s.both():
            name = f"tendril_{number + 1}_{side}"
            s.bone(name, (x, f.neck - 4, -4), "chest", (-14, 0, lean), zoom=1.2)
            s.box(name, (x - 1.3, f.neck - 5, -5.3), (2.6, 14, 2.6), sculk)
            s.box(name, (x - 1, f.neck + 8, -5.6), (2, 11, 2), sculk, turn=(18, 0, 10), origin=(x, f.neck + 8, -4))
            s.box(name, (x - 0.3, f.neck + 18, -2.4), (2.4, 2.4, 2.4), crystal(glow), turn=(30, 0, 20), glow=14)
    # Rings of sound, more of them with every phase.
    for number, (radius, y, states) in enumerate(((14, 30, None), (19, 24, ["answering", "screaming"]), (25, 34, ["screaming"])), 1):
        name = f"echo_{number}"
        s.bone(name, (0, y, 0), "body", (12 * (-1) ** number, 0, 7), zoom=1.4 + number * 0.2, states=states, light=15)
        s.ring(name, (0, y, 0), radius, 12, (radius * 0.36, 0.8, 0.8), flat(glow), glow=14)
        s.ring(name, (0, y, 0), radius, 4, (1, 5, 1), flat("#c8ffff"), glow=15)
    moves(s, f, hover=1.4, heavy=1.1, reach=-130, two=True)
    for name, change in (("idle", 7), ("walk", 11), ("cast", 24), ("attack", 26)):
        ticks = int(s.moves[name]["length"][:-1])
        frames = (lambda sign, more: sway(ticks, turned(0), turned(change, 0, change * sign * more), turned(0), turned(-change, 0, -change * sign * more)))
        s.move(name, ticks, {f"tendril_{number}_{side}": frames(sign, 1 if number == 1 else -0.6) for number in (1, 2) for side, sign in (("left", 1), ("right", -1))}, loop=name in ("idle", "walk"))
    spin(s, ("echo_1", 4), ("echo_2", 4), ("echo_3", 4), seconds=10)


@look("rotmire_abomination", 5.1, 58, "Pilgrims went into the swamp together. They came out of it together, too.")
def rotmire_abomination(s):
    rot, dark, moss = flesh("#6f7f4a"), flesh("#4f5a38"), plain("#5a7a34").torn(0.5)
    rags, wood, ivory, eye = cloth("#6b5a44"), bark("#4f3b28"), bone("#d8cda8"), "#d8ff5a"
    f = human(s, legs=19, torso=23, head=9.6, wide=19, deep=13, arm=7, leg=7.4, neck=0, long=35, chest=rot, belly=dark, sleeve=dark, glove=rot, thigh=rags, boot=dark, face=rot,
              blocks=("moss_block", "mud", "mud", "muddy_mangrove_roots"), rest=((-2, 0, 11), (-20, 0, 0)), stoop=20)
    # The first pilgrim still leads: a hood, a lantern on a hook.
    s.box("head", (-5.8, f.chin - 1, -6), (11.6, 11.8, 4), rags)
    s.box("head", (-5.8, f.top - 1.4, -6), (11.6, 3, 11), rags.torn(0.1))
    s.draw("head", f.face, "front", ["KKKKKK", "K....K", "KK.K.K", ".KKKK."], {"K": "#23260f"}, at=(1.6, 5.2), glow=0)
    for side in s.both():
        s.box("head", (4.6, f.chin - 1, -4), (1.4, 10.6, 8.4), rags)
        s.draw("head", f.face, "front", ["GG", "WG"], {"G": eye, "W": "#ffffff"}, at=(6, 2.6))
    s.box("head", (3.6, f.chin + 5, 4), (1.6, 7, 1.4), wood, turn=(-50, 0, 0), origin=(4.4, f.chin + 6, 5))
    # Others look out of its chest and its shoulder.
    for number, (bone_, x, y, z, size, turn) in enumerate((("chest", 4.6, f.waist + 7, 6, 7, (6, 16, -14)), ("chest", -5, f.waist + 2, 6, 6.4, (4, -20, 12)), ("arm_left", f.side, f.shoulder + 5, 1, 7.4, (-6, 14, -18)))):
        skull = s.box(bone_, (x - size / 2, y - size / 2, z - size / 2), (size, size, size), (rot, dark, rot)[number], turn=turn)
        s.draw(bone_, skull, "front", ["KK.KK", "KG.GK", ".....", ".KKK.", ".KKK."], {"K": "#23260f", "G": eye}, at=(1, 1.6), glow=10)
        s.box(bone_, (x - size / 2 - 0.4, y + size * 0.3, z - size / 2 - 0.4), (size + 0.8, 2, size + 0.8), rags if number % 2 else moss, turn=turn, origin=(x, y, z))
    # Arms that do not belong to it.
    for x, y, z, turn, long in ((-7, f.waist + 10, 6, (-70, 24, 0), 11), (1, f.waist + 1, 6.6, (-50, -10, 20), 10), (8, f.waist + 1, 5, (-84, -30, 0), 12)):
        s.box("chest", (x - 1.2, y - long, z - 1.2), (2.4, long, 2.4), rot, turn=turn, origin=(x, y, z))
        s.box("chest", (x - 1.6, y - long - 2, z - 1.6), (3.2, 3, 3.2), dark, turn=turn, origin=(x, y, z))
    for number in range(4):
        s.box("chest", (-8, f.waist + 9 + number * 2.4, 6.2), (5, 1.2, 1.2), ivory, turn=(0, -8, 10))
    for side in s.both():
        s.box(f"arm_{side}", (f.side - 4.6, f.shoulder - 3, -5.6), (10, 7, 11.2), rags.torn(0.3), turn=(0, 0, -10))
        s.box(f"arm_{side}", (f.side - 4.8, f.shoulder + 2.6, -5.8), (10.4, 2, 11.6), moss, turn=(0, 0, -10))
        s.box(f"fore_{side}", (f.side - 4.6, f.hand - 2, -4.6), (9.2, 12, 9.2), rot)
        for number, z in enumerate((-3.4, 0, 3.4)):
            s.box(f"fore_{side}", (f.side - 3.4, f.hand - 6.4, z - 1.3), (4.4, 5.4, 2.6), dark)
            s.box(f"fore_{side}", (f.side - 2.4, f.hand - 8, z - 0.8), (2, 2.4, 1.6), ivory)
        s.box(f"leg_{side}", (f.foot - 4.4, f.knee + 2, -4.4), (8.8, 7, 8.8), rags.torn(0.5))
        s.box(f"shin_{side}", (f.foot - 4.4, -0.2, -4.4), (8.8, 4, 10), dark)
    # The stake with the bell of their procession.
    s.bone("bell", (0, f.neck - 6, -8), "chest", (-6, 0, 10), zoom=1.4, block="bell")
    s.box("bell", (-1.2, f.neck - 16, -9.4), (2.4, 36, 2.4), wood)
    s.box("bell", (-9, f.neck + 14, -9.2), (18, 2.2, 2.2), wood)
    s.box("bell", (3.4, f.neck + 5, -11), (7, 6.4, 7), plate("#b8923a").fade("#4f7a4a", 0.4, 1.2, 0.7))
    s.box("bell", (2.6, f.neck + 3.4, -11.8), (8.6, 2, 8.6), plate("#b8923a").fade("#4f7a4a", 0, 1.4, 0.7))
    s.box("bell", (6.2, f.neck + 11, -8.4), (1.2, 3.4, 1.2), rags)
    s.box("bell", (-8, f.neck + 3, -8.6), (5, 11, 0.8), rags.torn(0.6))
    for x, y, high in ((-5, 6, 7), (4, 8, 6), (0, 3, 8)):
        s.box("chest", (x - 0.7, f.waist + y + 4, -7.6), (1.4, high, 1.4), wood, turn=(24, 0, x * 3))
    for number, x in enumerate((-7.6, -4, 0, 4, 7)):
        s.box("body", (x - 1, f.hip - 8 - number % 2 * 3, 5.4), (2, 11 + number % 2 * 3, 1.2), moss if number % 2 else rags.torn(0.5))
    s.bone("spill", (0, 3, 0), "body", zoom=1.8, states=["collapse"], light=9)
    s.ring("spill", (0, 5, 0), 22, 7, (3, 13, 3), rot, lean=(26, 0, 0), sink=4)
    s.ring("spill", (0, 11.6, 0), 25, 7, (4.6, 3, 4.6), dark, lean=(26, 0, 0), sink=4)
    burst(s, f, eye, ["collapse"], 4)
    moves(s, f, heavy=1.6, two=True, reach=-135)
    for name in ("idle", "walk"):
        ticks = int(s.moves[name]["length"][:-1])
        s.move(name, ticks, {"bell": sway(ticks, turned(0, 0, 4), turned(0, 0, -4))}, loop=True)


@look("silent_archivist", 3.3, 47, "Keeper of the words that nobody spoke. They sewed the mouth shut themself.")
def silent_archivist(s):
    robe, grey, gold = cloth("#3b3547"), cloth("#c9c2b0"), plate("#c2a25a", rivets=False)
    skin, paper, ink = flesh("#cfc4b8"), bone("#ece2c6"), "#2a2433"
    f = human(s, legs=20, torso=14, head=8, wide=9.6, deep=6, arm=3.4, leg=3.6, neck=1.4, chest=robe.trim("#c2a25a", "tb"), belly=robe, sleeve=robe, glove=skin, face=skin,
              blocks=("gray_wool", "white_terracotta", "gray_wool", "gray_wool"), rest=((-14, 0, 8), (-58, 0, -20)), robe=True, stoop=7)
    # A band over the eyes with one word on it, stitches over the mouth.
    band = s.box("head", (-4.3, f.chin + 3.6, -4.3), (8.6, 2.8, 8.6), grey.trim("#c2a25a", "tb"))
    s.draw("head", band, "front", ["R.RR.RR"], {"R": "#b02a3a"}, at=(0.8, 1), glow=6)
    s.draw("head", f.face, "front", ["D.D.D", "DDDDD", "D.D.D"], {"D": "#4a2f38"}, at=(1.6, 4.9), glow=0)
    s.box("head", (-0.7, f.chin + 2.2, 3.8), (1.4, 2.6, 1.4), skin)
    # A hat like a folded page, with a quill.
    s.box("head", (-5, f.top - 1.4, -5), (10, 2.6, 10), robe.trim("#c2a25a", "b"))
    s.box("head", (-6.6, f.top + 1, -6.6), (13.2, 1, 13.2), robe.trim("#c2a25a", "tblr"))
    s.box("head", (-3, f.top + 1.8, -3), (6, 2, 6), robe)
    s.box("head", (5.2, f.top - 6, 5.2), (0.6, 7.6, 0.6), gold)
    s.box("head", (4.8, f.top - 8, 4.8), (1.4, 2.4, 1.4), cloth("#b02a3a"))
    s.box("head", (3.8, f.top + 0.6, -3), (1, 11, 2.4), plain("#f4efe2").trim("#c9c2b0", "lr"), turn=(-22, 0, -14))
    for side in s.both():
        s.box("head", (3.6, f.chin - 5, -3.4), (1, 9.6, 5.6), fur("#e6e2da"))
        s.box("chest", (0.8, f.waist - 4, 3), (2.4, 13, 0.8), grey.trim("#c2a25a", "lr").dots(ink, 0.12))
        s.box("chest", (3.4, f.neck - 1, -4), (1.2, 6, 6.4), robe.trim("#c2a25a", "t"), turn=(0, 0, -22))
        s.box(f"fore_{side}", (f.side - 2.8, f.hand + 1, -3), (5.6, 8, 6), robe.trim("#c2a25a", "b"))
        for finger in (-1, 0.4):
            s.box(f"fore_{side}", (f.side + finger, f.hand - 2.4, -0.5), (0.8, 3, 1), skin)
    belt(s, f, gold, plain("#b02a3a"))
    # Scrolls and seals on the belt.
    for number, x in enumerate((-5.2, -3, 3.4, 5.4)):
        s.box("body", (x - 0.9, f.hip - 5 - number % 2 * 2, 3), (1.8, 6 + number % 2 * 2, 1.8), paper.trim("#b02a3a", "b"))
    skirt(s, f, robe, 4.4, 3, 1, front=grey.trim("#c2a25a", "blr").dots(ink, 0.12), torn=robe.trim("#c2a25a", "b"), block="gray_wool")
    # A shelf on the back, full of books.
    s.bone("shelf", (0, f.waist + 5, -4), "chest", block="bookshelf")
    s.box("shelf", (-6, f.waist - 2, -8.6), (12, 16, 5), bark("#5a4030").trim("#c2a25a", "tb"))
    for row in range(3):
        for number, color in enumerate(("#8c2f3a", "#2f5a7a", "#c2a25a", "#3f6b4a", "#6a4a8a")):
            s.box("shelf", (-5 + number * 2, f.waist - 0.8 + row * 4.8, -9.4), (1.7, 3.6 - (number + row) % 3 * 0.4, 2), plain(color).trim("#ece2c6", "t"))
    # Pages in a circle, and the words that they lose.
    s.bone("pages", (0, 28, 0), "body", (6, 0, 8), zoom=1.3)
    s.ring("pages", (0, 28, 0), 16, 7, (4.4, 6, 0.4), paper.dots(ink, 0.25), lean=(10, 24, 12), sink=9)
    s.bone("words", (0, 24, 0), "body", (-8, 0, -6), zoom=1.4, states=["silence"], light=15)
    s.ring("words", (0, 24, 0), 21, 14, (3, 3.6, 0.5), veins("#ff5a6e", 9), lean=(0, 0, 8), sink=6, glow=15)
    s.bone("tome", (f.side - 1, f.hand + 3, 4), "fore_left", (64, 0, 14), zoom=1.2, block="lectern")
    x, y, z = f.side - 1, f.hand + 3, 4
    s.box("tome", (x - 6, y - 1.4, z - 4.6), (12, 1, 9.2), plain("#6b1f2f").trim("#c2a25a", "tblr"))
    for sign in (-1, 1):
        s.box("tome", (x + (0.2 if sign > 0 else -5.6), y - 0.6, z - 4), (5.4, 1.8, 8), paper.dots(ink, 0.25, sides=("up",)), turn=(0, 0, -7 * sign))
    moves(s, f, hover=1, reach=-115)
    spin(s, ("pages", 7), ("words", 14), seconds=12)


@look("solforged_colossus", 4.3, 54, "The masterpiece of the anvil: cold iron around a small sun, until the iron is not cold anymore.")
def solforged_colossus(s):
    iron, dark, gold = plate("#7a7d84", contrast=1.25), plate("#46474e"), plate("#dba23a", rivets=False)
    sun = blaze("#fffbe0", "#ffc83a", "#e2641b")
    f = human(s, legs=18, torso=20, head=8.6, wide=19, deep=12, arm=7, leg=7, neck=0, long=31, chest=iron.trim("#dba23a", "tb"), belly=dark, sleeve=dark, glove=iron, thigh=dark, boot=iron, face=dark,
              blocks=("iron_block", "gold_block", "iron_block", "iron_block"), rest=((2, 0, 9), (-18, 0, 0)))
    # A round door with the sun behind it.
    for wide, high in ((13, 7), (10.6, 10.6), (7, 13)):
        s.box("chest", (-wide / 2, f.waist + 5.6 - high / 2, 5.4), (wide, high, 1.6), gold)
    core = s.box("chest", (-4, f.waist + 1.6, 6.4), (8, 8, 1.2), sun, glow=15)
    s.draw("chest", core, "front", ["W......W", ".W.WW.W.", "..WWWW..", ".WWWWWW.", ".WWWWWW.", "..WWWW..", ".W.WW.W.", "W......W"], {"W": "#fffbe0"})
    for turn in (0, 45, 90, 135):
        s.box("chest", (-0.6, f.waist - 1.4, 7.2), (1.2, 14, 1), gold, turn=(0, 0, turn))
    # A helmet like the front of an oven, with rays.
    s.box("head", (-5.4, f.chin - 0.6, -5.4), (10.8, 10.4, 10.8), iron.trim("#dba23a", "t"))
    visor = s.box("head", (-4.2, f.chin + 2, 5), (8.4, 5, 1), plain("#1c1614"))
    s.draw("head", visor, "front", ["YYY..YYY", "WWY..YWW", "........", "O.O.O.O.", "O.O.O.O."], {"Y": "#ffc83a", "W": "#fffbe0", "O": "#ff8a22"}, at=(0.2, 0))
    s.bone("rays", (0, f.chin + 5, -5), "head", zoom=1.2, block="gold_block")
    for number in range(9):
        angle = -100 + number * 25
        around, long = math.radians(angle), 9 if number % 2 == 0 else 6
        s.box("rays", (math.sin(around) * (7 + long / 2) - 1.1, f.chin + 5 + math.cos(around) * (7 + long / 2) - long / 2, -6), (2.2, long, 1.6), gold, turn=(0, 0, -angle))
    for side in s.both():
        s.box(f"arm_{side}", (f.side - 5, f.shoulder - 3.4, -6.4), (12, 8.4, 12.8), iron.trim("#dba23a", "tb"), turn=(0, 0, -8))
        s.box(f"arm_{side}", (f.side - 3, f.shoulder + 4.4, -4), (8, 2.6, 8), gold, turn=(0, 0, -8))
        # Its forearms are anvils.
        s.box(f"fore_{side}", (f.side - 4.4, f.hand + 5, -4.4), (8.8, 8, 8.8), dark.trim("#dba23a", "t"))
        s.box(f"fore_{side}", (f.side - 3.4, f.hand + 2, -3.4), (6.8, 4, 6.8), iron)
        s.box(f"fore_{side}", (f.side - 5, f.hand - 4, -6.4), (10, 6.6, 12.8), iron.trim("#dba23a", "b"))
        s.box(f"fore_{side}", (f.side - 3, f.hand - 2.4, 6), (6, 4, 4), iron)
        s.box(f"leg_{side}", (f.foot - 4.4, f.hip - 7, -4.6), (9, 7, 9.4), iron.trim("#dba23a", "b"))
        s.box(f"shin_{side}", (f.foot - 4.2, 1, -4.2), (8.4, 7, 8.4), iron.trim("#dba23a", "t"))
        s.box(f"shin_{side}", (f.foot - 4.6, -0.2, -4.6), (9.2, 3, 11), dark)
        # Chimneys.
        s.box("chest", (4, f.neck - 4, -9), (4, 13, 4), dark.trim("#dba23a", "t"), turn=(-8, 0, -6))
        s.box("chest", (4.8, f.neck + 8.8, -9.6), (2.6, 1, 2.6), flat("#ffb02e"), turn=(-8, 0, -6), glow=15)
    s.box("body", (-8, f.hip - 1.4, -6), (16, 4, 12), gold)
    s.box("body", (-3.6, f.hip - 8, 5.4), (7.2, 9, 1.4), iron.trim("#dba23a", "blr"))
    # It becomes hotter: glowing seams first, then metal that runs down.
    s.bone("heat", (0, f.waist, 0), "chest", states=["red_hot"], light=15)
    s.bone("melt", (0, f.waist, 0), "chest", states=["molten"], light=15)
    for name, skin in (("heat", veins("#ff5a1e", 7)), ("melt", lava("#ffe27a", "#e2501a", 0.6))):
        s.box(name, f.chest.low - 0.35, f.chest.size + 0.7, skin, glow=15, without=("top", "bottom", "front"))
        s.box(name, f.belly.low - 0.35, f.belly.size + 0.7, skin, glow=15, without=("top", "bottom"))
    for x, y, z, long in ((-8.6, 4, 6, 9), (8, 3, 6, 11), (-3, -1, 6.6, 8), (4, -2, 6.4, 10), (-9.8, 6, -3, 10), (9, 5, -4, 9)):
        s.box("melt", (x - 1.1, f.waist + y - long, z - 0.6), (2.2, long, 1.6), sun, glow=15)
    s.bone("corona", (0, f.waist + 6, 0), "body", (10, 0, 6), zoom=2, states=["molten"], light=15)
    s.ring("corona", (0, f.waist + 6, 0), 28, 10, (4, 4, 9), sun, lean=(0, 0, 45), glow=15)
    moves(s, f, heavy=1.5, two=True, reach=-145)
    spin(s, ("corona", 10), seconds=12)


@look("spore_matriarch", 3.6, 54, "Mother of the colony. Everything that grows on her back looks at you.")
def spore_matriarch(s):
    hide, pale, cap = fur("#8f2f35", 5), plain("#e6d6bc").dots("#c9b491", 0.05), plain("#c23a40").dots("#f6e8d2", 0.06, 2)
    gill, stem, glow = bands("#e2c4a4", 2), plain("#efe2ca"), "#ff9ad0"
    f = beast(s, body=(24, 18, 32), legs=13, leg=6.4, neck=(13, 12, 5), head=(14, 13, 13), rise=2, skin=hide, limb=hide, hoof=plain("#4a3230"), face=hide, blocks=("mycelium", "red_mushroom_block", "mushroom_stem"), tail=(3, 3.4, 5))
    for x, y, z, w, h in ((12.2, 16, -8, 9, 8), (12.2, 20, 5, 7, 7)):
        for side in s.both():
            s.box("body", (x - 0.4, y, z), (0.7, h, w), pale)
    s.box("body", (-9, 11.6, -13), (18, 3, 18), pale)
    # A wide snout, heavy lids, horns from mushrooms.
    snout = s.box("head", (-6, f.neck - 7, f.nose - 1), (12, 8, 5), pale)
    s.draw("head", snout, "front", ["..........", ".DD....DD.", ".DD....DD.", "..........", "..DDDDDD.."], {"D": "#5a3430"}, glow=0, at=(1, 1.4))
    for side in s.both():
        s.draw("head", f.face, "front", ["DDDD", "PPWD", "PPPD"], {"D": "#4a1a20", "P": glow, "W": "#ffffff"}, at=(9.4, 3))
        s.draw("head", f.face, "left" if side == "left" else "right", ["DDDD", "DPWP", "DPPP"], {"D": "#4a1a20", "P": glow, "W": "#ffffff"}, at=(1 if side == "left" else 8, 3))
        s.box("head", (6.8, f.neck + 0.6, f.snout + 1), (8, 2, 5), hide, turn=(0, 0, -20), origin=(6.8, f.neck + 2, f.snout + 3))
        s.box("head", (5, f.neck + 5, f.snout + 2), (3, 7, 3), stem, turn=(0, 0, -34), origin=(6, f.neck + 5, f.snout + 3))
        s.box("head", (8.4, f.neck + 9, f.snout + 2.2), (2.6, 7, 2.6), stem, turn=(0, 0, -6))
        s.box("head", (6.6, f.neck + 15, f.snout + 0.4), (6.4, 3.4, 6.4), cap, turn=(0, 0, -6))
        for place, z in (("front", 12), ("back", -12)):
            s.box(f"{place}_{side}", (4.8, 8, z - 4.6), (9.4, 8, 9.4), hide)
    # The large cap on her back, with eyes under the rim.
    s.bone("cap", (0, 31, -3), "body", zoom=1.4, block="red_mushroom_block")
    s.box("cap", (-5, 29, -8), (10, 12, 10), stem)
    s.box("cap", (-15, 39.6, -18), (30, 1.6, 30), gill)
    for size, y, high in ((34, 41, 5), (28, 46, 4), (20, 50, 3.4), (10, 53, 2)):
        s.box("cap", (-size / 2, y, -3 - size / 2), (size, high, size), cap)
    for number in range(8):
        around = math.radians(45 * number + 22)
        x, z = math.sin(around) * 12, -3 + math.cos(around) * 12
        orb = s.box("cap", (x - 1.8, 35.4, z - 1.8), (3.6, 4.4, 3.6), stem, turn=(0, 45 * number + 22, 0))
        s.draw("cap", orb, "front", ["PP", "WP"], {"P": glow, "W": "#ffffff"}, at=(0.4, 0.8))
    for number, (x, z, high, wide) in enumerate(((-8, 11, 8, 8), (8.4, 12, 6, 7), (0, 14, 5, 6), (-9, -15, 7, 8), (9, -14, 9, 8))):
        s.box("body", (x - 1.2, 30, z - 1.2), (2.4, high, 2.4), stem)
        s.box("body", (x - wide / 2, 29 + high, z - wide / 2), (wide, 3, wide), cap if number % 2 else plain("#a8784a").dots("#e2c4a4", 0.06))
        s.box("body", (x - wide / 3, 28.4 + high, z - wide / 3), (wide / 1.5, 1, wide / 1.5), gill)
    s.bone("spores", (0, 40, 0), "body", (4, 0, 4), zoom=1.8, light=15)
    s.ring("spores", (0, 40, 0), 26, 9, (2, 2, 2), crystal(glow), lean=(45, 0, 45), sink=14, glow=13)
    s.bone("colony", (0, 6, 0), "body", zoom=1.8, states=["protecting"], light=10)
    for number in range(8):
        around = math.radians(45 * number)
        x, z, high = math.sin(around) * 27, math.cos(around) * 27, 9 + number % 3 * 4
        s.box("colony", (x - 1.6, 0, z - 1.6), (3.2, high, 3.2), stem, turn=(math.cos(around) * 12, 0, -math.sin(around) * 12), origin=(x, 0, z))
        s.box("colony", (x * 1.06 - 5, high - 1, z * 1.06 - 5), (10, 3.6, 10), cap, turn=(math.cos(around) * 12, 0, -math.sin(around) * 12))
        s.box("colony", (x * 1.06 - 3.4, high - 2, z * 1.06 - 3.4), (6.8, 1.2, 6.8), flat(glow), turn=(math.cos(around) * 12, 0, -math.sin(around) * 12), glow=13)
    stalk(s, f, heavy=1.4, rear=16)
    spin(s, ("spores", 1), seconds=5)
    for name in ("idle", "walk"):
        ticks = int(s.moves[name]["length"][:-1])
        s.move(name, ticks, {"cap": sway(ticks, {"scale": 1}, {"scale": 1.03, "rotation": (2, 0, 1)}, {"scale": 1}, {"scale": 1.03, "rotation": (-1, 0, -1)})}, loop=True)


@look("starforged_sentinel", 4.3, 54, "Watcher of the bridge. His armor fell from the sky before he did.")
def starforged_sentinel(s):
    metal, night, light = plate("#3f4f8a", contrast=1.3), stars("#12143a", share=0.05), crystal("#bfe6ff")
    silver = plate("#cdd8f0", rivets=False)
    f = human(s, legs=20, torso=16, head=8.8, wide=13, deep=7.4, arm=4.6, leg=5, neck=0.8, chest=metal.trim("#cdd8f0", "tb"), belly=night, sleeve=night, glove=metal, thigh=night, boot=metal, face=night,
              blocks=("lapis_block", "blue_concrete", "blue_concrete", "lapis_block"), rest=((4, 0, 11), (-30, 0, 0)))
    helmet(s, f, metal, 0.6, silver, 0.9)
    s.box("head", (-1, f.top - 6, 4.4), (2, 8, 1.6), silver)
    s.box("head", (-1, f.top + 0.6, -5), (2, 4, 10), silver)
    s.box("head", (-0.8, f.top + 3.6, -7.4), (1.6, 9, 9), light, turn=(-30, 0, 0), glow=9)
    for side in s.both():
        s.draw("head", f.face, "front", ["CCC", "WWC"], {"C": "#6fc8ff", "W": "#ffffff"}, at=(5.2, 3.4))
        s.box("head", (3, f.chin - 1.4, 1.6), (2.6, 6, 4.4), metal.trim("#cdd8f0", "t"))
        # Wings on the helmet from beams of light.
        for number in range(3):
            s.box("head", (5.2, f.chin + 5 + number * 2, -3 - number * 2), (1, 1.6, 9), light, turn=(22 + number * 14, 10, 0), glow=9)
    pauldrons(s, f, metal.trim("#cdd8f0", "b"), (8, 5.4, 9.4), silver, -14)
    for side in s.both():
        s.box(f"arm_{side}", (f.side + 0.2, f.shoulder + 1.6, -2), (4, 4, 4), light, turn=(45, 0, 45), glow=11)
        s.box(f"arm_{side}", (f.side + 2.8, f.shoulder + 1, -1), (2, 9, 2), silver, turn=(0, 0, -34))
    s.draw("chest", f.chest, "front", ["....W....", "....C....", "...CWC...", "WCCWWWCCW", "...CWC...", "....C....", "....W...."], {"C": "#6fc8ff", "W": "#ffffff"}, at=(2, 1.4))
    s.box("chest", (-5, f.neck - 1, -4.6), (10, 2.4, 9.2), silver)
    belt(s, f, silver, light)
    tassets(s, f, metal.trim("#cdd8f0", "b"), 9)
    s.box("body", (-2.8, f.hip - 13, 4), (5.6, 14, 0.7), night.trim("#cdd8f0", "blr"))
    greaves(s, f, metal, silver)
    bracers(s, f, metal, silver)
    cape(s, f, (night.trim("#cdd8f0", "lr"), night.trim("#cdd8f0", "lr").torn(0.3)), wide=15, block="blue_wool")
    held = hold(s, f, zoom=1.8, block="iron_block", turn=(62, 0, 0))
    spear(s, held, 25, crystal("#d8f0ff"), metal, glow=10, down=-20, trim=silver)
    x, y, z = held[1]
    for near in (-3.4, 2):
        s.box(held[0], (x - 0.5, y + 24, z + near), (1, 5, 1.4), silver, turn=(-16 if near < 0 else 16, 0, 0))
    name, front = shield(s, f, metal, silver, 13, 18, block="lapis_block")
    s.draw(name, front, "left", [".....W.....", "..C..C..C..", "...C.C.C...", "....CWC....", "WCCCWWWCCCW", "....CWC....", "...C.C.C...", "..C..C..C..", ".....W....."], {"C": "#6fc8ff", "W": "#ffffff"}, at=(1, 4))
    s.bone("orbit", (0, 28, 0), "body", (12, 0, 10), zoom=1.6, light=15)
    s.ring("orbit", (0, 28, 0), 20, 3, (3.4, 3.4, 3.4), light, lean=(45, 0, 45), glow=14)
    s.bone("comets", (0, 34, 0), "body", (-10, 0, -8), zoom=1.8, states=["falling_star"], light=15)
    s.ring("comets", (0, 34, 0), 26, 7, (3.4, 3.4, 3.4), crystal("#ffe9b0"), lean=(45, 0, 45), sink=12, glow=15)
    s.ring("comets", (0, 38, 0), 26, 7, (1.6, 9, 1.6), blaze("#4a7aff", "#8fc8ff", "#fff3c8"), lean=(0, 0, -24), sink=12, glow=15)
    burst(s, f, "#8fd8ff", ["falling_star"], 3)
    moves(s, f, heavy=1.2, thrust=True)
    spin(s, ("orbit", 3), ("comets", 7), seconds=10)


@look("thunderbound_knight", 3.3, 48, "Sworn to the storm. The rods on his back make sure that it finds him.")
def thunderbound_knight(s):
    steel, copper, bolt = plate("#56637a", contrast=1.25), plate("#c9824a").fade("#5fb89a", 0.5, 1.3, 0.6), blaze("#ffffff", "#aef0ff", "#4fb4ff")
    fold, dark = cloth("#2f4f8a"), plate("#2f3745")
    f = human(s, legs=18, torso=15, head=8.6, wide=12.6, deep=7.4, arm=4.6, leg=5, neck=0.4, chest=steel.trim("#c9824a", "tb"), belly=mail("#4a5262"), sleeve=mail("#4a5262"), glove=steel, thigh=mail("#4a5262"), boot=steel, face=plain("#141a24"),
              blocks=("iron_block", "copper_block", "iron_block", "iron_block"), rest=((4, 0, 11), (-32, 0, 0)))
    helmet(s, f, steel, 0.62, copper, 0.9)
    s.box("head", (-3.6, f.chin - 1, 3.6), (7.2, 5, 2), steel.trim("#c9824a", "t"))
    s.box("head", (-0.8, f.chin, 5), (1.6, 8, 1.2), copper)
    for side in s.both():
        s.draw("head", f.face, "front", ["CCC", ".WW"], {"C": "#6fd8ff", "W": "#ffffff"}, at=(5, 3.2))
        # Horns bent like lightning.
        s.box("head", (4.8, f.top - 1, -1.2), (5, 2.4, 2.4), copper, turn=(0, 0, 16))
        s.box("head", (8, f.top + 1, -1), (2, 6, 2), copper, turn=(0, 0, 18))
        s.box("head", (7.6, f.top + 6, -0.8), (1.6, 6, 1.6), copper, turn=(0, 0, -20))
        s.box("head", (8.6, f.top + 11.4, -0.6), (1.2, 3, 1.2), bolt, turn=(0, 0, -20), glow=15)
    pauldrons(s, f, steel.trim("#c9824a", "b"), (7.8, 5.4, 9), copper, -14)
    for side in s.both():
        for number, z in enumerate((-2.6, 1.6)):
            s.box(f"arm_{side}", (f.side + 0.4, f.shoulder + 3, z), (1.4, 6 + number * 2, 1.4), copper, turn=(0, 0, -16))
            s.box(f"arm_{side}", (f.side + 1.8 + number * 0.5, f.shoulder + 8.6 + number * 1.8, z - 0.3), (2, 2, 2), bolt, turn=(0, 0, -16), glow=13)
    s.draw("chest", f.chest, "front", ["....CCC", "...CWC.", "..CWC..", ".CWWWC.", "...CWC.", "..CWC..", ".CWC...", ".CC...."], {"C": "#6fd8ff", "W": "#ffffff"}, at=(2.8, 0.8))
    belt(s, f, plain("#3a2c22"), copper)
    tassets(s, f, steel, 7, copper)
    s.box("body", (-2.6, f.hip - 11, 3.9), (5.2, 12, 0.7), fold.trim("#c9824a", "blr"))
    greaves(s, f, steel, copper)
    bracers(s, f, steel, copper)
    cape(s, f, (fold.trim("#c9824a", "lr"), fold.torn(0.4)), wide=12, block="blue_wool")
    # Lightning rods on the back.
    s.bone("rods", (0, f.neck - 4, -6), "chest", (-8, 0, 0), zoom=1.2, block="copper_block")
    for x, high, lean in ((-5, 22, 14), (0, 28, 0), (5, 22, -14)):
        s.box("rods", (x - 0.8, f.neck - 10, -6.8), (1.6, high, 1.6), copper, turn=(0, 0, lean), origin=(x, f.neck - 10, -6))
        s.box("rods", (x - 1.6, f.neck - 13 + high, -7.6), (3.2, 3.2, 3.2), copper, turn=(0, 0, lean), origin=(x, f.neck - 10, -6))
        s.box("rods", (x - 0.7, f.neck - 10 + high, -6.7), (1.4, 4, 1.4), bolt, turn=(0, 0, lean), origin=(x, f.neck - 10, -6), glow=15)
    s.box("rods", (-7, f.neck - 7, -7.2), (14, 2.4, 2.4), dark)
    s.bone("chains", (0, f.waist + 3, 0), "chest", (0, 0, 24), states=["bound"], block=None)
    for number in range(14):
        around = math.radians(360 / 14 * number)
        s.box("chains", (math.sin(around) * 8 - 1.6, f.waist + 3 - (0.5 if number % 2 else 1), math.cos(around) * 5 - 0.6), (3.2, 1 if number % 2 else 2, 1.2), dark, turn=(0, math.degrees(math.atan2(math.sin(around) * 8 / 64, math.cos(around) * 5 / 25)), 0))
    s.bone("storm", (0, 22, 0), "body", zoom=1.6, states=["unleashed"], light=15)
    for number in range(6):
        around = math.radians(60 * number)
        x, z = math.sin(around) * 18, math.cos(around) * 18
        for step in range(3):
            s.box("storm", (x - 0.8 + (-1) ** step * 1.3, 24 - 7 * step + number % 2 * 5, z - 0.8), (1.6, 8, 1.6), bolt, turn=(0, 0, 20 * (-1) ** step), glow=15)
    burst(s, f, "#8fe6ff", ["unleashed"], 3)
    held = hold(s, f, zoom=1.6, block="copper_block", turn=(92, 0, 0))
    hammer(s, held, 19, (7, 8, 11), copper, dark, steel, flat("#9feaff"))
    x, y, z = held[1]
    s.box(held[0], (x - 1, y + 24, z - 1), (2, 5, 2), bolt, turn=(0, 45, 0), glow=15)
    name, front = shield(s, f, steel, copper, 12, 16, block="copper_block")
    s.draw(name, front, "left", ["...CCC", "..CWC.", ".CWC..", "CWWWC.", "..CWC.", ".CWC..", "CWC...", "CC...."], {"C": "#6fd8ff", "W": "#ffffff"}, at=(3, 4))
    moves(s, f, heavy=1.15)
    spin(s, ("storm", 6), seconds=6)
