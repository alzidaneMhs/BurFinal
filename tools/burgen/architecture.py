"""Parts of buildings. A Build starts empty, the origin is the middle of its ground floor, and y = 0 is the floor itself."""

import math
import random

from .palettes import PALETTES

AROUND = ((1, 0, "east"), (-1, 0, "west"), (0, 1, "south"), (0, -1, "north"))
OPPOSITE = {"east": "west", "west": "east", "south": "north", "north": "south"}
STEP = {"east": (1, 0), "west": (-1, 0), "south": (0, 1), "north": (0, -1)}
AIR = "air"
SMALL = ("carpet", "lantern", "torch", "_pane", "fence", "_wall", "rod", "chain", "mushroom", "fern", "grass", "bars", "vine", "candle", "bluet", "rail", "ladder",
         "button", "fire", "slab", "skull", "cobweb", "bush", "tulip", "allium", "orchid", "dandelion", "poppy", "roots", "sprouts", "cluster", "bud", "banner", "campfire",
         "coral_fan", "pickle", "leaves", "chest", "barrel", "water", "lava", "air")


def solid(block):
    """Whether something can rest on this block."""
    name = block.split("[")[0]
    return not (name.endswith(SMALL) or name in ("mushroom", "snow", "cauldron")) or name == "grass_block"


