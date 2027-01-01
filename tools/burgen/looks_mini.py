"""How the small bosses look with the resource pack."""

import math

from .figures import (NONE, archer, axe, belt, bow, bracers, burst, cape, flaps, greaves, helmet, hold, human, moves, pauldrons, shaft, shield, skirt, spin, sway, sword, tassets, turned)
from .looks import look
from .sculpt import bark, blaze, bone, bricks, cloth, crystal, feathers, flat, flesh, fur, mail, plain, plate, stars, stone


@look("null_herald", 3.6, 44, "The voice of the obelisk: a robe with nothing in it but stars, and a splinter of obsidian where its face should be.")
def null_herald(s):
    dark, night, shard = cloth("#2a1f42"), stars("#0d0818", share=0.05), stone("#1b1230").cracks("#a44bff", 1.4)
    trim, glow = "#8f4be0", "#d08bff"
    f = human(s, legs=20, torso=13, head=8, wide=9, deep=5.4, arm=3, leg=3, neck=1, long=20, chest=dark.trim(trim, "tb"), belly=night, sleeve=dark, glove=night, face=night,
              blocks=("purple_concrete", "crying_obsidian", "obsidian", "obsidian"), rest=((-6, 0, 12), (-30, 0, 0)), robe=True, stoop=6)
    # The head is larger than that of the Enderman below it, because its eyes shine through everything.
    s.box("head", (-4.8, f.chin + 0.5, -4.8), (9.6, 12, 9.6), shard)
    s.box("head", (-3.4, f.top + 4, -3.4), (6.8, 4, 6.8), shard)
    s.box("head", (-2, f.top + 7.6, -2), (4, 4, 4), stone("#1b1230"))
    s.box("head", (-0.9, f.top + 11, -0.9), (1.8, 2.6, 1.8), crystal(glow), glow=15)
    eye = s.box("head", (-3.2, f.chin + 3.6, 4.4), (6.4, 6.4, 0.9), stone("#2a1d49"), turn=(0, 0, 45))
    s.draw("head", eye, "front", ["PPPP.", "PWWPP", "PWKWP", "PPWWP", ".PPPP"], {"P": "#9a3dff", "W": "#f3dcff", "K": "#14081f"}, at=(0.7, 0.7))
    s.box("head", (-5.4, f.chin - 0.6, -5.2), (10.8, 2.2, 10.4), dark.trim(trim, "b"))
    # A collar like two horns.
    for side in s.both():
        s.box("chest", (3.6, f.neck - 1, -4), (1.4, 9, 6), dark.trim(trim, "tlr"), turn=(-8, 0, -24), origin=(4, f.neck - 1, 0))
        s.box(f"fore_{side}", (f.side - 2.4, f.hand + 1, -2.6), (4.8, 8, 5.6), dark.trim(trim, "b"))
        for finger in (-1.2, 0, 1.2):
            s.box(f"fore_{side}", (f.side + finger - 0.4, f.hand - 3.4, -0.5), (0.8, 4.6, 1), night)
        s.box("chest", (0.8, f.waist - 3, 2.8), (2.2, 11, 0.7), dark.trim(trim, "lr"))
    s.draw("chest", f.chest, "front", ["P...P", ".P.P.", "..P..", ".P.P."], {"P": glow}, at=(2, 1.6))
    belt(s, f, shard, crystal(glow))
    skirt(s, f, dark, 4, 3, 2, front=night, torn=dark.fade("#0d0818", 0.2).torn(0.55), block="purple_concrete")
    # Splinters of the obelisk that follow it.
    s.bone("shards", (0, 24, 0), "body", (4, 0, 6), zoom=1.4, block="crying_obsidian")
    for number, (high, y) in enumerate(((9, 26), (6, 18), (11, 24), (7, 30), (8, 20))):
        around = math.radians(72 * number)
        x, z = math.sin(around) * 14, math.cos(around) * 14
        s.box("shards", (x - 1.6, y - high / 2, z - 1.6), (3.2, high, 3.2), shard, turn=(8 * (-1) ** number, 72 * number, 10))
        s.box("shards", (x - 0.9, y + high / 2 - 0.4, z - 0.9), (1.8, 2, 1.8), crystal(glow), turn=(0, 72 * number + 45, 10), glow=14)
    s.bone("unbound", (0, 24, 0), "body", (-10, 0, -8), zoom=1.4, states=["unbound"], light=15)
    s.ring("unbound", (0, 24, 0), 19, 10, (3, 3, 3), crystal(glow), lean=(45, 0, 45), sink=6, glow=14)
    moves(s, f, hover=2, reach=-130)
    spin(s, ("shards", 1), ("unbound", 5), seconds=5)


