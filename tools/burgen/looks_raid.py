"""How the raid bosses look with the resource pack."""

import math

from .figures import (NONE, ball, beast, belt, bracers, burst, cape, crown, drift, greaves, hammer, helmet, hold, human, moves, pauldrons, petals, shaft, shield,
    skirt, spear, spin, stalk, sway, sword, tassets, turned)
from .looks import look
from .sculpt import bands, bark, blaze, bone, cloth, crystal, flat, flesh, fur, lava, mail, pane, plain, plate, scales, stars, stone, veins


@look("hollow_sovereign", 5.3, 60, "An empty armor in black and gold. Its crown floats above a hood with nothing in it.")
def hollow_sovereign(s):
    black, gold, void = plate("#3a3644"), plate("#c79a3e", rivets=False), flat("#07050c")
    purple = cloth("#4a2168")
    f = human(s, legs=22, torso=18, head=10, wide=14, deep=8, arm=5, leg=6, neck=1, chest=black.trim("#c79a3e", "b"), belly=bands("#2c2934"), sleeve=mail("#2a2733"), glove=black, thigh=mail("#2a2733"), boot=black,
              face=void, blocks=("polished_blackstone", "black_concrete", "polished_blackstone", "polished_blackstone"), rest=((6, 0, 10), (-30, 0, 0)))
    helmet(s, f, plate("#3a3644").trim("#c79a3e", "b"), brow=0.62, trim=gold, grow=1.2)
    for side in s.both():
        s.box("head", (3.4, f.chin - 1, 3.6), (2.6, 7.4, 2.8), black, turn=(0, 18, 0))
        s.draw("head", f.face, "front", ["PP.", "WPP", ".P."], {"P": "#b14dff", "W": "#f4dcff"}, at=(6.4, 3.4))
        s.box(f"arm_{side}", (f.side + 1, f.shoulder + 2, -1), (2, 7, 2), gold, turn=(0, 0, -24))
        s.box(f"arm_{side}", (f.side - 1.2, f.shoulder + 3, -1), (1.8, 5, 1.8), gold, turn=(0, 0, -12))
    pauldrons(s, f, plate("#332f3d").trim("#c79a3e", "b"), (8.5, 5.5, 10), gold, -14)
    # The gorget, and a sun without light on the chest.
    s.box("chest", (-4.6, f.neck - 1.2, -4.6), (9.2, 2.4, 9.4), gold)
    s.draw("chest", f.chest, "front", ["....G....", ".G..G..G.", "..GVVVG..", ".GVVVVVG.", "GGVVVVVGG", ".GVVVVVG.", "..GVVVG..", ".G..G..G.", "....G...."], {"G": "#e8c05a", "V": "#0a0612"}, glow=0)
    belt(s, f, plain("#231d2b"), gold)
    tassets(s, f, black.trim("#c79a3e", "blr"), 9)
    s.box("body", (-2.4, f.hip - 10, f.deep / 2 + 0.3), (4.8, 11, 0.5), purple.trim("#c79a3e", "blr").torn(0.15))
    greaves(s, f, plate("#332f3d"), gold)
    bracers(s, f, plate("#332f3d"), gold)
    cape(s, f, (purple.trim("#c79a3e", "lr"), purple.fade("#160a22", 0.2, 1).torn(0.45)), wide=16, block="purple_wool")
    crown(s, f, plate("#d9a944", rivets=False), crystal("#a33dff"), 8, 6, "crown", y=f.top + 4.5, radius=6)
    held = hold(s, f, zoom=2, block="netherite_block", turn=(100, 0, 0))
    sword(s, held, 32, 5, plate("#4b4658", rivets=False).cracks("#b14dff", 1.2), gold, cloth("#2a1a3a"), 1.4, guard=2.4, edge=plate("#8d86a3", rivets=False))
    # Pieces of the throne that follow it when it is angry.
    s.bone("throne", (0, 26, 0), "body", zoom=2, states=["judgement", "hollow"])
    s.ring("throne", (0, 26, 0), 30, 6, (6, 17, 4), stone("#37323f").trim("#c79a3e", "tb").cracks("#8a2be2", 1), lean=(0, 0, 10))
    moves(s, f, heavy=1.25)
    spin(s, ("crown", 8), ("throne", 6), seconds=14)


@look("winter_sovereign", 4.1, 52, "The king of winter: pale armor, a collar of fur, and a crown of icicles.")
def winter_sovereign(s):
    steel, ice, skin = plate("#8fb4cf"), crystal("#8fdcff"), plain("#bcd9ea")
    fold = cloth("#29466f")
    f = human(s, legs=19, torso=16, head=9, wide=12, deep=7, arm=4.6, leg=5, chest=steel.trim("#e6f4ff", "tb"), belly=bands("#6c91b1"), sleeve=mail("#59799a"), glove=steel, thigh=mail("#59799a"), boot=steel, face=skin,
              blocks=("packed_ice", "blue_ice", "light_blue_concrete", "packed_ice"), rest=((6, 0, 9), (-26, 0, 0)))
    # Hair and beard made from frost.
    white = fur("#e8f4fb")
    s.box("head", (-5, f.chin + 2.5, -5.1), (10, 7, 3.6), white)
    s.box("head", (-4.8, f.top - 2, -5), (9.6, 2.6, 9.6), white)
    for side in s.both():
        s.box("head", (4.2, f.chin - 1, -2.6), (1.2, 9, 5.4), white)
        s.draw("head", f.face, "front", ["BB", "WB"], {"B": "#3ad0ff", "W": "#f2feff"}, at=(5.6, 3.6))
        s.box("head", (1, f.top - 4.2, 4.4), (3.2, 1, 0.8), white, turn=(0, 0, 12))
    s.box("head", (-3.4, f.chin - 4.2, 3.4), (6.8, 6, 2), white.fade("#8fdcff", 0.5))
    s.box("head", (-2, f.chin - 7.4, 3.6), (4, 4, 1.4), ice)
    s.box("chest", (-7.6, f.neck - 2.6, -5.4), (15.2, 4.2, 10.8), fur("#dfeaf2", 5))
    pauldrons(s, f, steel.trim("#e6f4ff", "b"), (7.4, 5, 8.6), plate("#dff1ff", rivets=False), -14)
    for side in s.both():
        for x, high, lean in ((0.4, 7, -10), (2.6, 5.4, -26), (-1.6, 5, 4)):
            s.box(f"arm_{side}", (f.side + x - 0.8, f.shoulder + 2.4, -0.8), (1.6, high, 1.6), ice, turn=(0, 0, lean), glow=6)
    s.draw("chest", f.chest, "front", ["...B...", ".B.W.B.", "..BWB..", "BWWWWWB", "..BWB..", ".B.W.B.", "...B..."], {"B": "#7fe0ff", "W": "#ffffff"}, glow=12)
    belt(s, f, plain("#22365a"), plate("#dff1ff", rivets=False))
    tassets(s, f, steel.trim("#e6f4ff", "b"), 7)
    s.box("body", (-2.6, f.hip - 11, f.deep / 2 + 0.2), (5.2, 12, 0.6), fold.trim("#bfe6ff", "blr"))
    greaves(s, f, steel, plate("#dff1ff", rivets=False))
    bracers(s, f, steel, plate("#dff1ff", rivets=False))
    cape(s, f, (fold, fold.fade("#cfeeff", 0.25, 1).torn(0.25)), wide=14, block="blue_wool")
    s.bone("crown", (0, f.top, 0), "head", block=None)
    s.box("crown", (-5.4, f.top - 1.4, -5.4), (10.8, 1.8, 10.8), plate("#dff1ff", rivets=False))
    s.ring("crown", (0, f.top + 3, 0), 5.3, 10, (1.5, 7.4, 1.5), ice, lean=(12, 0, 0), sink=2.2, glow=9)
    held = hold(s, f, zoom=1.6, block="blue_ice", turn=(96, 0, 0))
    sword(s, held, 27, 4.6, crystal("#a8e6ff"), plate("#dff1ff", rivets=False), cloth("#22365a"), 1.3, glow=8, edge=crystal("#e2f8ff"))
    s.bone("frost", (0, 20, 0), "body", zoom=2, states=["deep_winter", "last_frost"], light=15)
    s.ring("frost", (0, 20, 0), 30, 8, (3, 14, 3), crystal("#a8e6ff"), lean=(0, 0, 16), sink=6)
    moves(s, f, heavy=1.15)
    spin(s, ("frost", 4), seconds=14)


