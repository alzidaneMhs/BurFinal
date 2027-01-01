"""Kinds of buildings. Each takes a Build and sizes, and can be combined with others."""

import math

from .architecture import AIR, AROUND, OPPOSITE, STEP


# Furniture.

def furnish(b, kind, x1, z1, x2, z2, y=1):
    """Fills a room, but leaves a way through its middle."""
    wood = b.p["wood"]
    wide, deep = x2 - x1, z2 - z1
    middle_x, middle_z = (x1 + x2) // 2, (z1 + z2) // 2
    if kind == "library":
        for x in range(x1, x2 + 1, 3):
            for z in range(z1, z2 + 1):
                if abs(z - middle_z) > 1 and abs(x - middle_x) > 0:
                    high = 3 if b.pick.random() < 0.8 else 2
                    for up in range(high):
                        b.set(x, y + up, z, "bookshelf" if b.pick.random() < 0.85 else "chiseled_bookshelf[facing=east]")
        b.set(middle_x, y, middle_z, "lectern[facing=south]")
    elif kind == "barracks":
        for z in range(z1, z2 + 1, 3):
            for x, facing in ((x1, "east"), (x2, "west")) if abs(z - middle_z) > 1 else ():
                step = STEP[facing][0]
                b.set(x, y, z, f"red_bed[facing={OPPOSITE[facing]},part=head]")
                b.set(x + step, y, z, f"red_bed[facing={OPPOSITE[facing]},part=foot]")
        b.set(middle_x, y, z1, "crafting_table"), b.set(middle_x + 1, y, z1, f"{wood}_fence")
        b.set(middle_x + 1, y + 1, z1, "lantern")
    elif kind == "store":
        for x in range(x1, x2 + 1):
            for z in (z1, z2):
                if abs(x - middle_x) > 1 and b.pick.random() < 0.7:
                    for up in range(b.pick.randint(1, 3)):
                        b.set(x, y + up, z, b.pick.choice((f"stripped_{wood}_log" if wood not in ("crimson", "warped") else f"stripped_{wood}_stem",
                                                           "hay_block", "composter", f"{wood}_planks")))
    elif kind == "chapel":
        for z in range(z1 + 2, z2 - 1, 2):
            for x in range(x1 + 1, x2):
                if abs(x - middle_x) > 1:
                    b.stair(x, y, z, "south", name=wood)
    elif kind == "dining":
        for x in range(x1 + 1, x2):
            b.set(x, y, middle_z, f"{wood}_slab[type=top]")
            for side, facing in ((-1, "north"), (1, "south")):
                if x % 2:
                    b.stair(x, y, middle_z + side, facing, name=wood)
        for x in range(x1 + 2, x2 - 1, 3):
            b.set(x, y + 1, middle_z, "candle[candles=3,lit=true]")
    elif kind == "lab":
        for x in range(x1, x2 + 1, 2):
            b.set(x, y, z1, b.pick.choice(("brewing_stand", "cauldron", "composter", "bookshelf", "smoker[facing=south]")))
            b.set(x, y, z2, b.pick.choice(("potted_red_mushroom", "potted_brown_mushroom", "cauldron", "bookshelf", "purple_stained_glass")))
        b.box(middle_x, y, middle_z, middle_x, y + 1, middle_z, "tinted_glass")
        b.set(middle_x, y + 2, middle_z, "light")
    elif kind == "forge":
        for x in range(x1, x2 + 1):
            if abs(x - middle_x) > 1:
                b.set(x, y, z1, b.pick.choice(("blast_furnace[facing=south]", "furnace[facing=south]", "smithing_table", "grindstone[face=floor,facing=south]")))
        b.set(middle_x, y, middle_z, "anvil[facing=east]"), b.set(middle_x + 2, y, middle_z, "lava_cauldron")
        b.set(middle_x - 2, y, middle_z, "smithing_table")
    elif kind == "crypt":
        for x in range(x1 + 1, x2, 3):
            for z in (z1 + 1, z2 - 2):
                b.set(x, y, z, "trim"), b.set(x, y, z + 1, "trim")
                b.slab(x, y + 1, z), b.slab(x, y + 1, z + 1)
                if b.pick.random() < 0.35:
                    b.set(x, y + 1, z, "candle[candles=2,lit=true]")
    elif kind == "treasury":
        for x in range(x1, x2 + 1):
            for z in range(z1, z2 + 1):
                if b.pick.random() < 0.22 and (abs(x - middle_x) > 1 or abs(z - middle_z) > 1):
                    b.set(x, y, z, b.pick.choice(("raw_gold_block", "raw_copper_block", "cut_copper", "decorated_pot", "decorated_pot", "gilded_blackstone")))
    elif kind == "garden":
        b.box(x1, y - 1, z1, x2, y - 1, z2, "grass_block")
        b.scatter(x1, z1, x2, z2, y, "short_grass", 0.25)
        for flower in ("allium", "azure_bluet", "pink_tulip", "flowering_azalea"):
            b.scatter(x1, z1, x2, z2, y, flower, 0.06)
    elif kind == "throne":
        for step in range(3):
            b.box(middle_x - 3 + step, y + step, z1, middle_x + 3 - step, y + step, z1 + 3 - step, "floor")
        b.stair(middle_x, y + 3, z1, "north"), b.box(middle_x, y + 4, z1 - 0, middle_x, y + 5, z1 - 0, AIR)
        for side in (-1, 1):
            b.box(middle_x + side, y + 3, z1, middle_x + side, y + 4, z1, "accent")
        for z in range(z1 + 4, z2 + 1):
            b.set(middle_x, y, z, "red_carpet")
            b.set(middle_x - 1, y, z, "red_carpet"), b.set(middle_x + 1, y, z, "red_carpet")
    if min(wide, deep) >= 6 and kind in ("library", "store", "lab"):
        b.scatter(x1, z1, x2, z2, y, "cobweb", 0.01)


# Small buildings.