@look("endstone_gladiator", 3.8, 46, "A gladiator from the End. He fights with stone fists, because no blade lasted.")
def endstone_gladiator(s):
    skin, sand, purple = plain("#1c1826", contrast=1.2), bricks("#d9dc9e", 5, 3), cloth("#7a3fa8")
    brass = plate("#b9a24a", rivets=False)
    f = human(s, legs=21, torso=15, head=8.6, wide=11, deep=6, arm=3.8, leg=4, neck=0.6, long=22, chest=skin, belly=skin, sleeve=skin, glove=skin, thigh=skin, boot=skin, face=skin,
              blocks=("end_stone_bricks", "end_stone", "black_concrete", "black_concrete"), rest=((-14, 0, 16), (-64, 0, -8)))
    # The helmet covers the eyes of the Enderman, and has a slit of its own.
    shell = plate("#d7d99a", contrast=1.2)
    s.box("head", (-5.2, f.chin + 0.6, -5.2), (10.4, 10, 10.4), shell.trim("#b9a24a", "b"))
    visor = s.box("head", (-5.5, f.chin + 4, 2), (11, 3.4, 3.6), plain("#17131f"))
    s.box("head", (-0.9, f.chin, 5), (1.8, 9, 1.2), brass)
    s.box("head", (-5.8, f.chin + 7.2, -5.8), (11.6, 1.6, 11.6), brass)
    for side in s.both():
        s.draw("head", visor, "front", ["PPP", ".WP"], {"P": "#c65cff", "W": "#ffffff"}, at=(6.6, 0.6))
        s.box("head", (3, f.chin - 1.4, 1), (2.4, 5.4, 4.6), shell)
    s.box("head", (-1, f.top + 1.8, -6), (2, 4.6, 12), purple.fade("#e3b4ff", 0, 0.6, 0.5))
    s.box("head", (-0.9, f.top - 4, -8), (1.8, 9, 3), purple)
    # One heavy shoulder, a strap, and a chest plate from the island itself.
    s.box("chest", (-5.9, f.waist + 3, -3.4), (11.8, 6, 6.8), sand.trim("#b9a24a", "b"))
    s.box("chest", (-1.2, f.waist - 1, 2.6), (2.4, 12, 1), plain("#5a3b22"), turn=(0, 0, 38))
    s.draw("chest", f.chest, "front", ["GGGG", "GPPG", "GPPG", "GGGG"], {"G": "#b9a24a", "P": "#a14be0"}, glow=0, at=(3.5, 4), lift=0.9)
    for side in s.both():
        s.box(f"arm_{side}", (f.side - 2.8, f.shoulder - 1, -3.4), (6.4, 4, 6.8), sand.trim("#b9a24a", "b"), turn=(0, 0, -12))
        s.box(f"arm_{side}", (f.side - 2.4, f.shoulder - 4, -3), (5.2, 3, 6), shell, turn=(0, 0, -8))
        s.box(f"fore_{side}", (f.side - 3.2, f.hand - 2, -3.2), (6.4, 7.4, 6.4), sand.cracks("#c65cff", 1.2))
        s.box(f"fore_{side}", (f.side - 2.6, f.hand + 5.4, -2.6), (5.2, 2, 5.2), brass)
        for knuckle in (-2.2, 0, 2.2):
            s.box(f"fore_{side}", (f.side - 2 + 0.6, f.hand - 3.4, knuckle - 0.8), (2.8, 1.8, 1.6), crystal("#c98cff"))
    belt(s, f, plain("#5a3b22"), brass)
    for number in range(5):
        s.box("body", (-5.2 + number * 2.2, f.hip - 6 - (number % 2), 2.6), (1.8, 8, 0.8), plain("#6b452a").trim("#b9a24a", "b"))
    s.box("body", (-5, f.hip - 6, -3.6), (10, 8, 0.8), purple.torn(0.3))
    greaves(s, f, shell, brass)
    burst(s, f, "#d58bff", ["for_real"], 3)
    cape(s, f, purple.torn(0.5), long=18, wide=7, parts=1, block=None)
    moves(s, f, heavy=0.9, two=True)


@look("astral_warden", 2.9, 44, "He counts the fallen stars and keeps them in his lantern.")
def astral_warden(s):
    robe, silver, night = stars("#1c2350", share=0.045, cloud="#33408a"), plate("#c4cce0", rivets=False), cloth("#141a3c")
    light = crystal("#ffe89a")
    f = human(s, legs=18, torso=14, head=8, wide=10, deep=6, arm=3.6, leg=3.6, chest=robe.trim("#c4cce0", "tb"), belly=night, sleeve=robe, glove=flesh("#9aa3c8"), face=flesh("#aab3d6"),
              blocks=("blue_wool", "lapis_block", "blue_wool", "blue_wool"), rest=((0, 0, 12), (-36, 0, 0)), robe=True, stoop=6)
    # A pointed hat with a moon, and a beard full of stars.
    s.box("head", (-7, f.top - 1.6, -7), (14, 1.4, 14), robe.trim("#c4cce0", "tblr"))
    s.box("head", (-4.6, f.top - 0.4, -4.6), (9.2, 4.4, 9.2), robe.trim("#ffe08a", "b"))
    s.box("head", (-3.4, f.top + 3.6, -4), (6.8, 4.4, 7), robe, turn=(-8, 0, 0))
    s.box("head", (-2.2, f.top + 7.4, -4.4), (4.4, 4.4, 4.8), robe, turn=(-18, 0, 0))
    s.box("head", (-1.2, f.top + 11, -6), (2.4, 4.4, 2.8), robe, turn=(-40, 0, 0))
    s.box("head", (-1.3, f.top + 12.4, -9), (2.6, 2.6, 2.6), light, turn=(45, 0, 45), glow=15)
    s.draw("head", s.bones["head"].boxes[3], "front", [".MM.", "MM..", "MM..", ".MM."], {"M": "#fff0b8"}, at=(2.8, 0.2), glow=12)
    beard = fur("#dfe5f6").dots("#fff2b0", 0.04)
    s.box("head", (-4.2, f.chin - 6, 3), (8.4, 8.4, 2), beard)
    s.box("head", (-2.8, f.chin - 10, 3.2), (5.6, 4.6, 1.6), beard)
    s.box("head", (-1.4, f.chin - 12.6, 3.3), (2.8, 3, 1.2), beard)
    s.box("head", (-0.9, f.chin + 1.6, 3.6), (1.8, 3, 1.8), flesh("#aab3d6"))
    for side in s.both():
        s.draw("head", f.face, "front", ["WW", "YW"], {"W": "#fff8d8", "Y": "#ffd85a"}, at=(4.9, 3))
        s.box("head", (0.9, f.top - 3, 3.9), (3, 1.2, 0.9), beard, turn=(0, 0, 10))
        s.box(f"fore_{side}", (f.side - 2.8, f.hand + 1.4, -3), (5.6, 7.4, 6), robe.trim("#c4cce0", "b"))
    s.box("chest", (-6.4, f.neck - 2, -4), (12.8, 3, 8), silver)
    s.box("chest", (-1.8, f.waist + 1.6, 3), (3.6, 3.6, 0.9), light, turn=(0, 0, 45), glow=13)
    belt(s, f, silver, light)
    skirt(s, f, robe, 4.6, 3, 1, front=night.trim("#c4cce0", "blr").dots("#ffe89a", 0.03), torn=robe.trim("#c4cce0", "b"), block="blue_wool")
    # A book of numbers on the belt.
    s.box("body", (5.4, f.hip - 5, -2.4), (2, 7, 5), plain("#6b2f4a").trim("#c4cce0", "tblr"))
    s.box("body", (5.7, f.hip - 4.6, -2), (1.4, 6.2, 5.2), bone("#efe4c4"))
    held = hold(s, f, zoom=1.4, block="sea_lantern", turn=(38, 0, 0))
    x, y, z = held[1]
    shaft(s, held[0], held[1], -17, 17, bark("#5c4a6e"), 1.4)
    s.box(held[0], (x - 0.7, y + 16, z - 0.5), (1.4, 1.4, 6), silver)
    s.box(held[0], (x - 0.3, y + 13.4, z + 3.8), (0.6, 3, 0.6), silver)
    s.box(held[0], (x - 2.4, y + 12.4, z + 1.7), (4.8, 1.2, 4.8), silver)
    s.box(held[0], (x - 2.2, y + 7, z + 1.9), (4.4, 5.6, 4.4), plain("#bcd4ff").clear(110), glow=6)
    s.box(held[0], (x - 1.2, y + 8.4, z + 2.9), (2.4, 2.4, 2.4), light, turn=(45, 0, 45), glow=15)
    s.box(held[0], (x - 2.4, y + 6.2, z + 1.7), (4.8, 1, 4.8), silver)
    s.bone("stars", (0, 24, 0), "body", (8, 0, 10), zoom=1.3, light=15)
    s.ring("stars", (0, 24, 0), 14, 5, (2.4, 2.4, 2.4), light, lean=(45, 0, 45), sink=5, glow=15)
    s.bone("collected", (0, 32, 0), "body", (-12, 0, -6), zoom=1.3, states=["collecting"], light=15)
    s.ring("collected", (0, 32, 0), 19, 9, (2, 2, 2), crystal("#bfe0ff"), lean=(45, 0, 45), sink=7, glow=15)
    moves(s, f, hover=1.2, reach=-120)
    spin(s, ("stars", 5), ("collected", 9), seconds=12)