@look("lost_king", 3.5, 46, "A dried-up king under a crown that is too heavy for him.")
def lost_king(s):
    gold, old = plate("#d3a13c", rivets=False), cloth("#9a7a52")
    red = cloth("#7c1a26")
    f = human(s, legs=17, torso=14, head=8.5, wide=11, deep=6, arm=3.6, leg=4.2, chest=plate("#a9803a").trim("#e8c268", "tb"), belly=old, sleeve=old, glove=flesh("#8b6f4e"), thigh=old, boot=plate("#8c6a34"), face=flesh("#97794f"),
              blocks=("gold_block", "packed_mud", "yellow_terracotta", "yellow_terracotta"), rest=((4, 0, 8), (-24, 0, 0)), stoop=9)
    # A hollow face, and what is left of a beard.
    s.draw("head", f.face, "front", ["DDD..DDD", "DYD..DYD", "DDD..DDD", "...DD...", "........", ".DWDWDWD"], {"D": "#2d2017", "Y": "#ffd257", "W": "#cdbd94"}, at=(0.4, 2), glow=0)
    for side in s.both():
        s.draw("head", f.face, "front", ["Y"], {"Y": "#ffe27a"}, at=(6.4, 3), lift=0.1)
        s.box("head", (3.9, f.chin - 3, -3.4), (0.9, 9, 5.4), fur("#cfc5ad"))
        s.box(f"fore_{side}", (f.side - 2, f.hand + 5, -2), (4, 1.6, 4), gold)
    s.box("head", (-4.4, f.chin - 4, -4.7), (8.8, 11, 1.4), fur("#cfc5ad").torn(0.3))
    s.box("head", (-2.4, f.chin - 4.6, 3.2), (4.8, 6, 1.6), fur("#cfc5ad").torn(0.35))
    ermine = fur("#efe6d2").dots("#2a211b", 0.05)
    s.box("chest", (-7, f.neck - 2.2, -4.8), (14, 3.4, 9.6), ermine)
    for side in s.both():
        s.box("chest", (1.6, f.waist - 2, 3), (2.4, f.neck - f.waist + 1, 0.9), ermine)
    pauldrons(s, f, red.trim("#e8c268", "b"), (6.4, 4, 7.4), gold, -10)
    s.draw("chest", f.chest, "front", [".G.", "GRG", ".G."], {"G": "#ffdf83", "R": "#d8232f"}, glow=0, at=(4, 2))
    belt(s, f, plain("#4a2f1e"), gold)
    skirt(s, f, old, 3, 2, 8, torn=old.torn(0.6), block="yellow_terracotta")
    cape(s, f, (red.trim("#e8c268", "lr"), red.trim("#efe6d2", "lr").fade("#2b0d11", 0.4).torn(0.4)), wide=13, block="red_wool")
    s.bone("crown", (0, f.top - 0.4, 0), "head", (6, 0, 7), block="gold_block")
    for x, z, w, d in ((-6, 4.6, 12, 1.6), (-6, -6.2, 12, 1.6), (4.6, -6, 1.6, 12), (-6.2, -6, 1.6, 12)):
        s.box("crown", (x, f.top - 1.6, z), (w, 3.6, d), gold.trim("#ffe59a", "tb"))
    s.ring("crown", (0, f.top + 4.2, 0), 5.8, 8, (2.2, 5.2, 1.2), gold, lean=(-6, 0, 0), sink=1.4)
    s.ring("crown", (0, f.top + 0.2, 0), 6.5, 8, (1.8, 1.8, 0.8), crystal("#e0283a"), lean=(0, 0, 45), glow=8)
    held = hold(s, f, zoom=1.5, block="gold_block", turn=(98, 0, 0))
    sword(s, held, 22, 3.6, plate("#e0b54c", rivets=False), gold, cloth("#5e1520"), 1.1, edge=plate("#f7dc8e", rivets=False))
    moves(s, f, heavy=1.2)


@look("voidglass_sentinel", 5.0, 58, "Panes of violet glass around something dark. The glass breaks a little more in every trial.")
def voidglass_sentinel(s):
    glass, core = crystal("#a24be0"), stars("#120a20", share=0.05)
    dark, rim = plate("#2f2440"), plate("#6f4f9e", rivets=False)
    f = human(s, legs=22, torso=17, head=9.5, wide=13, deep=7, arm=4.6, leg=5.4, chest=core, belly=core, sleeve=core, glove=dark.trim("#c07cff", "tb"), thigh=core, boot=dark.trim("#c07cff", "t"), face=core,
              blocks=("purple_stained_glass", "black_concrete", "crying_obsidian", "crying_obsidian"), rest=((4, 0, 11), (-30, 0, 0)))
    clear = pane("#a24be0")
    s.box("chest", (-7.4, f.waist + 0.4, 3.9), (14.8, 10, 1), clear, turn=(-6, 0, 0))
    s.box("chest", (-7.2, f.waist + 1, -5), (14.4, 9.6, 1), clear, turn=(6, 0, 0))
    s.box("chest", (-4, f.neck - 1, -4.4), (8, 2.2, 8.8), rim)
    s.draw("chest", f.chest, "front", ["..W..", ".WPW.", "WPPPW", ".WPW.", "..W.."], {"W": "#f3dcff", "P": "#c65cff"}, at=(4, 2))
    # A helmet that is one pointed pane.
    s.box("head", (-5.6, f.chin - 0.4, -5.6), (11.2, 10.8, 11.2), clear, without=("bottom",))
    s.box("head", (-0.9, f.chin + 1, 5), (1.8, 9.4, 1.8), rim)
    s.box("head", (-1, f.top - 1, -4), (2, 6, 8), glass, turn=(-14, 0, 0))
    for side in s.both():
        s.draw("head", f.face, "front", ["PPP", ".WP"], {"P": "#d28bff", "W": "#ffffff"}, at=(5.6, 3.8))
        s.box("head", (4.4, f.top - 4, -2), (1.4, 9, 3.4), glass, turn=(-16, 0, -16))
        for number, (x, y, high, lean) in enumerate(((0, 1, 9, -16), (2.2, -1.4, 8, -30), (-1, 3.4, 7, -4))):
            s.box(f"arm_{side}", (f.side + x - 1, f.shoulder + y - 2, -4 + number), (1.6, high, 7 - number), glass if number % 2 else clear, turn=(0, 0, lean))
        s.box(f"fore_{side}", (f.side + 2.2, f.hand + 2, -2.6), (1, 8.4, 5.2), clear, turn=(0, 0, -5))
        s.box(f"leg_{side}", (f.foot - 3, f.knee + 1.5, 2.6), (6.2, 9, 0.9), clear, turn=(-6, 0, 0))
        s.box(f"shin_{side}", (f.foot - 3, 2.4, 2.8), (6, 9, 0.9), clear, turn=(4, 0, 0))
    belt(s, f, rim, glass)
    burst(s, f, "#ff7af6", ["third_trial"], 2)
    held = hold(s, f, zoom=2, block="purple_stained_glass", turn=(66, 0, 0))
    spear(s, held, 26, crystal("#e08bff"), dark, glow=9, down=-20, trim=rim)
    s.bone("panes", (0, 27, 0), "body", zoom=2)
    s.ring("panes", (0, 27, 0), 27, 6, (11, 24, 1.4), clear, lean=(0, 26, 0), sink=5)
    s.bone("splinters", (0, 27, 0), "body", zoom=2, states=["second_trial", "third_trial"], light=15)
    s.ring("splinters", (0, 27, 0), 38, 9, (3, 9, 1.4), crystal("#ff9bf4"), lean=(20, 20, 30), sink=16)
    shield(s, f, clear, rim, 12, 17, block="magenta_stained_glass")
    moves(s, f, heavy=1.25, thrust=True)
    spin(s, ("panes", 6), ("splinters", 9), seconds=14)


