"""Makes the resource pack in resourcepack/. Every texture is painted here, so nothing in it belongs to anybody else.

    python tools/build_pack.py

It needs Pillow and numpy. `gradlew resourcePack` then zips the folder and writes the SHA-1.
"""

import json
import pathlib
import random
import shutil

from PIL import Image

from burgen import looks

FOLDER = pathlib.Path(__file__).parent.parent / "resourcepack"
ASSETS = FOLDER / "assets" / "burfinal"
# The resource pack format of Minecraft 1.21.11, from version.json in its JAR.
FORMAT = 75
# What is in the pack. The plugin looks for the file with this number, also in packs that were put together from several.
VERSION = looks.PACK["least-version"]
SIDES = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}


def mix(first, second, part):
    return tuple(round(a + (b - a) * part) for a, b in zip(first, second))


def crystal(shift=0.0):
    """Facets: bands that run across, each a little brighter than the one before, with a light edge."""
    dark, middle, light = (92, 44, 158), (166, 92, 232), (240, 206, 255)
    image = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            band = (x + 2 * y) // 7
            inside = (x + 2 * y) % 7
            tone = ((band * 37) % 5) / 4 * 0.6 + shift
            color = mix(dark, middle, tone) if tone < 1 else mix(middle, light, min(1, tone - 1))
            if inside == 0:
                color = mix(color, light, 0.65)
            elif inside == 6:
                color = mix(color, dark, 0.35)
            image.putpixel((x, y), (*color, 255))
    return image


def metal():
    """Pale gold with worn edges."""
    chance = random.Random(11)
    dark, light = (134, 98, 52), (246, 220, 152)
    image = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            tone = 0.72 - y / 16 * 0.4 + chance.uniform(-0.07, 0.07)
            if y % 8 == 0 or x % 16 == 0:
                tone += 0.25
            if y % 8 == 7 or x % 16 == 15:
                tone -= 0.3
            image.putpixel((x, y), (*mix(dark, light, max(0, min(1, tone))), 255))
    return image


