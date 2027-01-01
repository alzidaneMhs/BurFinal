"""The shape of the land. Every terrain has a cell on a map of two slow noises, and splines blend the cells."""

from . import noise

# Slow noises that decide which terrain is where. One period of 4096 blocks.
REGION = {"firstOctave": -12, "amplitudes": [1.0, 1.0, 0.5, 0.25]}
CAVE_REGION = {"firstOctave": -11, "amplitudes": [1.0, 0.8, 0.4]}

NOISES = {
    "region_t": REGION, "region_c": REGION, "cave_a": CAVE_REGION, "cave_b": CAVE_REGION,
    "mountain": {"firstOctave": -9, "amplitudes": [1.0, 0.5, 0.25]},
    "terrace": {"firstOctave": -9, "amplitudes": [1.0, 0.35]},
    "needle": {"firstOctave": -6, "amplitudes": [1.0, 0.4]},
    "canyon": {"firstOctave": -9, "amplitudes": [1.0, 0.5, 0.2]},
    "sink": {"firstOctave": -7, "amplitudes": [1.0, 0.5]},
    "hills": {"firstOctave": -8, "amplitudes": [1.0, 0.6, 0.3, 0.15]},
    "isle_low": {"firstOctave": -8, "amplitudes": [1.0, 0.8, 0.4]},
    "isle_high": {"firstOctave": -7, "amplitudes": [1.0, 0.6, 0.3]},
    "isle_level": {"firstOctave": -9, "amplitudes": [1.0, 0.5]},
    "web": {"firstOctave": -8, "amplitudes": [1.0, 0.4]},
    "land": {"firstOctave": -9, "amplitudes": [1.0, 1.0, 0.6, 0.3]},
    "cavern": {"firstOctave": -7, "amplitudes": [1.0, 0.7, 0.35]},
    "hall": {"firstOctave": -6, "amplitudes": [1.0, 0.5]},
}

DEFAULTS = {"base": 70, "factor": 5.0, "hills": 0, "ridge": 0, "jag": 0, "terrace": 0, "needle": 0, "canyon": 0,
            "sink": 0, "isle": -1, "web": -1, "mono": -1, "land": 0.0}


def df(kind, **fields):
    return {"type": f"minecraft:{kind}", **fields}


def add(*terms):
    result = terms[0]
    for term in terms[1:]:
        result = df("add", argument1=result, argument2=term)
    return result


def mul(*terms):
    result = terms[0]
    for term in terms[1:]:
        result = df("mul", argument1=result, argument2=term)
    return result


def least(a, b):
    return df("min", argument1=a, argument2=b)


def most(a, b):
    return df("max", argument1=a, argument2=b)


def clamp(value, low, high):
    return df("clamp", input=value, min=low, max=high)


def sample(name, xz=1.0, y=0.0):
    return df("noise", noise=name if ":" in name else f"burfinal:{name}", xz_scale=xz, y_scale=y)


def gradient(y1, v1, y2, v2):
    return df("y_clamped_gradient", from_y=y1, to_y=y2, from_value=v1, to_value=v2)


def flat(value):
    """Calculated once for every fourth column instead of for every block."""
    return df("flat_cache", argument=df("cache_2d", argument=value))


def points(coordinate, values, slope=0.0):
    return {"coordinate": coordinate,
            "points": [{"location": round(x, 4), "value": v, "derivative": slope} for x, v in values]}


def curve(coordinate, *values):
    return df("spline", spline=points(coordinate, values))


def choose(value, low, high, inside, outside):
    return df("range_choice", input=value, min_inclusive=low, max_exclusive=high, when_in_range=inside,
              when_out_of_range=outside)