@look("aerial_sentinel", 2.6, 44, "Guard of the Floating Keep: polished steel, four wings of blades and a halo. One wing breaks in the end.")
def aerial_sentinel(s):
    steel, gold, white = plate("#c9d3de"), plate("#d8b04c", rivets=False), cloth("#e9edf2")
    f = human(s, legs=16, torso=14, head=8, wide=10, deep=6, arm=3.6, leg=4.2, chest=steel.trim("#d8b04c", "tb"), belly=bands("#8d99a8", 3), sleeve=white, glove=steel, thigh=white, boot=steel, face=plain("#59636f"),
              blocks=("iron_block", "gold_block", "iron_block", "iron_block"), rest=((8, 0, 14), (-26, 0, 0)))
    # No face, only a polished mask with a slit of light.
    helmet(s, f, plate("#dbe3ec", rivets=False), 0.5, gold, 0.8)
    s.box("head", (-3.4, f.chin - 0.2, 3.8), (6.8, 4.4, 1.2), plate("#dbe3ec", rivets=False))
    visor = s.box("head", (-4, f.chin + 3.6, 3.5), (8, 1.8, 0.9), flat("#101820"))
    s.draw("head", visor, "front", ["BWBBBBWB"], {"W": "#ffffff", "B": "#5cd0ff"}, lift=0.1)
    s.box("head", (-0.6, f.top - 2, -5), (1.2, 5.4, 9), gold)
    s.bone("halo", (0, f.top + 1, -5), "head", (-14, 0, 0), light=15)
    s.box("halo", (-6, f.top - 4.5, -5.6), (12, 1, 1), flat("#ffe9a0"), glow=15)
    s.box("halo", (-6, f.top + 6.5, -5.6), (12, 1, 1), flat("#ffe9a0"), glow=15)
    for side in s.both():
        s.box("halo", (5.6, f.top - 4.2, -5.6), (1, 11.4, 1), flat("#ffe9a0"), glow=15)
        s.box("halo", (3.2, f.top + 0.6, -5.6), (6, 1, 1), flat("#ffd45c"), turn=(0, 0, 32), glow=15)
    pauldrons(s, f, steel, (5.6, 4, 6.6), gold, -12, gold)
    s.draw("chest", f.chest, "front", ["..C..", ".CWC.", "CWWWC", ".CWC.", "..C.."], {"C": "#53c8ff", "W": "#f0fbff"}, at=(2.5, 2))
    belt(s, f, plain("#5f6c7c"), gold)
    s.box("body", (-2.4, f.hip - 8, 3), (4.8, 9, 0.6), white.trim("#d8b04c", "blr"))
    tassets(s, f, steel, 5, gold)
    greaves(s, f, steel, gold)
    bracers(s, f, steel, gold)
    # Each feather is a blade.
    blade = plate("#dfe8f1", rivets=False, contrast=1.3)
    for level, (y, lean, count, long, states) in enumerate(((f.neck - 2, 30, 6, 18, None), (f.neck - 7, -8, 5, 14, None))):
        for side in s.both():
            wing = f"wing_{level + 1}_{side}"
            s.bone(wing, (2, y, -3.4), "chest", (0, 18, lean), zoom=1.25, block="iron_block" if level == 0 else None, states=["patrol", "pursuit"] if level == 1 and side == "right" else states)
            s.box(wing, (2, y - 1.2, -4.4), (16 - 4 * level, 2.4, 1.8), gold)
            for number in range(count):
                x = 4 + number * (14 - 3 * level) / (count - 1)
                s.box(wing, (x - 1.3, y - long + number * 1.2, -4 - number * 0.12), (2.8, long - number * 1.1, 0.8), blade, turn=(0, 0, 7 + number * 7), origin=(x, y, -4))
    held = hold(s, f, zoom=1.4, block="iron_block", turn=(94, 0, 0))
    sword(s, held, 22, 3, plate("#eaf4ff", rivets=False), gold, white, 1, glow=6, edge=flat("#9fe0ff"))
    moves(s, f, hover=2.2)
    for name, change in (("idle", 14), ("walk", 24)):
        ticks = int(s.moves[name]["length"][:-1])
        s.move(name, ticks, {**{f"{bone}_{side}": sway(ticks, turned(0, 0, -change * 0.5 * sign), turned(0, 0, change * sign)) for bone in ("wing_1", "wing_2") for side, sign in (("left", 1), ("right", -1))},
                             "leg_left": sway(ticks, turned(14), turned(20)), "leg_right": sway(ticks, turned(24), turned(16)), "shin_left": sway(ticks, turned(20), turned(26)), "shin_right": sway(ticks, turned(30), turned(22))}, loop=True)
    s.move("cast", 26, {f"wing_{number}_{side}": [(0, NONE), (18, turned(0, -10 * sign, 34 * sign)), (26, turned(0, -10 * sign, 38 * sign))] for number in (1, 2) for side, sign in (("left", 1), ("right", -1))})
    s.move("attack", 18, {f"wing_{number}_{side}": [(0, turned(0, 0, 30 * sign)), (4, turned(0, 34 * sign, -30 * sign)), (18, NONE)] for number in (1, 2) for side, sign in (("left", 1), ("right", -1))})


@look("enderman_sovereign", 4.9, 52.5, "King of the Endermen, in a robe of chorus and pearls. Better not to look at him.")
def enderman_sovereign(s):
    skin = plain("#1a1622", contrast=1.2)
    robe, gold = cloth("#4b1f78"), plate("#cfa84a", rivets=False)
    f = human(s, legs=27, torso=14, head=10.6, wide=11, deep=6, arm=3.2, leg=3.6, neck=0.4, long=24, chest=robe.trim("#cfa84a", "t"), belly=robe, sleeve=skin, glove=skin, thigh=skin, boot=skin, face=skin,
              blocks=("purple_concrete", "black_concrete", "black_concrete", "black_concrete"), rest=((2, 0, 8), (-10, 0, 0)))
    # The eyes of an Enderman shine through everything that is behind them, so this head is larger than its own.
    s.box("head", (-6, f.chin - 0.5, -6), (12, 5, 12), skin, without=("top",))
    s.box("head", (-5, f.chin - 1.5, -4.6), (10, 2, 10), flat("#08060c"))
    eyes = s.box("head", (-6.1, f.chin + 4.6, -6.1), (12.2, 7.2, 12.2), plain("#221b2e", contrast=1.2))
    for side in s.both():
        s.draw("head", eyes, "front", ["PPPPP", "PWWMP", ".PPPP"], {"P": "#c955ff", "W": "#ffffff", "M": "#7a1fc0"}, at=(6.9, 2))
        s.box("head", (6, f.chin + 1.6, -1.2), (1, 6.8, 1.4), gold)
        s.box("head", (5.8, f.chin - 0.6, -1.4), (1.4, 1.8, 1.8), crystal("#38c7a8"), glow=12)
    crown(s, f, gold, crystal("#38e0b8"), 8, 6, y=f.top + 1.4, radius=6.3)
    chorus = plain("#8e5a94").dots("#d9a8dd", 0.06)
    for side in s.both():
        s.box("head", (3.4, f.top + 5, -1), (2, 7, 2), chorus, turn=(0, 0, -20))
        s.box("head", (6, f.top + 9.6, -1.2), (2.6, 2.6, 2.6), plain("#c79ad0").dots("#fbe3ff", 0.15), turn=(0, 0, 20))
    # A collar that stands up, and pearls.
    s.box("chest", (-7, f.neck - 4, -5), (14, 8, 1.4), robe.trim("#cfa84a", "tlr"), turn=(-12, 0, 0))
    for side in s.both():
        s.box("chest", (5, f.neck - 4, -4.6), (1.4, 7, 7), robe.trim("#cfa84a", "t"), turn=(0, 0, -14))
        s.box("chest", (2.6, f.neck - 5.6, 2.8), (1.8, 1.8, 1), crystal("#2fbf9d"), glow=11)
        s.box("chest", (0.6, f.neck - 7, 2.9), (1.8, 1.8, 1), crystal("#2fbf9d"), glow=11)
        s.box(f"arm_{side}", (f.side - 2.6, f.shoulder - 7, -2.6), (5.2, 9.4, 5.2), robe.trim("#cfa84a", "b"))
        s.box(f"fore_{side}", (f.side - 2, f.hand + 2.6, -2), (4, 2, 4), gold)
        for finger in (-1.3, 0.3):
            s.box(f"fore_{side}", (f.side + finger, f.hand - 3.4, -0.6), (1, 4, 1.2), skin)
    skirt(s, f, robe, 4.4, 3, 5, front=cloth("#2f1250").trim("#cfa84a", "blr"), torn=robe.trim("#cfa84a", "b"), block="purple_wool")
    cape(s, f, (robe.trim("#cfa84a", "lr"), robe.trim("#cfa84a", "lr").fade("#12071f", 0.3)), long=38, wide=14, block="purple_wool")
    held = hold(s, f, zoom=1.8, block="purpur_pillar", turn=(44, 0, 0))
    shaft(s, held[0], held[1], -20, 16, plate("#cfa84a", rivets=False), 1.4)
    x, y, z = held[1]
    ball(s, held[0], (x, y + 20.5, z), 4, crystal("#2ce0b4"), 2, glow=14)
    s.ring(held[0], (x, y + 19, z), 4.6, 4, (1.3, 9, 1.3), gold, lean=(8, 0, 0))
    burst(s, f, "#ff66ff", ["exile"], 3)
    moves(s, f, heavy=1.1, reach=-130)


