"""Skeletons, weapons and moves that many bosses share. The looks themselves are in looks.py."""

import math
from types import SimpleNamespace

NONE = {"rotation": (0, 0, 0)}


def turned(x=0, y=0, z=0, **more):
    return {"rotation": (x, y, z), **more}


# --- Bodies ---

def human(s, *, legs=18, torso=15, head=9, wide=11, deep=6, arm=4, leg=5, neck=1, long=None, shoulder=1.5, chest, belly=None, sleeve=None, glove=None, thigh=None, boot=None, face=None,
          blocks=("stone", "stone", "stone", "stone"), rest=((4, 0, 6), (-18, 0, 0)), stoop=0, robe=False):
    """Hips, chest, head, and arms and legs with elbows and knees. blocks: chest, head, arms and legs without the resource pack.

    Returns where everything is, so that armor can be put onto it.
    """
    belly, sleeve = belly or chest, sleeve or chest
    glove, thigh = glove or sleeve, thigh or belly
    boot, face = boot or thigh, face or glove
    long = long or (torso + legs * 0.32)
    low = torso * 0.4
    f = SimpleNamespace(hip=legs, waist=legs + low, neck=legs + torso, chin=legs + torso + neck, top=legs + torso + neck + head, wide=wide, deep=deep, arm=arm, leg=leg, head=head,
                        shoulder=legs + torso - shoulder, side=wide / 2 + arm / 2, elbow=legs + torso - shoulder - long / 2, hand=legs + torso - shoulder - long, knee=legs / 2, robe=robe)
    s.bone("body", (0, legs, 0), block=blocks[0])
    f.belly = s.box("body", (-wide / 2 + 0.75, legs, -deep / 2 + 0.4), (wide - 1.5, low + 0.5, deep - 0.8), belly)
    s.bone("chest", (0, legs + low, 0), "body", (stoop, 0, 0), block=blocks[0])
    f.chest = s.box("chest", (-wide / 2, legs + low, -deep / 2), (wide, torso - low, deep), chest)
    s.bone("head", (0, legs + torso, 0), "chest", (-stoop, 0, 0), block=blocks[1])
    if neck:
        s.box("head", (-head * 0.25, legs + torso - 0.5, -head * 0.25), (head * 0.5, neck + 1, head * 0.5), face)
    f.face = s.box("head", (-head / 2, f.chin, -head / 2), (head, head, head), face)
    for side in s.both():
        s.bone(f"arm_{side}", (f.side, f.shoulder, 0), "chest", rest[0], block=blocks[2])
        f.upper = s.box(f"arm_{side}", (f.side - arm / 2, f.elbow, -arm / 2), (arm, long / 2 + shoulder, arm), sleeve)
        s.bone(f"fore_{side}", (f.side, f.elbow, 0), f"arm_{side}", rest[1], block=blocks[2])
        f.fore = s.box(f"fore_{side}", (f.side - arm / 2 + 0.2, f.hand, -arm / 2 + 0.2), (arm - 0.4, long / 2, arm - 0.4), glove)
        if not robe:
            x = leg / 2 + 0.25
            s.bone(f"leg_{side}", (x, legs, 0), "body", block=blocks[3])
            f.thigh = s.box(f"leg_{side}", (x - leg / 2, f.knee, -leg / 2), (leg, legs / 2, leg), thigh)
            s.bone(f"shin_{side}", (x, f.knee, 0), f"leg_{side}", block=blocks[3])
            f.shin = s.box(f"shin_{side}", (x - leg / 2 + 0.2, 0, -leg / 2 + 0.2), (leg - 0.4, legs / 2, leg - 0.4), boot)
            s.box(f"shin_{side}", (x - leg / 2, 0, -leg / 2), (leg, 2.2, leg + 1.8), boot)
            f.foot = x
    return f


def skirt(s, f, skin, flare=5, steps=3, down=0.0, front=None, block="black_wool", torn=None, states=None, name="skirt"):
    """A long robe that hides the legs."""
    s.bone(name, (0, f.hip + 1, 0), "body", block=block, states=states)
    high = (f.hip + 1 - down) / steps
    boxes = []
    for step in range(steps):
        wide = f.wide + flare * (step + 0.3) / steps * 2 - 1
        deep = f.deep + flare * (step + 0.3) / steps * 1.7
        top = f.hip + 1 - high * step
        last = step == steps - 1
        boxes.append(s.box(name, (-wide / 2, top - high - (0 if last else 0.4), -deep / 2), (wide, high + 0.4, deep), (torn if last and torn else skin), without=("top",) if step else ()))
    # As wide as in the middle, for those who see one block instead of the whole robe.
    wide, deep = f.wide + flare - 1, f.deep + flare * 0.85
    s.bones[name].more["plain"] = (-wide / 2, down, -deep / 2), (wide, f.hip + 1 - down, deep)
    if front:
        wide = f.wide * 0.42
        s.box(name, (-wide / 2, down + 1, f.deep / 2 + flare * 0.72), (wide, f.hip - down - 1, 0.6), front, turn=(-flare * 1.5, 0, 0), origin=(0, f.hip + 1, f.deep / 2 + 0.3))
    return boxes


def cape(s, f, skin, long=None, wide=None, lean=6, block="red_wool", gap=0.6, parts=2):
    """Hangs from the shoulders, in two parts so that it can swing."""
    long = long or f.neck - 3
    wide = wide or f.wide + 1
    above, top, back = "chest", f.neck - 0.5, -f.deep / 2 - gap
    for number in range(1, parts + 1):
        name = f"cape_{number}"
        s.bone(name, (0, top, back), above, (lean if number == 1 else lean * 0.5, 0, 0), block=block)
        s.box(name, (-wide / 2 - (number - 1) * 0.6, top - long / parts, back - 0.7), (wide + (number - 1) * 1.2, long / parts + 0.3, 0.8), skin[number - 1] if isinstance(skin, (list, tuple)) else skin)
        above, top = name, top - long / parts


