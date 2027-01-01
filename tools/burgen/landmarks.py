"""Large natural forms that are too detailed for noise: rock shards, colossal trees, mushrooms, bones and crystals.

The feature that places them puts the lowest 15 to 24 layers below the ground. So everything starts in layer 12, keeps
its full width up to layer 20, and becomes visible somewhere between.
"""

import math
import random

BURIED, DEEP = 20, 12


class Form:
    def __init__(self, seed, size=25, height=60):
        self.size, self.height, self.middle = size, height, size // 2
        self.pick = random.Random(seed)
        self.blocks = {}

    def set(self, x, y, z, block):
        x, y, z = round(x), round(y), round(z)
        if 0 <= x < self.size and 0 <= y < self.height and 0 <= z < self.size:
            self.blocks[x, y, z] = block

    def fill(self, x, y, z, block):
        """Only where nothing is yet."""
        if (round(x), round(y), round(z)) not in self.blocks:
            self.set(x, y, z, block)

    def ball(self, x, y, z, radius, block, flat=1.0, keep=1.0, only_new=False):
        reach = math.ceil(radius)
        for dx in range(-reach, reach + 1):
            for dy in range(-reach, reach + 1):
                for dz in range(-reach, reach + 1):
                    if dx * dx + (dy / flat) ** 2 + dz * dz <= radius * radius and self.pick.random() < keep:
                        (self.fill if only_new else self.set)(x + dx, y + dy, z + dz, block(self) if callable(block) else block)

    def limb(self, start, end, thick, thin, block):
        """A branch or root that gets thinner."""
        steps = max(1, int(math.dist(start, end) * 1.5))
        for step in range(steps + 1):
            t = step / steps
            point = [a + (b - a) * t for a, b in zip(start, end)]
            radius = thick + (thin - thick) * t
            if radius < 0.8:
                self.set(*point, block(self) if callable(block) else block)
            else:
                self.ball(*point, radius, block)


def mix(*choices):
    names, weights = zip(*choices)
    return lambda form: form.pick.choices(names, weights)[0]


def shard(seed, height, radius, lean, shards, rock, tip, veins, layers, size=21):
    """A leaning splinter of rock with smaller ones around its foot, and the cracks in it."""
    form, cracks = Form(seed, size, height), Form(seed, size, height)
    pick, center = form.pick, size // 2

    def splinter(x0, z0, top, width, lean_x, lean_z):
        turn = pick.uniform(0, math.tau)
        sides = [(turn + side * math.tau / 5 + pick.uniform(-0.25, 0.25), pick.uniform(0.75, 1.15)) for side in range(5)]
        crack = pick.uniform(0, math.tau)
        for y in range(DEEP, top):
            above = max(0, y - BURIED) / max(1, top - BURIED)
            thickness = width * (1 - above) ** 0.75
            middle_x, middle_z = x0 + lean_x * above, z0 + lean_z * above
            for x in range(size):
                for z in range(size):
                    dx, dz = x - middle_x, z - middle_z
                    edge = max((dx * math.cos(angle) + dz * math.sin(angle)) / far for angle, far in sides)
                    if edge > thickness + 0.3:
                        continue
                    layer = (y + dx * 0.6 + dz * 0.4 + pick.uniform(-0.8, 0.8)) % 11
                    block = rock
                    if above > 0.6 and pick.random() < above:
                        block = tip
                    elif layer < 2:
                        block = layers[0]
                    elif layer > 9:
                        block = layers[1]
                    form.set(x, y, z, block)
                    angle = math.atan2(dz, dx) - crack - y * 0.09
                    if y > BURIED - 6 and abs(math.remainder(angle, math.tau)) < 0.35 and edge > thickness - 1:
                        cracks.set(x, y, z, veins)

    splinter(center - lean[0] / 2, center - lean[1] / 2, height, radius, *lean)
    for _ in range(shards):
        angle = pick.uniform(0, math.tau)
        x, z = math.cos(angle), math.sin(angle)
        far = radius + 1
        splinter(center + x * far, center + z * far, BURIED + pick.randint(7, 16), pick.uniform(1.4, 2.2), x * 3, z * 3)
    return form, cracks