@look("drowned_monarch", 4.3, 54, "Ruler of the Sunken City. Corals grow on his crown and barnacles on his armor.")
def drowned_monarch(s):
    teal, gold, skin = scales("#1f7f86"), plate("#c9a24a").fade("#3f8f7a", 0.5, 1.2, 0.5), flesh("#4f8f86")
    kelp = cloth("#23564a")
    f = human(s, legs=20, torso=16, head=9, wide=13, deep=7.4, arm=4.8, leg=5, chest=teal.trim("#d3b25a", "tb"), belly=scales("#17666d", 3), sleeve=scales("#17666d", 3), glove=skin, thigh=scales("#17666d", 3), boot=teal, face=skin,
              blocks=("dark_prismarine", "prismarine", "dark_prismarine", "dark_prismarine"), rest=((4, 0, 10), (-28, 0, 0)))
    for side in s.both():
        s.draw("head", f.face, "front", ["CCC", "CWC"], {"C": "#5ff2e0", "W": "#ffffff"}, at=(5.4, 3))
        s.box("head", (4.2, f.chin + 1, -1.6), (0.8, 6.6, 6), plain("#2fa39a").trim("#7be8d4", "lrtb"), turn=(0, 32, 0), origin=(4.4, f.chin + 4, 1))
        for number, x in enumerate((0.3, 1.9, 3.3)):
            s.box("head", (x, f.chin - 5 + number * 1.2, 3.4 - number * 0.3), (1.3, 7 - number, 1.3), kelp, turn=(-6, 0, -4 - 5 * number))
    s.box("head", (-4.9, f.chin - 5, -5), (9.8, 13, 1.6), kelp.torn(0.4))
    crown(s, f, gold, crystal("#37e6d8"), 6, 4.4, radius=5.1)
    coral = [plain(color).dots("#ffffff", 0.05) for color in ("#e0506a", "#e88a3a", "#b84fc0")]
    for number, (x, z, high, lean) in enumerate(((4.4, 2, 8, -16), (-4.6, 1, 9, 18), (3.6, -4, 7, -10), (-3.4, -4, 8, 12), (0.4, 4.6, 6, 2))):
        s.box("head", (x - 0.8, f.top + 1, z - 0.8), (1.6, high, 1.6), coral[number % 3], turn=(0, 0, lean))
        s.box("head", (x + (1 if lean < 0 else -3), f.top + high * 0.5, z - 0.7), (2.4, 1.4, 1.4), coral[number % 3])
        s.box("head", (x + (2.6 if lean < 0 else -3.8), f.top + high * 0.5, z - 0.7), (1.4, 3.4, 1.4), coral[number % 3])
    # A shell on each shoulder.
    shell = plain("#e6cfa8").trim("#b98a62", "tb")
    for side in s.both():
        for number in range(4):
            s.box(f"arm_{side}", (f.side - 2.6 + number * 0.7, f.shoulder + 1.2 - number * 1.7, -5 + number * 0.6), (6.6 - number * 0.4, 2.4, 10 - number * 1.2), shell, turn=(0, 0, -16))
        s.box(f"arm_{side}", (f.side + 3, f.shoulder + 1, 2), (1.8, 1.8, 1.8), plain("#d8d2c0").dots("#4a4a42", 0.2))
    s.draw("chest", f.chest, "front", ["G..G..G", "G..G..G", "GG.G.GG", ".GGGGG.", "...G...", "...G..."], {"G": "#ffe08a"}, glow=0, at=(3, 1.5))
    belt(s, f, gold, plain("#e0506a"))
    tassets(s, f, teal.trim("#d3b25a", "b"), 8)
    s.box("body", (-2.8, f.hip - 12, 3.9), (5.6, 13, 0.6), kelp.trim("#d3b25a", "b").torn(0.2))
    greaves(s, f, teal, gold)
    bracers(s, f, gold)
    cape(s, f, (cloth("#1d5d73").trim("#7be8d4", "lr"), cloth("#1d5d73").fade("#0f2f3a", 0.2).torn(0.5)), wide=15, block="cyan_wool")
    burst(s, f, "#5ffff0", ["abyss"], 2.5)
    held = hold(s, f, zoom=2, block="gold_block", turn=(62, 0, 0))
    spear(s, held, 24, plate("#e6c25c", rivets=False), plate("#8a7a3a", rivets=False), 3, down=-20)
    moves(s, f, heavy=1.2, hover=1.2, thrust=True)


@look("magma_king", 4.5, 54, "A smith who became his own work: black iron, and molten metal where the heart was.")
def magma_king(s):
    iron, melt, crust = plate("#3a3438", contrast=1.3), lava("#ff9a28", "#33262a", 0.6), stone("#352a2e").cracks("#ff7a18", 1.4)
    f = human(s, legs=18, torso=18, head=9, wide=16, deep=9, arm=6, leg=6, neck=0, chest=crust, belly=melt, sleeve=crust, glove=iron, thigh=crust, boot=iron, face=stone("#40302f").cracks("#ff8a22", 1.6),
              blocks=("magma_block", "magma_block", "blackstone", "blackstone"), rest=((6, 0, 10), (-30, 0, 0)), stoop=8)
    # A chest plate with a furnace in it.
    s.box("chest", (-8.4, f.waist + 5, -5), (16.8, 6, 10), iron.trim("#8a5a2a", "b"))
    door = s.box("chest", (-4.4, f.waist - 1, 4.2), (8.8, 7, 1.6), iron)
    s.draw("chest", door, "front", ["OOOOOO", "O.OO.O", "YOYYOY", "YYYYYY"], {"O": "#ff7a18", "Y": "#ffd34a"})
    for side in s.both():
        s.draw("head", f.face, "front", ["YYY", "OYY"], {"O": "#ff8a1e", "Y": "#fff0a0"}, at=(5.4, 3))
        s.box("head", (3.6, f.chin - 1, -3), (1.6, 6, 8), iron)
        s.box(f"arm_{side}", (f.side - 3.6, f.shoulder - 1.6, -4.6), (8.4, 5.6, 9.2), iron.trim("#8a5a2a", "b"), turn=(0, 0, -10))
        # Chimneys on the shoulders.
        s.box(f"arm_{side}", (f.side - 0.6, f.shoulder + 3.4, -3.8), (3.4, 6, 3.4), iron, turn=(0, 0, -10))
        s.box(f"arm_{side}", (f.side + 0.6, f.shoulder + 9.2, -3.2), (2.2, 0.8, 2.2), flat("#ffb02e"), turn=(0, 0, -10), glow=15)
        s.box(f"fore_{side}", (f.side - 3.6, f.hand - 0.6, -3.6), (7.2, 7.6, 7.2), iron.trim("#ff8a22", "t"))
    s.box("head", (-3.4, f.chin - 2, 3.8), (6.8, 3.6, 1.8), iron)
    s.box("head", (-5, f.top - 1, -5), (10, 2.4, 10), plate("#e0862a", rivets=False).fade("#ffd75a", 0, 1, 0.5), glow=9)
    s.ring("head", (0, f.top + 3.4, 0), 4.9, 8, (1.8, 5, 1.6), blaze("#fff0a0", "#ff9a28", "#c2410c"), lean=(8, 0, 0), sink=1.6, glow=15)
    belt(s, f, iron, plate("#e0862a", rivets=False))
    s.box("body", (-6, f.hip - 9, 4.4), (12, 10, 0.8), plain("#4a2d1f").trim("#8a5a2a", "blr"))
    greaves(s, f, iron)
    burst(s, f, "#ffcf4a", ["tempering"], 4)
    held = hold(s, f, zoom=2, block="netherite_block", turn=(72, 0, 0))
    hammer(s, held, 24, (9, 11, 17), plate("#4a4046").cracks("#ff8a22", 1), plain("#4a2d1f"), plate("#8a5a2a", rivets=False), flat("#ffb02e"))
    moves(s, f, heavy=1.35, two=True)


@look("piglin_emperor", 4.3, 52, "Emperor of the Piglins. Everything that could be made from gold is made from gold.")
def piglin_emperor(s):
    pink, gold, royal = flesh("#d99a7a"), plate("#e8b83a", contrast=1.2), cloth("#6b1f4f")
    f = human(s, legs=17, torso=17, head=10, wide=15, deep=10, arm=5, leg=5.4, neck=0, chest=royal.trim("#ffd75a", "tb"), belly=royal, sleeve=royal, glove=pink, thigh=cloth("#3f1431"), boot=gold, face=pink,
              blocks=("gold_block", "pink_terracotta", "purple_wool", "gold_block"), rest=((2, 0, 12), (-32, 0, 0)))
    # A round belly under a chest plate.
    s.box("body", (-7, f.hip + 1.2, 2.6), (14, 7, 5), royal.trim("#ffd75a", "b"))
    s.box("chest", (-7.9, f.waist + 3, -5.4), (15.8, 7.6, 11), gold.trim("#fff0a0", "tb"))
    s.draw("chest", f.chest, "front", [".R.R.", "RRRRR", ".RRR.", "..R.."], {"R": "#c2185b"}, glow=0, at=(5, 1.6), lift=0.8)
    # Snout, tusks, ears with rings.
    s.box("head", (-3.4, f.chin + 1.4, 4.6), (6.8, 4.4, 2.6), flesh("#e6ad8c"))
    s.draw("head", s.box("head", (-3, f.chin + 1.8, 7), (6, 3.6, 0.5), flesh("#edb898")), "front", ["D..D", "D..D"], {"D": "#6e3428"}, glow=0)
    for side in s.both():
        s.box("head", (3, f.chin + 0.4, 5), (1.4, 3.6, 1.4), bone("#f3e7c4"), turn=(0, 0, -14))
        s.draw("head", f.face, "front", ["KK", "WK"], {"K": "#2a1510", "W": "#ffffff"}, at=(6.6, 2.6), glow=0)
        s.box("head", (4.6, f.chin + 1.4, -2.6), (1.6, 7, 6), pink, turn=(0, 0, 26), origin=(5, f.top - 2, 0))
        s.box("head", (7, f.chin + 0.6, -0.6), (1.6, 3, 2), gold, turn=(0, 0, 26), origin=(5, f.top - 2, 0))
        s.box(f"fore_{side}", (f.side - 3, f.hand + 3, -3), (6, 3, 6), gold)
        s.box(f"fore_{side}", (f.side - 2.8, f.hand - 0.2, -2.7), (5.4, 1.2, 5.4), gold)
    crown(s, f, gold, crystal("#e02a5a"), 8, 6.4, radius=5.8)
    s.box("head", (-3.6, f.top + 0.6, -3.6), (7.2, 5, 7.2), cloth("#8c1f5a"))
    s.box("head", (-1, f.top + 5.4, -1), (2, 3.6, 2), gold)
    fluffy = fur("#f6efdf").dots("#2c231f", 0.05)
    s.box("chest", (-9, f.neck - 2, -6.6), (18, 4, 13.4), fluffy)
    pauldrons(s, f, gold, (7, 4.6, 9), plate("#fff0a0", rivets=False), -10)
    for number, x in enumerate((-5, -2.5, 0, 2.5, 5)):
        s.box("chest", (x - 0.8, f.neck - 4 - (2 - abs(number - 2)) * 1.1, 5.6), (1.6, 1.6, 0.8), crystal(("#e02a5a", "#2ec4b6")[number % 2]), glow=8)
    belt(s, f, gold, crystal("#2ec4b6"))
    skirt(s, f, royal, 3.4, 2, 6, front=gold.trim("#fff0a0", "blr"), torn=royal.trim("#ffd75a", "b"), block="purple_wool")
    cape(s, f, (royal.trim("#ffd75a", "lr"), royal.trim("#ffd75a", "blr")), wide=18, block="purple_wool")
    held = hold(s, f, zoom=1.8, block="gold_block", turn=(96, 0, 0))
    sword(s, held, 24, 5.4, plate("#f2c544", rivets=False), plate("#c2185b", rivets=False), royal, 1.4, edge=plate("#fff0a0", rivets=False))
    moves(s, f, heavy=1.2)