def beast(s, *, body=(12, 11, 20), legs=9, leg=4, neck=(7, 7, 6), head=(8, 7, 9), rise=2, skin, limb=None, hoof=None, face=None, blocks=("stone", "stone", "stone"), tail=None):
    """Four legs with knees. The body is given as width, height and length."""
    limb, face = limb or skin, face or skin
    hoof = hoof or limb
    wide, high, length = body
    f = SimpleNamespace(wide=wide, high=high, length=length, belly=legs, back=legs + high, front=length / 2, neck=legs + high * 0.62 + rise, legs=legs, leg=leg, head=head)
    s.bone("body", (0, legs + high * 0.4, 0), block=blocks[0])
    f.body = s.box("body", (-wide / 2, legs, -length / 2), (wide, high, length), skin)
    s.bone("neck", (0, f.neck, length / 2 - 1), "body", (0, 0, 0), block=None)
    s.box("neck", (-neck[0] / 2, f.neck - neck[1] / 2, length / 2 - 2), (neck[0], neck[1], neck[2] + 2), skin)
    f.snout = length / 2 + neck[2]
    s.bone("head", (0, f.neck, f.snout), "neck", block=blocks[1])
    f.face = s.box("head", (-head[0] / 2, f.neck - head[1] / 2, f.snout - 1), head, face)
    f.nose = f.snout - 1 + head[2]
    for place, z in (("front", length / 2 - leg / 2 - 1), ("back", -length / 2 + leg / 2 + 1)):
        for side in s.both():
            x = wide / 2 - leg / 2 + 0.4
            s.bone(f"{place}_{side}", (x, legs + 2, z), "body", block=blocks[2])
            s.box(f"{place}_{side}", (x - leg / 2 - 0.5, legs * 0.5, z - leg / 2 - 0.5), (leg + 1, legs * 0.5 + 4, leg + 1), limb)
            s.bone(f"{place}_shin_{side}", (x, legs * 0.5 + 0.5, z), f"{place}_{side}", block=blocks[2])
            s.box(f"{place}_shin_{side}", (x - leg / 2, 0, z - leg / 2), (leg, legs * 0.5 + 0.5, leg), hoof)
            s.box(f"{place}_shin_{side}", (x - leg / 2 - 0.4, 0, z - leg / 2 - 0.2), (leg + 0.8, 1.8, leg + 1.4), hoof)
    if tail:
        many, thick, piece = tail
        above, z, y = "body", -length / 2, legs + high * 0.75
        for number in range(1, many + 1):
            s.bone(f"tail_{number}", (0, y, z), above, (18 if number == 1 else 8, 0, 0), block=blocks[2])
            s.box(f"tail_{number}", (-thick / 2, y - thick / 2, z - piece), (thick, thick, piece + 0.5), skin)
            above, z, thick = f"tail_{number}", z - piece, max(1.2, thick * 0.78)
    return f


def ball(s, bone, middle, radius, skin, layers=3, glow=0, squash=1.0):
    """A sphere from boxes that go through each other."""
    x, y, z = middle
    for layer in range(layers):
        # Each box touches the sphere with its edges.
        part = (layer + 0.5) / layers * math.pi / 2
        a, b = radius * math.cos(part), radius * math.sin(part)
        a, b = max(a, 0.8), max(b, 0.8)
        for size in {(a, a * 0.74, b), (a * 0.74, a, b), (a, b, a * 0.74), (a * 0.74, b, a), (b, a, a * 0.74), (b, a * 0.74, a)} if layer == layers // 2 else {(a, b * 0.72, b * 0.72), (b * 0.72, a, b * 0.72), (b * 0.72, b * 0.72, a)}:
            w, h, d = size[0], size[1] * squash, size[2]
            s.box(bone, (x - w, y - h, z - d), (2 * w, 2 * h, 2 * d), skin, glow=glow)


def petals(s, bone, middle, base, many, size, skin, open=30, first=0.0, glow=0):
    """Leaves around a middle that all begin at the same height. size: width, length, thickness. open: 0 stands upright, 90 lies flat, more hangs down."""
    wide, long, thick = size
    turn = math.radians(open)
    x, y, z = middle
    s.ring(bone, (x, y + math.cos(turn) * long / 2, z), base + math.sin(turn) * long / 2, many, size, skin, lean=(open, 0, 0), first=first, glow=glow)


# --- Weapons. They point upward from the hand ---

def hold(s, f, side="right", turn=(78, 0, 0), zoom=1.5, name="weapon", block=None):
    sign = 1 if side == "left" else -1
    at = (sign * f.side, f.hand + 1.2, 0)
    s.bone(name, at, f"fore_{side}", turn, zoom=zoom, block=block)
    return name, at


def shaft(s, bone, at, low, high, skin, thick=1.2):
    s.box(bone, (at[0] - thick / 2, at[1] + low, at[2] - thick / 2), (thick, high - low, thick), skin)


def sword(s, held, long, wide, blade, gold, grip, thick=1.0, glow=0, guard=2.6, edge=None):
    bone, (x, y, z) = held
    shaft(s, bone, (x, y, z), -3, 3, grip)
    s.box(bone, (x - 1, y - 4.5, z - 1), (2, 2, 2), gold)
    s.box(bone, (x - thick, y + 3, z - wide * guard / 2), (2 * thick, 1.8, wide * guard), gold)
    s.box(bone, (x - thick / 2, y + 4.8, z - wide / 2), (thick, long, wide), blade, glow=glow)
    if edge:
        s.box(bone, (x - thick * 0.3, y + 4.8, z - wide / 2 - 0.8), (thick * 0.6, long - 1, wide + 1.6), edge, glow=glow)
    s.box(bone, (x - thick / 2 + 0.05, y + 4.8 + long - wide * 0.36, z - wide * 0.354), (thick - 0.1, wide * 0.707, wide * 0.707), blade, turn=(45, 0, 0), glow=glow)