SHARD_SIZES = [(62, 5.0, (6, 3), 3), (54, 4.2, (-5, 5), 2), (46, 3.6, (2, -7), 4), (38, 2.8, (4, 4), 2)]


def shards(first, rock, tip, veins, layers, tall=1.0, wide=1.0):
    return [shard(first + number, int(BURIED + (height - BURIED) * tall), radius * wide, lean, small, rock, tip, veins, layers)
            for number, (height, radius, lean, small) in enumerate(SHARD_SIZES)]


def tree(seed, height, radius, bark, leaves, crown, branches, roots=6, bare=False, lean=2.0, hanging=None, glow=None, size=31):
    form = Form(seed, size, height + 8)
    pick, c = form.pick, size // 2
    drift = pick.uniform(0, math.tau)

    def middle(y):
        t = max(0, y - BURIED) / (height - BURIED)
        return c + math.cos(drift + t * 2) * lean * t, c + math.sin(drift + t * 2) * lean * t

    for y in range(DEEP, height):
        t = max(0, y - BURIED) / (height - BURIED)
        flare = 1 + 0.7 * max(0, 1 - max(0, y - BURIED) / 7)
        r = radius * flare * (1 - 0.55 * t)
        x0, z0 = middle(y)
        for x in range(size):
            for z in range(size):
                d = math.hypot(x - x0, z - z0)
                # Buttresses: the trunk is not round.
                wave = 1 + 0.18 * math.cos(5 * math.atan2(z - z0, x - x0) + drift) * (1 - t)
                if d <= r * wave:
                    form.set(x, y, z, bark(form) if callable(bark) else bark)
    for index in range(roots):
        angle = index * math.tau / roots + pick.uniform(-0.3, 0.3)
        far = pick.uniform(radius + 4, radius + 8)
        start = (c + math.cos(angle) * radius, BURIED + pick.randint(3, 6), c + math.sin(angle) * radius)
        form.limb(start, (c + math.cos(angle) * far, BURIED - 5, c + math.sin(angle) * far), 1.5, 1.0, bark)
    tips = [(*middle(height), 1.0)]
    for index in range(branches):
        y = BURIED + (height - BURIED) * pick.uniform(0.5, 0.95)
        angle = index * 2.4 + pick.uniform(-0.3, 0.3)
        x0, z0 = middle(y)
        far = pick.uniform(0.55, 0.8) * (size / 2)
        x, z = x0 + math.cos(angle) * far, z0 + math.sin(angle) * far
        end = (x, y + pick.uniform(3, 7), z)
        form.limb((x0, y, z0), end, max(1.2, radius * 0.35), 0.6, bark)
        tips.append((x, z, 0.8, end[1]))
    if not bare:
        for x, z, scale, *y in tips:
            top = y[0] if y else height
            form.ball(x, top, z, crown * scale, leaves, flat=0.62, keep=0.9, only_new=True)
    if hanging or glow:
        for (x, y, z), block in list(form.blocks.items()):
            if (x, y - 1, z) not in form.blocks and y > BURIED + 12 and pick.random() < 0.05:
                if glow and pick.random() < 0.35:
                    form.fill(x, y - 1, z, glow)
                elif hanging:
                    for length in range(1, pick.randint(3, 9)):
                        form.fill(x, y - length, z, hanging)
    return form, None