def rock():
    """Dark violet stone with a few crystals in it."""
    chance = random.Random(5)
    dark, light = (38, 26, 58), (84, 62, 118)
    image = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            tone = 0.35 + 0.25 * ((x // 4 + y // 4) % 2) + chance.uniform(-0.15, 0.15)
            image.putpixel((x, y), (*mix(dark, light, max(0, min(1, tone))), 255))
    for _ in range(7):
        x, y = chance.randrange(15), chance.randrange(15)
        image.putpixel((x, y), (196, 142, 240, 255))
        image.putpixel((x + 1, y + 1), (118, 70, 170, 255))
    return image


def glow():
    """The crystal in four steps of brightness, one below the other. Minecraft plays them one after another."""
    image = Image.new("RGBA", (16, 64))
    for number, shift in enumerate((0.55, 0.8, 1.1, 0.8)):
        image.paste(crystal(shift), (0, number * 16))
    return image


def box(texture, start, end, turn=None):
    faces = {}
    for side, (across, up) in SIDES.items():
        # One pixel of the texture is always one sixteenth of a block, as in Minecraft itself.
        wide, high = min(16, end[across] - start[across]), min(16, end[up] - start[up])
        faces[side] = {"uv": [0, 0, wide, high], "texture": f"#{texture}"}
    element = {"from": list(start), "to": list(end), "faces": faces}
    if turn:
        axis, angle, origin = turn
        element["rotation"] = {"axis": axis, "angle": angle, "origin": list(origin)}
    return element


# North is the front of the boss. The middle of a part is at 8, 8, 8.
MODELS = {
    "prism_core": [
        box("metal", (1, 13, 5), (15, 15, 11)), box("metal", (1, 1, 5), (15, 3, 11)), box("metal", (1, 3, 5), (3, 13, 11)), box("metal", (13, 3, 5), (15, 13, 11)),
        *(box("metal", (x, y, 4), (x + 3, y + 3, 9)) for x in (0, 13) for y in (0, 13)),
        box("glow", (3, 3, 6), (13, 13, 12)), box("glow", (4, 4, 3), (12, 12, 6)), box("glow", (6, 6, 1), (10, 10, 3)),
    ],
    "prism_shoulder": [
        box("rock", (1, 1, 1), (15, 7, 15)), box("metal", (0, 6, 0), (16, 9, 16)), box("metal", (4, 1, 0), (12, 6, 1)), box("glow", (6, 2, -1), (10, 5, 1)),
        box("crystal", (6, 8, 6), (10, 20, 10)), box("crystal", (7, 20, 7), (9, 22, 9)),
        box("crystal", (2, 7, 5), (5, 16, 8), ("z", 22.5, (3.5, 8, 6.5))), box("crystal", (11, 7, 8), (14, 17, 11), ("z", -22.5, (12.5, 8, 9.5))),
        box("crystal", (5, 7, 11), (8, 15, 14), ("x", 22.5, (6.5, 8, 12.5))), box("crystal", (9, 7, 2), (12, 14, 5), ("x", -22.5, (10.5, 8, 3.5))),
    ],
}
TEXTURES = {"prism_crystal": crystal(0.35), "prism_metal": metal(), "prism_rock": rock(), "prism_glow": glow()}


def write(path, content, indent=2):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(content, indent=indent, separators=None if indent else (",", ":")) + "\n", encoding="utf-8", newline="\n")


def export(sculpted):
    """Writes the picture and all parts of a boss. Returns how large they are."""
    sheet, places = sculpted.atlas()
    texture = ASSETS / "textures" / "item" / "boss" / f"{sculpted.id}.png"
    texture.parent.mkdir(parents=True, exist_ok=True)
    Image.fromarray(sheet).save(texture, optimize=True)
    boxes = 0
    for bone, elements in sculpted.models(places, sheet.shape[0]).items():
        if elements:
            boxes += len(elements)
            path = f"{sculpted.id}/{bone}"
            write(ASSETS / "items" / f"{path}.json", {"model": {"type": "minecraft:model", "model": f"burfinal:item/{path}"}})
            write(ASSETS / "models" / "item" / f"{path}.json", {"textures": {"0": f"burfinal:item/boss/{sculpted.id}", "particle": f"burfinal:item/boss/{sculpted.id}"}, "elements": elements}, None)
    return {"bones": len(sculpted.bones), "boxes": boxes, "texture": sheet.shape[0]}


def main():
    # What is no longer made would otherwise stay in the pack.
    shutil.rmtree(ASSETS, ignore_errors=True)
    write(ASSETS / "items" / f"pack_version_{VERSION}.json", {"model": {"type": "minecraft:empty"}})
    write(FOLDER / "pack.mcmeta", {"pack": {"description": "Models of BurFinal bosses", "min_format": FORMAT, "max_format": FORMAT}})
    for name, elements in MODELS.items():
        used = sorted({face["texture"][1:] for element in elements for face in element["faces"].values()})
        write(ASSETS / "items" / f"{name}.json", {"model": {"type": "minecraft:model", "model": f"burfinal:item/{name}"}})
        write(ASSETS / "models" / "item" / f"{name}.json", {"textures": {**{key: f"burfinal:item/prism_{key}" for key in used}, "particle": f"burfinal:item/prism_{used[0]}"}, "elements": elements})
    for name, image in TEXTURES.items():
        file = ASSETS / "textures" / "item" / f"{name}.png"
        file.parent.mkdir(parents=True, exist_ok=True)
        image.save(file, optimize=True)
        if image.height > image.width:
            write(file.with_name(file.name + ".mcmeta"), {"animation": {"frametime": 8, "interpolate": True}})
    icon = Image.new("RGBA", (16, 16), (24, 16, 40, 255))
    icon.paste(TEXTURES["prism_metal"].crop((0, 0, 12, 12)), (2, 2))
    icon.paste(crystal(0.8).crop((0, 0, 8, 8)), (4, 4))
    icon.resize((64, 64), Image.NEAREST).save(FOLDER / "pack.png", optimize=True)
    made = [export(looks.make(id)) for id in looks.names()]
    print("OK:", len(made), "bosses with", sum(one["bones"] for one in made), "parts and", sum(one["boxes"] for one in made), "boxes in", FOLDER)


if __name__ == "__main__":
    main()