def house(b, x, z, half_x, half_z, high=4, axis="x", door="south", kind=None, roof="gable", y=0, name=None):
    b.room(x - half_x, z - half_z, x + half_x, z + half_z, y, high, windows=3)
    if roof == "gable":
        b.gable(x - half_x, z - half_z, x + half_x, z + half_z, y + high + 1, axis, name=name)
    elif roof == "flat":
        b.box(x - half_x, y + high + 1, z - half_z, x + half_x, y + high + 1, z + half_z, "floor")
        for px, pz in b.edge(x - half_x, z - half_z, x + half_x, z + half_z):
            b.slab(px, y + high + 2, pz)
    elif roof == "hip":
        b.pyramid_roof(x - half_x, z - half_z, x + half_x, z + half_z, y + high + 1, name=name)
    elif roof == "dome":
        b.box(x - half_x, y + high + 1, z - half_z, x + half_x, y + high + 1, z + half_z, "floor")
        b.dome(x, y + high + 1, z, min(half_x, half_z) - 1)
    dx, dz = STEP[door]
    b.door(x + dx * half_x, y + 1, z + dz * half_z, 1, 2, "x" if dz else "z")
    b.set(x, y + 1, z, AIR)
    if kind:
        furnish(b, kind, x - half_x + 1, z - half_z + 1, x + half_x - 1, z + half_z - 1, y + 1)
    b.set(x, y + high, z, "lamp")