def hammer(s, held, long, head, metal, wood, trim=None, glow=None):
    """head: thick, high, wide"""
    bone, (x, y, z) = held
    shaft(s, bone, (x, y, z), -5, long, wood, 1.4)
    a, b, c = head
    s.box(bone, (x - a / 2, y + long - b * 0.3, z - c / 2), (a, b, c), metal)
    if trim:
        for sign in (-1, 1):
            s.box(bone, (x - a / 2 - 0.5, y + long - b * 0.3 - 0.5, z + sign * (c / 2 - 1) - 0.9), (a + 1, b + 1, 1.8), trim)
    if glow:
        s.box(bone, (x - a / 2 - 0.15, y + long + b * 0.1, z - c * 0.2), (a + 0.3, b * 0.25, c * 0.4), glow, glow=15)


def axe(s, held, long, blade, metal, wood, double=False, trim=None):
    bone, (x, y, z) = held
    shaft(s, bone, (x, y, z), -5, long, wood, 1.4)
    for sign in (1, -1) if double else (1,):
        s.box(bone, (x - 0.7, y + long - blade * 0.62, z + (0.5 if sign > 0 else -blade * 0.55 - 0.5)), (1.4, blade * 0.55, blade * 0.55), metal)
        near = z + sign * blade * 0.55
        s.box(bone, (x - 0.5, y + long - blade * 0.85, near if sign > 0 else near - blade * 0.35), (1, blade, blade * 0.35), metal)
    s.box(bone, (x - 1.1, y + long - blade * 0.6, z - 1.1), (2.2, blade * 0.5, 2.2), trim or metal)


def spear(s, held, long, tip, wood, points=1, glow=0, down=-9, trim=None):
    bone, (x, y, z) = held
    shaft(s, bone, (x, y, z), down, long, wood, 1.2)
    if points == 1:
        s.box(bone, (x - 0.5, y + long, z - 1.4), (1, 6, 2.8), tip, glow=glow)
        s.box(bone, (x - 0.45, y + long + 5, z - 1), (0.9, 2, 2), tip, turn=(45, 0, 0), glow=glow)
        s.box(bone, (x - 1, y + long - 1, z - 2), (2, 1.6, 4), trim or tip)
    else:
        s.box(bone, (x - 0.8, y + long - 1, z - 4), (1.6, 1.8, 8), trim or tip)
        for z2, high in ((-3.6, 6), (0, 9), (3.6, 6)):
            s.box(bone, (x - 0.5, y + long + 0.5, z + z2 - 0.6), (1, high, 1.2), tip, glow=glow)
            s.box(bone, (x - 0.4, y + long + high - 1.4, z + z2 - 1), (0.8, 2, 2), tip, turn=(45, 0, 0), glow=glow)


def bow(s, held, long, wood, string, trim=None):
    bone, (x, y, z) = held
    s.box(bone, (x - 0.8, y - 2.5, z - 0.8), (1.6, 5, 1.6), trim or wood)
    for sign in (1, -1):
        s.box(bone, (x - 0.6, y + (1.5 if sign > 0 else -1.5 - long * 0.55), z - 0.7), (1.2, long * 0.55, 1.4), wood, turn=(-22 * sign, 0, 0), origin=(x, y + 1.5 * sign, z))
        s.box(bone, (x - 0.5, y + (long * 0.46 if sign > 0 else -long * 0.46 - long * 0.35), z - long * 0.24 - 0.6), (1, long * 0.35, 1.2), wood, turn=(-48 * sign, 0, 0), origin=(x, y + long * 0.48 * sign, z - long * 0.2))
    s.box(bone, (x - 0.15, y - long * 0.7, z - long * 0.45), (0.3, long * 1.4, 0.3), string, glow=8)


def shield(s, f, face, rim, wide=10, high=14, side="left", block="iron_block", zoom=1.0, turn=(18, 0, 0)):
    """On the forearm, with its front to the outside. Returns the bone and the plate, for a picture on it."""
    sign = 1 if side == "left" else -1
    x, y = sign * (f.side + f.arm / 2 + 0.6), (f.elbow + f.hand) / 2
    s.bone("shield", (x, y, 0), f"fore_{side}", turn, zoom=zoom, block=block)
    front = s.box("shield", (x - 0.6, y - high / 2, -wide / 2), (1.2, high, wide), face)
    for a, b in ((-high / 2 - 0.4, 1.4), (high / 2 - 1, 1.4)):
        s.box("shield", (x - 0.9, y + a, -wide / 2 - 0.4), (1.8, b, wide + 0.8), rim)
    for c in (-wide / 2 - 0.4, wide / 2 - 1):
        s.box("shield", (x - 0.9, y - high / 2, c), (1.8, high, 1.4), rim)
    return "shield", front


# --- Armor ---

