"""Knows where Minecraft tries to put structures, without starting it."""

import json

from .engine import PACK

MASK = (1 << 48) - 1


class JavaRandom:
    def __init__(self, seed):
        self.seed = (seed ^ 0x5DEECE66D) & MASK

    def next(self, bits):
        self.seed = (self.seed * 0x5DEECE66D + 0xB) & MASK
        return self.seed >> (48 - bits)

    def below(self, bound):
        if bound & (bound - 1) == 0:
            return bound * self.next(31) >> 31
        while True:
            bits = self.next(31)
            if bits - bits % bound + bound - 1 < 1 << 31:
                return bits % bound


def placement(name):
    return json.loads((PACK / f"data/burfinal/worldgen/structure_set/{name}.json").read_text("utf-8"))["placement"]


def spots(name, seed, cells):
    """The chunk in every cell of the grid, for cells from -cells to cells - 1."""
    rule = placement(name)
    spacing, room, salt = rule["spacing"], rule["spacing"] - rule["separation"], rule["salt"]
    for left in range(-cells, cells):
        for front in range(-cells, cells):
            random = JavaRandom((left * 341873128712 + front * 132897987541 + seed + salt) & 0xFFFFFFFFFFFFFFFF)
            x = random.below(room)
            yield left * spacing + x, front * spacing + random.below(room)