@look("resonant_architect", 3.5, 50, "He builds with sound. His head is a crystal, his tools are compasses and tuning forks.")
def resonant_architect(s):
    robe, lining, brass = cloth("#1f5a66"), cloth("#d9e6e2"), plate("#c98f4a", rivets=False)
    prism = crystal("#7ff0e0")
    f = human(s, legs=20, torso=14, head=7, wide=10, deep=6, arm=3.6, leg=4, neck=0, chest=robe.trim("#e0b070", "tb"), belly=lining, sleeve=robe, glove=lining, face=flat("#0f2a30"),
              blocks=("cyan_terracotta", "sea_lantern", "cyan_terracotta", "cyan_terracotta"), rest=((0, 0, 16), (-34, 0, 0)), robe=True)
    # Instead of a head: a crystal that floats above a collar.
    s.box("head", (-3.4, f.chin + 1, -3.4), (6.8, 7, 6.8), prism, turn=(0, 45, 0), glow=10)
    s.box("head", (-2.4, f.chin + 7, -2.4), (4.8, 4.6, 4.8), prism, turn=(0, 20, 0), glow=10)
    s.box("head", (-1.2, f.chin + 11, -1.2), (2.4, 4, 2.4), crystal("#c8fff5"), turn=(0, 45, 0), glow=13)
    s.box("head", (-2.2, f.chin - 1.4, -2.2), (4.4, 3, 4.4), prism, turn=(0, 20, 0), glow=10)
    eye = s.box("head", (-1.9, f.chin + 3, 4), (3.8, 3.8, 0.8), brass, turn=(0, 0, 45))
    s.draw("head", eye, "front", ["WW", "WW"], {"W": "#ffffff"})
    s.box("chest", (-6.2, f.neck - 2.4, -4.6), (12.4, 3.4, 9.2), brass)
    s.box("chest", (-5, f.neck, -5), (10, 6, 1.2), robe.trim("#e0b070", "tlr"), turn=(-14, 0, 0))
    for side in s.both():
        s.box("chest", (5, f.neck - 1, -4.6), (1.2, 5.6, 7), robe.trim("#e0b070", "t"), turn=(0, 0, -18))
        s.box("chest", (0.7, f.waist - 2, 3), (3, 11, 0.8), lining.trim("#e0b070", "lr"))
        s.box(f"fore_{side}", (f.side - 2.8, f.hand + 1.6, -2.8), (5.6, 6.6, 5.6), robe.trim("#e0b070", "b"))
        s.box(f"fore_{side}", (f.side - 1.4, f.hand - 1.6, -1.4), (2.8, 3.4, 2.8), brass)
    belt(s, f, brass, prism)
    skirt(s, f, robe, 5, 3, 3, front=lining.trim("#e0b070", "blr"), torn=robe.trim("#e0b070", "b"), block="cyan_terracotta")
    # Rings with marks, as on an instrument.
    s.bone("compass", (0, f.chin + 5, 0), "chest", (18, 0, 12), zoom=1.4, light=12)
    s.ring("compass", (0, f.chin + 5, 0), 13, 16, (5.4, 1, 1), brass.dots("#fff0c0", 0.2))
    s.ring("compass", (0, f.chin + 5, 0), 13, 4, (2.6, 2.6, 2.6), prism, lean=(45, 0, 45), glow=12)
    s.bone("staves", (0, 20, 0), "body", (0, 0, -8), zoom=2, states=["fugue", "finale"], light=15)
    s.ring("staves", (0, 20, 0), 24, 8, (2.4, 12, 2.4), prism, lean=(0, 0, 24), sink=8, glow=12)
    held = hold(s, f, zoom=1.8, block="copper_block", turn=(38, 0, 0))
    x, y, z = held[1]
    shaft(s, held[0], held[1], -20, 14, brass, 1.4)
    s.box(held[0], (x - 0.9, y + 13, z - 4), (1.8, 2, 8), brass)
    for near in (-4, 2.4):
        s.box(held[0], (x - 0.8, y + 14, z + near), (1.6, 13, 1.6), brass)
    s.box(held[0], (x - 1, y + 18, z - 1), (2, 2, 2), prism, turn=(45, 0, 45), glow=14)
    moves(s, f, hover=1.8, reach=-120)
    spin(s, ("compass", 4), ("staves", 8), seconds=12)


@look("soulflame_hierophant", 3.9, 52, "Priest of the Blue Fire. It burns where his face was.")
def soulflame_hierophant(s):
    robe, dark, fire = cloth("#3a2a24"), cloth("#1f1a1c"), blaze("#f0ffff", "#3fe0ee", "#0f6f9a")
    metal = plate("#5b5550", rivets=False)
    trim = "#38cfe0"
    f = human(s, legs=20, torso=15, head=8.4, wide=11, deep=7, arm=4, leg=4, chest=robe.trim(trim, "tb"), belly=robe, sleeve=robe, glove=bone("#cfc3a4"), face=flat("#0c1a20"),
              blocks=("soul_soil", "black_concrete", "soul_soil", "soul_soil"), rest=((2, 0, 14), (-36, 0, 0)), robe=True, stoop=5)
    # A tall hood with a flame in it.
    hood = dark.trim(trim, "b")
    s.box("head", (-5.2, f.chin - 1, -5.4), (10.4, 10.6, 2.4), dark)
    s.box("head", (-5.2, f.top - 1, -5.4), (10.4, 2, 10.6), dark)
    for side in s.both():
        s.box("head", (3.9, f.chin - 1.6, -3.2), (1.5, 9, 8), hood)
        s.draw("head", f.face, "front", ["CC", "CW", ".C"], {"C": "#4fe6f5", "W": "#ffffff"}, at=(5.2, 3))
        s.box("head", (1.6, f.chin + 1, 3.9), (1.4, 5, 0.9), fire, glow=15, turn=(0, 0, -8))
    s.box("head", (-3.6, f.top + 0.6, -4.6), (7.2, 5, 8), hood)
    s.box("head", (-2.4, f.top + 5.2, -3.8), (4.8, 4.6, 6), hood)
    s.box("head", (-1.2, f.top + 9.4, -2.8), (2.4, 4, 3.4), fire, glow=15)
    # A stole with runes.
    for side in s.both():
        s.box("chest", (1.2, f.waist - 4, 3.4), (2.8, 13, 0.8), cloth("#165a6e").trim("#9ff5ff", "lr"))
        rune = s.box("chest", (1.3, f.waist - 3.6, 4.1), (2.6, 11, 0.2), cloth("#165a6e"))
        s.draw("chest", rune, "front", ["CC", "C.", "..", ".C", "CC", "..", "C.", "CC"], {"C": "#8ff5ff"}, glow=13)
        s.box(f"fore_{side}", (f.side - 3.2, f.hand + 1.4, -3.4), (6.4, 7, 6.8), robe.trim(trim, "b"))
    pauldrons(s, f, dark, (6, 3.4, 8), plate("#2f8fa0", rivets=False), -16)
    s.box("chest", (-6.4, f.neck - 1.6, -4.8), (12.8, 2.4, 9.6), dark.trim(trim, "b"))
    belt(s, f, metal, crystal("#4fe6f5"))
    skirt(s, f, robe, 5.4, 3, 2, torn=robe.fade("#38cfe0", 0.55, 1.4, 0.8).torn(0.3), block="soul_soil")
    s.bone("candles", (0, 24, 0), "body", (6, 0, 0), zoom=1.8, light=15)
    s.ring("candles", (0, 24, 0), 21, 6, (2.6, 7, 2.6), plain("#d8cfb8"), sink=5)
    s.ring("candles", (0, 29.6, 0), 21, 6, (1.8, 4, 1.8), fire, sink=5, glow=15)
    s.bone("pyre", (0, 6, 0), "body", zoom=2, states=["immolation"], light=15)
    s.ring("pyre", (0, 6, 0), 13, 9, (5, 16, 2), blaze("#d8ffff", "#3fe0ee", "#0f6f9a").torn(0.1), lean=(-14, 0, 6), sink=4, glow=15)
    held = hold(s, f, zoom=1.8, block="polished_blackstone", turn=(42, 0, 0))
    x, y, z = held[1]
    shaft(s, held[0], held[1], -20, 16, metal, 1.5)
    s.box(held[0], (x - 3, y + 15, z - 3), (6, 1.2, 6), metal)
    s.box(held[0], (x - 3, y + 23, z - 3), (6, 1.4, 6), metal)
    for a in (-3, 2):
        for b in (-3, 2):
            s.box(held[0], (x + a, y + 16, z + b), (1, 7.4, 1), metal)
    s.box(held[0], (x - 1.7, y + 16.2, z - 1.7), (3.4, 5.6, 3.4), fire, turn=(0, 45, 0), glow=15)
    moves(s, f, hover=1.4, reach=-125)
    spin(s, ("candles", 2), ("pyre", 9), seconds=16)