@look("chapel_warden", 2.9, 44, "A knight who stayed in the chapel to pray, until only bones were left in his armor.")
def chapel_warden(s):
    gold, white, ivory = plate("#d8ac48"), cloth("#e8e2d0"), bone("#ddd3b6")
    f = human(s, legs=17, torso=14, head=8, wide=11, deep=6, arm=3.8, leg=4.2, chest=gold.trim("#fff0b0", "tb"), belly=mail("#8a8378"), sleeve=mail("#8a8378"), glove=gold, thigh=mail("#8a8378"), boot=gold, face=ivory,
              blocks=("gold_block", "bone_block", "gold_block", "gold_block"), rest=((4, 0, 10), (-36, 0, 0)))
    s.draw("head", f.face, "front", ["DDD.DDD", "DYD.DYD", "DDD.DDD", "...D...", ".......", "D.D.D.D", "DDDDDDD"], {"D": "#2c2418", "Y": "#ffe08a"}, at=(0.5, 1), glow=0)
    for side in s.both():
        s.draw("head", f.face, "front", ["Y"], {"Y": "#fff0a8"}, at=(5.5, 2), lift=0.1)
    # A winged helmet and a candle that still burns.
    helmet(s, f, gold, 0.72, plate("#fff0b0", rivets=False), 0.8)
    for side in s.both():
        for number in range(3):
            s.box("head", (4.8, f.chin + 5 + number * 1.4, -3 - number), (1, 2, 7 - number), feathers("#f3ecd8"), turn=(24 + number * 12, 0, -10))
    s.box("head", (-1.4, f.top + 0.6, -1.4), (2.8, 4.4, 2.8), plain("#efe6cc"))
    s.box("head", (-0.7, f.top + 5, -0.7), (1.4, 2.4, 1.4), blaze("#ffffff", "#ffd75a", "#ff9a2e"), glow=15)
    pauldrons(s, f, gold, (6, 4, 7), plate("#fff0b0", rivets=False), -12)
    tabard = white.trim("#d8ac48", "blr")
    front = s.box("chest", (-3.4, f.waist - 1, 2.6), (6.8, 9, 0.9), white.trim("#d8ac48", "lr"))
    s.draw("chest", front, "front", ["..R..", ".RR..", ".RRR.", "RROR.", "RROOR", ".ROR."], {"R": "#d8742a", "O": "#f3c04a"}, glow=0, at=(0.9, 1.4))
    s.box("body", (-3.4, f.hip - 10, 3), (6.8, 13, 0.7), tabard)
    s.box("body", (-3.4, f.hip - 10, -3.7), (6.8, 13, 0.7), tabard)
    belt(s, f, plain("#6b4a2a"), gold)
    # Prayer beads.
    for number in range(6):
        s.box("body", (-5 - 0.2 * number, f.hip - 1.4 * number, 2.6), (1.2, 1.2, 1.2), plain("#8c2f2f"))
    tassets(s, f, gold, 5, plate("#fff0b0", rivets=False))
    greaves(s, f, gold, plate("#fff0b0", rivets=False))
    bracers(s, f, gold)
    cape(s, f, (white.trim("#d8ac48", "lr"), white.trim("#d8ac48", "lr").torn(0.3)), wide=11, block="white_wool")
    held = hold(s, f, zoom=1.3, block="iron_block", turn=(98, 0, 0))
    sword(s, held, 21, 3.2, plate("#dfe6ea", rivets=False), gold, plain("#6b4a2a"), 1, edge=plate("#ffffff", rivets=False))
    name, face = shield(s, f, white, gold, 10, 14, block="white_wool")
    s.draw(name, face, "left", ["...Y...", ".Y.Y.Y.", "..YYY..", "YYYWYYY", "..YYY..", ".Y.Y.Y.", "...Y..."], {"Y": "#e2a93a", "W": "#fff6cf"}, glow=6)
    s.bone("halo", (0, f.top + 3, -4.6), "head", states=["requiem"], light=15)
    for number in range(10):
        around = math.radians(36 * number)
        s.box("halo", (math.sin(around) * 8 - 0.6, f.top - 2 + math.cos(around) * 8 - 1.8, -5.4), (1.2, 3.6, 0.8), blaze("#ffffff", "#ffe08a", "#e2a93a"), turn=(0, 0, -36 * number), glow=15)
    moves(s, f, heavy=1.1)