def archer(s, f, heavy=1.0):
    """Changes the attack: the left hand holds the bow, the right one draws it."""
    ticks = max(4, round(22 * heavy / 2) * 2)
    rest = sum(s.bones[name].turn[0] for name in ("arm_left", "fore_left", "weapon"))
    aim = turned(-rest + 86)
    hold_on, loose = ticks // 3, ticks // 3 + 2
    tracks = {"body": [(0, turned(0, -46)), (hold_on, turned(0, -50)), (ticks, NONE)], "chest": [(0, NONE), (hold_on, turned(-4)), (ticks, NONE)], "head": [(0, turned(0, 42)), (hold_on, turned(2, 46)), (ticks, NONE)],
              "arm_left": [(0, turned(-84, 40, 0)), (hold_on, turned(-88, 44, 0)), (loose, turned(-86, 44, 0)), (ticks, NONE)], "fore_left": [(0, turned(10)), (hold_on, turned(14)), (loose, turned(10)), (ticks, NONE)],
              "weapon": [(0, aim), (hold_on, aim), (ticks, NONE)],
              "arm_right": [(0, turned(-74, 30, 0)), (hold_on, turned(-66, -30, -30)), (loose, turned(-50, -50, -44)), (ticks, NONE)], "fore_right": [(0, turned(-20)), (hold_on, turned(-84)), (loose, turned(-60)), (ticks, NONE)],
              "leg_left": [(0, turned(-14)), (hold_on, turned(-18)), (ticks, NONE)], "leg_right": [(0, turned(14)), (hold_on, turned(18)), (ticks, NONE)]}
    s.move("attack", ticks, tracks)


def pauldrons(s, f, skin, size=(6, 4, 7), trim=None, tilt=-12, spike=None):
    for side in s.both():
        w, h, d = size
        x, y = f.side - w * 0.42, f.shoulder - h * 0.2
        s.box(f"arm_{side}", (x, y, -d / 2), size, skin, turn=(0, 0, tilt))
        if trim:
            s.box(f"arm_{side}", (x - 0.3, y - 0.8, -d / 2 - 0.3), (w + 0.6, 1.4, d + 0.6), trim, turn=(0, 0, tilt), origin=(x + w / 2, y + h / 2, 0))
        if spike:
            s.box(f"arm_{side}", (f.side + w * 0.1, y + h * 0.6, -0.9), (1.8, h * 1.1, 1.8), spike, turn=(0, 0, tilt * 2.4))


def belt(s, f, skin, buckle=None):
    s.box("body", (-f.wide / 2 + 0.3, f.hip + 0.6, -f.deep / 2), (f.wide - 0.6, 2, f.deep), skin)
    if buckle:
        s.box("body", (-1.5, f.hip + 0.2, f.deep / 2 - 0.3), (3, 2.8, 0.9), buckle)


def tassets(s, f, skin, high=6, trim=None):
    """Plates that hang from the belt over the upper legs."""
    for side in s.both():
        s.box(f"leg_{side}", (f.foot - f.leg / 2 - 0.5, f.hip - high + 1, -f.leg / 2 - 0.6), (f.leg + 1, high, f.leg + 1.2), skin)
        if trim:
            s.box(f"leg_{side}", (f.foot - f.leg / 2 - 0.7, f.hip - high + 0.6, -f.leg / 2 - 0.8), (f.leg + 1.4, 1, f.leg + 1.6), trim)


def greaves(s, f, skin, trim=None):
    for side in s.both():
        s.box(f"shin_{side}", (f.foot - f.leg / 2 - 0.2, 1.5, -f.leg / 2 - 0.2), (f.leg + 0.4, f.knee - 2, f.leg + 0.4), skin)
        s.box(f"shin_{side}", (f.foot - f.leg / 2 - 0.5, f.knee - 1.6, f.leg / 2 - 0.8), (f.leg + 1, 3.2, 1.8), trim or skin)


def bracers(s, f, skin, trim=None):
    for side in s.both():
        high = (f.elbow - f.hand) * 0.6
        s.box(f"fore_{side}", (f.side - f.arm / 2 - 0.4, f.hand + 2.4, -f.arm / 2 - 0.4), (f.arm + 0.8, high, f.arm + 0.8), skin)
        if trim:
            s.box(f"fore_{side}", (f.side - f.arm / 2 - 0.7, f.hand + 2.2 + high - 0.6, -f.arm / 2 - 0.7), (f.arm + 1.4, 1.2, f.arm + 1.4), trim)


def helmet(s, f, skin, brow=0.55, trim=None, grow=0.7):
    """Covers the head from above down to the brow, and its sides and back further down."""
    h, g = f.head, grow
    s.box("head", (-h / 2 - g, f.top - h * (1 - brow), -h / 2 - g), (h + 2 * g, h * (1 - brow) + g, h + 2 * g), skin)
    for side in s.both():
        s.box("head", (h / 2 - 0.1, f.chin + h * 0.08, -h / 2 - g), (g + 0.1, h * brow, h * 0.86), skin)
    s.box("head", (-h / 2 - g, f.chin, -h / 2 - g), (h + 2 * g, h * brow + 0.2, g + 0.1), skin)
    if trim:
        s.box("head", (-h / 2 - g - 0.3, f.top - h * (1 - brow) - 0.2, -h / 2 - g - 0.3), (h + 2 * g + 0.6, 1.2, h + 2 * g + 0.6), trim)


def crown(s, f, gold, gem=None, points=8, high=4, bone="head", y=None, radius=None, glow=0, lean=-10, states=None):
    y = f.top if y is None else y
    radius = radius or f.head * 0.56
    if bone != "head":
        s.bone(bone, (0, y, 0), "head", states=states)
    r = radius
    for x, z, w, d in ((-r, r - 0.9, 2 * r, 1.2), (-r, -r - 0.3, 2 * r, 1.2), (r - 0.9, -r, 1.2, 2 * r), (-r - 0.3, -r, 1.2, 2 * r)):
        s.box(bone, (x, y - 0.4, z), (w, 1.8, d), gold, glow=glow)
    s.ring(bone, (0, y + 1.2 + high / 2, 0), r * 1.08, points, (1.3, high, 0.9), gold, lean=(-lean, 0, 0), sink=high * 0.28, glow=glow)
    if gem:
        s.ring(bone, (0, y + 0.6, 0), r + 0.5, 4, (1.6, 1.6, 0.8), gem, lean=(0, 0, 45), glow=12)