def tent(b, x, z, axis="x", color="white", long=5):
    """Cloth over poles."""
    for along in range(-(long // 2), long // 2 + 1):
        for side in range(-2, 3):
            up = 3 - abs(side)
            at = (x + along, z + side) if axis == "x" else (x + side, z + along)
            b.set(at[0], up, at[1], f"{color}_wool")
            for below in range(1, up):
                b.set(at[0], below, at[1], AIR)
    for end in (-(long // 2), long // 2):
        at = (x + end, z) if axis == "x" else (x, z + end)
        b.box(at[0], 1, at[1], at[0], 2, at[1], f"{b.p['wood']}_fence")
    b.set(x, 1, z, f"{color}_carpet")


def fire(b, x, z, y=0, soul=False):
    b.set(x, y, z, "soul_soil" if soul else "coarse_dirt")
    b.set(x, y + 1, z, "soul_campfire" if soul else "campfire")
    for dx, dz, facing in AROUND:
        if b.pick.random() < 0.7:
            b.set(x + dx * 2, y + 1, z + dz * 2, f"stripped_{b.p['wood']}_{'stem' if b.p['wood'] in ('crimson', 'warped') else 'log'}[axis={'z' if dx else 'x'}]")


def cart(b, x, z, load="hay_block"):
    wood = b.p["wood"]
    b.box(x - 1, 2, z - 2, x + 1, 2, z + 2, f"{wood}_slab")
    for dx in (-2, 2):
        for dz in (-1, 1):
            b.set(x + dx, 1, z + dz, f"{wood}_trapdoor[facing={'west' if dx < 0 else 'east'},open=true]")
    b.set(x, 1, z, f"{wood}_fence")
    for dx, dz in ((0, 0), (1, 1), (-1, -1), (0, 1)):
        b.set(x + dx, 3, z + dz, load)


def plaza(b, radius, role="floor", border="trim", clear=6):
    """A round paved place with free air above it."""
    for up in range(1, clear):
        b.disc(0, 0, radius, up, AIR)
    b.disc(0, 0, radius, 0, role)
    b.ring(0, 0, radius, 0, 0, border)


def path(b, x1, z1, x2, z2, role="floor", wide=1, y=0):
    steps = max(abs(x2 - x1), abs(z2 - z1), 1)
    for step in range(steps + 1):
        x, z = x1 + (x2 - x1) * step / steps, z1 + (z2 - z1) * step / steps
        for dx in range(-wide, wide + 1):
            for dz in range(-wide, wide + 1):
                if b.pick.random() < 0.85:
                    b.set(x + dx, y, z + dz, role)
                for up in range(1, 4):
                    b.fill(x + dx, y + up, z + dz, AIR)


# Fortifications.

def walls(b, half, high, radius=3, tower=6, gate="south", square=True, roof="flat", half_z=None):
    """A curtain wall with a walkway, corner towers and a gatehouse."""
    deep = half_z or half
    b.box(-half, 0, -deep, half, 0, deep, "floor")
    b.box(-half + 1, 1, -deep + 1, half - 1, high + 3, deep - 1, AIR)
    for inner in range(2):
        b.frame(-half + inner, -deep + inner, half - inner, deep - inner, 1, high, "wall")
    b.battlement(b.edge(-half, -deep, half, deep), high + 1)
    for x, z in ((-half, -deep), (-half, deep), (half, -deep), (half, deep)):
        b.tower(x, z, radius, high + tower, square=square, roof=roof, door=None, floor=high)
        inside_x, inside_z = (-1 if x > 0 else 1), (-1 if z > 0 else 1)
        b.door(x + inside_x * radius, 1, z, 1, 3, "z"), b.door(x + inside_x * radius, high + 1, z, 1, 3, "z"), b.door(x, high + 1, z + inside_z * radius, 1, 3, "x")
    dx, dz = STEP[gate]
    side = "x" if dz else "z"
    for shift in (-4, 4):
        x, z = (shift, dz * deep) if dz else (dx * half, shift)
        b.box(x - 1, 0, z - 1, x + 1, high + 3, z + 1, "wall")
        b.set(x, high + 4, z, "light")
    start = (0, dz * deep - (1 if dz > 0 else 0)) if dz else (dx * half - (1 if dx > 0 else 0), 0)
    b.arch(*start, 5, min(high, 6), 1, side, "trim", 2)


def keep(b, x, z, half, high, floors=6, roof="flat", kind="barracks", door="south", y=0):
    """A massive square tower with rooms on every floor."""
    b.tower(x, z, half, high, y=y, floor=floors, square=True, roof=roof, door=door)
    for level in range(y, y + high - 3, floors):
        what = (kind, "store", "dining", "library")[(level - y) // floors % 4]
        corner = half - 1
        if half >= 5:
            furnish(b, what, x - corner, z - corner, x + corner, z - half // 2, level + 1)
    for dx in (-half - 1, half + 1):
        for dz in (-half - 1, half + 1):
            b.box(x + dx, y, z + dz, x + dx, y + high * 2 // 3, z + dz, "trim")


# Sacred buildings.

def cathedral(b, half, long, high, spires=True, aisles=True, windows=4, door="south", y=0, furniture="chapel"):
    """A long nave with columns, lower aisles, pointed windows, a round choir and two spires."""
    front, back = long // 2, -(long // 2)
    side = half + 4 if aisles else half
    if aisles:
        b.room(-side, back + 2, side, front - 2, y, high // 2, windows=windows)
        for x in range(1, 5):
            for z in range(back + 1, front):
                b.stair(-side - 1 + x, y + high // 2 + x, z, "east"), b.stair(side + 1 - x, y + high // 2 + x, z, "west")
                if x > 1:
                    b.box(-side - 1 + x, y + high // 2 + 1, z, -side - 1 + x, y + high // 2 + x - 1, z, AIR)
                    b.box(side + 1 - x, y + high // 2 + 1, z, side + 1 - x, y + high // 2 + x - 1, z, AIR)
    b.room(-half, back, half, front, y, high)
    for z in range(back + 3, front - 1, windows):
        for x in (-half, half):
            if aisles:
                b.box(x, y + 1, z, x, y + high // 2 - 1, z + 1, AIR)
                b.box(x, y + high // 2 + 6, z, x, y + high - 2, z, "glass")
            else:
                b.box(x, y + 3, z, x, y + high - 3, z, "glass")
        for x in (-side - 1, side + 1):
            b.box(x, y, z + 2, x, y + high // 2 - 2, z + 2, "trim")
            b.stair(x, y + high // 2 - 1, z + 2, "east" if x < 0 else "west")
    ridge = b.gable(-half, back, half, front, y + high + 1, "z", steep=2)
    b.cylinder(0, back, half, y, y, "floor")
    for x, z in b.rim(0, back, half):
        if z < back:
            b.box(x, y + 1, z, x, y + high - 2, z, "wall")
            if (x + z) % 3 == 0:
                b.box(x, y + 3, z, x, y + high - 5, z, "glass")
    for x, z in b.circle(0, back, half - 1):
        if z <= back:
            b.box(x, y + 1, z, x, y + high - 2, z, AIR)
            b.set(x, y + high - 1, z, "wall")
    dx, dz = STEP[door]
    rose = min(3, half - 2, max(1, (high - 6) // 2))
    b.disc_wall(0, y + high - rose, front * dz, rose)
    b.arch(0, front * dz, 3, 5, y + 1, "x", "trim")
    if spires:
        for x in (-half - 1, half + 1):
            b.tower(x, front - 1, 3, high + 6, y=y, square=True, roof="cone", door=None, stairs=False, floor=8)
            b.door(x - (3 if x > 0 else -3), y + 1, front - 1, 1, 3, "z")
    if furniture:
        furnish(b, furniture, -half + 1, back + 4, half - 1, front - 3, y + 1)
    for z in range(back + 4, front - 2, 7):
        b.hang(0, y + high + 1, z, 3)
    return ridge


def temple(b, half_x, half_z, high, y=0, gap=3, inner=True, roof="gable", steps=3):
    """A house with columns all around, on a stepped base."""
    for step in range(steps):
        grow = steps - step
        b.box(-half_x - grow, y - steps + 1 + step, -half_z - grow, half_x + grow, y - steps + 1 + step, half_z + grow, "floor")
        for x, z in b.edge(-half_x - grow, -half_z - grow, half_x + grow, half_z + grow):
            facing = "south" if z == -half_z - grow else "north" if z == half_z + grow else "east" if x < 0 else "west"
            b.stair(x, y - steps + 1 + step, z, facing)
    b.box(-half_x, y, -half_z, half_x, y, half_z, "floor")
    b.box(-half_x, y + 1, -half_z, half_x, y + high, half_z, AIR)
    for x in range(-half_x, half_x + 1):
        for z in range(-half_z, half_z + 1):
            outer = x in (-half_x, half_x) or z in (-half_z, half_z)
            if outer and (x + half_x) % gap == 0 and (z + half_z) % gap == 0:
                b.box(x, y + 1, z, x, y + high, z, "pillar")
    b.box(-half_x, y + high + 1, -half_z, half_x, y + high + 1, half_z, "trim")
    if inner:
        b.room(-half_x + 3, -half_z + 3, half_x - 3, half_z - 3, y, high)
        b.arch(0, half_z - 3, 3, min(high - 1, 5), y + 1, "x", "trim")
    if roof == "gable":
        b.gable(-half_x, -half_z, half_x, half_z, y + high + 2, "z" if half_z >= half_x else "x")
    elif roof == "dome":
        b.box(-half_x, y + high + 2, -half_z, half_x, y + high + 2, half_z, "floor")
        b.dome(0, y + high + 2, 0, min(half_x, half_z) - 1)
    elif roof == "flat":
        for x, z in b.edge(-half_x, -half_z, half_x, half_z):
            b.slab(x, y + high + 2, z)
    elif roof == "open":
        b.box(-half_x + 2, y + high + 1, -half_z + 2, half_x - 2, y + high + 1, half_z - 2, AIR)


def stepped(b, half, layers, rise=3, chamber=True, top="temple", stairs=True):
    """A stepped pyramid with stairs on the front and a chamber inside."""
    for layer in range(layers):
        size = half - layer * max(1, (half - 4) // layers)
        b.box(-size, layer * rise, -size, size, layer * rise + rise - 1, size, "wall")
        for x, z in b.edge(-size, -size, size, size):
            b.set(x, layer * rise + rise - 1, z, "trim" if (x + z) % 4 == 0 else "wall")
    high = layers * rise
    summit = half - (layers - 1) * max(1, (half - 4) // layers)
    b.box(-summit, high - 1, -summit, summit, high - 1, summit, "floor")
    if stairs:
        for level in range(high):
            size = half - level // rise * max(1, (half - 4) // layers)
            z = summit + max(half - summit, high) - round(level * max(half - summit, high) / high)
            for x in range(-2, 3):
                b.box(x, 0, z, x, level - 1, z, "wall")
                b.stair(x, level, z, "north")
                for up in range(1, 4):
                    b.set(x, level + up, z, AIR)
            for x in (-3, 3):
                b.box(x, 0, z, x, level, z, "trim")
            del size
    if top == "temple":
        b.room(-summit + 1, -summit + 1, summit - 1, summit - 1, high - 1, 5)
        b.pyramid_roof(-summit + 1, -summit + 1, summit - 1, summit - 1, high + 5)
        for dx, dz, facing in AROUND:
            b.door(dx * (summit - 1), high, dz * (summit - 1), 3, 3, "x" if dz else "z")
    if chamber:
        size = max(3, half // 2 - 1)
        b.room(-size, -size, size, size, 0, min(7, high - 4), ceiling="wall")
        b.box(-1, 1, size, 1, 3, half + high + 3, AIR)
        for z in range(size + 1, half + 1, 4):
            b.set(-2, 2, z, "light")
    return high


def stones(b, radius, number, high, lintels=True, thick=1):
    """A ring of standing stones."""
    places = []
    for index in range(number):
        angle = index * math.tau / number
        places.append((round(math.cos(angle) * radius), round(math.sin(angle) * radius)))
    for index, (x, z) in enumerate(places):
        tall = high + (index * 7 % 3) - 1
        b.box(x, 0, z, x + thick, tall, z + thick, "wall")
        b.set(x, tall, z, "trim")
        if lintels and index % 2 == 0:
            other = places[(index + 1) % number]
            b.line((x, high + 1, z), (other[0], high + 1, other[1]), "trim")


# Places of learning and craft.

def observatory(b, radius, high, y=0, floors=6):
    """A round tower with a dome, a slit in it and a telescope."""
    b.tower(0, 0, radius, high, y=y, floor=floors, roof=None)
    top = y + high
    b.dome(0, top, 0, radius), b.disc(0, 0, radius, top, "floor")
    b.spiral(0, 0, min(2.8, max(1.6, radius - 2.6)), y + 1, top)
    for step in range(radius * 2):
        angle = step / (radius * 2) * math.pi * 0.62
        for x in (-1, 0, 1):
            for thick in (0, 1):
                far = radius + 0.4 - thick
                b.set(x, top + math.sin(angle) * far, math.cos(angle) * far, AIR)
    foot = -min(4, radius - 2)
    b.line((0, top + 3, foot), (0, top + radius * 0.75, radius * 0.5), "waxed_cut_copper", 0.9)
    b.set(0, top + 1, foot, "accent"), b.set(0, top + 2, foot, "accent")
    b.set(0, top + round(radius * 0.75) + 1, round(radius * 0.5) + 1, "tinted_glass")
    return top


def forge(b, half_x, half_z, high, lava=True, chimneys=2):
    """A hall with a channel of lava, furnaces and smoking chimneys."""
    b.room(-half_x, -half_z, half_x, half_z, 0, high, windows=4)
    b.gable(-half_x, -half_z, half_x, half_z, high + 1, "x")
    b.arch(0, half_z, 5, 6, 1, "x", "trim")
    if lava:
        for x in range(-half_x + 2, half_x - 1):
            if abs(x) > 2:
                b.set(x, 0, -2, "lava"), b.set(x, -1, -2, "wall"), b.set(x, 0, -3, "trim"), b.set(x, 0, -1, "trim")
                b.set(x, 1, -2, "iron_bars" if x % 4 == 0 else AIR)
    furnish(b, "forge", -half_x + 2, -half_z + 1, half_x - 2, -half_z + 4)
    for index in range(chimneys):
        x = -half_x + 3 + index * (2 * half_x - 6) // max(1, chimneys - 1) if chimneys > 1 else 0
        b.box(x - 1, 1, -half_z - 1, x + 1, high + 12, -half_z + 1, "wall")
        b.box(x, 2, -half_z, x, high + 12, -half_z, AIR)
        b.set(x, 1, -half_z, "magma_block"), b.set(x, high + 9, -half_z, "campfire")
    for x in range(-half_x + 4, half_x - 3, 6):
        b.hang(x, high + 1, half_z // 2, 2)


def mine(b, long, branches=3, y=0):
    """Tunnels with timber supports and rails."""
    wood = b.p["wood"]
    log = f"{wood}_log"

    def tunnel(x1, z1, x2, z2):
        steps = max(abs(x2 - x1), abs(z2 - z1))
        for step in range(steps + 1):
            x, z = x1 + (x2 - x1) * step // max(1, steps), z1 + (z2 - z1) * step // max(1, steps)
            along_x = z1 == z2
            for side in range(-2, 3):
                px, pz = (x, z + side) if along_x else (x + side, z)
                b.set(px, y, pz, "floor" if b.pick.random() < 0.6 else "gravel")
                for up in range(1, 5):
                    b.set(px, y + up, pz, AIR)
                if step % 6 == 0:
                    b.set(px, y + 4, pz, f"{wood}_planks")
                    if abs(side) == 2:
                        b.box(px, y + 1, pz, px, y + 3, pz, log)
            if step % 6 == 3:
                b.set(x, y + 4, z, "lamp")
            if b.pick.random() < 0.85:
                b.set(x, y + 1, z, f"rail[shape={'east_west' if along_x else 'north_south'}]")
    tunnel(-long, 0, long, 0)
    for index in range(branches):
        x = -long + 6 + index * (2 * long - 12) // max(1, branches - 1)
        far = long * 2 // 3 - index * 3 % 7
        tunnel(x, 3, x, far)
        tunnel(x + 2, -3, x + 2, -far + 2)


def vault(b, radius, y=0, rings=2):
    """A round treasure chamber behind thick walls."""
    b.ball(0, y + radius - 2, 0, radius + 2, "wall")
    b.ball(0, y + radius - 2, 0, radius, AIR)
    b.box(-radius, y - 4, -radius, radius, y - 1, radius, "wall")
    b.disc(0, 0, radius - 1, y, "floor")
    for ring in range(1, rings + 1):
        b.ring(0, 0, (radius - 1) * ring / (rings + 0.5), y, y, "accent")
    for angle in range(8):
        x, z = math.cos(angle * math.pi / 4) * (radius - 2), math.sin(angle * math.pi / 4) * (radius - 2)
        b.box(x, y + 1, z, x, y + radius, z, "pillar"), b.set(x, y + 4, z, "light")
    b.box(-1, y + 1, radius - 2, 1, y + 3, radius + 5, AIR)
    b.box(-2, y, radius, 2, y, radius + 5, "floor")
    for x in (-2, 2):
        b.box(x, y + 1, radius + 2, x, y + 4, radius + 5, "pillar")
    b.box(-2, y + 4, radius + 2, 2, y + 4, radius + 5, "trim")


def prison(b, long, cells=5, high=4, y=0):
    """A corridor between barred cells."""
    b.room(-5, -long, 5, long, y, high, ceiling="wall")
    size = 2 * long // cells
    for index in range(cells):
        z = -long + 1 + index * size
        for side in (-1, 1):
            for dz in range(size - 1):
                b.box(side * 2, y + 1, z + dz, side * 2, y + high, z + dz, "iron_bars")
            b.box(side * 2, y + 1, z + size - 1, side * 5, y + high, z + size - 1, "wall")
            if b.pick.random() < 0.6:
                b.set(side * 2, y + 1, z + 1, AIR), b.set(side * 2, y + 2, z + 1, AIR)
            b.set(side * 4, y + 1, z + 1, b.pick.choice(("hay_block", "cobweb", "bone_block", "cauldron", "skeleton_skull")))
            b.set(side * 4, y + high, z + 2, "iron_chain[axis=y]")
        b.set(0, y + high, z + size // 2, "lamp")


# Halls of the mighty.

def palace(b, half, high, wings=True, dome=True, kind="throne"):
    """A great hall with wings, corner towers and a dome."""
    b.room(-half, -half, half, half, 0, high, windows=4)
    b.box(-half, high + 1, -half, half, high + 1, half, "floor")
    b.battlement(b.edge(-half, -half, half, half), high + 2)
    b.arch(0, half, 5, 7, 1, "x", "trim")
    for x in range(-half + 4, half - 3, 5):
        for z in range(-half + 4, half - 3, 5):
            if abs(x) > 3:
                b.column(x, z, 1, high)
    if dome:
        b.dome(0, high + 1, 0, half * 2 // 3)
        b.disc(0, 0, half * 2 // 3 - 1, high + 1, AIR)
        b.set(0, high + 2 + half * 2 // 3, 0, "light")
    if wings:
        for side in (-1, 1):
            x1, x2 = sorted((side * half, side * (half + 11)))
            b.room(x1, -half + 3, x2, half - 5, 0, high - 3, windows=3)
            b.gable(x1, -half + 3, x2, half - 5, high - 2, "z")
            b.door(side * half, 1, 0, 3, 4, "z")
            furnish(b, "library" if side < 0 else "dining", x1 + 1, -half + 4, x2 - 1, half - 6)
    furnish(b, kind, -4, -half + 1, 4, half - 3)
    for x in (-half, half):
        b.tower(x, half, 3, high + 8, roof="cone", door=None)
        b.door(x - (3 if x > 0 else -3), 1, half - 2, 1, 3, "z")


def arena(b, radius, tiers=5, y=0, gates=2):
    """An oval of seats around sand, with gates and a wall of arches."""
    for tier in range(tiers):
        size = radius + tier * 2
        b.ring(0, 0, size + 2, y, y + tier * 2 + 2, "wall", 2.4)
        for x, z in b.circle(0, 0, size + 2):
            far = math.hypot(x, z)
            if size + 0.6 < far <= size + 1.6:
                facing = ("east" if x > 0 else "west") if abs(x) > abs(z) else ("south" if z > 0 else "north")
                b.stair(x, y + tier * 2 + 3, z, facing)
    outer = radius + tiers * 2 + 1
    b.ring(0, 0, outer, y, y + tiers * 2 + 5, "wall")
    for index, (x, z) in enumerate(b.rim(0, 0, outer)):
        if index % 5 in (1, 2):
            b.box(x, y + tiers * 2 + 1, z, x, y + tiers * 2 + 3, z, AIR)
        if index % 5 == 4:
            b.set(x, y + tiers * 2 + 6, z, "light" if index % 10 == 4 else "trim")
    for up in range(1, tiers * 2 + 6):
        b.disc(0, 0, radius, y + up, AIR)
    b.disc(0, 0, radius, y, "soil"), b.ring(0, 0, radius, y, y + 1, "trim")
    for dx, dz, facing in AROUND[2:2 + gates]:
        b.box(-2, y + 1, dz * (radius - 1), 2, y + 4, dz * (outer + 1), AIR)
        b.box(-2, y, dz * (radius - 1), 2, y, dz * (outer + 1), "floor")
        b.box(-2, y + 5, dz * (radius + 1), 2, y + 5, dz * outer, "trim")


def labyrinth(b, cells, high=5, step=4, wall="wall", roof=None, y=0):
    """A maze in which every place can be reached. Returns the middles of its dead ends."""
    side = cells * step + 1
    half = side // 2
    b.box(-half, y, -half, half, y, half, "floor")
    b.box(-half, y + 1, -half, half, y + high, half, wall)
    visited, trail, ends = {(0, 0)}, [(0, 0)], []

    def middle(cell):
        return -half + cell[0] * step + step // 2, -half + cell[1] * step + step // 2

    def clear(x1, z1, x2, z2):
        wide = (step - 2) // 2
        b.box(min(x1, x2) - wide, y + 1, min(z1, z2) - wide, max(x1, x2) + wide, y + high, max(z1, z2) + wide, AIR)

    clear(*middle((0, 0)), *middle((0, 0)))
    forward = True
    while trail:
        x, z = trail[-1]
        ways = [(x + dx, z + dz) for dx, dz, _ in AROUND if 0 <= x + dx < cells and 0 <= z + dz < cells and (x + dx, z + dz) not in visited]
        if ways:
            chosen = b.pick.choice(ways)
            clear(*middle((x, z)), *middle(chosen))
            visited.add(chosen), trail.append(chosen)
            forward = True
        else:
            if forward:
                ends.append(middle((x, z)))
            forward = False
            trail.pop()
    x, z = middle((0, 0))
    b.box(x - 1, y + 1, -half, x + 1, y + min(high, 4), z, AIR)
    x, z = middle((cells - 1, cells - 1))
    b.box(x - 1, y + 1, z, x + 1, y + min(high, 4), half, AIR)
    if roof:
        b.box(-half, y + high + 1, -half, half, y + high + 1, half, roof)
    return ends


def crypt(b, rooms=3, y=-7, size=5, kind="crypt"):
    """Rooms below the ground, in a row, with stairs down to the first one. The stairs begin at (0, 0) and go north."""
    b.founded = False
    down = -y
    for step in range(down):
        for x in (-1, 0, 1):
            for up in range(0, 5):
                b.set(x, -step + up, -step, AIR)
            b.stair(x, -step, -step, "south")
            b.set(x, -step - 1, -step, "wall")
        for x in (-2, 2):
            b.box(x, -step - 1, -step, x, min(0, -step + 4), -step, "wall")
    z = -down
    places = []
    for index in range(rooms):
        half = size + (index % 2)
        b.room(-half, z - 2 * half, half, z, y, 5, ceiling="wall")
        b.box(-1, y + 1, z, 1, y + 3, z + 1, AIR)
        b.box(-2, y + 4, z + 1, 2, y + 4, z + 1, "wall")
        furnish(b, kind if index < rooms - 1 else "treasury", -half + 1, z - 2 * half + 1, half - 1, z - 2, y + 1)
        b.hang(0, y + 6, z - half, 1)
        places.append((0, y + 1, z - half))
        z -= 2 * half + 1
    return places


# Ships.

def ship(b, long, half, masts=3, sails="white", broken=0.0, y=0, cabin=True, wood=None):
    """A sailing ship along the x axis, with its bow in the east. y is the height of its deck."""
    wood = wood or b.p["wood"]
    planks, log = f"{wood}_planks", f"stripped_{wood}_{'stem' if wood in ('crimson', 'warped') else 'log'}"
    b.founded = False
    deep = half + 1
    for x in range(-long, long + 1):
        part = (x + long) / (2 * long)
        wide = half * min(1.0, 0.72 + part * 0.8) if part < 0.55 else half * max(0.0, 1 - ((part - 0.55) / 0.45) ** 2.1)
        lift = round(3 * max(0.0, part - 0.75) * 4 * max(0.0, part - 0.75)) + (2 if part < 0.18 else 0)
        for down in range(deep + 1):
            reach = wide * (1 - (down / (deep + 0.6)) ** 2.4)
            for z in range(-round(reach), round(reach) + 1):
                shell = abs(z) >= round(reach) - 0 or down == deep
                b.set(x, y - down + lift, z, planks if shell or down == 0 else AIR)
        for z in (-round(wide), round(wide)):
            b.set(x, y + lift + 1, z, f"{wood}_fence" if part > 0.18 else planks)
        b.set(x, y - deep - 1 + min(lift, 1), 0, log + "[axis=x]")
        for z in range(-round(wide) + 1, round(wide)):
            for up in range(1, 4):
                b.set(x, y + lift + up, z, AIR)
    if cabin:
        back = -long + 1
        b.room(back, -half + 2, back + 6, half - 2, y + 2, 4, floor=planks, wall=planks, pillars=False)
        b.box(back, y + 7, -half + 1, back + 7, y + 7, half - 1, f"{wood}_slab")
        b.door(back + 6, y + 3, 0, 1, 2, "z"), b.box(back, y + 4, -1, back, y + 5, 1, "glass")
        b.box(back + 7, y + 1, 0, back + 7, y + 2, 0, planks), b.set(back + 8, y + 1, 0, planks)
        b.set(back - 1, y + 4, half - 2, "light"), b.set(back - 1, y + 4, 2 - half, "light")
    for index in range(masts):
        x = round(-long * 0.45 + index * long * 0.9 / max(1, masts - 1)) if masts > 1 else 0
        high = round(long * (0.95 - 0.12 * abs(index - (masts - 1) / 2)))
        snapped = b.pick.random() < broken
        top = high // 3 if snapped else high
        b.box(x, y - deep + 1, 0, x, y + top, 0, log)
        if snapped:
            b.line((x + 1, y + 1, 1), (x + high * 0.55, y + 1, half + 2), log)
            continue
        for level, size in ((top * 2 // 5, half + 3), (top * 3 // 4, half + 1)):
            b.box(x, y + level + (top // 4), -size, x, y + level + (top // 4), size, log + "[axis=z]")
            for z in range(-size + 1, size):
                for down in range(1, top // 4 + 1):
                    if b.pick.random() > broken * 0.7:
                        b.set(x + (1 if down in (2, 3, 4) else 0), y + level + top // 4 - down, z, f"{sails}_wool")
        b.box(x - 1, y + top - 2, -1, x + 1, y + top - 2, 1, f"{wood}_slab"), b.set(x, y + top + 1, 0, "light")
    b.line((long, y + 3, 0), (long + 7, y + 6, 0), log)


def gangway(b, x, y, half):
    """Stairs from the ground to the deck of a ship that lies on land."""
    b.flight(x, 1, half + y, "north", y, 2)
    b.box(x - 1, y + 1, half - 1, x, y + 3, half + 1, AIR)


def balloon(b, y, long, wide, color="white", stripe="red"):
    """The envelope of an airship above its hull."""
    for x in range(-long, long + 1):
        radius = wide * math.sqrt(max(0.0, 1 - (x / (long + 0.5)) ** 2))
        reach = math.ceil(radius)
        for up in range(-reach, reach + 1):
            for z in range(-reach, reach + 1):
                far = math.hypot(up, z)
                if radius - 1.3 < far <= radius + 0.3:
                    b.set(x, y + up, z, f"{stripe if x % 8 < 2 else color}_wool")
    for x in (-long // 2, 0, long // 2):
        for z in (-3, 3):
            b.line((x, y - wide + 1, z), (x, 2, z), "iron_chain[axis=y]")


# Bones, trees and giants.

def skeleton(b, long, high, wings=False, block="bone_block", skull=True, half_buried=0):
    """The remains of a huge creature along the x axis."""
    y = high - half_buried
    spine = []
    for x in range(-long, long + 1):
        lift = y + math.sin((x + long) / (2 * long) * math.pi) * high * 0.25
        spine.append((x, lift))
        b.set(x, lift, 0, f"{block}[axis=x]"), b.set(x, lift - 1, 0, f"{block}[axis=x]")
        if x % 3 == 0:
            b.set(x, lift + 1, 0, block)
    for x, lift in spine[len(spine) // 5:len(spine) * 4 // 5:4]:
        size = high * (0.55 + 0.45 * math.sin((x + long) / (2 * long) * math.pi))
        for side in (-1, 1):
            for step in range(24):
                angle = step / 23 * math.pi * 0.86
                b.set(x, lift - (1 - math.cos(angle)) * size * 0.62, side * math.sin(angle) * size, f"{block}[axis=z]" if step < 8 else block)
    for step in range(long // 2):
        b.set(-long - step, spine[0][1] - step * 0.5, math.sin(step * 0.5) * 2, f"{block}[axis=x]")
    if skull:
        x, level = long + 4, spine[-1][1]
        b.ball(x, level, 0, 4, block, 0.9), b.ball(x, level - 0.5, 0, 2.6, AIR)
        b.box(x + 3, level - 3, -2, x + 9, level - 1, 2, block), b.box(x + 4, level - 4, -1, x + 9, level - 3, 1, AIR)
        for z in (-2, 2):
            b.box(x + 2, level, z, x + 4, level + 1, z, AIR), b.line((x - 1, level + 3, z), (x - 6, level + 8, z * 2), block)
            for tooth in range(x + 4, x + 10, 2):
                b.set(tooth, level - 4, z, block)
    if wings:
        for side in (-1, 1):
            root = (long // 3, spine[len(spine) * 2 // 3][1], side)
            elbow = (long // 3 - 4, y + high * 0.9, side * long * 0.45)
            b.line(root, elbow, block, 0.9)
            for finger in range(4):
                b.line(elbow, (long // 3 - 6 - finger * long * 0.28, 1 + finger, side * (long * 0.95 - finger * 5)), block)


def colossus(b, high, pose="stand", x=0, z=0, y=0, weapon=True):
    """A statue of a warrior that faces south."""
    unit = high / 16
    leg, body, arm = max(1, round(unit * 1.4)), round(unit * 2.4), max(1, round(unit * 1.1))

    def part(x1, y1, z1, x2, y2, z2, role="wall"):
        b.box(x + x1, y + y1 * unit, z + z1, x + x2, y + y2 * unit, z + z2, role)

    legs = 7 if pose == "stand" else 3
    for side in (-1, 1):
        middle = side * (leg + 1)
        part(middle - leg, 0, -leg, middle + leg, 0.6, leg + 1, "trim")
        part(middle - leg + 1, 0, -leg + 1, middle + leg - 1, legs, leg - 1)
        if pose == "kneel":
            part(middle - leg + 1, 2.4, -leg, middle + leg - 1, 3.4, leg + 3)
    part(-body, legs, -leg, body, legs + 6, leg)
    part(-body, legs, -leg - 0, body, legs + 0.7, leg + 0, "accent")
    part(-body - 1, legs + 5, -leg - 1, body + 1, legs + 6, leg + 1, "trim")
    for side in (-1, 1):
        shoulder = side * (body + arm)
        part(shoulder - arm + 1, legs + 0.5, -arm, shoulder + arm - 1, legs + 6, arm)
        b.box(x + shoulder, y + (legs + 0.5) * unit, z, x + shoulder, y + (legs + 1.4) * unit, z + leg + 3, "wall")
    head = max(2, round(unit * 1.3))
    base = y + round((legs + 6.5) * unit)
    b.box(x - 1, base - round(unit * 0.5) - 1, z - 1, x + 1, base, z + 1, "wall")
    b.box(x - head, base, z - head, x + head, base + head * 2, z + head, "wall")
    b.box(x - head, base + head * 2, z - head, x + head, base + head * 2 + 1, z + head, "trim")
    for side in (-1, 1):
        b.set(x + side * max(1, head - 1), base + head + 1, z + head, "light")
    if weapon:
        shoulder = body + arm
        b.box(x + shoulder, y + 1, z + leg + 3, x + shoulder, y + (legs + 5) * unit, z + leg + 3, "trim")
        b.box(x + shoulder - 2, y + (legs + 0.4) * unit, z + leg + 3, x + shoulder + 2, y + (legs + 0.4) * unit, z + leg + 3, "accent")


def trunk(b, radius, high, log="dark_oak_log", leaf="flowering_azalea_leaves", crown=9, rooms=2):
    """A colossal hollow tree with rooms inside, roots and a crown."""
    for y in range(-3, high + 1):
        size = radius * (1.35 - 0.5 * min(1, y / high) + 0.6 * max(0, 1 - y / 6) ** 2)
        b.ring(0, 0, size, y, y, f"{log}[axis=y]", 2.2)
        if y > 0:
            b.disc(0, 0, size - 2.2, y, AIR)
    for index in range(7):
        angle = index * math.tau / 7 + b.pick.uniform(-0.3, 0.3)
        x, z = math.cos(angle), math.sin(angle)
        b.line((x * radius, 5, z * radius), (x * radius * 2.4, 0, z * radius * 2.4), log, 1.5)
        b.line((x * radius * 2.4, 0, z * radius * 2.4), (x * radius * 3.1, -3, z * radius * 3.1), log, 1.0)
        far = crown + b.pick.uniform(-2, 3)
        end = (x * far, high + b.pick.uniform(0, 5), z * far)
        b.line((x * 2, high - 6, z * 2), end, log, 1.2)
        for _ in range(26):
            spot = [value + b.pick.gauss(0, 1.9) for value in end]
            b.ball(*spot, 1.7, f"{leaf}[persistent=true]", 0.8, keep=0.8)
    b.ball(0, high + 2, 0, radius + 3, f"{leaf}[persistent=true]", 0.6, low=0, keep=0.85)
    for level in range(rooms):
        y = level * (high // max(1, rooms))
        b.disc(0, 0, radius * 1.2 if level == 0 else radius * 0.75, y, "floor")
    b.spiral(0, 0, max(1.6, radius * 0.5), 1, high - 4)
    size = round(radius * 2)
    b.box(-1, 1, 1, 1, 3, size, AIR), b.box(-1, 0, 2, 1, 0, size, "floor")


def nest(b, radius, material="stripped_spruce_wood"):
    """A bowl of branches with eggs."""
    for step in range(radius * 26):
        angle, high = b.pick.uniform(0, math.tau), b.pick.uniform(0, 4)
        far = radius - 1 + high * 0.7 + b.pick.uniform(-1, 1)
        x, z = math.cos(angle) * far, math.sin(angle) * far
        b.line((x, high, z), (x - math.sin(angle) * 4, high + b.pick.uniform(-1, 1), z + math.cos(angle) * 4), material)
    for up in range(1, 6):
        b.disc(0, 0, radius - 2.5, up, AIR)
    b.disc(0, 0, radius - 1, 0, "hay_block")
    for x, z in ((-2, 1), (2, 2), (1, -3)):
        b.ball(x, 2, z, 1.4, "end_stone" if b.pick.random() < 0.5 else "calcite", 1.4)


# Other landmarks.

def portal(b, half, high, block="obsidian", fill=None, broken=0.3):
    """A giant frame that stands upright, facing south."""
    for x in range(-half, half + 1):
        for y in range(0, high + 1):
            if x in (-half, -half + 1, half - 1, half) or y in (0, high - 1, high):
                if y < high * (1 - broken) or b.pick.random() > broken * 1.6:
                    b.box(x, y, -1, x, y, 1, block if b.pick.random() < 0.8 else "accent")
            elif fill and b.pick.random() > broken:
                b.set(x, y, 0, fill)
            else:
                b.set(x, y, 0, AIR)


def round_gate(b, radius, y, block="wall", inner=None, z=0, tilt=0.0):
    """A standing ring."""
    for step in range(radius * 14):
        angle = step / (radius * 14) * math.tau
        for thick in (0, 1):
            b.box(math.cos(angle) * (radius + thick), y + math.sin(angle) * (radius + thick), z - 1 + math.sin(angle) * tilt,
                  math.cos(angle) * (radius + thick), y + math.sin(angle) * (radius + thick), z + 1 + math.sin(angle) * tilt, block if step % 9 else "accent")
    if inner:
        for x in range(-radius + 1, radius):
            for up in range(-radius + 1, radius):
                if math.hypot(x, up) < radius - 0.6:
                    b.set(x, y + up, z, inner)


def bridge(b, long, half, high, arches=3, axis="x", towers=True):
    """A bridge on arches. y = 0 is the ground, high is its road."""
    for along in range(-long, long + 1):
        part = ((along + long) / (2 * long) * arches) % 1
        open_ = math.sin(part * math.pi) * (high - 2)
        for side in range(-half, half + 1):
            at = (along, side) if axis == "x" else (side, along)
            for y in range(0, high + 1):
                if y >= open_ or part < 0.08 or part > 0.92:
                    b.set(at[0], y, at[1], "floor" if y == high else "wall")
            for up in range(1, 4):
                b.set(at[0], high + up, at[1], AIR)
            if abs(side) == half:
                b.set(at[0], high + 1, at[1], f"{b.p['stairs']}_wall" if f"{b.p['stairs']}_wall" in WALLS else "trim")
                if along % 8 == 0:
                    b.set(at[0], high + 2, at[1], "light")
    if towers:
        for end in (-long, long):
            x, z = (end, 0) if axis == "x" else (0, end)
            b.tower(x, z, half + 2, high + 10, square=True, roof="flat", door=None, stairs=False, floor=high)
            b.box(*((x - half - 2, high + 1, -1, x + half + 2, high + 4, 1) if axis == "x" else (-1, high + 1, z - half - 2, 1, high + 4, z + half + 2)), AIR)
            # A ladder on the outside leads to the road.
            side = half + 3
            if axis == "x":
                b.ladder(x, 1, high + 1, side, "south"), b.box(x, high + 1, half + 2, x, high + 2, half + 2, AIR), b.box(x, 0, half + 2, x, high, half + 2, "wall")
            else:
                b.ladder(side, 1, high + 1, z, "east"), b.box(half + 2, high + 1, z, half + 2, high + 2, z, AIR), b.box(half + 2, 0, z, half + 2, high, z, "wall")


def pit(b, radius, deep, steps=3):
    """A quarry: rings of terraces that go down."""
    b.founded = False
    for level in range(deep):
        size = radius - level // steps * 3
        if size > 2:
            b.disc(0, 0, size, -level, AIR)
            b.ring(0, 0, size + 1, -level, -level, "wall")
    size = max(3, radius - (deep - 1) // steps * 3)
    b.disc(0, 0, size + 1, -deep, "floor")
    return -deep


WALLS = {"stone_brick_wall", "mossy_stone_brick_wall", "sandstone_wall", "red_sandstone_wall", "mud_brick_wall", "deepslate_brick_wall", "deepslate_tile_wall",
         "polished_blackstone_brick_wall", "nether_brick_wall", "red_nether_brick_wall", "blackstone_wall", "resin_brick_wall", "end_stone_brick_wall", "prismarine_wall",
         "tuff_brick_wall", "mossy_cobblestone_wall"}