class Map:
    """The cells of one dimension: rows along the first slow noise, and terrains along the second within every row."""

    def __init__(self, folder, rows, axes, settings):
        self.folder, self.rows, self.axes, self.settings = folder, rows, axes, settings
        self.noises = [axis.split("/")[1] for axis in axes]
        self.row_ranges = self.ranges(noise.limits(settings, [weight for weight, _ in rows]))
        self.cell_ranges = [self.ranges(noise.limits(settings, [cell["share"] for cell in cells])) for _, cells in rows]

    @staticmethod
    def ranges(limits):
        """The outermost cells are open. For the splines they end a bit behind the last limit."""
        if not limits:
            return [(-0.5, 0.5)]
        edges = [limits[0] - 0.35, *limits, limits[-1] + 0.35]
        return list(zip(edges, edges[1:]))

    def parameters(self):
        """The ranges of both noises for every cell, for the biome source."""
        for row, ((low, high), (_, cells)) in enumerate(zip(self.row_ranges, self.rows)):
            first = -2.0 if row == 0 else low
            last = 2.0 if row == len(self.rows) - 1 else high
            for index, ((left, right), cell) in enumerate(zip(self.cell_ranges[row], cells)):
                yield cell, (first, last), (-2.0 if index == 0 else left, 2.0 if index == len(cells) - 1 else right)

    def blend(self, name, scale=1.0):
        """A value that every terrain has for itself, with smooth borders."""
        outer = []
        for (low, high), ranges, (_, cells) in zip(self.row_ranges, self.cell_ranges, self.rows):
            inner = []
            for (left, right), cell in zip(ranges, cells):
                value = cell["shape"].get(name, DEFAULTS.get(name))
                # Few places lie far beyond the last border, so a terrain at the end of its row has to be complete soon after it.
                start = 0.14 if cell is cells[-1] else 0.27
                end = 0.86 if cell is cells[0] else 0.73
                steps = value if isinstance(value, list) else [(start, value), (end, value)]
                inner += [(left + (right - left) * at, round(step * scale, 5)) for at, step in steps]
            same = {value for _, value in inner}
            line = same.pop() if len(same) == 1 else points(self.axes[1], inner)
            first, last = cells is self.rows[0][1], cells is self.rows[-1][1]
            outer += [(low + (high - low) * (0.14 if last else 0.27), line), (low + (high - low) * (0.86 if first else 0.73), line)]
        if all(line == outer[0][1] and not isinstance(line, dict) for _, line in outer):
            return outer[0][1]
        return df("spline", spline=points(self.axes[0], outer))

    def uses(self, name):
        return any(cell["shape"].get(name, DEFAULTS[name]) != DEFAULTS[name] for _, cells in self.rows for cell in cells)


def region(name):
    return df("flat_cache", argument=df("shifted_noise", noise=f"burfinal:{name}", shift_x="minecraft:shift_x", shift_y=0.0,
                                        shift_z="minecraft:shift_z", xz_scale=1.0, y_scale=0.0))


def height(cells, prefix, top):
    """The height of the ground in blocks. Mountains, terraces, needles and canyons are added to the base of a terrain."""
    def distance(name, xz=1.0):
        return df("cache_2d", argument=df("abs", argument=sample(name, xz)))

    forms = {
        "hills": sample("hills"),
        # Sharp lines on top, and wide valleys.
        "ridge": curve(distance("mountain"), (0, 1.0), (0.06, 0.8), (0.16, 0.5), (0.32, 0.17), (0.55, 0.0)),
        "terrace": curve(sample("terrace", 1.35), (-0.4, 0.0), (-0.38, 0.17), (-0.23, 0.18), (-0.21, 0.35), (-0.06, 0.36), (-0.04, 0.54),
                         (0.11, 0.55), (0.13, 0.73), (0.28, 0.75), (0.3, 0.98), (0.6, 1.0)),
        "needle": curve(sample("needle"), (0.18, 0.0), (0.34, 0.25), (0.46, 0.7), (0.62, 1.0)),
        "canyon": curve(distance("canyon", 1.5), (0.0, -1.0), (0.045, -0.93), (0.085, -0.25), (0.12, 0.0)),
        "sink": curve(sample("sink"), (0.2, 0.0), (0.3, -0.35), (0.38, -0.9), (0.55, -1.0)),
    }
    extra = [mul(cells.blend(name), form) for name, form in forms.items() if cells.uses(name)]
    total = cells.blend("base")
    if extra:
        total = add(total, mul("burfinal:profile/relief", add(*extra)))
    return flat(clamp(total, -40.0, top))


def island_mask(gate, mask):
    """Above 0 where an island is."""
    return add(mask, mul(0.3, gate), -0.42)


def sky(gate, mask, level, thick, rough, base):
    """Islands in the air: flat on top, and deeper below where they are wide. Costs nothing where the gate is closed."""
    depth = flat(mul(thick, island_mask(gate, mask)))
    top = flat(add(level, mul(0.12, depth)))
    above = mul(0.085, add(top, mul(-1.0, "minecraft:y")))
    below = mul(0.1, add("minecraft:y", mul(-1.0, top), depth))
    return choose(gate, 0.02, 10.0, add(least(above, below), mul(rough, base)), -1.0)