@look("infernal_warlord", 2.9, 44, "A warlord of the Piglins, with the banner of his camp on his back and the skulls of those who disagreed.")
def infernal_warlord(s):
    pink, iron, gold = flesh("#c98564"), plate("#4a3b3a"), plate("#dba534")
    leather, red = plain("#5b3524"), cloth("#8f1d1d")
    f = human(s, legs=15, torso=16, head=9, wide=14, deep=8, arm=5, leg=5, neck=0, chest=pink, belly=leather.trim("#dba534", "b"), sleeve=pink, glove=pink, thigh=red, boot=leather, face=pink,
              blocks=("netherite_block", "pink_terracotta", "pink_terracotta", "nether_bricks"), rest=((4, 0, 14), (-30, 0, 0)), stoop=10)
    s.box("head", (-3.2, f.chin + 1.2, 4), (6.4, 4, 2.4), flesh("#d99a78"))
    s.draw("head", s.box("head", (-2.8, f.chin + 1.6, 6.2), (5.6, 3.2, 0.5), flesh("#e0a684")), "front", ["D..D"], {"D": "#5e2a20"}, glow=0, at=(0.8, 1))
    for side in s.both():
        s.box("head", (2.6, f.chin + 0.2, 4.2), (1.6, 5, 1.6), bone("#f0e2bb"), turn=(-12, 0, -16))
        s.draw("head", f.face, "front", ["RR", "WR"], {"R": "#ff6a2a", "W": "#fff0a0"}, at=(6, 2.4))
        s.box("head", (4, f.chin + 1.6, -2.4), (1.4, 6.4, 5.4), pink, turn=(0, 0, 30), origin=(4.4, f.top - 2, 0))
        s.box("head", (0.6, f.top - 3.4, 4.3), (4, 1.6, 1), pink, turn=(0, 0, 18))
        # Horns on the helmet.
        s.box("head", (4.6, f.top - 1, -1.4), (5, 2.8, 2.8), bone("#d9c79a"), turn=(0, 0, 14))
        s.box("head", (8.2, f.top + 0.2, -1.1), (2.4, 6, 2.2), bone("#e8dab2"), turn=(0, 0, -12))
        # Spikes and skulls on the shoulders.
        s.box(f"arm_{side}", (f.side - 3.4, f.shoulder - 1.4, -4.2), (7.8, 4.6, 8.4), iron.trim("#dba534", "b"), turn=(0, 0, -12))
        for z in (-2.6, 1.2):
            s.box(f"arm_{side}", (f.side + 0.4, f.shoulder + 2.4, z), (1.6, 5, 1.6), bone("#e8dab2"), turn=(0, 0, -22))
        s.box(f"fore_{side}", (f.side - 2.8, f.hand + 2.6, -2.8), (5.6, 5, 5.6), iron.trim("#dba534", "tb"))
    s.box("head", (-5, f.top - 2.2, -5), (10, 3.4, 10), iron.trim("#dba534", "b"))
    s.box("head", (-1, f.top - 3, -5.4), (2, 5.4, 11), gold)
    s.box("chest", (-7.5, f.waist + 4, -4.6), (15, 6.4, 9.2), iron.trim("#dba534", "tb"))
    for x in (-4.4, 0, 4.4):
        skull = s.box("chest", (x - 1.5, f.waist + 0.6, 4.2), (3, 3, 2), bone("#e8dab2"))
        s.draw("chest", skull, "front", ["D.D", "...", "D.D"], {"D": "#33231a"}, glow=0)
    s.draw("chest", f.chest, "front", ["O....O", ".OOOO.", ".O..O.", "..OO.."], {"O": "#ff7a22"}, at=(4, 1.4), lift=0.7)
    belt(s, f, gold, iron)
    tassets(s, f, iron.trim("#dba534", "b"), 7)
    s.box("body", (-3, f.hip - 9, 4), (6, 10, 0.8), red.trim("#dba534", "blr").torn(0.2))
    greaves(s, f, iron, gold)
    # The banner.
    s.bone("banner", (0, f.neck - 2, -5), "chest", (6, 0, 0), zoom=1.2, block="red_wool")
    s.box("banner", (-0.7, f.neck - 14, -6.4), (1.4, 36, 1.4), bark("#4a2f22"))
    s.box("banner", (-6, f.neck + 20, -6.4), (12, 1.4, 1.4), bark("#4a2f22"))
    flag = s.box("banner", (-5, f.neck + 2, -5.2), (10, 18, 0.7), red.trim("#dba534", "lr").torn(0.4))
    for side in ("front", "back"):
        s.draw("banner", flag, side, ["G.....G", "GG...GG", ".GGGGG.", ".GOGOG.", ".GGGGG.", "..GGG..", "..G.G.."], {"G": "#e8b83a", "O": "#8f1d1d"}, glow=0, at=(1, 3.4))
    burst(s, f, "#ff7a22", ["last_stand"], 3)
    held = hold(s, f, zoom=1.5, block="gold_block", turn=(92, 0, 0))
    axe(s, held, 20, 12, plate("#e8b83a", rivets=False).cracks("#ff7a22", 0.8), bark("#4a2f22"), True, iron)
    moves(s, f, heavy=1.1)


