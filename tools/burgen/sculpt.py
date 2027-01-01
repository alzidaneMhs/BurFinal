"""Sculpts bosses from boxes and paints them, for the resource pack.

Everything is measured in pixels of the design: x to the left of the boss, y up from its feet and z to the front. A bone is one item display, so it can move by itself. Boxes are
given in the resting pose, as if no bone was turned.
"""

import colorsys
import contextlib
import hashlib
import math
import zlib

import numpy

# How far a box may be from the pivot of its bone. The item models of Minecraft end there.
REACH = 24
MIRROR = numpy.diag((-1.0, 1.0, 1.0))
SIDES = ("north", "south", "west", "east", "up", "down")
# What a boss's left, front and so on are called in an item model, where north is the front.
FACE = {"front": "north", "back": "south", "left": "west", "right": "east", "top": "up", "bottom": "down"}


# --- Colors ---

def rgb(color):
    return tuple(int(color[i:i + 2], 16) for i in (1, 3, 5))


def ramp(color, steps=9, contrast=1.0):
    """From shadow to light. Shadows drift to violet and lights to yellow, as painters do it."""
    hue, light, full = colorsys.rgb_to_hls(*(part / 255 for part in rgb(color)))
    result = []
    for step in range(steps):
        tone = (step / (steps - 1) - 0.5) * 2 * contrast
        aim, pull = (0.72, -tone * 0.10) if tone < 0 else (0.14, tone * 0.08)
        way = ((aim - hue + 0.5) % 1) - 0.5
        shifted = (hue + way * pull) % 1 if full > 0.04 else hue
        lit = light * (1 + tone * 0.62) if tone < 0 else light + (1 - light) * tone * 0.42
        result.append([round(part * 255) for part in colorsys.hls_to_rgb(shifted, min(1, lit), min(1, full * (1 + 0.12 * -tone)))])
    return numpy.array(result, dtype=numpy.uint8)


def smooth(shape, cells, random):
    """Soft noise from 0 to 1."""
    high, wide = shape
    grid = random.random((max(2, math.ceil(high / cells) + 2), max(2, math.ceil(wide / cells) + 2)))
    y, x = numpy.arange(high) / cells, numpy.arange(wide) / cells
    j, i = y.astype(int), x.astype(int)
    v, u = (y - j)[:, None], (x - i)[None, :]
    v, u = v * v * (3 - 2 * v), u * u * (3 - 2 * u)
    a, b, c, d = grid[numpy.ix_(j, i)], grid[numpy.ix_(j, i + 1)], grid[numpy.ix_(j + 1, i)], grid[numpy.ix_(j + 1, i + 1)]
    return (a * (1 - u) + b * u) * (1 - v) + (c * (1 - u) + d * u) * v