def slides(value, bottom, top):
    """Solid ground at the bottom of the world and air at its top."""
    if top:
        value = add(-0.078125, mul(gradient(top[0], 1.0, top[1], 0.0), add(0.078125, value)))
    if bottom:
        value = add(0.1171875, mul(gradient(bottom[0], 0.0, bottom[1], 1.0), add(-0.1171875, value)))
    return value


def solid(slope, base):
    """Ground with overhangs. The noise for those is slow, so it is only asked where it can make a difference."""
    plain = mul(4.0, df("quarter_negative", argument=slope))
    return choose(slope, -1.3, 0.75, add(plain, base), plain)


def finish(value):
    return df("squeeze", argument=mul(0.64, df("interpolated", argument=df("blend_density", argument=value))))


def overworld(cells, caves):
    """All functions of the Overworld, and its noise router."""
    at = "burfinal:overworld/"
    base = "minecraft:overworld/base_3d_noise"
    files = {"region_t": region("region_t"), "region_c": region("region_c"), "cave_a": region("cave_a"),
             "cave_b": region("cave_b")}
    files["height"] = height(cells, at, 292.0)
    files["factor"] = flat(cells.blend("factor"))
    files["depth"] = mul(0.0078125, add(at + "height", mul(-1.0, "minecraft:y")))
    jagged = mul(flat(cells.blend("jag", 0.0078125)), df("half_negative", argument=sample("minecraft:jagged", 1500.0)))
    files["slope"] = df("cache_once", argument=mul(add(at + "depth", jagged), at + "factor"))
    files["ground"] = df("cache_once", argument=solid(at + "slope", base))

    # Caves. Every region below the ground has its own chambers: how open, at which height, and how high.
    def cave(name, scale=1.0):
        return flat(caves.blend(name, scale))

    chambers = add(mul(cave("limit"), 1.0), mul(-1.0, sample("cavern", 1.0, 1.7)))
    window = mul(0.045, most(0.0, add(df("abs", argument=add("minecraft:y", mul(-1.0, cave("middle")))), mul(-1.0, cave("reach")))))
    closed = clamp(add(1.5, mul(-0.64, at + "ground")), 0.0, 0.5)
    pillars = choose("minecraft:overworld/caves/pillars", -1000000.0, 0.03, -1000000.0, "minecraft:overworld/caves/pillars")
    halls = add(-0.085, most(df("abs", argument=sample("hall", 1.0, 1.4)), df("abs", argument=sample("cavern", 1.6, 2.2))))
    labyrinth = choose(cave("maze"), 0.5, 10.0, add(mul(1.6, halls), window), 1.0)
    files["caverns"] = df("cache_once", argument=least(add(chambers, window, closed), labyrinth))
    tunnels = add("minecraft:overworld/caves/spaghetti_2d", "minecraft:overworld/caves/spaghetti_roughness_function")
    entrances = "minecraft:overworld/caves/entrances"
    deep = most(least(least(at + "caverns", entrances), tunnels), pillars)
    ground = choose(at + "ground", -1000000.0, 1.5625, least(at + "ground", mul(5.0, entrances)), deep)

    files["isle_gate"] = flat(mul(cells.blend("isle"), "burfinal:profile/islands"))
    files["web_gate"] = flat(cells.blend("web"))
    files["mono_gate"] = flat(cells.blend("mono"))
    files["islands"] = most(
        sky(at + "isle_gate", sample("isle_low"), add(178.0, mul(45.0, sample("isle_level"))), 120.0, 0.45, base),
        sky(at + "isle_gate", sample("isle_high"), add(246.0, mul(30.0, sample("isle_level", 1.7))), 100.0, 0.3, base))
    level = flat(add(176.0, mul(45.0, sample("isle_level"))))
    web = flat(add(9.0, mul(-95.0, df("abs", argument=sample("web")))))
    files["bridges"] = choose(at + "web_gate", 0.02, 10.0, add(least(
        mul(0.12, add(level, mul(-1.0, "minecraft:y"))), mul(0.12, add("minecraft:y", mul(-1.0, level), web))), mul(0.2, base)), -1.0)
    # Columns that hang in the air: a needle that is cut off below and above.
    column = mul(3.2, add(sample("needle", 1.25), -0.36))
    low = flat(add(112.0, mul(60.0, sample("sink", 0.8))))
    files["monoliths"] = choose(at + "mono_gate", 0.02, 10.0, add(least(least(
        column, mul(0.06, add("minecraft:y", mul(-1.0, low)))), mul(0.05, add(low, 88.0, mul(-1.0, "minecraft:y")))), mul(0.12, base)), -1.0)
    sky_parts = most(most(at + "islands", at + "bridges"), at + "monoliths")
    files["final"] = finish(slides(most(ground, sky_parts), (-64, -40), (296, 312)))

    files["preliminary"] = flat(add(at + "height", mul(-1.0, cells.blend("margin"))))
    flood = add(mul(0.55, sample("minecraft:aquifer_fluid_level_floodedness", 1.0, 0.67)), cave("flood"))
    router = {
        "barrier": sample("minecraft:aquifer_barrier", 1.0, 0.5),
        "fluid_level_floodedness": flood,
        "fluid_level_spread": sample("minecraft:aquifer_fluid_level_spread", 1.0, 0.7142857142857143),
        # Minecraft asks this one at a scaled down position, so it cannot depend on the terrain. Lava comes from the bottom of the world.
        "lava": 0.0,
        "temperature": at + "region_t", "vegetation": at + "region_c", "continents": 0.0, "erosion": at + "cave_a",
        "ridges": at + "cave_b", "depth": at + "depth", "preliminary_surface_level": at + "preliminary",
        "final_density": at + "final"}
    return files, router


