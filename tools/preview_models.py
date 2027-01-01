"""Draws bosses with the models of the resource pack, without Minecraft. It reads the finished files and follows the rules of the client.

    python tools/preview_models.py OUTPUT.png [--without-pack] [--animation cast --tick 20] [--state NAME] [--views front,side,back] [BOSS ...]
"""

import argparse
import json
import math
import re
import sys
from pathlib import Path

import numpy
import yaml
from PIL import Image, ImageDraw

sys.path.insert(0, str(Path(__file__).parent))
from burgen.sculpt import euler, minecraft  # noqa: E402

PROJECT = Path(__file__).resolve().parent.parent
PACK = PROJECT / "resourcepack/assets/burfinal"
CONTENT = PROJECT / "src/main/resources/content"
VIEWS = {"front": (-28, 14), "side": (-90, 6), "back": (152, 14), "straight": (0, 0), "top": (-28, 60)}
# Corners of each side in the order of the client: upper left, lower left, lower right, upper right of the picture. 0 is the lower number, 1 the higher one.
CORNERS = {"down": ((0, 0, 1), (0, 0, 0), (1, 0, 0), (1, 0, 1)), "up": ((0, 1, 0), (0, 1, 1), (1, 1, 1), (1, 1, 0)), "north": ((1, 1, 0), (1, 0, 0), (0, 0, 0), (0, 1, 0)),
           "south": ((0, 1, 1), (0, 0, 1), (1, 0, 1), (1, 1, 1)), "west": ((0, 1, 0), (0, 0, 0), (0, 0, 1), (0, 1, 1)), "east": ((1, 1, 1), (1, 0, 1), (1, 0, 0), (1, 1, 0))}
CACHE = {}


def texture(name):
    if name not in CACHE:
        CACHE[name] = numpy.asarray(Image.open(PACK / "textures" / f"{name.removeprefix('burfinal:')}.png").convert("RGBA"))
    return CACHE[name]


def quads(item):
    """The corners of all sides in blocks around the middle of a display, with their part of the texture."""
    model = json.loads((PACK / "items" / f"{item}.json").read_text("utf-8"))["model"]["model"].removeprefix("burfinal:")
    data = json.loads((PACK / "models" / f"{model}.json").read_text("utf-8"))
    for element in data["elements"]:
        start, end = numpy.array(element["from"], dtype=float), numpy.array(element["to"], dtype=float)
        turn, origin = numpy.eye(3), numpy.zeros(3)
        if "rotation" in element:
            one = element["rotation"]
            origin = numpy.array(one["origin"], dtype=float)
            turn = minecraft(one["x"], one["y"], one["z"]) if "x" in one else minecraft(*(one["angle"] if axis == one["axis"] else 0 for axis in "xyz"))
        for side, face in element["faces"].items():
            corners = numpy.array([[start[axis] if corner[axis] == 0 else end[axis] for axis in range(3)] for corner in CORNERS[side]])
            corners = (corners - origin) @ turn.T + origin
            # A display turns its item around.
            yield (corners - 8) / 16 * (-1, 1, -1), face["uv"], texture(data["textures"][face["texture"][1:]]), element.get("light_emission", 0), element.get("shade", True)


def cube(color):
    picture = numpy.full((1, 1, 4), (*color, 255), dtype=numpy.uint8)
    for corners in CORNERS.values():
        yield (numpy.array(corners, dtype=float) - 0.5) * (-1, 1, -1), (0, 0, 16, 16), picture, 0, True


def vector(node, key, fallback=0.0):
    return numpy.array(node.get(key, [fallback] * 3), dtype=float)


def change(model, name, tick, part):
    """What an animation does to a part at a time."""
    nothing = numpy.zeros(3), numpy.zeros(3), numpy.ones(3)
    animation = (model.get("animations") or {}).get(name)
    frames = animation and animation["tracks"].get(part)
    if not frames:
        return nothing
    read = [(int(frame["at"][:-1]), vector(frame, "position"), vector(frame, "rotation"), vector(frame, "scale", 1)) for frame in frames]
    if animation.get("smooth") and len(read) > 2:
        return smooth(read, tick)
    before = read[0]
    for frame in read:
        if frame[0] > tick:
            span = frame[0] - before[0]
            way = 1 if span <= 0 else min(1, max(0, (tick - before[0]) / span))
            way = way if animation.get("linear") else way * way * (3 - 2 * way)
            return tuple(a + (b - a) * way for a, b in zip(before[1:], frame[1:]))
        before = frame
    return before[1:]