def mushroom(seed, height, stem, cap, spots, radius, gills, size=29):
    form = Form(seed, size, height + 10)
    pick, c = form.pick, size // 2
    bend, turn = pick.uniform(1, 4), pick.uniform(0, math.tau)
    thick = 1.3 + radius / 7

    def middle(y):
        t = max(0, y - BURIED) / (height - BURIED)
        return c + math.cos(turn) * bend * t * t, c + math.sin(turn) * bend * t * t

    for y in range(DEEP, height + 1):
        t = max(0, y - BURIED) / (height - BURIED)
        form.ball(middle(y)[0], y, middle(y)[1], thick * (1.35 - 0.5 * t), stem)
    x0, z0 = middle(height)
    for x in range(size):
        for z in range(size):
            d = math.hypot(x - x0, z - z0) / radius
            if d <= 1:
                top = height + 6 * math.sqrt(1 - d * d) - 2
                for y in range(round(top) - 1, round(top) + 1):
                    form.set(x, y, z, spots if pick.random() < 0.09 else cap)
                if d > 0.86:
                    form.set(x, round(top) - 2, z, cap)
                elif d > 0.2 and int(math.atan2(z - z0, x - x0) * radius * 0.7) % 3 == 0:
                    form.set(x, round(top) - 2, z, gills)
    for shelf in range(3):
        y = BURIED + (height - BURIED) * (0.3 + 0.2 * shelf)
        angle = pick.uniform(0, math.tau)
        x, z = middle(y)
        form.ball(x + math.cos(angle) * thick * 1.6, y, z + math.sin(angle) * thick * 1.6, radius * 0.28, cap, flat=0.3)
    return form, None


def ribs(seed, count, high, wide, bone, size=31):
    """The rib cage of something enormous, half buried, with its spine."""
    form = Form(seed, size, BURIED + high + 4)
    c = size // 2
    for z in range(1, size - 1):
        arch = 2.0 * math.sin(z / size * math.pi)
        form.ball(c, BURIED + high * (0.72 + 0.1 * arch), z, 1.6, bone)
    for index in range(count):
        z = 3 + index * (size - 7) / max(1, count - 1)
        scale = 0.65 + 0.35 * math.sin((index + 1) / (count + 1) * math.pi)
        for side in (-1, 1):
            last = None
            for step in range(26):
                a = step / 25 * math.pi * 0.92
                point = (c + side * math.sin(a) * wide * scale, BURIED + high * scale * (0.42 + 0.5 * math.cos(a)), z + step * 0.08)
                if last:
                    form.limb(last, point, 1.1, 1.0, bone)
                last = point
    return form, None


def skull(seed, scale, bone, eye, size=27):
    form = Form(seed, size, 56)
    c, y0 = size // 2, BURIED + 6 * scale
    form.ball(c, y0, c + 2, 8 * scale, bone, flat=0.85)
    form.ball(c, y0 - 3 * scale, c - 5 * scale, 5 * scale, bone, flat=0.7)
    for side in (-1, 1):
        form.ball(c + side * 3.4 * scale, y0 + 0.5, c - 5.5 * scale, 2.3 * scale, eye)
        form.limb((c + side * 6 * scale, y0 + 4 * scale, c + 4), (c + side * 11 * scale, y0 + 13 * scale, c + 8), 1.6, 0.5, bone)
    for x in range(-4, 5, 2):
        form.limb((c + x * scale * 0.8, y0 - 4 * scale, c - 9 * scale), (c + x * scale * 0.8, y0 - 7 * scale, c - 9 * scale), 0.9, 0.5, bone)
    for (x, y, z) in [key for key in form.blocks if key[1] < DEEP]:
        del form.blocks[x, y, z]
    return form, None


def crystals(seed, height, count, blocks, glow, size=25):
    """A cluster of six-sided crystals that point in different directions."""
    form = Form(seed, size, height)
    pick, c = form.pick, size // 2
    for index in range(count):
        angle = index * 2.4 + pick.uniform(-0.4, 0.4)
        far = 0 if index == 0 else pick.uniform(3.5, 6)
        tall = (height - BURIED - 2) * (1 if index == 0 else pick.uniform(0.35, 0.7))
        width = (2.9 if index == 0 else pick.uniform(1.4, 2.2)) * height / 48
        lean = 0.10 if index == 0 else pick.uniform(0.25, 0.5)
        x0, z0 = c + math.cos(angle) * far, c + math.sin(angle) * far
        block = blocks[index % len(blocks)]
        for y in range(DEEP, int(BURIED + tall)):
            t = max(0, y - BURIED)
            x1, z1 = x0 + math.cos(angle) * lean * t, z0 + math.sin(angle) * lean * t
            r = width if t < tall - width * 2.2 else width * max(0.0, (tall - t) / (width * 2.2))
            for x in range(size):
                for z in range(size):
                    if max(abs((x - x1) * math.cos(k * math.pi / 3) + (z - z1) * math.sin(k * math.pi / 3)) for k in range(3)) <= r + 0.25:
                        form.set(x, y, z, glow if pick.random() < 0.06 else block)
    return form, None