def nether(cells):
    at = "burfinal:nether/"
    base = "minecraft:nether/base_3d_noise"
    files = {"region_t": region("region_t"), "region_c": region("region_c")}
    files["height"] = height(cells, at, 210.0)
    files["depth"] = mul(0.0078125, add(at + "height", mul(-1.0, "minecraft:y")))
    files["slope"] = df("cache_once", argument=mul(at + "depth", flat(cells.blend("factor"))))
    files["ground"] = solid(at + "slope", base)
    files["web_gate"] = flat(cells.blend("web"))
    level = flat(add(104.0, mul(34.0, sample("isle_level", 1.5))))
    web = flat(add(11.0, mul(-90.0, df("abs", argument=sample("web")))))
    files["bridges"] = choose(at + "web_gate", 0.02, 10.0, add(least(
        mul(0.12, add(level, mul(-1.0, "minecraft:y"))), mul(0.12, add("minecraft:y", mul(-1.0, level), web))), mul(0.25, base)), -1.0)
    files["final"] = finish(slides(most(at + "ground", at + "bridges"), (0, 20), (224, 240)))
    router = {"temperature": at + "region_t", "vegetation": at + "region_c", "depth": at + "depth", "final_density": at + "final"}
    return files, router


def end(cells):
    at = "burfinal:end/"
    base = "minecraft:end/base_3d_noise"
    files = {"region_t": region("region_t"), "region_c": region("region_c")}
    # How far inside of the land a place is. Below 0 there is only the void.
    files["land"] = flat(add(sample("land"), cells.blend("land")))
    files["height"] = height(cells, at, 210.0)
    top = flat(add(at + "height", curve(at + "land", (0.0, -26.0), (0.12, -7.0), (0.3, 0.0))))
    thick = flat(curve(at + "land", (-0.1, -40.0), (0.0, 0.0), (0.1, 22.0), (0.35, 62.0), (0.8, 105.0)))
    files["depth"] = mul(0.0078125, add(top, mul(-1.0, "minecraft:y")))
    above = mul(mul(4.0, flat(cells.blend("factor"))), at + "depth")
    below = mul(0.09, add("minecraft:y", mul(-1.0, top), thick))
    files["ground"] = choose(at + "land", -0.1, 10.0, add(least(above, below), mul(0.5, base)), -1.0)
    files["isle_gate"] = flat(mul(cells.blend("isle"), "burfinal:profile/islands"))
    files["islands"] = sky(at + "isle_gate", sample("isle_high"), add(150.0, mul(48.0, sample("isle_level", 1.6))), 130.0, 0.25, base)
    files["final"] = finish(slides(most(at + "ground", at + "islands"), None, (224, 240)))
    # Islands also count as land, or nothing would grow on them.
    files["shore"] = flat(most(at + "land", choose(at + "isle_gate", 0.02, 10.0, island_mask(at + "isle_gate", sample("isle_high")), -1.0)))
    router = {"temperature": at + "region_t", "vegetation": at + "region_c", "continents": at + "shore", "depth": at + "depth",
              "final_density": at + "final"}
    return files, router


EMPTY_ROUTER = {name: 0.0 for name in (
    "barrier", "fluid_level_floodedness", "fluid_level_spread", "lava", "temperature", "vegetation", "continents", "erosion",
    "depth", "ridges", "preliminary_surface_level", "final_density", "vein_toggle", "vein_ridged", "vein_gap")}