class Build:
    def __init__(self, palette, seed, wet=False):
        self.p = dict(PALETTES[palette])
        self.pick = random.Random(seed)
        self.blocks, self.data, self.markers = {}, {}, []
        self.steps = {}  # what belongs to a staircase, with the room above every step
        # Rooms of drowned buildings stay full of water, so no air is put into them.
        self.wet, self.founded = wet, True

    # Single blocks.

    def block(self, role):
        value = role if isinstance(role, dict) else self.p.get(role, role)
        if isinstance(value, dict):
            value = self.pick.choices(list(value), list(value.values()))[0]
        return value

    def set(self, x, y, z, role):
        pos = round(x), round(y), round(z)
        if role == AIR and self.wet:
            # Above the sea floor there is water anyway, below it there would be stone.
            if pos[1] <= 0:
                self.blocks[pos] = "water"
            else:
                self.blocks.pop(pos, None)
        else:
            self.blocks[pos] = self.block(role)
        self.data.pop(pos, None)

    def fill(self, x, y, z, role):
        """Only where nothing is, or air."""
        if self.blocks.get((round(x), round(y), round(z)), AIR) == AIR:
            self.set(x, y, z, role)

    def get(self, x, y, z):
        return self.blocks.get((round(x), round(y), round(z)))

    def box(self, x1, y1, z1, x2, y2, z2, role):
        for x in range(round(min(x1, x2)), round(max(x1, x2)) + 1):
            for y in range(round(min(y1, y2)), round(max(y1, y2)) + 1):
                for z in range(round(min(z1, z2)), round(max(z1, z2)) + 1):
                    self.set(x, y, z, role)

    def frame(self, x1, z1, x2, z2, y1, y2, role):
        """Four walls without floor and ceiling."""
        for y in range(y1, y2 + 1):
            for x in range(x1, x2 + 1):
                self.set(x, y, z1, role), self.set(x, y, z2, role)
            for z in range(z1, z2 + 1):
                self.set(x1, y, z, role), self.set(x2, y, z, role)

    def circle(self, cx, cz, radius):
        reach = math.ceil(radius)
        for x in range(-reach, reach + 1):
            for z in range(-reach, reach + 1):
                if x * x + z * z <= radius * radius + radius * 0.4:
                    yield round(cx) + x, round(cz) + z

    def disc(self, cx, cz, radius, y, role):
        for x, z in self.circle(cx, cz, radius):
            self.set(x, y, z, role)

    def ring(self, cx, cz, radius, y1, y2, role, thick=1):
        inside = set(self.circle(cx, cz, radius - thick))
        for x, z in self.circle(cx, cz, radius):
            if (x, z) not in inside:
                for y in range(y1, y2 + 1):
                    self.set(x, y, z, role)

    def cylinder(self, cx, cz, radius, y1, y2, role):
        for y in range(y1, y2 + 1):
            self.disc(cx, cz, radius, y, role)

    def ball(self, cx, cy, cz, radius, role, flat=1.0, low=-99, hollow=0, keep=1.0):
        reach = math.ceil(radius)
        for x in range(-reach, reach + 1):
            for y in range(max(low, -math.ceil(radius * flat)), math.ceil(radius * flat) + 1):
                for z in range(-reach, reach + 1):
                    far = math.sqrt(x * x + (y / flat) ** 2 + z * z)
                    if far <= radius + 0.3 and (not hollow or far > radius - hollow) and (keep >= 1 or self.pick.random() < keep):
                        self.set(cx + x, cy + y, cz + z, role)

    def dome(self, cx, cy, cz, radius, role="wall", flat=1.0, open_=False):
        """Half a hollow ball, with air inside."""
        if not open_:
            self.ball(cx, cy, cz, radius - 1, AIR, flat, low=0)
        self.ball(cx, cy, cz, radius, role, flat, low=0, hollow=1.15)

    def line(self, start, end, role, thick=0.0):
        steps = max(1, math.ceil(math.dist(start, end) * 1.4))
        for step in range(steps + 1):
            point = [a + (b - a) * step / steps for a, b in zip(start, end)]
            if thick < 0.8:
                self.set(*point, role)
            else:
                self.ball(*point, thick, role)

    # Parts with a direction.

    def stair(self, x, y, z, facing, top=False, name=None):
        self.set(x, y, z, f"{name or self.p['stairs']}_stairs[facing={facing}{',half=top' if top else ''}]")

    def slab(self, x, y, z, top=False, name=None):
        self.set(x, y, z, f"{name or self.p['stairs']}_slab{'[type=top]' if top else ''}")

    def flight(self, x, y, z, facing, steps, wide=1, name=None):
        """A straight flight of stairs that goes up in a direction. x and z are the middle of the first step."""
        dx, dz = STEP[facing]
        for step in range(steps):
            for side in range(-(wide // 2), wide - wide // 2):
                px, pz = x + dx * step + dz * side, z + dz * step + dx * side
                for up in range(1, 4):
                    self.set(px, y + step + up, pz, AIR)
                self.stair(px, y + step, pz, facing, name=name)
                if self.get(px, y + step - 1, pz) in (None, AIR):
                    self.set(px, y + step - 1, pz, "wall")

    def spiral(self, cx, cz, radius, y1, y2, first=0):
        """A spiral staircase around a pillar, one step per block of height. Every step touches the next one with a full side."""
        parts = 12 if radius >= 2.2 else 8
        sectors = [[] for _ in range(parts)]
        for x, z in self.circle(0, 0, max(1.5, radius)):
            if (x, z) != (0, 0):
                sectors[int((math.atan2(z, x) + math.pi) / math.tau * parts + 0.5) % parts].append((x, z))
        for number in range(parts):
            here, after = sectors[number], sectors[(number + 1) % parts]
            if not any(abs(x - px) + abs(z - pz) == 1 for x, z in here for px, pz in after):
                x, z = min(here, key=lambda pos: min(abs(pos[0] - px) + abs(pos[1] - pz) for px, pz in after))
                px, pz = min(after, key=lambda pos: abs(pos[0] - x) + abs(pos[1] - z))
                here.append((px, z) if (px, z) != (0, 0) else (x, pz))
        for number, y in enumerate(range(y1, y2 + 1)):
            self.set(cx, y, cz, "pillar")
            self.steps[cx, y, cz] = True
            for x, z in sectors[(number + first) % parts]:
                for up in range(1, 4):
                    self.set(cx + x, y + up, cz + z, AIR)
                    self.steps[cx + x, y + up, cz + z] = False
                self.slab(cx + x, y, cz + z, top=True)
                self.steps[cx + x, y, cz + z] = True

    def ladder(self, x, y1, y2, z, facing):
        for y in range(y1, y2 + 1):
            self.set(x, y, z, f"ladder[facing={facing}]")

    def column(self, x, z, y1, y2, role="pillar", crown=True):
        for y in range(y1, y2 + 1):
            self.set(x, y, z, role)
        if crown:
            for dx, dz, facing in AROUND:
                self.stair(x + dx, y1, z + dz, OPPOSITE[facing])
                self.stair(x + dx, y2, z + dz, OPPOSITE[facing], top=True)

    def arch(self, x, z, wide, high, y=1, axis="x", role="wall", deep=1):
        """An opening with a round top, and a frame around it."""
        half = wide / 2
        for side in range(-math.ceil(half) - 1, math.ceil(half) + 2):
            for up in range(0, high + 2):
                straight = high - half
                inside = abs(side) <= half and (up < straight or (up - straight) ** 2 + side * side <= half * half + 0.4)
                for back in range(deep):
                    px, pz = (x + side, z + back) if axis == "x" else (x + back, z + side)
                    if inside:
                        self.set(px, y + up, pz, AIR)
                    elif role and abs(side) <= half + 1.2 and up <= high + 1:
                        self.set(px, y + up, pz, role)

    def door(self, x, y, z, wide=2, high=3, axis="x", deep=1):
        """A simple opening. The axis is the direction of the wall."""
        for side in range(-(wide // 2), wide - wide // 2):
            for up in range(high):
                for back in range(deep):
                    self.set(x + (side if axis == "x" else back), y + up, z + (back if axis == "x" else side), AIR)

    # Roofs.

    def gable(self, x1, z1, x2, z2, y, axis="x", over=1, steep=1, name=None, end="wall"):
        """A roof with two slopes. The axis is the direction of its ridge."""
        low, high = (z1 - over, z2 + over) if axis == "x" else (x1 - over, x2 + over)
        first, last = (x1 - over, x2 + over) if axis == "x" else (z1 - over, z2 + over)
        layers = (high - low) // 2 + 1
        for layer in range(layers):
            left, right = low + layer, high - layer
            for up in range(steep):
                level = y + layer * steep + up
                for along in range(first, last + 1):
                    for side, facing in ((left, "south" if axis == "x" else "east"), (right, "north" if axis == "x" else "west")):
                        at = (along, side) if axis == "x" else (side, along)
                        if left == right:
                            self.slab(at[0], level, at[1], name=name)
                        elif up == steep - 1:
                            self.stair(at[0], level, at[1], facing, name=name)
                        else:
                            self.set(at[0], level, at[1], f"{name}s" if name and name.endswith("brick") else "wall")
                    for inner in range(left + 1, right):
                        at = (along, inner) if axis == "x" else (inner, along)
                        if along in (first + over, last - over):
                            self.set(at[0], level, at[1], end)
                        elif first + over < along < last - over:
                            self.set(at[0], level, at[1], AIR)
        return y + layers * steep

    def pyramid_roof(self, x1, z1, x2, z2, y, over=1, name=None, steep=1):
        x1, z1, x2, z2 = x1 - over, z1 - over, x2 + over, z2 + over
        level = y
        while x1 <= x2 and z1 <= z2:
            for x in range(x1, x2 + 1):
                for z in range(z1, z2 + 1):
                    if x in (x1, x2) or z in (z1, z2):
                        if x1 == x2 or z1 == z2:
                            self.slab(x, level, z, name=name)
                        else:
                            self.stair(x, level, z, "south" if z == z1 else "north" if z == z2 else "east" if x == x1 else "west", name=name)
                    else:
                        self.set(x, level, z, AIR)
            for extra in range(1, steep):
                self.frame(x1 + 1, z1 + 1, max(x1 + 1, x2 - 1), max(z1 + 1, z2 - 1), level + extra, level + extra, "wall")
            level, x1, z1, x2, z2 = level + steep, x1 + 1, z1 + 1, x2 - 1, z2 - 1
        return level

    def cone(self, cx, cz, radius, y, high, role="wall", hollow=True, tip=None):
        for step in range(high):
            now = radius * (1 - step / high)
            if hollow and now > 1.6:
                self.disc(cx, cz, now - 1, y + step, AIR)
                self.ring(cx, cz, now, y + step, y + step, role, 1.3)
            else:
                self.disc(cx, cz, now, y + step, role)
        if tip:
            self.set(cx, y + high, cz, tip)

    def battlement(self, places, y):
        """Merlons on every second place of a wall."""
        for index, (x, z) in enumerate(places):
            self.set(x, y, z, "wall")
            if index % 3 != 2:
                self.set(x, y + 1, z, "wall")
                if index % 3 == 0:
                    self.slab(x, y + 2, z)

    @staticmethod
    def edge(x1, z1, x2, z2):
        return [(x, z1) for x in range(x1, x2)] + [(x2, z) for z in range(z1, z2)] + [(x, z2) for x in range(x2, x1, -1)] + [(x1, z) for z in range(z2, z1, -1)]

    def disc_wall(self, x, y, z, radius, role="glass"):
        """A round window in a wall that faces south or north."""
        for dx in range(-radius - 1, radius + 2):
            for dy in range(-radius - 1, radius + 2):
                far = math.hypot(dx, dy)
                if far <= radius + 1.3:
                    self.set(x + dx, y + dy, z, role if far <= radius + 0.3 else "trim")

    # Whole rooms.

    def room(self, x1, z1, x2, z2, y=0, high=5, floor="floor", wall="wall", ceiling=None, pillars=True, windows=0):
        """Floor, walls and air. The walls begin above the floor."""
        self.box(x1, y, z1, x2, y, z2, floor)
        self.box(x1 + 1, y + 1, z1 + 1, x2 - 1, y + high, z2 - 1, AIR)
        self.frame(x1, z1, x2, z2, y + 1, y + high, wall)
        if pillars:
            for x, z in ((x1, z1), (x1, z2), (x2, z1), (x2, z2)):
                self.box(x, y + 1, z, x, y + high, z, "pillar")
        if ceiling:
            self.box(x1, y + high + 1, z1, x2, y + high + 1, z2, ceiling)
        if windows:
            for x in range(x1 + 2, x2 - 1, windows):
                for z in (z1, z2):
                    self.box(x, y + 2, z, x, y + max(2, high - 2), z, "glass")
            for z in range(z1 + 2, z2 - 1, windows):
                for x in (x1, x2):
                    self.box(x, y + 2, z, x, y + max(2, high - 2), z, "glass")

    def tower(self, cx, cz, radius, high, y=0, floor=6, roof="cone", square=False, windows=True, stairs=True, door="south", open_=False):
        """A tower with floors, windows, a staircase and a roof."""
        def layer(size, level, role):
            if square:
                self.box(cx - size, level, cz - size, cx + size, level, cz + size, role)
            else:
                self.disc(cx, cz, size, level, role)

        for level in range(y, y + high + 1):
            layer(radius, level, "wall")
            if level > y:
                layer(radius - 1, level, AIR)
        layer(radius, y, "floor")
        for level in range(y + floor, y + high - 2, floor):
            layer(radius - 1, level, "floor")
            if square:
                self.frame(cx - radius, cz - radius, cx + radius, cz + radius, level, level, "trim")
            else:
                self.ring(cx, cz, radius, level, level, "trim")
        if windows:
            for level in range(y + 3, y + high - 1, floor):
                for dx, dz, facing in AROUND:
                    self.box(cx + dx * radius, level, cz + dz * radius, cx + dx * radius, level + 1, cz + dz * radius, "glass")
        top = y + high
        if roof == "flat":
            layer(radius, top, "floor")
        if stairs and radius >= 3:
            self.spiral(cx, cz, min(2.8, max(1.6, radius - 2.6)), y + 1, top if roof == "flat" else top - 1)
        if roof == "flat":
            pass
        else:
            layer(radius + 1, top, "trim")
            layer(radius - 1, top, AIR)
        if roof == "flat":
            self.battlement(self.edge(cx - radius, cz - radius, cx + radius, cz + radius) if square else self.rim(cx, cz, radius), top + 1)
        elif roof == "cone":
            if square:
                top = self.pyramid_roof(cx - radius, cz - radius, cx + radius, cz + radius, top + 1, steep=2)
            else:
                self.cone(cx, cz, radius + 1, top + 1, round(radius * 2.2), "roof" if "roof" in self.p else "wall", tip="light")
        elif roof == "dome":
            self.dome(cx, top + 1, cz, radius)
        if door:
            dx, dz = STEP[door]
            self.door(cx + dx * radius, y + 1, cz + dz * radius, 1 if radius < 4 else 2, 3, "x" if dz else "z")
            if open_:
                self.door(cx - dx * radius, y + 1, cz - dz * radius, 1, 3, "x" if dz else "z")
        return top

    def rim(self, cx, cz, radius):
        """The outermost blocks of a circle, in order."""
        inside = set(self.circle(cx, cz, radius - 1))
        return sorted((pos for pos in self.circle(cx, cz, radius) if pos not in inside), key=lambda pos: math.atan2(pos[1] - cz, pos[0] - cx))

    # Things to find.

    def chest(self, x, y, z, facing="south", loot=None, kind="chest"):
        """A container that belongs to the plugin. The loot table only marks it."""
        if (x, y, z) in self.steps or self.get(x, y - 1, z) is None and self.get(x, y, z) is not None:
            # Never on a staircase: the nearest free place on the same floor.
            free = [(px, pz) for (px, py, pz), block in self.blocks.items() if py == y and block == AIR and (px, py, pz) not in self.steps
                    and solid(self.get(px, y - 1, pz) or AIR) and self.get(px, y + 1, pz) == AIR and abs(px - x) + abs(pz - z) < 9]
            if free:
                x, z = min(free, key=lambda pos: (pos[0] - x) ** 2 + (pos[1] - z) ** 2)
        self.set(x, y, z, f"{kind}[facing={facing}]")
        self.set(x, y + 1, z, AIR)
        self.data[round(x), round(y), round(z)] = ("loot", loot)

    def spawner(self, x, y, z, mob):
        self.set(x, y, z, "spawner")
        self.data[round(x), round(y), round(z)] = ("spawner", mob)

    def mark(self, role, x, y, z):
        self.markers.append((role, round(x), round(y), round(z)))

    def altar(self, x, y, z, role="altar", wide=1):
        """A pedestal that can be touched to begin something."""
        for dx in range(-wide, wide + 1):
            for dz in range(-wide, wide + 1):
                if (dx, dz) != (0, 0):
                    facing = "south" if dz < 0 and abs(dz) >= abs(dx) else "north" if dz > 0 and abs(dz) >= abs(dx) else "east" if dx < 0 else "west"
                    self.stair(x + dx, y, z + dz, facing)
        self.set(x, y, z, "trim")
        self.set(x, y + 1, z, "lodestone")
        for up in range(2, 5):
            self.set(x, y + up, z, AIR)
        self.mark(role, x, y + 1, z)

    def lamps(self, *places, high=3):
        """Lights on posts."""
        for x, y, z in places:
            self.box(x, y, z, x, y + high - 1, z, f"{self.p['wood']}_fence")
            self.set(x, y + high, z, "light")

    def hang(self, x, y, z, long=2):
        """A light on a chain below a ceiling at y."""
        for down in range(1, long + 1):
            self.set(x, y - down, z, "iron_chain[axis=y]")
        self.set(x, y - long - 1, z, "lamp")

    def scatter(self, x1, z1, x2, z2, y, role, chance):
        """Puts something on the floor here and there."""
        for x in range(x1, x2 + 1):
            for z in range(z1, z2 + 1):
                if self.pick.random() < chance and self.blocks.get((x, y, z), AIR) == AIR and solid(self.blocks.get((x, y - 1, z), AIR)):
                    self.set(x, y, z, role)

    # The ground below and the time that passed.

    def island(self, radius, deep, top="grass_block", under="dirt", rock="stone", y=0):
        """Floating land under everything. Its bottom hangs down like a drop."""
        turn = [self.pick.uniform(0, math.tau) for _ in range(6)]
        for x in range(-radius, radius + 1):
            for z in range(-radius, radius + 1):
                angle, far = math.atan2(z, x), math.hypot(x, z)
                edge = radius * (0.86 + 0.07 * math.sin(3 * angle + turn[0]) + 0.05 * math.sin(5 * angle + turn[1]))
                if far > edge:
                    continue
                part = 1 - far / edge
                low = round(deep * part ** 0.65 * (0.75 + 0.25 * math.sin(x * 0.6 + turn[2]) * math.cos(z * 0.5 + turn[3])) + self.pick.random() * 2)
                for down in range(low + 1):
                    self.fill(x, y - down, z, top if down == 0 else under if down < 3 else rock)
        self.founded = False

    def ruin(self, amount, keep=2, moss=None, scatter=0.05):
        """Breaks walls off at different heights, and removes what no longer hangs on anything."""
        top = max(y for _, y, _ in self.blocks)
        turn = [self.pick.uniform(0, math.tau) for _ in range(6)]
        protected = set(self.data) | {(x, y, z) for _, x, y, z in self.markers} | {pos for pos, step in self.steps.items() if step}

        def left(x, z):
            wave = math.sin(x * 0.23 + turn[0]) + math.sin(z * 0.27 + turn[1]) + math.sin((x + z) * 0.41 + turn[2]) + math.sin((x - z) * 0.35 + turn[3])
            return keep + (top - keep) * max(0.0, 1 - amount * (1 + wave * 0.45))

        for pos in list(self.blocks):
            x, y, z = pos
            if y > keep and pos not in protected and self.blocks[pos] != AIR:
                if y > left(x, z) + self.pick.uniform(-1.2, 1.2) or self.pick.random() < scatter * amount * 2:
                    self.blocks[pos] = AIR
            elif moss and pos not in protected and y <= keep + 4 and self.blocks[pos] != AIR and self.pick.random() < 0.12:
                if solid(self.blocks[pos]) and "stairs" not in self.blocks[pos]:
                    self.blocks[pos] = moss
        self.settle()
        floors = {(x, z) for (x, y, z), block in self.blocks.items() if y == 0 and solid(block)}
        for x, z in floors:
            around = sum(self.blocks.get((x + dx, 1, z + dz), AIR) == AIR for dx in (-1, 0, 1) for dz in (-1, 0, 1))
            if self.pick.random() < 0.05 * amount and self.blocks.get((x, 1, z)) == AIR and around > 7 and (x, 1, z) not in self.steps:
                self.set(x, 1, z, "rubble")

    def settle(self):
        """Removes blocks that float."""
        held = [pos for pos, block in self.blocks.items() if (pos[1] <= 0 or self.steps.get(pos)) and block != AIR]
        seen = set(held)
        while held:
            x, y, z = held.pop()
            for pos in ((x + 1, y, z), (x - 1, y, z), (x, y + 1, z), (x, y - 1, z), (x, y, z + 1), (x, y, z - 1)):
                if pos not in seen and self.blocks.get(pos, AIR) != AIR:
                    seen.add(pos)
                    held.append(pos)
        for pos, block in self.blocks.items():
            if block != AIR and pos not in seen:
                self.blocks[pos] = AIR
                self.data.pop(pos, None)

    def foundation(self, deep, role="wall"):
        """Extends everything that stands on the ground downwards, and gets thinner towards the inside of the hill."""
        low = min(y for _, y, _ in self.blocks)
        for x, z in {(x, z) for (x, y, z), block in self.blocks.items() if y == 0 and solid(block)}:
            if low < 0 and any(self.blocks.get((x, y, z)) for y in range(low, 0)):
                continue
            for down in range(1, deep + 1 - (self.pick.random() < 0.4)):
                self.set(x, -down, z, role)

    # The result.

    def connected(self):
        """Fences, panes and walls reach to their neighbours."""
        result = dict(self.blocks)
        for (x, y, z), block in self.blocks.items():
            name = block.split("[")[0]
            wall = name.endswith("_wall")
            if not (wall or name.endswith(("_fence", "_pane", "bars"))):
                continue
            sides = []
            for dx, dz, facing in AROUND:
                other = self.blocks.get((x + dx, y, z + dz), AIR).split("[")[0]
                joined = solid(other) and not other.endswith("_stairs") or other == name or other.endswith("_fence_gate") \
                    or (name.endswith(("_pane", "bars")) and other.endswith(("_pane", "bars", "_wall")))
                if joined:
                    sides.append(f"{facing}={'low' if wall else 'true'}")
            if wall:
                straight = sorted(side.split("=")[0] for side in sides) in (["east", "west"], ["north", "south"])
                sides.append(f"up={'false' if straight else 'true'}")
            result[x, y, z] = f"{name}[{','.join(sides)}]" if sides else name
        return result

    def finish(self, deep=5):
        if self.founded and deep:
            self.foundation(deep)
        # Air above the highest block of the building would only cut into the hill behind it.
        top = max(y for (_, y, _), block in self.blocks.items() if block != AIR)
        self.blocks = {pos: block for pos, block in self.blocks.items() if block != AIR or pos[1] <= top}
        from .settle import settle
        self.blocks, _ = settle(self.blocks, set(self.data) | {tuple(marker[1:]) for marker in self.markers if marker[0] in ("altar", "seal", "relic", "bell", "key")},
                                self.wet, self.founded and deep > 0)
        blocks = self.connected()
        low = [min(pos[axis] for pos in blocks) for axis in range(3)]
        size = [max(pos[axis] for pos in blocks) - low[axis] + 1 for axis in range(3)]

        def moved(x, y, z):
            return x - low[0], y - low[1], z - low[2]

        return {"size": size, "ground": -low[1], "blocks": {moved(*pos): block for pos, block in blocks.items()},
                "data": {moved(*pos): value for pos, value in self.data.items()},
                "markers": [(role, *moved(x, y, z)) for role, x, y, z in self.markers]}