def coral(seed, height, colors, size=25):
    form = Form(seed, size, height)
    pick, c = form.pick, size // 2

    def grow(point, angle, rise, length, thick, color, level):
        end = (point[0] + math.cos(angle) * length, point[1] + rise * length, point[2] + math.sin(angle) * length)
        form.limb(point, end, thick, thick * 0.7, color)
        if level:
            for turn in (-0.9, 0.2, 1.0):
                grow(end, angle + turn + pick.uniform(-0.3, 0.3), pick.uniform(0.7, 1.6), length * 0.72, thick * 0.7, color, level - 1)

    for index in range(3):
        angle = index * math.tau / 3 + pick.uniform(0, 1)
        color = colors[index % len(colors)]
        start = (c + math.cos(angle) * 3, DEEP, c + math.sin(angle) * 3)
        base = (start[0], BURIED, start[2])
        form.limb(start, base, 2, 2, color)
        grow(base, angle, 1.4, (height - BURIED) * 0.28, 1.6, color, 2)
    return form, None


def rod(seed, height, metal, trim, size=15):
    """A monolith that attracts lightning."""
    form = Form(seed, size, height + 3)
    pick, c = form.pick, size // 2
    for y in range(DEEP, height):
        t = max(0, y - BURIED) / (height - BURIED)
        r = 3 if t < 0.25 else 2 if t < 0.7 else 1
        for x in range(-r, r + 1):
            for z in range(-r, r + 1):
                if abs(x) + abs(z) <= r * 1.6:
                    ring = (y - BURIED) % 9 == 0 and max(abs(x), abs(z)) == r
                    form.set(c + x, y, c + z, trim if ring else metal(form))
    for y in range(3):
        form.set(c, height + y, c, "lightning_rod[facing=up,powered=false,waterlogged=false]")
    for _ in range(5):
        angle = pick.uniform(0, math.tau)
        x, z = c + math.cos(angle) * 5, c + math.sin(angle) * 5
        form.limb((x, DEEP, z), (x + math.cos(angle), BURIED + pick.randint(3, 8), z + math.sin(angle)), 1.2, 0.6, metal)
    return form, None


def meteor(seed, radius, shell, core, size=27):
    form = Form(seed, size, BURIED + radius * 2 + 8)
    c = size // 2
    form.ball(c, BURIED + radius * 0.4, c, radius, shell)
    form.ball(c, BURIED + radius * 0.4, c, radius * 0.55, core)
    for _ in range(9):
        angle = form.pick.uniform(0, math.tau)
        far = form.pick.uniform(radius + 1, size / 2 - 2)
        form.ball(c + math.cos(angle) * far, BURIED, c + math.sin(angle) * far, form.pick.uniform(1, 2.2), shell)
    for key in [key for key in form.blocks if key[1] < DEEP]:
        del form.blocks[key]
    return form, None


def vent(seed, height, radius, rock, glow, size=25):
    """A small volcano with a pipe full of lava."""
    form = Form(seed, size, height)
    c = size // 2
    for y in range(DEEP, height):
        t = max(0, y - BURIED) / (height - BURIED)
        r = 1.7 + (radius - 1.7) * (1 - t) ** 1.6
        for x in range(size):
            for z in range(size):
                d = math.hypot(x - c, z - c) * form.pick.uniform(0.93, 1.07)
                if d <= r + 1:
                    inside = d < 1.3 and y < height - 1
                    form.set(x, y, z, "lava" if inside else glow if form.pick.random() < 0.10 else rock(form))
    return form, None