@look("pale_huntress", 2.5, 40, "She follows tracks in the snow and wears the antlers of what she found at their end.")
def pale_huntress(s):
    white, hide, ivory, skin = fur("#e9edf0"), plain("#b9a58c").trim("#8a7356", "tb"), bone("#d9ccb0"), flesh("#c4d3da")
    f = human(s, legs=17, torso=12, head=7.4, wide=8.6, deep=5, arm=3, leg=3.6, chest=hide, belly=plain("#8fa3ad"), sleeve=white, glove=hide, thigh=plain("#8fa3ad"), boot=white, face=skin,
              blocks=("snow_block", "white_wool", "white_wool", "white_wool"), rest=((2, 0, 9), (-22, 0, 0)))
    # A hood from fur, half of a mask from a skull, and antlers.
    s.box("head", (-4.6, f.top - 1.6, -4.8), (9.2, 2.6, 9), white)
    s.box("head", (-4.6, f.chin - 1, -4.8), (9.2, 9, 2.6), white)
    mask = s.box("head", (-3.2, f.chin + 2.4, 3.4), (6.4, 5, 1), ivory)
    s.box("head", (-1.6, f.chin - 0.4, 3.6), (3.2, 3.4, 1.6), ivory)
    for side in s.both():
        s.box("head", (3.4, f.chin - 1, -3), (1.4, 8.6, 6.4), white)
        s.draw("head", mask, "front", ["DD", "BD"], {"D": "#1d2a33", "B": "#8fe6ff"}, at=(3.9, 1.6), glow=0)
        s.draw("head", mask, "front", ["B"], {"B": "#a8efff"}, at=(3.9, 2.6), lift=0.12)
        s.box("head", (2, f.top + 0.4, -1), (1.4, 6, 1.4), ivory, turn=(0, 0, -34), origin=(2.6, f.top, 0))
        s.box("head", (5, f.top + 4, -1), (1.2, 7, 1.2), ivory, turn=(-10, 0, -8))
        s.box("head", (6.2, f.top + 6, -0.8), (4, 1, 1), ivory, turn=(0, 0, 40))
        s.box("head", (3.6, f.top + 7, -0.8), (1, 4, 1), ivory, turn=(20, 0, 16))
        s.box("head", (3, f.chin - 5, 2.4), (1.4, 7, 1.4), plain("#e8e3d8"), turn=(-6, 0, 4))
        s.box(f"arm_{side}", (f.side - 2.4, f.shoulder - 1, -2.8), (5.4, 3.6, 5.6), white, turn=(0, 0, -10))
        s.box(f"fore_{side}", (f.side - 1.9, f.hand + 2.6, -1.9), (3.8, 4.4, 3.8), plain("#6b533c").trim("#b9a58c", "tb"))
        s.box(f"shin_{side}", (f.foot - 2.3, 5, -2.3), (4.6, 2.4, 4.6), white)
        s.box(f"leg_{side}", (f.foot - 2.2, f.hip - 6, -2.3), (4.6, 7, 4.6), white.torn(0.4))
    s.box("chest", (-5.4, f.neck - 2.4, -3.4), (10.8, 3.6, 6.8), white)
    s.box("chest", (-1, f.waist - 2, 2.2), (2, 10, 0.8), plain("#6b533c"), turn=(0, 0, 34))
    s.box("chest", (-0.9, f.neck - 4.4, 2.8), (1.8, 2.6, 0.8), ivory, turn=(0, 0, 8))
    belt(s, f, plain("#6b533c"), ivory)
    s.box("body", (3.6, f.hip - 4, 1), (1.6, 5.4, 2), plain("#6b533c"))
    # A quiver full of arrows.
    s.box("chest", (-1.8, f.waist - 1, -6), (3.6, 11, 3.2), plain("#6b533c").trim("#d9ccb0", "tb"), turn=(0, 0, 24))
    for x, z in ((-5.4, -5.4), (-4, -4.2), (-3.2, -5.6)):
        s.box("chest", (x, f.neck - 1, z), (0.7, 5, 0.7), bark("#8a7356"), turn=(0, 0, 24))
        s.box("chest", (x - 1.9, f.neck + 2.6, z - 0.4), (1.6, 2.4, 1.5), feathers("#f3f6f8"), turn=(0, 0, 24))
    cape(s, f, (white, white.fade("#9db7c4", 0.2).torn(0.4)), long=20, wide=9, block="white_wool")
    held = hold(s, f, "left", zoom=1.2, block="bone_block", turn=(42, 0, 0))
    bow(s, held, 15, ivory, flat("#c8f4ff"), plain("#6b533c"))
    s.bone("cold", (0, 12, 0), "body", zoom=1.2, states=["the_kill"], light=15)
    s.ring("cold", (0, 12, 0), 12, 7, (1.2, 5, 1.2), crystal("#c8f4ff"), lean=(20, 0, 20), sink=6, glow=12)
    moves(s, f, heavy=0.85)
    s.move("cast", 22, {"weapon": [(0, NONE), (16, turned(60)), (22, turned(66))]})
    archer(s, f)
    spin(s, ("cold", 7), seconds=10)


@look("rootbound_guardian", 3.2, 46, "A shrine stood here, and a tree grew through it. Now the tree guards what is left.")
def rootbound_guardian(s):
    wood, pale, leaf, moss = bark("#5a4430"), bark("#8d7a5e"), plain("#4f7a35").dots("#8fc257", 0.12), plain("#5f7a3a").torn(0.5)
    eye, stony = "#ffb03a", stone("#7d817a")
    f = human(s, legs=17, torso=16, head=8.4, wide=12, deep=8, arm=4.6, leg=5, neck=0, long=24, chest=wood, belly=pale, sleeve=wood, glove=pale, thigh=wood, boot=wood, face=pale,
              blocks=("oak_log", "stripped_oak_log", "oak_log", "oak_log"), rest=((-4, 0, 12), (-20, 0, 0)), stoop=16)
    # A mask that was once a tablet of the shrine.
    mask = s.box("head", (-4.8, f.chin - 1, 3.6), (9.6, 10.6, 1.8), stony.trim("#a5aaa0", "t"))
    s.draw("head", mask, "front", ["...OO...", "..O..O..", "...OO...", "OO....OO", "OOO..OOO", "........", "..O..O..", "..OOOO.."], {"O": eye}, at=(0.8, 1), glow=14)
    for side in s.both():
        for x, y, z, high, lean, back in ((2.4, 0, 0, 9, -24, -10), (4, 5, -1, 7, -52, 0), (1, 4, -2, 8, 6, -30)):
            s.box("head", (x - 0.8, f.top + y - 1, z - 0.8), (1.6, high, 1.6), wood, turn=(back, 0, lean), origin=(x, f.top + y - 1, z))
        s.box("head", (5, f.top + 5.6, -4), (6, 4, 6), leaf, turn=(0, 20, -10))
        s.box("head", (0.4, f.top + 8.6, -5), (5.6, 4, 6), leaf, turn=(0, -10, 6))
        # Bark plates, moss, roots instead of fingers.
        s.box(f"arm_{side}", (f.side - 3, f.shoulder - 1, -4), (7, 5, 8), wood.trim("#3a2b1e", "b"), turn=(0, 0, -16))
        s.box(f"arm_{side}", (f.side - 3.2, f.shoulder + 3.6, -4.2), (7.4, 1.6, 8.4), moss, turn=(0, 0, -16))
        s.box(f"fore_{side}", (f.side - 2.8, f.hand - 1, -2.8), (5.6, 8, 5.6), wood)
        for number, (x, z) in enumerate(((-2, 1.6), (1.2, 2), (1.8, -1.6), (-1.6, -2))):
            s.box(f"fore_{side}", (f.side + x - 0.7, f.hand - 6, z - 0.7), (1.4, 6, 1.4), pale, turn=(-6 if z > 0 else 10, 0, -8 if x > 0 else 8))
        for x, z, turn in ((1.8, 2.4, (-54, 0, -18)), (-1.6, 2.6, (-58, 0, 16)), (2.4, -2, (50, 0, -34))):
            s.box(f"shin_{side}", (f.foot + x - 0.8, -0.4, z - 0.8), (1.6, 5.4, 1.6), wood, turn=turn)
        s.box(f"shin_{side}", (f.foot - 2.8, 3, -2.8), (5.6, 2, 5.6), moss)
        # Pieces of the shrine in its body.
        s.box("chest", (2, f.waist + 4, 3.2), (4.4, 5, 2), stony, turn=(0, 0, -12))
        s.box("chest", (1, f.neck - 1.6, -4.6), (5, 2.4, 9.4), moss)
    s.box("chest", (-2, f.waist + 0.6, 2.8), (4, 6, 2), crystal(eye), turn=(0, 0, 10), glow=13)
    s.box("chest", (-5, f.waist + 2, -6), (8, 9, 3), stony, turn=(8, 0, 6))
    for number in range(5):
        s.box("body", (-5 + number * 2.2, f.hip - 7 + number % 2 * 2, 3.2), (1.2, 9, 1.2), wood if number % 2 else moss, turn=(-6, 0, 6 - 3 * number))
        s.box("body", (-5 + number * 2.2, f.hip - 6 + number % 2 * 2, -4.4), (1.2, 8, 1.2), wood, turn=(6, 0, 6 - 3 * number))
    burst(s, f, eye, ["awake"], 3)
    moves(s, f, heavy=1.3, two=True, reach=-140)