def burst(s, f, color, states, many=2.5, grow=0.25):
    """Glowing cracks on the chest and the belly that only appear in some phases."""
    from .sculpt import veins
    s.bone("cracks", (0, f.waist, 0), "chest", states=states, light=15)
    for box in (f.chest, f.belly):
        s.box("cracks", box.low - grow, box.size + 2 * grow, veins(color, many), glow=15, without=("top", "bottom"))


# --- Moves ---

def sway(length, *steps):
    """steps: values at equal times; ends where it began"""
    return [(round(length * number / len(steps)), change) for number, change in enumerate(steps)] + [(length, steps[0])]


def moves(s, f, heavy=1.0, hover=0.0, reach=-150, two=False, thrust=False):
    """Everything that a figure with arms does. heavy: how slow it is. hover: it floats, by so many pixels. two: it strikes with both hands. thrust: it stabs."""
    time = lambda ticks: max(4, round(ticks * heavy / 2) * 2)
    rest = sum(s.bones[name].turn[0] for name in ("arm_right", "fore_right", "weapon")) if "weapon" in s.bones else 0

    def weapon(tilt, *others):
        """The turn that makes the weapon point where it should, although the arm moves. tilt: 0 is up, 90 is forward."""
        return turned(tilt - rest - sum(others))
    idle = time(64)
    s.move("idle", idle, {
        "body": sway(idle, {"position": (0, 0, 0)}, {"position": (0, hover, 0)}, {"position": (0, 0, 0)}, {"position": (0, -hover, 0)}) if hover else sway(idle, {"position": (0, 0, 0)}, {"position": (0, -0.35, 0)}),
        "chest": sway(idle, turned(0), turned(1.6), turned(0), turned(-0.6)),
        "head": sway(idle, turned(0), turned(-1, 6), turned(1), turned(-1, -6)),
        "arm_left": sway(idle, turned(0), turned(-2, 0, 3)), "arm_right": sway(idle, turned(0), turned(2, 0, -3)),
        "fore_left": sway(idle, turned(0), turned(-5)), "fore_right": sway(idle, turned(0), turned(-4)),
        "leg_left": sway(idle, turned(0), turned(-1.2)), "leg_right": sway(idle, turned(0), turned(-1.2)), "shin_left": sway(idle, turned(0), turned(2.4)), "shin_right": sway(idle, turned(0), turned(2.4)),
        "skirt": sway(idle, turned(0), turned(1.5, 0, 1.5), turned(0), turned(-1.5, 0, -1.5)),
        "cape_1": sway(idle, turned(0), turned(4)), "cape_2": sway(idle, turned(0), turned(5), turned(2), turned(7)),
    }, loop=True)
    walk = time(26)
    swing = 30 if not f.robe else 0
    s.move("walk", walk, {
        "body": sway(walk, turned(5 if not hover else 9, position=(0, 0, 0)), turned(5 if not hover else 9, position=(0, 0.8, 0)), turned(5 if not hover else 9, position=(0, 0, 0)), turned(5 if not hover else 9, position=(0, 0.8, 0))),
        "chest": sway(walk, turned(0, 7), turned(0), turned(0, -7), turned(0)), "head": sway(walk, turned(-4, -6), turned(-4), turned(-4, 6), turned(-4)),
        "leg_left": sway(walk, turned(-swing), turned(0), turned(swing), turned(0)), "leg_right": sway(walk, turned(swing), turned(0), turned(-swing), turned(0)),
        "shin_left": sway(walk, turned(8), turned(4), turned(26), turned(46)), "shin_right": sway(walk, turned(26), turned(46), turned(8), turned(4)),
        "arm_left": sway(walk, turned(24), turned(0), turned(-24), turned(0)), "arm_right": sway(walk, turned(-18), turned(0), turned(18), turned(0)),
        "fore_left": sway(walk, turned(-6), turned(-14), turned(-26), turned(-14)), "fore_right": sway(walk, turned(-16), turned(-10), turned(-4), turned(-10)),
        "skirt": sway(walk, turned(14, 0, 4), turned(10), turned(14, 0, -4), turned(10)),
        "cape_1": sway(walk, turned(22), turned(27), turned(22), turned(27)), "cape_2": sway(walk, turned(14), turned(22), turned(10), turned(18)),
    }, loop=True)
    strike = time(18)
    hit = max(2, strike // 4)
    other = {"arm_left": [(0, turned(reach, 0, -14)), (hit, turned(-42, 0, -14)), (strike, NONE)], "fore_left": [(0, turned(-30)), (hit, turned(8)), (strike, NONE)]} if two else \
        {"arm_left": [(0, turned(20, 0, 18)), (hit, turned(34, 0, 14)), (strike, NONE)]}
    arm, fore, held = [(0, turned(reach, 0, 12)), (hit, turned(-34, 0, 14)), (strike, NONE)], [(0, turned(-34)), (hit, turned(10)), (strike, NONE)], {}
    if thrust:
        arm, fore = [(0, turned(46, 0, 10)), (hit, turned(-66, 0, 8)), (strike, NONE)], [(0, turned(-56)), (hit, turned(22)), (strike, NONE)]
        held = {"weapon": [(0, weapon(86, 46, -56, -10)), (hit, weapon(94, -66, 22, 20)), (strike, NONE)]}
    elif abs(rest) < 40:
        held = {"weapon": [(0, weapon(-24, reach, -34, -10)), (hit, weapon(76, -34, 10, 20)), (strike, NONE)]}
    s.move("attack", strike, {
        **held, "body": [(0, NONE), (hit, turned(8, position=(0, -1, 1.5))), (strike, NONE)], "chest": [(0, turned(-10, -26)), (hit, turned(20, 24)), (strike, NONE)], "head": [(0, turned(0, 20)), (hit, turned(-14, -18)), (strike, NONE)],
        "arm_right": arm, "fore_right": fore, **other,
        "leg_left": [(0, turned(-14)), (hit, turned(-26)), (strike, NONE)], "leg_right": [(0, turned(10)), (hit, turned(24)), (strike, NONE)], "shin_left": [(0, turned(10)), (hit, turned(24)), (strike, NONE)],
        "skirt": [(0, turned(-6)), (hit, turned(12)), (strike, NONE)], "cape_1": [(0, turned(6)), (hit, turned(34)), (strike, NONE)],
    })
    cast = time(26)
    up = cast * 3 // 4
    s.move("cast", cast, {
        "weapon": [(0, NONE), (up, weapon(2, reach, -12, -12)), (cast, weapon(-2, reach - 6, -12, -14))],
        "body": [(0, NONE), (up, {"position": (0, hover + 1.2 if hover else 0, 0)}), (cast, {"position": (0, hover + 1.2 if hover else 0, 0)})], "chest": [(0, NONE), (up, turned(-12)), (cast, turned(-14))], "head": [(0, NONE), (up, turned(-10)), (cast, turned(-12))],
        "arm_right": [(0, NONE), (up, turned(reach, 0, 16)), (cast, turned(reach - 6, 0, 18))], "fore_right": [(0, NONE), (up, turned(-12)), (cast, turned(-12))],
        "arm_left": [(0, NONE), (up, turned(reach * (1 if two else 0.55), 0, -16 if two else 26)), (cast, turned(reach * (1 if two else 0.55) - 6, 0, -16 if two else 30))], "fore_left": [(0, NONE), (up, turned(-24)), (cast, turned(-20))],
        "skirt": [(0, NONE), (up, turned(-5)), (cast, turned(-7))], "cape_1": [(0, NONE), (up, turned(16)), (cast, turned(20))],
    })
    s.move("hurt", 8, {"chest": [(0, NONE), (2, turned(-12, 6)), (8, NONE)], "head": [(0, NONE), (2, turned(-14)), (8, NONE)], "arm_left": [(0, NONE), (2, turned(-14, 0, 14)), (8, NONE)], "arm_right": [(0, NONE), (2, turned(-14, 0, -14)), (8, NONE)]})
    low = 0 if f.robe else f.knee * 0.72
    s.move("phase-transition", 44, {
        "body": [(0, NONE), (10, {"position": (0, -low, 0)}), (28, {"position": (0, -low, 0)}), (36, {"position": (0, hover + 1, 0)}), (44, NONE)],
        "chest": [(0, NONE), (10, turned(30)), (28, turned(34)), (34, turned(-20)), (44, NONE)], "head": [(0, NONE), (10, turned(22)), (28, turned(24)), (34, turned(-22)), (44, NONE)],
        "arm_left": [(0, NONE), (10, turned(-34, 0, 4)), (28, turned(-36, 0, 4)), (34, turned(-60, 0, 70)), (44, NONE)], "arm_right": [(0, NONE), (10, turned(-34, 0, -4)), (28, turned(-36, 0, -4)), (34, turned(-60, 0, -70)), (44, NONE)],
        "leg_left": [(0, NONE), (10, turned(-72)), (28, turned(-72)), (36, NONE), (44, NONE)], "shin_left": [(0, NONE), (10, turned(86)), (28, turned(86)), (36, NONE), (44, NONE)],
        "leg_right": [(0, NONE), (10, turned(8)), (28, turned(8)), (36, NONE), (44, NONE)], "shin_right": [(0, NONE), (10, turned(80)), (28, turned(80)), (36, NONE), (44, NONE)], "cape_1": [(0, NONE), (10, turned(-14)), (28, turned(-16)), (34, turned(40)), (44, NONE)],
    })
    down = f.hip - f.deep * 0.6
    s.move("death", 40, {
        "body": [(0, NONE), (12, {"position": (0, -low, 0)}), (30, turned(84, position=(0, -down, 2))), (40, turned(86, position=(0, -down, 2)))], "chest": [(0, NONE), (12, turned(24)), (30, turned(2)), (40, turned(2))],
        "head": [(0, NONE), (12, turned(26)), (30, turned(-6, 24)), (40, turned(-6, 28))], "arm_left": [(0, NONE), (12, turned(-10, 0, 10)), (30, turned(-150, 0, 30)), (40, turned(-152, 0, 32))], "arm_right": [(0, NONE), (12, turned(-10, 0, -10)), (30, turned(-110, 0, -40)), (40, turned(-112, 0, -42))],
        "leg_left": [(0, NONE), (12, turned(-40)), (30, turned(4)), (40, turned(4))], "shin_left": [(0, NONE), (12, turned(96)), (30, turned(6)), (40, turned(6))], "leg_right": [(0, NONE), (12, turned(-30)), (30, turned(8)), (40, turned(8))], "shin_right": [(0, NONE), (12, turned(90)), (30, turned(10)), (40, turned(10))],
    })


def stalk(s, f, heavy=1.0, rear=22, trunk=()):
    """Everything that a beast on four legs does."""
    time = lambda ticks: max(4, round(ticks * heavy / 2) * 2)
    legs = [f"{place}_{side}" for place in ("front", "back") for side in ("left", "right")]
    shins = [name.replace("_", "_shin_") for name in legs]
    tails = [name for name in s.bones if name.startswith("tail_")]
    idle = time(72)
    s.move("idle", idle, {"body": sway(idle, {"position": (0, 0, 0)}, {"position": (0, -0.5, 0)}), "neck": sway(idle, turned(0), turned(3, 5), turned(1), turned(3, -5)), "head": sway(idle, turned(0), turned(-2, 4), turned(2), turned(-2, -4)),
                          "jaw": sway(idle, turned(0), turned(4)), **{name: sway(idle, turned(0, 5), turned(0, -5)) for name in tails}, **{name: sway(idle, turned(0), turned(5, 4), turned(0), turned(-3, -4)) for name in trunk}}, loop=True)
    walk = time(30)
    first = [turned(-24), turned(0), turned(24), turned(0)]
    second = first[2:] + first[:2]
    bend = [turned(6), turned(4), turned(12), turned(40)]
    s.move("walk", walk, {"body": sway(walk, turned(0, 0, 1.5), turned(0, position=(0, 0.7, 0)), turned(0, 0, -1.5), turned(0, position=(0, 0.7, 0))), "neck": sway(walk, turned(3), turned(-3)), "head": sway(walk, turned(-3), turned(3)),
                          **{leg: sway(walk, *(first if number in (0, 3) else second)) for number, leg in enumerate(legs)}, **{shin: sway(walk, *(bend if number in (0, 3) else bend[2:] + bend[:2])) for number, shin in enumerate(shins)},
                          **{name: sway(walk, turned(0, 8), turned(0, -8)) for name in tails}, **{name: sway(walk, turned(6), turned(-6)) for name in trunk}}, loop=True)
    strike = time(20)
    hit = strike // 4
    s.move("attack", strike, {"body": [(0, turned(-rear * 0.6)), (hit, turned(9, position=(0, -1.5, 3))), (strike, NONE)], "neck": [(0, turned(-24)), (hit, turned(28)), (strike, NONE)], "head": [(0, turned(-14)), (hit, turned(12)), (strike, NONE)],
                              "jaw": [(0, turned(34)), (hit, turned(6)), (strike, NONE)], "front_left": [(0, turned(-46)), (hit, turned(-12)), (strike, NONE)], "front_right": [(0, turned(-46)), (hit, turned(-12)), (strike, NONE)],
                              **{name: [(0, turned(-20)), (hit, turned(14)), (strike, NONE)] for name in trunk}})
    cast = time(28)
    up = cast * 3 // 4
    lift = f.length * 0.17
    s.move("cast", cast, {"body": [(0, NONE), (up, turned(-rear, position=(0, lift, -2))), (cast, turned(-rear - 1, position=(0, lift, -2)))], "neck": [(0, NONE), (up, turned(-22)), (cast, turned(-24))], "head": [(0, NONE), (up, turned(8)), (cast, turned(8))],
                          "jaw": [(0, NONE), (up, turned(36)), (cast, turned(38))], **{f"front_{side}": [(0, NONE), (up, turned(-40)), (cast, turned(-44))] for side in ("left", "right")}, **{f"front_shin_{side}": [(0, NONE), (up, turned(62)), (cast, turned(66))] for side in ("left", "right")},
                          **{f"back_{side}": [(0, NONE), (up, turned(rear)), (cast, turned(rear))] for side in ("left", "right")}, **{name: [(0, NONE), (up, turned(-34)), (cast, turned(-36))] for name in trunk}})
    s.move("hurt", 8, {"neck": [(0, NONE), (3, turned(-8, 14)), (8, NONE)], "head": [(0, NONE), (3, turned(6, 8)), (8, NONE)]})
    s.move("phase-transition", 44, {"body": [(0, NONE), (12, turned(7, position=(0, -f.legs * 0.3, 0))), (28, turned(7, position=(0, -f.legs * 0.3, 0))), (36, turned(-8)), (44, NONE)], "neck": [(0, NONE), (12, turned(26)), (28, turned(28)), (34, turned(-34)), (44, NONE)],
                                    "jaw": [(0, NONE), (28, turned(4)), (34, turned(40)), (44, NONE)], **{name: [(0, NONE), (12, turned(-26)), (28, turned(-26)), (36, NONE), (44, NONE)] for name in legs}, **{name: [(0, NONE), (12, turned(52)), (28, turned(52)), (36, NONE), (44, NONE)] for name in shins}})
    s.move("death", 40, {"body": [(0, NONE), (14, turned(8, position=(0, -f.legs * 0.5, 0))), (30, turned(4, 0, 74, position=(0, -f.legs * 0.55, 0))), (40, turned(4, 0, 78, position=(0, -f.legs * 0.6, 0)))], "neck": [(0, NONE), (14, turned(20)), (30, turned(14, -14)), (40, turned(16, -16))],
                         "jaw": [(0, NONE), (30, turned(22)), (40, turned(24))], **{name: [(0, NONE), (14, turned(-30)), (30, turned(16)), (40, turned(18))] for name in legs}, **{name: [(0, NONE), (14, turned(60)), (30, turned(18)), (40, turned(18))] for name in shins}})


def flaps(s, wings, tips=(), time=24, wide=34, hover=2.0, body="body", head="head", tails=()):
    """Everything that a flying creature does. wings and tips: names without the side."""
    def beat(name, values, sign):
        return [(at, turned(0, 0, value * sign)) for at, value in values]
    sides = (("left", 1), ("right", -1))

    def all_wings(first, second):
        return {**{f"{name}_{side}": beat(name, first, sign) for name in wings for side, sign in sides}, **{f"{name}_{side}": beat(name, second, sign) for name in tips for side, sign in sides}}
    q = time // 4
    idle = [(0, 0), (q, wide), (2 * q, 0), (3 * q, -wide * 0.7), (time, 0)]
    late = [(0, -wide * 0.5), (q, 0), (2 * q, wide * 0.6), (3 * q, 0), (time, -wide * 0.5)]
    s.move("idle", time, {body: sway(time, {"position": (0, -hover, 0)}, {"position": (0, 0, 0)}, {"position": (0, hover, 0)}, {"position": (0, 0, 0)}), **all_wings(idle, late), **{name: sway(time, turned(4), turned(-4)) for name in tails}}, loop=True)
    fast = max(12, time * 2 // 3 // 4 * 4)
    q = fast // 4
    s.move("walk", fast, {body: sway(fast, turned(12, position=(0, -hover, 0)), turned(12), turned(12, position=(0, hover, 0)), turned(12)), head: sway(fast, turned(-10), turned(-8)),
                          **all_wings([(0, 0), (q, wide), (2 * q, 0), (3 * q, -wide), (fast, 0)], [(0, -wide * 0.5), (q, 0), (2 * q, wide * 0.6), (3 * q, 0), (fast, -wide * 0.5)]), **{name: sway(fast, turned(8), turned(-2)) for name in tails}}, loop=True)
    s.move("cast", 24, {body: [(0, NONE), (18, turned(-28, position=(0, 3, -2))), (24, turned(-30, position=(0, 3, -2)))], head: [(0, NONE), (18, turned(18)), (24, turned(18))], **all_wings([(0, 0), (18, wide * 1.5), (24, wide * 1.6)], [(0, 0), (18, wide * 0.4), (24, wide * 0.4)])})
    s.move("attack", 18, {body: [(0, turned(-28)), (5, turned(34, position=(0, -3, 4))), (18, NONE)], head: [(0, turned(16)), (5, turned(-20)), (18, NONE)], **all_wings([(0, wide * 1.5), (5, -wide * 1.1), (18, 0)], [(0, wide * 0.4), (5, -wide * 0.5), (18, 0)])})
    s.move("hurt", 8, {body: [(0, NONE), (3, turned(-10, 0, 12)), (8, NONE)], head: [(0, NONE), (3, turned(-14)), (8, NONE)]})
    s.move("phase-transition", 40, {body: [(0, NONE), (12, turned(20, position=(0, -4, 0))), (24, turned(-24, position=(0, 5, 0))), (40, NONE)], **all_wings([(0, 0), (12, -wide * 1.4), (24, wide * 1.7), (40, 0)], [(0, 0), (12, -wide * 0.8), (24, wide * 0.5), (40, 0)])})
    s.move("death", 40, {body: [(0, NONE), (20, turned(40, 60, 30, position=(0, -5, 0))), (40, turned(70, 140, 40, position=(0, -12, 0)))], **all_wings([(0, 0), (20, wide * 1.6), (40, wide * 1.9)], [(0, 0), (20, wide), (40, wide * 1.2)])})


def drift(s, core="body", hover=2.0, time=60, spins=(), arms=(), strong=1.08):
    """Everything that a thing without arms and legs does. spins: rings that turn."""
    s.move("idle", time, {core: sway(time, {"position": (0, 0, 0)}, {"position": (0, hover, 0)}, {"position": (0, 0, 0)}, {"position": (0, -hover, 0)}),
                          **{name: sway(time, turned(0), turned(5 * (-1) ** number, 0, 5), turned(0), turned(-5, 0, -5 * (-1) ** number)) for number, name in enumerate(arms)}}, loop=True)
    s.move("walk", max(20, time // 2), {core: sway(max(20, time // 2), turned(12, position=(0, 0, 0)), turned(14, position=(0, hover * 0.7, 0))), **{name: sway(max(20, time // 2), turned(20), turned(32)) for name in arms}}, loop=True)
    s.move("cast", 26, {core: [(0, {"scale": 1}), (18, {"scale": 2 - strong, "position": (0, hover, 0)}), (26, {"scale": strong, "position": (0, hover, 0)})], **{name: [(0, NONE), (18, turned(0, 200 * (-1) ** number)), (26, turned(0, 360 * (-1) ** number))] for number, name in enumerate(spins)},
                        **{name: [(0, NONE), (18, turned(-30)), (26, turned(-46))] for name in arms}})
    s.move("attack", 18, {core: [(0, turned(-16)), (4, turned(26, position=(0, 0, 4))), (18, NONE)], **{name: [(0, turned(-40)), (4, turned(38)), (18, NONE)] for name in arms}})
    s.move("hurt", 8, {core: [(0, NONE), (3, turned(-8, 10)), (8, NONE)]})
    s.move("phase-transition", 40, {core: [(0, {"scale": 1}), (12, {"scale": 0.86}), (20, {"scale": 1.16}), (28, {"scale": 0.96}), (40, {"scale": 1})], **{name: [(0, NONE), (40, turned(0, 720 * (-1) ** number))] for number, name in enumerate(spins)}})
    s.move("death", 40, {core: [(0, {"scale": 1}), (10, {"scale": 1.2}), (40, {"scale": 0.05, "position": (0, -6, 0)})]})


def spin(s, *rings, seconds=12):
    """Rings that turn while the boss stands or walks. Works together with what it does otherwise, because every ring counts by itself."""
    for name in ("idle", "walk"):
        move = s.moves[name]
        ticks = int(move["length"][:-1])
        # A whole number of turns, or of a part that looks the same, has to fit into the loop.
        for number, (ring, same) in enumerate(rings):
            steps = max(1, round(ticks / (seconds * 20) * same))
            angle = 360 / same * steps * (-1) ** number
            move["tracks"][ring] = [{"at": f"{round(ticks * part / 4)}t", "rotation": [0, round(angle * part / 4, 3), 0]} for part in range(5)]