@look("blooming_horror", 4.5, 54, "A saint made of mushrooms. She prays, and something in her hood opens its eyes.")
def blooming_horror(s):
    robe, cap, stem = cloth("#5a2f3f"), plain("#a83244").dots("#f3dfc8", 0.05, 2), flesh("#e0cdb0")
    gill, glow = bands("#d9b79a", 2), plain("#ff7fae")
    f = human(s, legs=20, torso=14, head=8, wide=10, deep=6.6, arm=3.4, leg=4, neck=1, chest=robe.trim("#d9b79a", "t"), belly=stem, sleeve=robe, glove=stem, face=flesh("#cbb597"),
              blocks=("mushroom_stem", "red_mushroom_block", "mushroom_stem", "mushroom_stem"), rest=((-34, 0, -10), (-74, 0, -26)), robe=True, stoop=10)
    # A cap with gills instead of a hood, and a veil of spores.
    s.box("head", (-10, f.top - 0.6, -10), (20, 1.4, 20), gill)
    s.box("head", (-11, f.top + 0.4, -11), (22, 3, 22), cap)
    s.box("head", (-9, f.top + 3.2, -9), (18, 2.8, 18), cap)
    s.box("head", (-6, f.top + 5.8, -6), (12, 2.4, 12), cap)
    s.box("head", (-3, f.top + 8, -3), (6, 1.4, 6), cap)
    veil = cloth("#e9d6c6").clear(150).torn(0.5)
    s.box("head", (-9.4, f.top - 12, -9.4), (18.8, 12, 0.5), veil)
    for side in s.both():
        s.box("head", (9, f.top - 11, -9.4), (0.5, 11, 13), veil)
        s.draw("head", f.face, "front", ["DD", "DD"], {"D": "#3a1a22"}, at=(5, 3), glow=0)
        s.draw("head", f.face, "front", ["P", "P"], {"P": "#ff8fb8"}, at=(5, 5), lift=0.1)
        # Small mushrooms grow from the shoulders.
        for x, y, z, high, wide in ((0.6, 1.4, 1, 4, 4), (2, 0.4, -2.6, 3, 3), (-1, 1.6, -2, 6, 3.4)):
            s.box(f"arm_{side}", (f.side + x - 0.6, f.shoulder + y, z - 0.6), (1.2, high, 1.2), stem)
            s.box(f"arm_{side}", (f.side + x - wide / 2, f.shoulder + y + high - 0.6, z - wide / 2), (wide, 1.8, wide), cap)
        s.box(f"fore_{side}", (f.side - 2.4, f.hand + 2.4, -2.4), (4.8, 5.4, 4.8), robe.trim("#d9b79a", "b"))
    s.draw("head", f.face, "front", ["DDDD"], {"D": "#3a1a22"}, at=(2, 6), glow=0)
    for y, wide in ((f.waist + 0.5, 6.4), (f.waist + 3, 7.6), (f.waist + 5.5, 8.4)):
        s.box("chest", (-wide / 2, y, 2.7), (wide, 1.4, 1.2), stem)
    skirt(s, f, robe, 6, 3, 1, front=gill, torn=robe.fade("#e9a0b0", 0.6, 1.5).torn(0.35), block="mushroom_stem")
    for side in s.both():
        for y, x, z in ((15, 6.4, 4), (9, 8, -3), (5, 9, 5)):
            s.box("skirt", (x - 0.5, y, z - 2.5), (3.4, 1.3, 5), cap)
            s.box("skirt", (x - 0.5, y - 0.7, z - 2), (2.8, 0.8, 4), gill)
    # A halo of eyes, and wings from gills.
    s.bone("halo", (0, f.top + 3, -9), "chest", zoom=1.3, states=["revelation", "ascension"], light=15)
    for number in range(9):
        angle = math.radians(-80 + number * 20)
        x, y = math.sin(angle) * 19, f.top - 4 + math.cos(angle) * 19
        orb = s.box("halo", (x - 2.4, y - 2.4, -10.4), (4.8, 4.8, 2.4), stem, turn=(0, 0, -math.degrees(angle)))
        s.draw("halo", orb, "front", ["PP", "WP"] if number % 2 else ["PW", "PP"], {"P": "#ff5c98", "W": "#fff0f6"})
        s.box("halo", (x * 0.83 - 0.6, f.top - 4 + (y - f.top + 4) * 0.83 - 3, -10), (1.2, 6, 1.2), stem, turn=(0, 0, -math.degrees(angle)))
    s.bone("bloom", (0, 9, 0), "body", zoom=1.8, states=["ascension"], light=12)
    petals(s, "bloom", (0, 1, 0), 8, 8, (9, 21, 1.2), cap.trim("#ffb0c8", "tlr"), 62)
    petals(s, "bloom", (0, 1, 0), 7, 8, (7, 14, 1.2), plain("#ff9ab8").trim("#ffe0ea", "tlr"), 38, 0.5, glow=5)
    moves(s, f, hover=1.6, reach=-60, two=True)


@look("crimson_throne", 2.9, 44, "An old hoglin. Crimson nylium grew over it, and on its back stands a throne of bones.")
def crimson_throne(s):
    hide, moss, ivory = fur("#7d3b36"), plain("#a3182c").dots("#e8424f", 0.1), bone("#e4d6b4")
    nether, warped = bark("#5c1f2f"), plain("#ffb52e")
    f = beast(s, body=(18, 15, 27), legs=10, leg=5.4, neck=(13, 11, 5), head=(12, 9, 12), rise=0, skin=hide, limb=fur("#6b322f"), hoof=plain("#2e1c1c"), face=fur("#8a463d"),
              blocks=("crimson_hyphae", "crimson_nylium", "crimson_hyphae"), tail=(2, 3, 5))
    s.box("body", (-9.6, 21, -14), (19.2, 5, 27.6), moss.torn(0.3))
    for side in s.both():
        s.box("body", (8.6, 15, -13), (1, 9, 25), moss.torn(0.7))
        s.box("head", (5, f.neck - 5, f.nose - 7), (2.6, 2.6, 7), ivory, turn=(0, 12, 0))
        s.box("head", (6.2, f.neck - 4.4, f.nose - 1.6), (2.2, 8.4, 2.2), ivory, turn=(-22, 0, -10))
        s.draw("head", f.face, "front", ["Y"], {"Y": "#ffc53d"}, at=(9, 2))
        s.draw("head", f.face, "left" if side == "left" else "right", ["YY"], {"Y": "#ffc53d"}, at=(2 if side == "left" else 8, 2))
        s.box("head", (5.4, f.neck + 1, f.snout + 1), (6, 1.4, 4), hide, turn=(0, 0, -28), origin=(5.4, f.neck + 2, f.snout + 2))
    s.box("head", (-4, f.neck - 3.4, f.nose - 0.4), (8, 5, 1.8), flesh("#b0675c"))
    s.box("head", (-6.6, f.neck + 3.6, f.snout - 2), (13.2, 3, 11), moss.torn(0.4))
    s.bone("jaw", (0, f.neck - 3.6, f.snout + 1), "head", block=None)
    s.box("jaw", (-4.6, f.neck - 7, f.snout), (9.2, 3, 9.6), fur("#6b322f"))
    s.box("neck", (-7.4, f.neck + 3, f.front - 4), (14.8, 6, 9), fur("#4a1a20").torn(0.4))
    # The throne: a seat, a high back made from ribs, and arm rests with skulls.
    s.bone("throne", (0, 25, -4), "body", zoom=1.2, block="bone_block")
    s.box("throne", (-7, 24.6, -10), (14, 3.4, 13), nether)
    s.box("throne", (-7.6, 26, -12), (15.2, 20, 2.6), nether)
    s.box("throne", (-6, 28, -9.6), (12, 15, 1), cloth("#8c1426").trim("#ffb52e"))
    for side in s.both():
        for x, high, lean in ((1.6, 13, -4), (4.4, 11, -12), (7, 8.6, -22)):
            s.box("throne", (x - 0.8, 44, -11.6), (1.6, high, 1.6), ivory, turn=(-6, 0, lean), origin=(x, 44, -11))
        s.box("throne", (6, 27.6, -10), (3, 5, 12), nether)
        skull = s.box("throne", (5.4, 31.6, -1), (4.2, 4, 4.4), ivory)
        s.draw("throne", skull, "front", ["D.D", "...", "DDD"], {"D": "#2b1414"}, glow=0, at=(0.6, 0.8))
        s.box("throne", (8.4, 40, -13), (4, 3, 4), moss, turn=(0, 0, 18))
        s.box("throne", (9.4, 36, -12), (1.4, 5, 1.4), plain("#ffb52e"), glow=13)
    # Crimson fungus with light under its cap.
    for x, y, z, high, wide in ((-7, 24, 7, 6, 6), (7.4, 24, 9, 4, 5), (-8, 22, -11, 5, 5)):
        s.box("body", (x - 0.9, y, z - 0.9), (1.8, high, 1.8), nether)
        s.box("body", (x - wide / 2, y + high - 0.6, z - wide / 2), (wide, 2.6, wide), moss)
        s.box("body", (x - wide / 3, y + high - 1.4, z - wide / 3), (wide / 1.5, 1, wide / 1.5), warped, glow=14)
    s.bone("wrath", (0, 20, 0), "body", states=["usurper"], light=15)
    s.box("wrath", f.body.low - 0.3, f.body.size + 0.6, veins("#ff5a2e", 3), glow=15, without=("top", "bottom"))
    stalk(s, f, heavy=1.1, rear=20)