class Skin:
    """Paints one side of a box."""

    def __init__(self, color, tones, contrast=1.0, after=()):
        self.color, self.tones, self.contrast, self.after = color, tones, contrast, tuple(after)

    def then(self, change):
        return Skin(self.color, self.tones, self.contrast, (*self.after, change))

    def paint(self, wide, high, side, random):
        tone = self.tones((high, wide), side, random)
        colors = ramp(self.color, contrast=self.contrast)
        image = numpy.empty((high, wide, 4), dtype=numpy.uint8)
        image[..., :3] = colors[numpy.clip((tone * len(colors)).astype(int), 0, len(colors) - 1)]
        image[..., 3] = 255
        for change in self.after:
            change(image, side, random)
        return image

    # What can be added to any of them.

    def trim(self, color, edges="tblr", sides=None, wide=1):
        """A border."""
        def change(image, side, random):
            if sides and side not in sides:
                return
            colors = ramp(color)
            high, across = image.shape[:2]
            if side in ("up", "down") and "t" not in edges:
                return
            if "t" in edges:
                image[:wide, :, :3] = colors[6]
            if "b" in edges:
                image[max(0, high - wide):, :, :3] = colors[4]
            if "l" in edges and across > 3:
                image[:, :wide, :3] = colors[5]
            if "r" in edges and across > 3:
                image[:, across - wide:, :3] = colors[3]
        return self.then(change)

    def cracks(self, color, many=2, sides=None):
        """Thin lines that wander over the surface."""
        def change(image, side, random):
            if sides and side not in sides:
                return
            colors = ramp(color)
            high, wide = image.shape[:2]
            if high < 4 or wide < 3:
                return
            for _ in range(max(1, round(many * wide * high / 120))):
                x, y = random.integers(wide), random.integers(high)
                way = random.random() * math.tau
                for step in range(int(random.integers(4, 6 + max(wide, high) // 2))):
                    if 0 <= int(y) < high and 0 <= int(x) < wide:
                        image[int(y), int(x), :3] = colors[7 if step % 3 else 5]
                    way += random.normal(0, 0.7)
                    x, y = x + math.cos(way), y + math.sin(way)
        return self.then(change)

    def dots(self, color, share=0.05, size=1, sides=None):
        def change(image, side, random):
            if sides and side not in sides:
                return
            colors = ramp(color)
            high, wide = image.shape[:2]
            for _ in range(round(share * wide * high / (size * size))):
                x, y = random.integers(max(1, wide - size + 1)), random.integers(max(1, high - size + 1))
                image[y:y + size, x:x + size, :3] = colors[5]
                image[y, x, :3] = colors[7]
        return self.then(change)

    def fade(self, color, start=0.5, end=1.0, strong=1.0):
        """Turns into another color from top to bottom."""
        def change(image, side, random):
            if side == "up" and start > 0:
                return
            high, wide = image.shape[:2]
            colors = ramp(color).astype(float)
            light = image[..., :3].astype(float).mean(axis=2, keepdims=True) / max(1, sum(rgb(self.color)) / 3)
            aim = numpy.clip(numpy.array(rgb(color), dtype=float) * numpy.clip(light, 0.45, 1.5), 0, 255)
            down = numpy.ones(high) if side == "down" else numpy.clip((numpy.arange(high) / max(1, high - 1) - start) / max(0.01, end - start), 0, 1)
            part = down[:, None, None] * strong
            # Rough, not soft: every pixel is either the one or the other, or halfway.
            part = numpy.clip(numpy.round(part * 3 + random.random((high, wide, 1)) - 0.5) / 3, 0, 1)
            image[..., :3] = image[..., :3] * (1 - part) + aim * part
        return self.then(change)

    def torn(self, share=0.5, sides=("north", "south", "east", "west")):
        """Leaves a ragged lower edge."""
        def change(image, side, random):
            if side not in sides:
                return
            high, wide = image.shape[:2]
            depth = max(1, round(high * share))
            now = random.integers(depth + 1)
            for x in range(wide):
                now = int(numpy.clip(now + random.integers(-2, 3), 0, depth))
                if now:
                    image[high - now:, x, 3] = 0
        return self.then(change)

    def clear(self, alpha):
        def change(image, side, random):
            image[..., 3] = numpy.minimum(image[..., 3], alpha)
        return self.then(change)


def shade(shape, side, random, noise=0.12, cells=4, slope=0.28, edge=0.13):
    """Light from above, a bright upper edge, dark lower edge, and a little noise."""
    high, wide = shape
    tone = numpy.full(shape, 0.56)
    if side == "up":
        tone += 0.12
    elif side == "down":
        tone -= 0.26
    else:
        tone += slope * (0.5 - numpy.arange(high) / max(1, high - 1))[:, None]
    tone += (smooth(shape, cells, random) - 0.5) * noise * 2 + (random.random(shape) - 0.5) * noise * 0.7
    if side not in ("up", "down") and min(shape) > 3:
        tone[0] += edge
        tone[-1] -= edge
        tone[:, 0] += edge * 0.4
        tone[:, -1] -= edge * 0.6
    return tone


def plain(color, noise=0.12, contrast=1.0):
    return Skin(color, lambda shape, side, random: shade(shape, side, random, noise), contrast)


def cloth(color, folds=0.13):
    def tones(shape, side, random):
        tone = shade(shape, side, random, 0.05)
        if side not in ("up", "down"):
            x = numpy.arange(shape[1])
            wave = numpy.sin(x * (1.1 + random.random() * 0.5) + random.random() * 6) + 0.5 * numpy.sin(x * 2.3 + random.random() * 6)
            tone += wave[None, :] * folds * numpy.linspace(0.35, 1, shape[0])[:, None]
        return tone
    return Skin(color, tones)


def plate(color, rivets=True, worn=0.08, contrast=1.15):
    """Forged metal."""
    def tones(shape, side, random):
        high, wide = shape
        tone = shade(shape, side, random, 0.04, slope=0.34, edge=0.24)
        tone += 0.10 * numpy.sin(numpy.arange(wide) / max(1, wide) * math.pi)[None, :]
        for _ in range(round(worn * wide * high / 6)):
            x, y = random.integers(wide), random.integers(high)
            tone[y, x:x + int(random.integers(1, 4))] += 0.18
        if rivets and high >= 6 and wide >= 6:
            for y in (1, high - 2):
                for x in (1, wide - 2):
                    tone[y, x] = 1.0
                    tone[min(high - 1, y + 1), x] -= 0.2
        return tone
    return Skin(color, tones, contrast)


def bands(color, size=4, contrast=1.1):
    """Segments of armor, one above the other."""
    def tones(shape, side, random):
        tone = shade(shape, side, random, 0.05, slope=0.2, edge=0.1)
        if side not in ("up", "down"):
            row = numpy.arange(shape[0]) % size
            tone += numpy.select([row == 0, row == size - 1], [0.24, -0.26], 0)[:, None]
        return tone
    return Skin(color, tones, contrast)


def mail(color):
    def tones(shape, side, random):
        y, x = numpy.indices(shape)
        return shade(shape, side, random, 0.05) + numpy.where((x + y) % 2 == 0, 0.14, -0.18)
    return Skin(color, tones)


def scales(color, size=4, contrast=1.1):
    def tones(shape, side, random):
        y, x = numpy.indices(shape)
        row = y // size
        across = (x + (row % 2) * (size // 2)) % size
        down = y % size
        rim = numpy.abs(across - (size - 1) / 2) + down
        return shade(shape, side, random, 0.06) + numpy.where(down == size - 1, -0.24, numpy.where(rim < size * 0.55, 0.16, -0.02))
    return Skin(color, tones, contrast)


def feathers(color, size=5, contrast=1.1):
    def tones(shape, side, random):
        y, x = numpy.indices(shape)
        row = y // size
        across = (x + (row % 2) * 2) % 4
        down = y % size
        return shade(shape, side, random, 0.08) + numpy.where(across == 0, -0.16, 0) + numpy.where(down == size - 1, -0.2, 0.06) + numpy.where((across == 2) & (down < size - 1), 0.13, 0)
    return Skin(color, tones, contrast)


def fur(color, long=4):
    def tones(shape, side, random):
        high, wide = shape
        tone = shade(shape, side, random, 0.08)
        for _ in range(max(1, wide * high // 6)):
            x, y = random.integers(wide), random.integers(high)
            tone[y:y + int(random.integers(2, long + 1)), x] += random.choice((-0.2, 0.17))
        return tone
    return Skin(color, tones)


def bark(color):
    def tones(shape, side, random):
        high, wide = shape
        tone = shade(shape, side, random, 0.1)
        if side in ("up", "down"):
            y, x = numpy.indices(shape)
            return tone + 0.16 * numpy.sin(numpy.hypot(x - wide / 2, y - high / 2) * 2.2)
        for x in range(wide):
            if random.random() < 0.42:
                start = int(random.integers(-high // 2, high))
                tone[max(0, start):start + int(random.integers(3, high + 3)), x] -= 0.3
            elif random.random() < 0.3:
                tone[:, x] += 0.12
        return tone
    return Skin(color, tones, 1.1)


def stone(color, size=5, contrast=1.0):
    """Rough blocks with dark seams."""
    def tones(shape, side, random):
        tone = shade(shape, side, random, 0.2, 3, 0.2)
        parts = smooth(shape, size, random)
        levels = (parts * 5).astype(int)
        seams = numpy.zeros(shape, dtype=bool)
        seams[1:] |= levels[1:] != levels[:-1]
        seams[:, 1:] |= levels[:, 1:] != levels[:, :-1]
        return tone + (levels % 3 - 1) * 0.09 - seams * 0.17
    return Skin(color, tones, contrast)


def bricks(color, wide=6, high=4):
    def tones(shape, side, random):
        y, x = numpy.indices(shape)
        row = y // high
        across = x + (row % 2) * (wide // 2)
        kind = (row * 7 + across // wide * 13) % 5 / 5 - 0.4
        return shade(shape, side, random, 0.1) + kind * 0.16 - numpy.where((y % high == high - 1) | (across % wide == wide - 1), 0.28, 0) + numpy.where(y % high == 0, 0.08, 0)
    return Skin(color, tones)


def crystal(color, size=5, contrast=1.25):
    """Facets that run across, each with a bright edge."""
    def tones(shape, side, random):
        y, x = numpy.indices(shape)
        line = x * (1 if side in ("north", "up", "west") else -1) + 2 * y + int(random.integers(20))
        band, inside = line // size, line % size
        return 0.42 + (band * 37 % 5) / 4 * 0.38 + numpy.where(inside == 0, 0.32, 0) - numpy.where(inside == size - 1, 0.14, 0) + (random.random(shape) - 0.5) * 0.04
    return Skin(color, tones, contrast)


def pane(color, alpha=95):
    """Glass: nearly nothing in the middle, a bright edge, and two lines of light."""
    def change(image, side, random):
        high, wide = image.shape[:2]
        y, x = numpy.indices((high, wide))
        edge = (x == 0) | (y == 0) | (x == wide - 1) | (y == high - 1)
        first = int(random.integers(2, 5)) + high // 3
        shine = ((x + y == first) | (x + y == first + 1) | (x + y == first + high // 2)) & ~edge
        tones = ramp(color)
        image[..., :3] = tones[4]
        image[..., 3] = alpha
        image[shine, :3], image[shine, 3] = tones[7], min(255, alpha + 70)
        image[edge, :3], image[edge, 3] = tones[7], 235
    return Skin(color, lambda shape, side, random: numpy.zeros(shape), after=(change,))


def bone(color="#d8cfb4"):
    def tones(shape, side, random):
        tone = shade(shape, side, random, 0.07, 5, 0.3, 0.12)
        for _ in range(round(shape[0] * shape[1] / 40)):
            tone[random.integers(shape[0]), random.integers(shape[1])] -= 0.3
        return tone
    return Skin(color, tones)


def flesh(color, contrast=1.0):
    return Skin(color, lambda shape, side, random: shade(shape, side, random, 0.16, 3) + (smooth(shape, 2, random) > 0.72) * -0.18, contrast)


def lava(color="#ff8a1e", crust="#2a1c1f", open=0.42):
    """Glowing rock below a dark crust."""
    hot, cold = ramp(color, contrast=1.3), ramp(crust)

    def change(image, side, random):
        shape = image.shape[:2]
        field = smooth(shape, 3.2, random) * 0.7 + smooth(shape, 1.7, random) * 0.3
        line = numpy.abs(field - 0.5)
        glow = line < open * 0.16
        image[..., :3] = cold[numpy.clip((shade(shape, side, random, 0.2, 3) * 9).astype(int), 0, 8)]
        image[glow, :3] = hot[numpy.clip(((1 - line[glow] / (open * 0.16)) * 5 + 3.5).astype(int), 0, 8)]
    return Skin(color, lambda shape, side, random: numpy.zeros(shape), after=(change,))


def blaze(top, middle, bottom, cells=3.0):
    """Fire, plasma or light: bright at one end."""
    def change(image, side, random):
        high, wide = image.shape[:2]
        down = numpy.linspace(0, 1, high)[:, None] if side not in ("up", "down") else numpy.full((high, 1), 0.0 if side == "up" else 1.0)
        value = numpy.clip(down + (smooth((high, wide), cells, random) - 0.5) * 0.55, 0, 1)
        colors = numpy.array([rgb(top), rgb(middle), rgb(bottom)], dtype=float)
        part = (numpy.round(value * 8) / 8 * 2)[..., None]
        low = numpy.minimum(part.astype(int), 1)[..., 0]
        image[..., :3] = colors[low] * (1 - (part - low[..., None])) + colors[low + 1] * (part - low[..., None])
    return Skin(middle, lambda shape, side, random: numpy.zeros(shape), after=(change,))


def stars(color="#0c0a1e", lights=("#ffffff", "#9db8ff", "#d9a8ff"), share=0.035, cloud="#2b1f5c"):
    """The night sky."""
    def change(image, side, random):
        high, wide = image.shape[:2]
        mist = smooth((high, wide), 5, random)
        image[..., :3] = numpy.where((mist > 0.6)[..., None], numpy.array(rgb(cloud)), image[..., :3])
        image[..., :3] = numpy.where((mist > 0.78)[..., None], ramp(cloud)[6], image[..., :3])
        for _ in range(max(1, round(share * wide * high))):
            image[random.integers(high), random.integers(wide), :3] = rgb(lights[int(random.integers(len(lights)))])
    return Skin(color, lambda shape, side, random: shade(shape, side, random, 0.08), after=(change,))


def veins(color, many=3):
    """Only glowing lines, and nothing between them. For a second layer that appears later in a fight."""
    def change(image, side, random):
        image[...] = 0
        lines = numpy.zeros((*image.shape[:2], 4), dtype=numpy.uint8)
        plain(color).cracks(color, many).after[0](lines, side, random)
        drawn = lines[..., :3].any(axis=2)
        image[drawn, :3] = lines[drawn, :3]
        image[drawn, 3] = 255
    return Skin(color, lambda shape, side, random: numpy.zeros(shape), after=(change,))


def fins(color, every=4):
    """Skin between bones, as in the fin of a fish or the wing of a bat."""
    def tones(shape, side, random):
        x = numpy.indices(shape)[1]
        return 0.5 + 0.2 * numpy.sin(x / every * 2 * numpy.pi) + numpy.where(x % every == 0, 0.24, 0) + (smooth(shape, 4, random) - 0.5) * 0.14
    return Skin(color, tones, 1.1)


def flat(color):
    return Skin(color, lambda shape, side, random: numpy.full(shape, 0.56))


# --- Shapes ---

class Bone:
    def __init__(self, name, at, parent, turn, zoom, more):
        self.name, self.at, self.parent, self.turn, self.zoom, self.more = name, numpy.array(at, dtype=float), parent, tuple(turn), zoom, more
        self.boxes = []

    def fit(self):
        """How much smaller the parts are in the file, because an item model must not reach further than 24 pixels from its middle."""
        reach = max((max(abs(box.low - self.at).max(), abs(box.low + box.size - self.at).max()) for box in self.boxes), default=0)
        return max(self.zoom, math.ceil(reach / REACH * 100) / 100)

    def plain(self):
        """One box that stands for the whole part: around the largest, and around others as long as that hardly adds anything that is not there."""
        if "plain" in self.more:
            return tuple(numpy.array(value, dtype=float) for value in self.more["plain"])
        def room(low, high):
            return float(numpy.prod(high - low + 0.01))
        boxes = sorted(self.boxes, key=lambda box: -room(box.low, box.low + box.size))
        low, high = boxes[0].low, boxes[0].low + boxes[0].size
        if numpy.allclose(boxes[0].matrix, numpy.eye(3)):
            filled = room(low, high)
            for box in boxes[1:]:
                if numpy.allclose(box.matrix, numpy.eye(3)):
                    down, up = numpy.minimum(low, box.low), numpy.maximum(high, box.low + box.size)
                    most = filled + room(box.low, box.low + box.size)
                    if room(down, up) <= most * 1.4:
                        low, high, filled = down, up, min(most, room(down, up))
        return low, high - low


class Box:
    def __init__(self, bone, low, size, turn, origin, faces, glow, shaded):
        self.bone, self.low, self.size, self.origin, self.faces, self.glow, self.shaded = bone, low, size, origin, faces, glow, shaded
        self.matrix = turn if isinstance(turn, numpy.ndarray) and turn.ndim == 2 else euler(turn)


class Sculpt:
    """One boss."""

    def __init__(self, id, tall, pixels, comment):
        """tall: height in blocks. pixels: the same height in the design."""
        self.id, self.comment, self.unit = id, comment, tall / pixels
        self.bones, self.moves, self.images = {}, {}, []
        self.random = numpy.random.default_rng(zlib.crc32(id.encode()))
        self.side = None
        self.left = []
        # Phantoms lean forward and backward with their whole body. All others only turn their head.
        self.tilts = False

    # Mirrored halves

    def both(self):
        """Runs what follows twice: for the left side as it is written, and mirrored for the right."""
        self.left, self.side = [], "left"
        yield "left"
        self.side = "right"
        yield "right"
        assert not self.left, "both sides must have the same boxes"
        self.side = None

    @contextlib.contextmanager
    def middle(self):
        """Inside both(): something that is not mirrored."""
        before, self.side = self.side, None
        yield
        self.side = before

    def bone(self, name, at, parent=None, turn=(0, 0, 0), zoom=1.0, block=None, states=None, light=None):
        """A part that moves by itself. zoom: size of its pixels. block: what it looks like without the resource pack."""
        if self.side == "right":
            at, turn = (-at[0], *at[1:]), (turn[0], -turn[1], -turn[2])
        assert name not in self.bones, name
        assert parent is None or parent in self.bones, parent
        self.bones[name] = Bone(name, at, parent, turn, zoom, {"block": block, "states": states, "light": light})
        return name

    def box(self, bone, at, size, skin, turn=(0, 0, 0), origin=None, glow=0, only=None, without=(), shaded=None, **sides):
        """at: the corner with the lowest numbers. turn: degrees around origin, or around the middle. sides: another skin for front, back, left, right, top or bottom."""
        at, size, turn = numpy.array(at, dtype=float), numpy.array(size, dtype=float), numpy.array(turn, dtype=float)
        origin = at + size / 2 if origin is None else numpy.array(origin, dtype=float)
        zoom = self.bones[bone].zoom
        faces = {}
        if self.side == "right":
            at[0], origin[0] = -at[0] - size[0], -origin[0]
            turn = turn * (1, -1, -1)
            for side, image in self.left.pop(0).items():
                faces[{"west": "east", "east": "west"}.get(side, side)] = (image[0], not image[1])
        else:
            for side in SIDES if only is None else [FACE[name] for name in only]:
                if side in [FACE[name] for name in without]:
                    continue
                wide, high = {"north": (0, 1), "south": (0, 1), "west": (2, 1), "east": (2, 1), "up": (0, 2), "down": (0, 2)}[side]
                shape = max(1, math.ceil(size[wide] / zoom - 1e-6)), max(1, math.ceil(size[high] / zoom - 1e-6))
                chosen = next((other for name, other in sides.items() if FACE[name] == side), skin)
                self.images.append(chosen.paint(*shape, side, self.random))
                faces[side] = (len(self.images) - 1, False)
            if self.side == "left":
                self.left.append(faces)
        box = Box(bone, at, size, turn, origin, faces, glow, glow == 0 if shaded is None else shaded)
        self.bones[bone].boxes.append(box)
        return box

    def draw(self, bone, box, side, rows, colors, at=None, glow=15, lift=0.06):
        """Puts a small picture onto a side of a box. rows: one letter per pixel, "." for nothing. at: pixels from the upper left corner, or None for the middle."""
        side = FACE.get(side, side)
        high, wide = len(rows), len(rows[0])
        if self.side == "right":
            side = {"west": "east", "east": "west"}.get(side, side)
            rows = [row[::-1] for row in rows]
        assert all(len(row) == wide for row in rows), rows
        image = numpy.zeros((high, wide, 4), dtype=numpy.uint8)
        for y, row in enumerate(rows):
            for x, letter in enumerate(row):
                if letter != ".":
                    image[y, x] = (*rgb(colors[letter]), 255)
        across, up = {"north": (0, 1), "south": (0, 1), "west": (2, 1), "east": (2, 1), "up": (0, 2), "down": (0, 2)}[side]
        zoom = self.bones[bone].zoom
        w, h = wide * zoom, high * zoom
        left, top = ((box.size[across] - w) / 2, (box.size[up] - h) / 2) if at is None else (at[0] * zoom, at[1] * zoom)
        low, size = box.low.copy(), box.size.copy()
        size[across], size[up] = w, h
        if self.side == "right" and at is not None and side != "west" and side != "east":
            left = box.size[across] - left - w
        # The front as seen by somebody in front of it begins at the right hand of the boss.
        low[across] = box.low[across] + (left if side in ("north", "east") else box.size[across] - left - w)
        low[up] = box.low[up] + (top if side == "down" else box.size[up] - top - h)
        deep = 3 - across - up
        front = side in ("north", "west", "up")
        low[deep] = box.low[deep] + (box.size[deep] + lift if front else -lift)
        size[deep] = 0
        self.images.append(image)
        origin = box.origin
        drawn = Box(bone, low, size, box.matrix, origin, {side: (len(self.images) - 1, False)}, glow, glow == 0)
        self.bones[bone].boxes.append(drawn)
        return drawn

    def ring(self, bone, middle, radius, many, size, skin, lean=(0, 0, 0), first=0.0, sink=None, glow=0):
        """Boxes around a middle, all in one bone. lean: how each one is turned by itself; sink: how much lower every second one is."""
        for number in range(many):
            angle = 360 * (number + first) / many
            around = euler((0, angle, 0))
            at = numpy.array(middle, dtype=float) + around @ numpy.array((0, 0 if sink is None or number % 2 == 0 else -sink, radius), dtype=float)
            box = self.box(bone, at - numpy.array(size, dtype=float) / 2, size, skin, glow=glow)
            turn = around @ euler(lean)
            box.matrix = MIRROR @ turn @ MIRROR if self.side == "right" else turn

    # Moves

    def move(self, name, length, tracks, loop=False, linear=False):
        """tracks: bone -> [(tick, {"rotation": …, "position": … in pixels, "scale": …})]. Bones that this boss does not have are left out."""
        old = self.moves.get(name, {"tracks": {}})["tracks"]
        new = {}
        for bone, frames in tracks.items():
            if bone in self.bones:
                new[bone] = [{"at": f"{at}t", **{key: [round(part * (self.unit if key == "position" else 1), 4) for part in (value if isinstance(value, (tuple, list)) else [value] * 3)]
                                                 for key, value in change.items()}} for at, change in frames]
        self.moves[name] = {"length": f"{length}t", "loop": loop, **({"linear": True} if linear else {}), **({"smooth": True} if loop else {}), "tracks": {**old, **new}}

    # Results

    def atlas(self):
        """One picture with all sides, and where each of them is."""
        places, unique = [None] * len(self.images), {}
        order = sorted(range(len(self.images)), key=lambda number: (-self.images[number].shape[0], -self.images[number].shape[1], number))
        for size in (64, 128, 256, 512):
            unique.clear()
            sheet = numpy.zeros((size, size, 4), dtype=numpy.uint8)
            x = y = row = 0
            for number in order:
                image = self.images[number]
                key = hashlib.md5(image.tobytes() + bytes(str(image.shape), "ascii")).digest()
                if key in unique:
                    places[number] = unique[key]
                    continue
                high, wide = image.shape[:2]
                if x + wide + 2 > size:
                    x, y, row = 0, y + row, 0
                if y + high + 2 > size or wide + 2 > size:
                    break
                # Repeated at the edges, so that nothing shines through from the neighbors.
                sheet[y:y + high + 2, x:x + wide + 2] = numpy.pad(image, ((1, 1), (1, 1), (0, 0)), "edge")
                places[number] = unique[key] = (x + 1, y + 1, wide, high)
                x, row = x + wide + 2, max(row, high + 2)
            else:
                return sheet, places
        raise ValueError(f"{self.id}: too many pixels")

    def models(self, places, size):
        """bone -> elements of its item model"""
        result = {}
        for bone in self.bones.values():
            elements, fit = [], bone.fit()
            for box in bone.boxes:
                turn = box.matrix
                # A display shows its item turned around, so left and front change their signs.
                flip = numpy.array((-1, 1, -1))
                low = (box.low - bone.at) / fit
                high = low + box.size / fit
                a, b = low * flip + 8, high * flip + 8
                start, end = numpy.minimum(a, b), numpy.maximum(a, b)
                assert (start >= 8 - REACH - 1e-3).all() and (end <= 8 + REACH + 1e-3).all(), f"{self.id}/{bone.name}: a box reaches from {start} to {end}"
                faces = {}
                for side, (image, mirrored) in box.faces.items():
                    x, y, wide, tall = places[image]
                    left, right = (x + wide, x) if mirrored else (x, x + wide)
                    faces[side] = {"uv": [round(value * 16 / size, 5) for value in (left, y, right, y + tall)], "texture": "#0"}
                element = {"from": [round(float(value), 4) for value in start], "to": [round(float(value), 4) for value in end], "faces": faces}
                if not numpy.allclose(turn, numpy.eye(3), atol=1e-6):
                    x, y, z = angles(numpy.diag(flip) @ turn @ numpy.diag(flip))
                    origin = (box.origin - bone.at) / fit * flip + 8
                    element["rotation"] = {"x": round(x, 3), "y": round(y, 3), "z": round(z, 3), "origin": [round(float(value), 4) for value in origin]}
                if box.glow:
                    element["light_emission"] = box.glow
                if not box.shaded:
                    element["shade"] = False
                elements.append(element)
            result[bone.name] = elements
        return result

    def yaml(self, pack):
        parts = []
        for bone in self.bones.values():
            above = self.bones[bone.parent].at if bone.parent else numpy.zeros(3)
            part = {"id": bone.name, **({"parent": bone.parent} if bone.parent else {})}
            scale = [round(self.unit * 16 * bone.fit(), 4)] * 3
            if bone.boxes:
                part["item-model"] = f"burfinal:{self.id}/{bone.name}"
            else:
                part["item"], scale = "minecraft:stone", [0, 0, 0]
            part["position"] = [round(float(value) * self.unit, 4) for value in bone.at - above]
            if any(bone.turn):
                part["rotation"] = list(bone.turn)
            part["scale"] = scale
            if bone.boxes and bone.more["block"]:
                low, size = bone.plain()
                part["item"] = f"minecraft:{bone.more['block']}"
                part["without-pack"] = {"position": [round(float(value) * self.unit, 4) for value in low + size / 2 - bone.at],
                                        "scale": [round(max(0.4, float(value)) * self.unit, 4) for value in size]}
            if bone.more["states"]:
                part["states"] = bone.more["states"]
            if bone.more["light"] is not None:
                part["light"] = bone.more["light"]
            if bone.name == "head" and not self.tilts:
                part["looks"] = True
            parts.append(part)
        return {"id": f"burfinal:{self.id}_pack", "resource-pack": pack, **({"tilts": True} if self.tilts else {}), "parts": parts, "animations": self.moves}


def euler(turn):
    """First around z, then x, then y: the same order as the plugin uses."""
    x, y, z = (math.radians(value) for value in turn)
    around_x = numpy.array(((1, 0, 0), (0, math.cos(x), -math.sin(x)), (0, math.sin(x), math.cos(x))))
    around_y = numpy.array(((math.cos(y), 0, math.sin(y)), (0, 1, 0), (-math.sin(y), 0, math.cos(y))))
    around_z = numpy.array(((math.cos(z), -math.sin(z), 0), (math.sin(z), math.cos(z), 0), (0, 0, 1)))
    return around_y @ around_x @ around_z


def angles(turn):
    """The angles that Minecraft needs for the same result. It turns around x first, then y, then z."""
    y = math.asin(max(-1.0, min(1.0, -turn[2, 0])))
    if abs(turn[2, 0]) < 0.99999:
        return math.degrees(math.atan2(turn[2, 1], turn[2, 2])), math.degrees(y), math.degrees(math.atan2(turn[1, 0], turn[0, 0]))
    return math.degrees(math.atan2(-turn[1, 2], turn[1, 1])), math.degrees(y), 0.0


def minecraft(x, y, z):
    """The matrix that Minecraft makes from the angles in a model file."""
    a, b, c = euler((x, 0, 0)), euler((0, y, 0)), euler((0, 0, z))
    return c @ b @ a