def bramble(seed, height, wood, thorn, size=31):
    """Thick thorny vines that loop out of the ground."""
    form = Form(seed, size, height)
    pick, c = form.pick, size // 2
    for index in range(4):
        angle = index * math.tau / 4 + pick.uniform(0, 1)
        far = pick.uniform(7, 12)
        high = (height - BURIED - 4) * pick.uniform(0.55, 1)
        last = None
        for step in range(40):
            t = step / 39
            side = far * math.cos(t * math.pi)
            twist = 2.5 * math.sin(t * 9 + index)
            point = (c + math.cos(angle) * side + math.sin(angle) * twist,
                     BURIED - 6 + (high + 6) * math.sin(t * math.pi), c + math.sin(angle) * side - math.cos(angle) * twist)
            if last:
                form.limb(last, point, 1.3, 1.3, wood)
                if step % 3 == 0:
                    a = pick.uniform(0, math.tau)
                    form.limb(point, (point[0] + math.cos(a) * 3, point[1] + pick.uniform(-1, 2), point[2] + math.sin(a) * 3), 0.7, 0.4, thorn)
            last = point
    for key in [key for key in form.blocks if key[1] < DEEP]:
        del form.blocks[key]
    return form, None


def log(name):
    return f"{name}[axis=y]"


def leaves(name):
    return f"{name}[distance=1,persistent=true,waterlogged=false]"


STEM = "mushroom_stem[down=true,east=true,north=true,south=true,up=true,west=true]"