@look("crown_of_the_tempest", 4.3, 52, "The storm itself, with a crown of lightning. It has no feet, only a whirlwind.")
def crown_of_the_tempest(s):
    dark, light = plain("#3e5574", contrast=1.2), plain("#7fa3c4", contrast=1.2)
    wind, bolt, gold = plain("#cfe8f6", contrast=0.8).clear(150), blaze("#ffffff", "#aef0ff", "#4fb4ff"), plate("#cdb25a", rivets=False)
    s.bone("body", (0, 26, 0), block="light_blue_concrete")
    core = s.box("body", (-6, 20, -4.6), (12, 12, 9.2), dark.cracks("#9fe8ff", 2))
    s.box("body", (-7.6, 27, -5.6), (15.2, 6, 11.2), light.trim("#e6f8ff", "t"))
    s.draw("body", core, "front", ["..CC..", ".CWWC.", "CWWWWC", ".CWWC.", "..CC.."], {"C": "#6fd6ff", "W": "#ffffff"}, at=(3, 5))
    s.box("body", (-3.6, 14, -3), (7.2, 7, 6), dark.fade("#cfe8f6", 0.3))
    # The eyes and the wind of a Breeze are always visible, so the head is as large as its own.
    s.bone("head", (0, 35, 0), "body", block="cyan_concrete")
    face = s.box("head", (-8.4, 35.4, -8.4), (16.8, 15.6, 16.8), dark)
    s.box("head", (-10, 40.6, -8.8), (20, 6.6, 18), light.trim("#e6f8ff", "b"))
    brow = s.box("head", (-10, 40.4, 8.9), (20, 6.8, 1), plain("#22324a"))
    for side in s.both():
        s.draw("head", brow, "front", ["CC....", "CWWC..", ".CWWWC", "..CCC."], {"C": "#6fd6ff", "W": "#ffffff"}, at=(11.6, 1))
        s.box("head", (8, 36.6, 2), (3, 5, 7), light, turn=(0, 0, 10))
        s.box("head", (6.2, 47, 7), (5, 3, 3.2), light, turn=(0, 0, 14))
    s.box("head", (-5, 33.4, 5.6), (10, 4.4, 4), light.fade("#e6f8ff", 0.4))
    s.bone("crown", (0, 51, 0), "head", block="gold_block", light=15)
    s.box("crown", (-9, 50.2, -9), (18, 2.6, 18), gold)
    for number in range(8):
        angle = 45 * number
        around = math.radians(angle)
        x, z = math.sin(around) * 9.4, math.cos(around) * 9.4
        high = 8 if number % 2 == 0 else 5
        s.box("crown", (x - 1, 52, z - 1), (2, high * 0.6, 2), bolt, turn=(0, angle, 14), glow=15)
        s.box("crown", (x - 0.8 + math.cos(around) * 1.4, 51 + high * 0.6, z - 0.8 - math.sin(around) * 1.4), (1.6, high * 0.6, 1.6), bolt, turn=(0, angle, -16), glow=15)
    for side in s.both():
        s.bone(f"arm_{side}", (10, 30, 0), "body", (0, 0, 24), block="light_blue_concrete")
        s.box(f"arm_{side}", (7.4, 27.4, -3.6), (7.2, 6, 7.2), light.trim("#e6f8ff", "b"))
        s.box(f"arm_{side}", (8.8, 20, -2.2), (4.4, 8, 4.4), wind)
        s.bone(f"fore_{side}", (11, 19, 0), f"arm_{side}", (-36, 0, 0), block="light_blue_concrete")
        s.box(f"fore_{side}", (8, 10.4, -3.2), (6, 8.4, 6.4), dark.cracks("#9fe8ff", 2).trim("#e6f8ff", "t"))
        for finger in (-2.4, 0.2, 2.6):
            s.box(f"fore_{side}", (9, 6.6, finger - 0.7), (3.6, 4.4, 1.6), light)
    # The whirlwind: rings that become smaller toward the ground.
    for number, (y, radius, high) in enumerate(((15, 9.6, 4), (9.4, 7.4, 4), (4.4, 5.2, 3.6))):
        name = f"whirl_{number + 1}"
        s.bone(name, (0, y, 0), "body", (5 * (-1) ** number, 0, 4), zoom=1.2, block="white_stained_glass" if number == 0 else None)
        s.ring(name, (0, y, 0), radius, 8, (radius * 0.86, high, 1.4), wind, lean=(9, 12, 0))
    s.box("whirl_3", (-1.6, 0, -1.6), (3.2, 4, 3.2), wind, turn=(0, 20, 0))
    s.bone("clouds", (0, 34, 0), "body", (4, 0, -5), zoom=2, states=["gale", "hurricane"])
    s.ring("clouds", (0, 34, 0), 23, 5, (13, 6, 6), plain("#6b7f98"), lean=(0, 10, 0), sink=5)
    s.ring("clouds", (0, 37, 0), 23, 5, (8, 4, 5), plain("#9fb6ca"), first=0.2, sink=5)
    s.bone("bolts", (0, 24, 0), "body", zoom=2, states=["hurricane"], light=15)
    for number in range(5):
        around = math.radians(72 * number + 30)
        x, z = math.sin(around) * 24, math.cos(around) * 24
        for step in range(3):
            s.box("bolts", (x - 1 + (-1) ** step * 1.6, 24 - 8 * step, z - 1), (2, 9, 2), bolt, turn=(0, 0, 20 * (-1) ** step), glow=15)
    drift(s, hover=1.6, time=64, spins=("whirl_1", "whirl_2", "whirl_3"), arms=("arm_left", "arm_right"))
    s.move("cast", 26, {"arm_left": [(0, NONE), (18, turned(-130, 0, 20)), (26, turned(-140, 0, 24))], "arm_right": [(0, NONE), (18, turned(-130, 0, -20)), (26, turned(-140, 0, -24))], "head": [(0, NONE), (18, turned(-14)), (26, turned(-16))]})
    spin(s, ("whirl_1", 8), ("whirl_2", 8), ("whirl_3", 8), seconds=5)
    spin(s, ("clouds", 5), ("bolts", 5), seconds=16)