def smooth(frames, tick):
    """A curve through all frames that does not stop at them."""
    last = len(frames) - 1
    here = max(0, min(last - 1, max(number for number, frame in enumerate(frames) if frame[0] <= tick)))
    length = frames[last][0] - frames[0][0]

    def at(number):
        turn = -1 if number < 0 else 1 if number > last else 0
        frame, first, end = frames[number - turn * last], frames[0], frames[last]
        return frame[0] + turn * length, [value + turn * (b - a) for value, a, b in zip(frame[1:], first[1:], end[1:])]
    (t0, p0), (t1, p1), (t2, p2), (t3, p3) = (at(here + step) for step in (-1, 0, 1, 2))
    span, x = t2 - t1, (tick - t1) / (t2 - t1)
    return tuple(b * (2 * x ** 3 - 3 * x ** 2 + 1) + c * (3 * x ** 2 - 2 * x ** 3) + (c - a) / (t2 - t0) * span * (x ** 3 - 2 * x ** 2 + x) + (d - b) / (t3 - t1) * span * (x ** 3 - x ** 2)
                 for a, b, c, d in zip(p0, p1, p2, p3))


def scene(model, state, pack, animation, tick):
    frames, result = {}, []
    for part in model["parts"]:
        moved, turned, sized = change(model, animation, tick, part["id"])
        above_turn, above_at = frames[part["parent"]] if "parent" in part else (numpy.eye(3), numpy.zeros(3))
        turn, pivot = euler(vector(part, "rotation") + turned), vector(part, "pivot")
        at = above_at + above_turn @ (vector(part, "position") + moved + pivot - turn @ pivot)
        frames[part["id"]] = turn, at = above_turn @ turn, at
        if part.get("states") and state not in part["states"]:
            continue
        scale = vector(part, "scale", 1) * sized
        light = part.get("light", -1)
        if "item-model" in part and pack:
            for corners, *rest in quads(part["item-model"].removeprefix("burfinal:")):
                result.append(((corners * scale) @ turn.T + at, *rest, light))
        elif "item" in part and scale.any():
            plain = part.get("without-pack", {})
            if plain:
                scale = vector(plain, "scale", 1) * sized
                at = at + turn @ (vector(plain, "position") * sized)
            for corners, *rest in cube(blocks(part["item"])):
                result.append(((corners * scale) @ turn.T + at, *rest, light))
    return result


def blocks(item):
    """The average color of a block. Only known where the launcher of Minecraft is installed."""
    if item not in CACHE:
        import os
        import zipfile
        CACHE[item] = (150, 150, 150)
        try:
            with zipfile.ZipFile(Path(os.environ["APPDATA"], ".minecraft/versions/1.21.11/1.21.11.jar")) as jar:
                name = item.removeprefix("minecraft:")
                found = next((f"assets/minecraft/textures/block/{name}{end}.png" for end in ("", "_side", "_front", "_top") if f"assets/minecraft/textures/block/{name}{end}.png" in jar.namelist()), None)
                if found:
                    picture = numpy.asarray(Image.open(jar.open(found)).convert("RGBA")).reshape(-1, 4)
                    CACHE[item] = tuple(int(value) for value in picture[picture[:, 3] > 0][:, :3].mean(axis=0))
        except (KeyError, OSError):
            pass
    return CACHE[item]