def bird(s, skin, wing_skin, tip_skin, *, body, head, wings, tail, blocks, y, thick=1.6):
    """A creature with two wings in two parts each. Its wings begin at the height y."""
    wide, high, length = body
    s.bone("body", (0, y, 0), block=blocks[0])
    s.box("body", (-wide / 2, y - high / 2, -length / 2), (wide, high, length), skin)
    s.bone("head", (0, y, length / 2 - 2), "body", block=blocks[0])
    a, b, c, low, front = head
    face = s.box("head", (-a / 2, low, front - c), (a, b, c), skin)
    inner, outer, deep = wings
    for side in s.both():
        s.bone(f"wing_{side}", (wide / 2 - 1, y + 1, 0), "body", (0, 0, 8), zoom=1.2, block=blocks[1])
        s.bone(f"tip_{side}", (wide / 2 - 1 + inner, y + 1, 0), f"wing_{side}", (0, 0, -14), zoom=1.2, block=blocks[1])
    above, z = "body", -length / 2
    many, broad, piece = tail
    for number in range(1, many + 1):
        s.bone(f"tail_{number}", (0, y, z), above, zoom=1.0, block=blocks[0] if number == 1 else None)
        above, z = f"tail_{number}", z - piece
    return face


@look("shardwing", 1.2, 18, "A moth of crystal. One sees it only because it glitters.")
def shardwing(s):
    s.tilts = True
    body, glass, bright = crystal("#7a5cd6"), crystal("#a98bff").clear(205), crystal("#e6d4ff")
    y = 8
    # The eyes of the Phantom below it shine through, so the head is as wide as its own.
    face = bird(s, body, glass, glass, body=(9, 7, 22), head=(18.6, 10, 9, 1, 21), wings=(19, 17, 20), tail=(2, 6, 7), blocks=("amethyst_block", "purple_stained_glass"), y=y)
    s.box("head", (-9.8, 5, 13.4), (19.6, 4, 8.2), bright)
    for side in s.both():
        s.draw("head", face, "front", ["CCCC.", "CWWCC", ".CWWC", "..CCC"], {"C": "#5ff0ff", "W": "#ffffff"}, at=(12, 4))
        s.box("head", (2, 10, 15), (1.2, 11, 1.2), bright, turn=(38, 0, -26), origin=(2.6, 10, 15), glow=10)
        s.box("head", (6, 9.4, 12), (3, 5, 7), body, turn=(0, 0, -20))
        s.box("head", (3, 1, 19.6), (2, 2, 4), bright, turn=(20, -14, 0))
        x = 3.5
        s.box(f"wing_{side}", (x, y, 5), (19, 2, 2.4), body)
        s.box(f"wing_{side}", (x, y + 0.4, -8), (10, 1, 14), glass, turn=(0, 10, 0))
        s.box(f"wing_{side}", (x + 8, y + 0.6, -10), (11, 1, 16), glass, turn=(0, -6, 0))
        s.box(f"wing_{side}", (x + 3, y + 0.9, -4), (4, 0.8, 7), bright, turn=(0, 40, 0), glow=9)
        s.box(f"wing_{side}", (x + 2, y - 0.4, -19), (8, 1, 13), glass, turn=(0, 28, 0))
        s.box(f"tip_{side}", (x + 19, y + 0.2, 3), (18, 1.6, 2), body, turn=(0, 14, 0), origin=(x + 19, y, 4))
        for number, (at, long, turn) in enumerate(((0, 17, 4), (5, 16, 14), (10, 13, 26), (14, 9, 38))):
            s.box(f"tip_{side}", (x + 18.4 + at, y + 0.5 - number * 0.1, 2 - long - at * 0.28), (4.6, 0.9, long), glass if number % 2 else bright.clear(215), turn=(0, -turn, 0), origin=(x + 20 + at, y, 2 - at * 0.28))
    for number, z in enumerate((-8, -3, 2, 7)):
        s.box("body", (-1.2, y + 2.4, z), (2.4, 6 - abs(number - 1.5), 2.4), bright, turn=(-28, 45, 0), glow=7)
    s.box("tail_1", (-3, y - 2.6, -18), (6, 5, 7.6), body)
    s.box("tail_2", (-2, y - 1.8, -26), (4, 3.6, 8.6), body)
    for number in (-1, 0, 1):
        s.box("tail_2", (-1 + number * 2, y - 0.6, -37), (2, 1.2, 12), glass if number else bright, turn=(0, number * -16, 0), origin=(0, y, -25), glow=6)
    s.bone("glare", (0, y, 0), "body", (14, 0, 0), zoom=1.3, states=["glare"], light=15)
    s.ring("glare", (0, y, 0), 21, 8, (2, 5, 2), bright, lean=(20, 45, 20), glow=14)
    flaps(s, ("wing",), ("tip",), time=16, wide=38, tails=("tail_1", "tail_2"))
    spin(s, ("glare", 8), seconds=6)


