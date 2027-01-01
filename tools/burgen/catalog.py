"""Collects the structures. The files overworld.py, nether.py, end.py and signature.py describe one building per function."""

TIERS = ("COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC")
STRUCTURES = []


class Entry:
    def __init__(self, function, dimension, name, tier, biomes, palette, text, theme="ruin", place="ground", mobs=None, boss=None, wet=False, deep=5,
                 weight=10, title=None):
        self.function, self.dimension, self.name, self.tier = function, dimension, name, tier.upper()
        self.id = function.__name__
        self.biomes, self.palette, self.text, self.theme = biomes.split(), palette, text, theme
        self.place, self.mobs, self.boss, self.wet, self.deep, self.weight = place, mobs, boss, wet or place == "sea", 0 if place == "cave" else deep, weight
        self.title = title


def register(dimension):
    def structure(name, tier, biomes, palette, text, **more):
        def add(function):
            STRUCTURES.append(Entry(function, dimension, name, tier, biomes, palette, text, **more))
            return function
        return add
    return structure


def everything():
    from . import end, nether, overworld, signature  # noqa: F401 (they fill the list)
    return STRUCTURES


def make(entry):
    """Builds one structure. The same entry always gives the same building."""
    import zlib

    from .architecture import Build
    from .opening import open_up
    build = Build(entry.palette, zlib.crc32(entry.id.encode()), entry.wet)
    entry.function(build)
    return open_up(entry, build.finish(entry.deep))