def draw(faces, view, size, per_block, ground=0.12):
    yaw, pitch = VIEWS[view]
    look = euler((pitch, 0, 0)) @ euler((0, yaw, 0))
    high = wide = size
    color = numpy.zeros((high, wide, 3)) + numpy.array((52, 56, 66)) + (numpy.linspace(26, -14, high)[:, None, None])
    depth = numpy.full((high, wide), -1e9)
    clear = []

    def put(corners, uv, picture, glow, shaded, light, blend):
        flat = corners @ look.T
        # Somebody in front of the boss sees its left side on the right.
        x, y, z = wide / 2 + flat[:, 0] * per_block, high * (1 - ground) - flat[:, 1] * per_block, flat[:, 2]
        across, down = numpy.array((x[3] - x[0], y[3] - y[0])), numpy.array((x[1] - x[0], y[1] - y[0]))
        area = across[0] * down[1] - across[1] * down[0]
        if abs(area) < 1e-6 or area < 0:
            return
        x0, x1, y0, y1 = max(0, math.floor(x.min())), min(wide, math.ceil(x.max()) + 1), max(0, math.floor(y.min())), min(high, math.ceil(y.max()) + 1)
        if x0 >= x1 or y0 >= y1:
            return
        py, px = numpy.mgrid[y0:y1, x0:x1]
        dx, dy = px + 0.5 - x[0], py + 0.5 - y[0]
        u, v = (dx * down[1] - dy * down[0]) / area, (across[0] * dy - across[1] * dx) / area
        inside = (u >= 0) & (u < 1) & (v >= 0) & (v < 1)
        deep = z[0] + u * (z[3] - z[0]) + v * (z[1] - z[0])
        inside &= deep > depth[y0:y1, x0:x1]
        if not inside.any():
            return
        tall, broad = picture.shape[:2]
        tx = numpy.clip(((uv[0] + u * (uv[2] - uv[0])) / 16 * broad).astype(int), 0, broad - 1)
        ty = numpy.clip(((uv[1] + v * (uv[3] - uv[1])) / 16 * tall).astype(int), 0, tall - 1)
        pixel = picture[ty, tx].astype(float)
        if not blend and ((pixel[..., 3] > 25) & (pixel[..., 3] < 250) & inside).any():
            clear.append((corners, uv, picture, glow, shaded, light))
            return
        inside &= pixel[..., 3] > 25
        normal = numpy.cross(corners[1] - corners[0], corners[3] - corners[0])
        normal = normal / (numpy.linalg.norm(normal) or 1)
        # Two lamps from above, as for all items in the world.
        bright = 1.0 if not shaded else min(1.0, 0.4 + 0.6 * (max(0, normal @ (0.16, 0.81, 0.56)) + max(0, normal @ (-0.16, 0.81, -0.56))))
        around = 1.0 if glow >= 15 or light >= 15 else 0.92 + 0.08 * max(glow, light, 0) / 15
        part = pixel[..., 3:] / 255 if blend else numpy.ones((*pixel.shape[:2], 1))
        old = color[y0:y1, x0:x1]
        old[inside] = (old * (1 - part) + pixel[..., :3] * bright * around * part)[inside]
        depth[y0:y1, x0:x1][inside] = deep[inside]

    for face in faces:
        put(*face, False)
    for face in sorted(clear, key=lambda one: (one[0].mean(axis=0) @ look.T)[2]):
        put(*face, True)
    return numpy.clip(color, 0, 255).astype(numpy.uint8)


def load(id, pack=True):
    file = CONTENT / "models/pack" / f"{id}.yml"
    return yaml.safe_load((file if file.exists() else CONTENT / "models" / f"{id}.yml").read_text("utf-8"))


def height(id):
    file, = (CONTENT / "bosses").rglob(f"{id}.yml")
    boss = yaml.safe_load(file.read_text("utf-8"))
    return boss["entity"]["height"], boss["entity"]["width"], str(boss["name"])


def sheet(ids, views=("front",), size=420, across=6, pack=True, animation="idle", tick=0, state=None, hitbox=False):
    """An id may name its own state and pose: blooming_horror:ascension:cast:20"""
    pictures = []
    for id in ids:
        id, *own = id.split(":")
        state, animation, tick = (own + [state, animation, tick][len(own):])[:3]
        tick = int(tick)
        model = load(id)
        tall, wide, name = height(id)
        faces = scene(model, state, pack, animation, tick)
        points = numpy.concatenate([face[0] for face in faces])
        reach = max(points[:, 1].max() - min(0, points[:, 1].min()), 1.15 * 2 * numpy.hypot(points[:, 0], points[:, 2]).max() * 0.8, tall)
        for view in views:
            picture = Image.fromarray(draw(faces, view, size * 2, size * 2 * 0.8 / reach)).resize((size, size), Image.LANCZOS)
            pen = ImageDraw.Draw(picture)
            if hitbox:
                k = size * 0.8 / reach
                pen.rectangle((size / 2 - wide * k / 2, size * 0.88 - tall * k, size / 2 + wide * k / 2, size * 0.88), outline=(255, 80, 80))
            pen.text((8, 6), f"{re.sub('<[^>]*>', '', name)}  ({tall} blocks)", fill=(255, 255, 255))
            pictures.append(picture)
    rows = math.ceil(len(pictures) / across)
    result = Image.new("RGB", (size * min(across, len(pictures)), size * rows), (30, 32, 38))
    for number, picture in enumerate(pictures):
        result.paste(picture, (number % across * size, number // across * size))
    return result


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("output")
    parser.add_argument("bosses", nargs="*")
    parser.add_argument("--without-pack", action="store_true")
    parser.add_argument("--animation", default="idle")
    parser.add_argument("--tick", type=int, default=0)
    parser.add_argument("--state")
    parser.add_argument("--views", default="front")
    parser.add_argument("--size", type=int, default=420)
    parser.add_argument("--across", type=int, default=6)
    parser.add_argument("--hitbox", action="store_true")
    given = parser.parse_args()
    ids = given.bosses or sorted(file.stem for file in (CONTENT / "models/pack").glob("*.yml"))
    sheet(ids, given.views.split(","), given.size, given.across, not given.without_pack, given.animation, given.tick, given.state, given.hitbox).save(given.output)


if __name__ == "__main__":
    main()