@look("storm_roc", 1.4, 20, "A bird as large as a house, with lightning between its feathers.")
def storm_roc(s):
    s.tilts = True
    plume, light, dark = feathers("#4f6a86"), feathers("#dfe9f2"), feathers("#2c3d52")
    beak, bolt = plain("#e8b13c"), crystal("#7fe3ff")
    y = 10
    face = bird(s, light, plume, dark, body=(12, 11, 26), head=(20.6, 11, 12, 1.4, 20), wings=(23, 24, 22), tail=(1, 12, 12), blocks=("light_gray_wool", "blue_wool"), y=y)
    s.box("body", (-6.6, y - 1, -13), (13.2, 7.4, 23), plume)
    s.box("head", (-8, 11.6, 6), (16, 3.6, 12), light)
    s.box("head", (-7, 3, 2), (14, 9, 8), light)
    # A hooked beak, brows that make it look angry, a crest.
    s.box("head", (-3.4, 3.6, 19.6), (6.8, 6, 7), beak)
    s.box("head", (-2.4, 1.2, 25), (4.8, 6.6, 3.4), beak.trim("#8a5a1e", "b"))
    s.box("head", (-2.6, 1.8, 19), (5.2, 2, 6), plain("#c48a26"))
    for side in s.both():
        s.draw("head", face, "front", ["DDDD", "DYYW", "DYYY"], {"D": "#1c2836", "Y": "#ffd23a", "W": "#ffffff"}, at=(15.4, 2.6))
        s.draw("head", face, "left" if side == "left" else "right", ["DDDD", "WYYD", "YYYD"], {"D": "#1c2836", "Y": "#ffd23a", "W": "#ffffff"}, at=(0.4 if side == "left" else 7.6, 2.6))
        s.box("head", (3.4, 9.4, 15.6), (7.6, 2.4, 5.4), plume, turn=(0, 0, 14))
        s.box("head", (1.6, 13.6, 3), (2, 2, 11), dark, turn=(-24, 10, 0))
        s.box("head", (4.6, 12.6, 2), (2, 2, 9), plume, turn=(-16, 18, 0))
        x = 5
        s.box(f"wing_{side}", (x, y - 0.4, 3), (23, 3, 5), light)
        s.box(f"wing_{side}", (x, y, -4), (23, 2, 8), plume)
        for number in range(5):
            s.box(f"wing_{side}", (x + 0.4 + number * 4.5, y + 0.2 - number % 2 * 0.3, -14 - number * 0.6), (4.5, 1.2, 12), dark if number % 2 else plume)
        s.box(f"wing_{side}", (x + 6, y + 2.4, 0), (12, 0.8, 1.4), bolt, turn=(0, 14, 0), glow=13)
        s.box(f"tip_{side}", (x + 23, y - 0.2, 2), (15, 2.6, 4.6), light, turn=(0, 10, 0), origin=(x + 23, y, 4))
        for number, (at, long, turn) in enumerate(((0, 17, 0), (4, 19, 8), (8, 20, 18), (12, 20, 32), (14, 19, 48), (15, 17, 64))):
            s.box(f"tip_{side}", (x + 22.6 + at, y + 0.3 - number * 0.15, 3 - long), (4, 1, long), dark if number % 2 else plume.fade("#1c2836", 0.5), turn=(0, -turn, 0), origin=(x + 24.6 + at, y, 3))
        # Talons.
        s.bone(f"claw_{side}", (3.4, y - 4, -5), "body", (28, 0, 0), block=None)
        s.box(f"claw_{side}", (1.6, y - 9, -7), (3.6, 6, 4), light)
        s.box(f"claw_{side}", (2.4, y - 13, -6), (2, 5, 2), beak)
        for toe in (-1.8, 0, 1.8):
            s.box(f"claw_{side}", (2.7 + toe, y - 14, -5.4), (1.4, 1.6, 5), plain("#3a3230"), turn=(18, toe * 9, 0))
    for number in range(5):
        s.box("tail_1", (-10 + number * 4, y - 0.6 - abs(number - 2) * 0.3, -33 + abs(number - 2) * 2), (4, 1.2, 21 - abs(number - 2) * 2), dark if number % 2 else plume, turn=(0, (2 - number) * 9, 0), origin=(0, y, -13))
    s.bone("storm", (0, y, 0), "body", zoom=1.4, states=["storming"], light=15)
    for number in range(4):
        around = math.radians(90 * number + 45)
        x, z = math.sin(around) * 18, math.cos(around) * 18
        for step in range(3):
            s.box("storm", (x - 0.8 + (-1) ** step * 1.3, y + 6 - 7 * step, z - 0.8), (1.6, 8, 1.6), bolt, turn=(0, 0, 20 * (-1) ** step), glow=15)
    flaps(s, ("wing",), ("tip",), time=28, wide=30, tails=("tail_1",))
    s.move("idle", 28, {f"claw_{side}": sway(28, turned(0), turned(8)) for side in ("left", "right")}, loop=True)
    s.move("attack", 18, {f"claw_{side}": [(0, turned(-30)), (5, turned(-74)), (18, NONE)] for side in ("left", "right")})
    spin(s, ("storm", 4), seconds=7)