@look("dying_sun", 4.7, 56, "A small, old sun behind a golden mask. Two rings still turn around it.")
def dying_sun(s):
    fire, crust = blaze("#fff6c8", "#ffb02e", "#e2571b", 5), lava("#ffd257", "#7a2413", 0.55)
    gold, dark = plate("#d99b2b", rivets=False), stone("#3a1c18").cracks("#ff7a1e", 1.6)
    middle = 32
    s.bone("body", (0, middle, 0), block="shroomlight", light=15)
    ball(s, "body", (0, middle, 0), 12, crust, 3, glow=15)
    # Pieces of a shell that has already burned out.
    for x, y, z, w, h, d, turn in ((-9.6, 36, -11, 9, 7, 5, (-14, 30, 0)), (3, 24, -12, 9, 8, 4.4, (14, -24, 0)), (-13, 25, -3, 4.4, 8, 8, (0, 0, -16)), (8.8, 34, -5, 4.6, 7, 9, (0, 0, -24)), (-5, 42, -5, 10, 3.4, 8, (6, 0, 0))):
        s.box("body", (x, y, z), (w, h, d), dark, turn=turn)
    s.bone("head", (0, middle, 9), "body", block="gold_block")
    mask = s.box("head", (-7, middle - 7.6, 11), (14, 16, 2.4), gold.trim("#ffe28a", "tblr"))
    s.box("head", (-1, middle - 3, 13), (2, 7.6, 1.8), plate("#f0b944", rivets=False))
    s.box("head", (-5, middle - 10, 11.2), (10, 3.4, 2), gold.trim("#ffe28a", "b"))
    for side in s.both():
        s.draw("head", mask, "front", ["DDDDD", "DWWWD", ".DDD."], {"D": "#5c1f0c", "W": "#fff3b0"}, at=(8, 4.6))
        s.box("head", (1.4, middle + 2.6, 13), (5, 1.4, 1), gold, turn=(0, 0, 14))
        s.draw("head", mask, "front", ["O", "O", "O"], {"O": "#ff9a2e"}, at=(10, 8.4))
    s.draw("head", mask, "front", ["DDDDDD", ".WWWW."], {"D": "#5c1f0c", "W": "#ffd76a"}, at=(4, 11.4))
    # Rays, like on old pictures of the sun.
    s.bone("rays", (0, middle, -4), "body", zoom=1.5, block="gold_block", light=15)
    for number in range(12):
        angle = 30 * number
        around = math.radians(angle)
        long = 13 if number % 2 == 0 else 8
        x, y = math.sin(around) * (12 + long / 2), middle + math.cos(around) * (12 + long / 2)
        s.box("rays", (x - 1.6, y - long / 2, -4.8), (3.2, long, 1.6), fire if number % 2 == 0 else gold, turn=(0, 0, -angle), glow=15 if number % 2 == 0 else 0)
    # Two hands that float beside it.
    for side in s.both():
        s.bone(f"arm_{side}", (17, middle - 8, 5), "body", block="gold_block")
        s.box(f"arm_{side}", (14, middle - 13, 2), (6.4, 7, 6.4), gold.trim("#ffe28a", "tb"))
        s.box(f"arm_{side}", (14.6, middle - 6.4, 2.6), (5.2, 3, 5.2), fire, glow=15)
        for finger in (0, 2.2, 4.4):
            s.box(f"arm_{side}", (14.2 + finger, middle - 18, 3), (1.7, 5.4, 2), gold, turn=(-12, 0, 0))
        s.box(f"arm_{side}", (13, middle - 14, 6), (2, 4.6, 2), gold, turn=(-20, 0, 16))
    # What falls from it.
    for number, (y, size) in enumerate(((14.6, 6), (8, 4.4), (2.6, 3))):
        s.bone(f"drop_{number + 1}", (0, y, 0), "body", block="shroomlight" if number == 0 else None, light=15)
        s.box(f"drop_{number + 1}", (-size / 2, y - size / 2, -size / 2), (size, size, size), fire, turn=(0, 45, 35), glow=15)
    s.bone("ring_1", (0, middle, 0), "body", (16, 0, 14), zoom=2, light=15, block="orange_stained_glass")
    s.ring("ring_1", (0, middle, 0), 25, 16, (8, 2.4, 1.6), gold)
    s.ring("ring_1", (0, middle, 0), 25, 8, (3.4, 5.4, 2.6), fire, glow=15)
    s.bone("ring_2", (0, middle, 0), "body", (-24, 0, -10), zoom=2, light=15)
    s.ring("ring_2", (0, middle, 0), 31, 12, (5, 3, 3), dark)
    s.bone("dusk", (0, middle, 0), "body", zoom=1.4, states=["dusk"], light=15)
    for box in (0, 1, 2):
        one = s.bones["body"].boxes[box]
        s.box("dusk", one.low - 0.3, one.size + 0.6, stone("#241012").cracks("#ff3d1e", 3))
    drift(s, hover=1.8, time=72, arms=("arm_left", "arm_right"), strong=1.06)
    s.move("idle", 72, {"drop_1": sway(72, {"position": (0, 0, 0)}, {"position": (0, -1.4, 0)}), "drop_2": sway(72, {"position": (0, 0, 0)}, {"position": (0, 1.8, 0)}), "drop_3": sway(72, {"position": (0, 0, 0)}, {"position": (0, -1.6, 0)}),
                        "rays": sway(72, turned(0), {"rotation": (0, 0, 0), "scale": 1.07}, turned(0), {"rotation": (0, 0, 0), "scale": 0.95})}, loop=True)
    spin(s, ("ring_1", 8), ("ring_2", 12), seconds=14)


@look("first_bloom", 3.7, 48, "The first flower of the world. A bud, a blossom, and what remains of it in autumn.")
def first_bloom(s):
    leaf, stem, skin = plain("#4f8f3a").trim("#86c25a", "lr"), bark("#5d7a3a"), flesh("#cfe3b8")
    pink, deep, brown = plain("#f58fb0").trim("#ffd9e6", "tlr"), plain("#d94f86").trim("#ff9dc0", "tlr"), plain("#7a5a36").trim("#a8834f", "tlr").torn(0.2)
    f = human(s, legs=20, torso=13, head=7.6, wide=9, deep=5.6, arm=2.8, leg=3.4, neck=1.4, chest=leaf, belly=skin, sleeve=skin, glove=stem, face=skin,
              blocks=("moss_block", "pink_wool", "moss_block", "moss_block"), rest=((-10, 0, 20), (-40, 0, -10)), robe=True)
    for side in s.both():
        s.draw("head", f.face, "front", ["GG", "WG"], {"G": "#2f6b2a", "W": "#eaffc0"}, at=(4.6, 3.2))
        s.box("head", (3.6, f.chin + 2, -2), (4.4, 1, 2.6), leaf, turn=(0, 20, 24))
        s.box("head", (3.4, f.chin - 6, -3.8), (1.2, 12, 6), plain("#6ba84a").torn(0.4))
        petals(s, f"arm_{side}", (f.side, f.shoulder + 0.4, 0), 0.6, 5, (3.2, 6, 0.8), pink, 74)
        s.box(f"fore_{side}", (f.side - 1.9, f.elbow - 3, -1.9), (3.8, 1.4, 3.8), leaf)
        s.box(f"fore_{side}", (f.side + 1, f.hand + 2, -0.5), (3, 1, 2), leaf, turn=(0, 0, 30))
        for finger in (-1, 0.4):
            s.box(f"fore_{side}", (f.side + finger, f.hand - 2.6, -0.5), (0.8, 3, 1), stem)
    s.draw("head", f.face, "front", ["DD"], {"D": "#8f5a5a"}, at=(2.8, 5.8), glow=0)
    s.box("head", (-3.8, f.chin - 7, -4.6), (7.6, 14, 1.2), plain("#6ba84a").torn(0.4))
    s.box("head", (-4.2, f.top - 1, -4.2), (8.4, 1.8, 8.4), leaf)
    s.box("chest", (-1.6, f.neck - 6, 2.6), (3.2, 3.2, 1.2), crystal("#fff0a8"), turn=(0, 0, 45), glow=12)
    # A dress from hanging petals, two layers.
    dry = plain("#5f5a30").trim("#8a8246", "lr").torn(0.15)
    for name, outer, inner, belt_, states in (("skirt", deep, pink, leaf, ["bud", "blossom"]), ("dry", brown, plain("#94703f").trim("#bd9a63", "tlr"), dry, ["wither"])):
        s.bone(name, (0, f.hip + 2, 0), "body", block="pink_wool" if name == "skirt" else "brown_wool", states=states)
        s.box(name, (-3.4, 0, -3.4), (6.8, f.hip + 2, 6.8), stem)
        petals(s, name, (0, f.hip + 3, 0), 3.4, 8, (6.6, 21, 1), outer, 158, 0.5)
        petals(s, name, (0, f.hip + 3.4, 0), 3.6, 8, (5.6, 14, 1), inner, 146)
        petals(s, name, (0, f.hip + 3.6, 0), 3, 6, (4, 7, 0.8), belt_, 126, 0.25)
    for number in range(6):
        around = math.radians(60 * number + 15)
        s.box("body", (math.sin(around) * 5 - 1, -0.2, math.cos(around) * 5 - 1), (2, 5, 2), stem, turn=(math.cos(around) * -34, 0, math.sin(around) * 34))
    y = f.top + 0.4
    s.bone("bud", (0, y, 0), "head", states=["bud"])
    petals(s, "bud", (0, y, 0), 4.2, 6, (5, 9, 1), leaf, -6)
    petals(s, "bud", (0, y, 0), 3.2, 6, (4.4, 12, 1), pink, -8, 0.5)
    s.bone("blossom", (0, y, 0), "head", zoom=1.2, states=["blossom"], light=12)
    petals(s, "blossom", (0, y, 0), 3, 8, (6.4, 16, 1), deep, 62)
    petals(s, "blossom", (0, y + 0.6, 0), 2.6, 8, (5.4, 12, 1), pink, 40, 0.5)
    petals(s, "blossom", (0, y + 1, 0), 2, 6, (3.6, 7, 0.8), plain("#ffe3ee"), 18)
    s.box("blossom", (-2.4, y, -2.4), (4.8, 5, 4.8), crystal("#ffd84f"), glow=13)
    s.bone("wither", (0, y, 0), "head", zoom=1.2, states=["wither"])
    petals(s, "wither", (0, y, 0), 3, 8, (6, 15, 1), brown, 112)
    petals(s, "wither", (0, y + 0.6, 0), 2.6, 7, (4, 9, 1), brown, 70, 0.5)
    s.box("wither", (-2.4, y, -2.4), (4.8, 4, 4.8), stone("#4a3322").cracks("#c2e04f", 3))
    s.bone("thorns", (0, 6, 0), "body", zoom=1.4, states=["wither"])
    petals(s, "thorns", (0, 0, 0), 11, 9, (2.2, 17, 2.2), bark("#4a3a26"), 26)
    petals(s, "thorns", (0, 0, 0), 15, 9, (1.8, 10, 1.8), bark("#5f4a2f"), 44, 0.5)
    moves(s, f, reach=-140)
    for move in s.moves.values():
        if "skirt" in move["tracks"]:
            move["tracks"]["dry"] = move["tracks"]["skirt"]