def everything():
    """All families: name -> list of (blocks, cracks or None)."""
    bone = "bone_block[axis=y]"
    basalt = mix((log("basalt"), 5), ("smooth_basalt", 3), ("blackstone", 3))
    return {
        "void_spire": shards(1, "blackstone", "obsidian", "crying_obsidian", ("cobbled_deepslate", "smooth_basalt")),
        "ice_spire": shards(11, "packed_ice", "blue_ice", "blue_ice", ("snow_block", "packed_ice"), 1.05, 0.95),
        "obsidian_shard": shards(21, "obsidian", "obsidian", "magma_block", ("blackstone", "crying_obsidian"), 0.8, 0.9),
        "chalk_needle": shards(31, "calcite", "diorite", "white_terracotta", ("diorite", "smooth_quartz"), 0.75, 1.1),
        "blackglass_shard": shards(41, "obsidian", "black_stained_glass", "shroomlight", ("blackstone", "smooth_basalt"), 1.0, 1.0),
        "end_shard": shards(51, "end_stone", "purpur_block", "crying_obsidian", ("end_stone_bricks", "end_stone"), 0.9, 0.9),
        "red_spire": shards(61, "red_sandstone", "terracotta", "orange_terracotta", ("red_terracotta", "brown_terracotta"), 0.85, 1.1),
        "crystal_spire": [crystals(71 + n, h, k, ("amethyst_block", "calcite", "purple_stained_glass"), "sea_lantern")
                          for n, (h, k) in enumerate(((56, 6), (48, 7), (42, 5), (36, 6)))],
        "azure_crystal": [crystals(81 + n, h, k, ("light_blue_stained_glass", "prismarine_bricks", "diamond_ore"), "sea_lantern")
                          for n, (h, k) in enumerate(((46, 5), (40, 6), (34, 5)))],
        "star_crystal": [crystals(91 + n, h, k, ("magenta_stained_glass", "purpur_block", "blue_stained_glass"), "end_rod[facing=up]")
                         for n, (h, k) in enumerate(((46, 5), (40, 4), (34, 5)))],
        "elder_tree": [tree(101 + n, h, r, log("dark_oak_wood"), leaves("dark_oak_leaves"), 8.5, 7, hanging="vine[east=true,north=false,south=false,up=false,west=false]")
                       for n, (h, r) in enumerate(((58, 3.4), (52, 3.0), (46, 2.6)))],
        "world_tree": [tree(111 + n, h, r, mix((log("mangrove_wood"), 8), ("moss_block", 2)),
                            mix((leaves("azalea_leaves"), 5), (leaves("flowering_azalea_leaves"), 2), (leaves("oak_leaves"), 3)),
                            9.5, 8, roots=8, glow="shroomlight", hanging="vine[east=true,north=false,south=false,up=false,west=false]")
                       for n, (h, r) in enumerate(((66, 4.4), (60, 4.0), (52, 3.4)))],
        "petrified_tree": [tree(121 + n, h, r, mix(("stone", 4), ("andesite", 3), ("tuff", 3), ("smooth_basalt", 1)), None, 0, 7, bare=True, lean=4)
                           for n, (h, r) in enumerate(((54, 3.2), (46, 3.0), (38, 2.6)))],
        "drowned_tree": [tree(131 + n, h, r, log("stripped_dark_oak_wood"), None, 0, 6, bare=True, lean=5, hanging="pale_hanging_moss[tip=false]", size=25)
                         for n, (h, r) in enumerate(((42, 1.7), (37, 1.5), (33, 1.3)))],
        "astral_tree": [tree(141 + n, h, r, log("crimson_hyphae"), mix((leaves("cherry_leaves"), 7), ("purple_stained_glass", 1)), 7, 5, glow="sea_lantern", size=27)
                        for n, (h, r) in enumerate(((46, 2.2), (40, 1.9)))],
        "thorn_vine": [bramble(151 + n, h, mix((log("stripped_mangrove_wood"), 3), (log("mangrove_wood"), 5), ("moss_block", 1)), log("dark_oak_wood"))
                       for n, h in enumerate((44, 38, 34))],
        "glow_mushroom": [mushroom(161 + n, h, STEM, "light_blue_terracotta", "sea_lantern", r, "shroomlight")
                          for n, (h, r) in enumerate(((44, 8), (38, 7), (33, 6)))],
        "abyss_mushroom": [mushroom(171 + n, h, STEM, c, "shroomlight", r, "purple_wool")
                           for n, (h, r, c) in enumerate(((58, 12, "warped_wart_block"), (50, 11, "purple_terracotta"), (42, 9, "warped_wart_block"), (36, 8, "blue_terracotta")))],
        "crimson_spire": [mushroom(181 + n, h, log("crimson_hyphae"), "nether_wart_block", "shroomlight", r, "red_nether_bricks")
                          for n, (h, r) in enumerate(((66, 9), (56, 8), (46, 7)))],
        "giant_ribs": [ribs(191 + n, k, h, w, bone) for n, (k, h, w) in enumerate(((6, 24, 12), (5, 18, 10), (7, 20, 11)))],
        "giant_skull": [skull(195 + n, s, bone, e) for n, (s, e) in enumerate(((1.0, "black_concrete"), (0.85, "soul_sand")))],
        "red_coral": [coral(201 + n, h, ("fire_coral_block", "red_terracotta", "tube_coral_block" if n else "fire_coral_block"))
                      for n, h in enumerate((44, 38, 34))],
        "reef_coral": [coral(211 + n, h, ("brain_coral_block", "horn_coral_block", "bubble_coral_block")) for n, h in enumerate((38, 34, 31))],
        "storm_rod": [rod(221 + n, h, mix(("exposed_copper", 4), ("weathered_copper", 2), ("polished_deepslate", 5)), "chiseled_copper")
                      for n, h in enumerate((50, 42, 35))],
        "meteor": [meteor(231 + n, r, mix(("blackstone", 5), ("magma_block", 2), ("tuff", 3)), mix(("raw_iron_block", 5), ("obsidian", 3), ("ancient_debris", 0.05)))
                   for n, r in enumerate((7, 5, 6))],
        "star_meteor": [meteor(241 + n, r, mix(("obsidian", 5), ("crying_obsidian", 2), ("end_stone", 3)), mix(("purpur_block", 5), ("amethyst_block", 3), ("raw_gold_block", 0.3)))
                        for n, r in enumerate((7, 5, 6))],
        "fire_vent": [vent(251 + n, h, r, basalt, "magma_block") for n, (h, r) in enumerate(((44, 10), (38, 9), (33, 7)))],
        "chorus_pillar": [tree(261 + n, h, r, mix(("purpur_block", 5), ("purpur_pillar[axis=y]", 4)), "magenta_stained_glass", 5, 8, roots=4, glow="end_rod[facing=down]", lean=3)
                          for n, (h, r) in enumerate(((58, 2.4), (50, 2.2), (42, 1.9)))],
        "sculk_pillar": shards(271, "deepslate", "sculk", "sculk", ("bone_block[axis=y]", "sculk"), 0.7, 0.9),
        "ash_pillar": shards(281, "smooth_basalt", "blackstone", "magma_block", ("basalt[axis=y]", "gravel"), 0.8, 1.2),
    }