@look("void_stalker", 1.5, 24, "A hunter with eight legs. Between its plates one can see the stars of the void.")
def void_stalker(s):
    shell, void, violet = plate("#2c2440", rivets=False, contrast=1.4), stars("#0c0718", share=0.07), crystal("#a24bff")
    s.bone("body", (0, 12, 0), block="obsidian")
    s.box("body", (-6, 8, -6), (12, 8, 14), void)
    s.box("body", (-6.8, 13, -5), (13.6, 4, 11), shell.trim("#7d4bd0", "b"))
    # The head covers the one of the spider below it, whose eyes shine through.
    s.bone("head", (0, 14, 6), "body", block="crying_obsidian")
    face = s.box("head", (-7.4, 7.6, 5), (14.8, 14.8, 14.8), void)
    s.box("head", (-8, 17, 4.4), (16, 6, 15.8), shell.trim("#7d4bd0", "b"))
    s.box("head", (-3, 21, 6), (6, 3, 11), shell)
    s.box("head", (-1, 23, 8), (2, 5, 2.4), violet, turn=(-30, 0, 0), glow=9)
    for side in s.both():
        s.draw("head", face, "front", ["..PP.P", "PWWP.P", "PWWP..", ".PP.P."], {"P": "#c65cff", "W": "#ffffff"}, at=(8, 6))
        s.box("head", (7.2, 8, 7), (1.4, 10, 11), shell.trim("#7d4bd0", "tb"))
        # Fangs.
        s.bone(f"fang_{side}", (3.6, 9, 18.6), "head", block=None)
        s.box(f"fang_{side}", (2, 5.6, 17.6), (3.6, 5.4, 4.4), shell)
        s.box(f"fang_{side}", (2.8, 0.8, 19.4), (2, 6, 2), violet, turn=(16, 0, 8), glow=8)
    s.bone("back", (0, 13, -5), "body", (-8, 0, 0), zoom=1.2, block="obsidian")
    s.box("back", (-3, 10, -9), (6, 6, 5), void)
    s.box("back", (-9, 6, -27), (18, 14, 19), void)
    s.box("back", (-7, 5, -30), (14, 12, 23), void)
    for number, z in enumerate((-10, -15.4, -20.8, -26)):
        wide = 19 - abs(number - 1.2) * 3
        s.box("back", (-wide / 2, 15 - number * 1.4, z - 3), (wide, 6.6, 5), shell.trim("#7d4bd0", "b"), turn=(-10 - number * 5, 0, 0))
        s.box("back", (-1.2, 20 - number * 1.4, z - 1.6), (2.4, 6 - number * 0.8, 2.4), violet, turn=(-34, 0, 0), glow=9)
    s.box("back", (-2, 9, -34), (4, 4, 6), violet, turn=(-14, 0, 0), glow=8)
    # Eight legs with a knee each.
    for number, angle in enumerate((-50, -16, 18, 52)):
        for side in s.both():
            z = 5.4 - number * 3.6
            s.bone(f"leg_{number + 1}_{side}", (5.4, 11, z), "body", (0, angle, 30), zoom=1.2, block="obsidian" if number in (0, 3) else None)
            s.box(f"leg_{number + 1}_{side}", (5, 9.8, z - 1.3), (17, 2.6, 2.6), shell.trim("#7d4bd0", "lr"))
            s.bone(f"foot_{number + 1}_{side}", (21.6, 11, z), f"leg_{number + 1}_{side}", (0, 0, -96), zoom=1.2, block="obsidian" if number in (0, 3) else None)
            s.box(f"foot_{number + 1}_{side}", (21, 10, z - 1), (13, 2, 2), shell)
            s.box(f"foot_{number + 1}_{side}", (33, 10.4, z - 0.6), (6.6, 1.2, 1.2), violet, glow=8)
    s.bone("rift", (0, 12, -4), "body", (6, 0, 0), zoom=1.3, states=["cornered"], light=15)
    s.ring("rift", (0, 12, -4), 25, 9, (2, 7, 2), violet, lean=(24, 45, 12), sink=8, glow=13)
    legs = [(number, side, 1 if side == "left" else -1) for number in range(1, 5) for side in ("left", "right")]
    s.move("idle", 60, {"body": sway(60, {"position": (0, 0, 0)}, {"position": (0, -0.8, 0)}), "back": sway(60, turned(0), turned(4)), "head": sway(60, turned(0), turned(2, 5), turned(0), turned(2, -5)),
                        **{f"fang_{side}": sway(60, turned(0), turned(-12)) for side in ("left", "right")}}, loop=True)
    s.move("walk", 14, {"back": sway(14, turned(0, 3), turned(0, -3)), **{f"leg_{number}_{side}": sway(14, *([turned(0, 16 * sign, 0), turned(0, 0, 20 * sign), turned(0, -16 * sign, 0), turned(0)][::1 if (number + (sign > 0)) % 2 else -1])) for number, side, sign in legs},
                        **{f"fang_{side}": sway(14, turned(0), turned(-14)) for side in ("left", "right")}}, loop=True)
    front = [(number, side, sign) for number, side, sign in legs if number < 3]
    s.move("attack", 16, {"body": [(0, turned(-22, position=(0, 4, -4))), (4, turned(12, position=(0, -1, 8))), (16, NONE)], "head": [(0, turned(-16)), (4, turned(10)), (16, NONE)], **{f"fang_{side}": [(0, turned(-46)), (4, turned(14)), (16, NONE)] for side in ("left", "right")},
                          **{f"leg_{number}_{side}": [(0, turned(0, -20 * sign, 40 * sign)), (4, turned(0, -10 * sign, -14 * sign)), (16, NONE)] for number, side, sign in front}})
    s.move("cast", 24, {"body": [(0, NONE), (18, turned(-26, position=(0, 5, -3))), (24, turned(-28, position=(0, 5, -3)))], "back": [(0, NONE), (18, turned(18)), (24, turned(20))], **{f"leg_{number}_{side}": [(0, NONE), (18, turned(0, -26 * sign, 48 * sign)), (24, turned(0, -28 * sign, 52 * sign))] for number, side, sign in front},
                        **{f"fang_{side}": [(0, NONE), (18, turned(-40)), (24, turned(-44))] for side in ("left", "right")}})
    s.move("hurt", 8, {"body": [(0, NONE), (3, turned(-6, 8, position=(0, -1.6, -1))), (8, NONE)], "head": [(0, NONE), (3, turned(-10)), (8, NONE)]})
    s.move("phase-transition", 40, {"body": [(0, NONE), (12, {"position": (0, -6, 0)}), (26, {"position": (0, -6, 0)}), (32, turned(-14, position=(0, 5, 0))), (40, NONE)], **{f"leg_{number}_{side}": [(0, NONE), (12, turned(0, 0, 26 * sign)), (26, turned(0, 0, 26 * sign)), (32, turned(0, 0, -10 * sign)), (40, NONE)] for number, side, sign in legs}})
    s.move("death", 36, {"body": [(0, NONE), (10, turned(0, 0, 60, position=(0, 6, 0))), (24, turned(0, 0, 176, position=(0, -2, 0))), (36, turned(0, 0, 180, position=(0, -3, 0)))], **{f"leg_{number}_{side}": [(0, NONE), (24, turned(0, 0, 50 * sign)), (36, turned(0, 0, 62 * sign))] for number, side, sign in legs},
                         **{f"foot_{number}_{side}": [(0, NONE), (24, turned(0, 0, -20 * sign)), (36, turned(0, 0, -46 * sign))] for number, side, sign in legs}})
    spin(s, ("rift", 9), seconds=8)
