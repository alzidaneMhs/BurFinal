"""Keeps the ground out of buildings that stand on a slope.

A plan says nothing about most places around and between its walls, so whatever the landscape has there stays. Minecraft levels the ground around a building, but
only up to about three blocks above the floor. On a steep slope, a door leads into the earth then, and half a hall is filled with it. Here every place that people
need becomes free: rooms, the surroundings of altars, bosses and chests, and the shortest way out from each of them. Above these places, the opening becomes one block
wider with every block of height, so it looks like a hollow and can be climbed on every side.
"""

import collections

import numpy

from .architecture import AIR
from .inspect_structures import passable, reach

# It has a name of its own, because under water these places must not become dry.
OPEN = "void_air"

# How far around them the floor has to be free.
AROUND = {"boss": 7, "altar": 4, "seal": 3, "relic": 3, "bell": 3, "key": 3, "entrance": 3, "guard": 2, "chest": 2}


# Hills that are higher than this stay above the opening, so it is a cave there.
HIGHEST = 24


def ways(result, place):
    """The shortest way from every important place to the outside."""
    parents = {}
    reach(result, place, parents)
    order = {pos: number for number, pos in enumerate(parents)}
    goals = [pos for pos, (kind, _) in result["data"].items() if kind == "loot"] + [tuple(marker[1:]) for marker in result["markers"] if marker[0] in AROUND]
    for x, y, z in goals:
        # The one that is found first is the closest to the outside.
        around = [(x + dx, y + dy, z + dz) for dx in range(-2, 3) for dy in (-1, 0, 1) for dz in range(-2, 3) if abs(dx) + abs(dz) <= 2]
        end = min((pos for pos in around if pos in order), key=order.get, default=None)
        if end is not None:
            route = [end]
            while parents[route[-1]] is not None:
                route.append(parents[route[-1]])
            yield route


def exits(routes, result):
    """Where people walk over the edge of a building, as (x, y, z, direction). A yard in front of each of them is a piece of its own, see yard()."""
    (wide, _, deep), floor = result["size"], result["ground"] + 1
    found = collections.Counter()
    for route in routes:
        x, y, z = next((pos for pos in reversed(route) if 0 <= pos[0] < wide and 0 <= pos[2] < deep), (0, -1, 0))
        ox, _, oz = route[-1]
        if y in (floor, floor + 1):
            found[x, y, z, "south" if oz >= deep else "north" if oz < 0 else "east" if ox >= wide else "west"] += 1
    chosen = []
    for (x, y, z, side), _ in sorted(found.items(), key=lambda one: (-one[1], one[0])):
        # Two of them next to each other would be in each other's way.
        if all(side != other or max(abs(x - a), abs(z - b)) >= 2 * YARD_SIDE + 1 for a, _, b, other in chosen):
            chosen.append((x, y, z, side))
    return chosen[:4]


# The yard: this many blocks to both sides of its middle, away from the building and above the floor.
YARD_SIDE, YARD_LONG, YARD_HIGH = 7, 14, 13


def yard(step):
    """Free places in front of a door that is at the edge of a building. The ground rises like stairs behind them. Size, blocks, and where the door is.

    step is 1 if the door is one block higher than the ground."""
    size = [2 * YARD_SIDE + 1, YARD_HIGH + 1, YARD_LONG]
    blocks = {(x, y, z): "cave_air" for x in range(size[0]) for y in range(1, size[1]) for z in range(size[2]) if y - 1 >= max(0, abs(x - YARD_SIDE) - 1, z - 2)}
    return size, blocks, (YARD_SIDE, 1 + step, 0)


def open_up(entry, result):
    """Adds the free places to the blocks of a building."""
    if entry.place not in ("ground", "sea"):
        return result
    blocks, (wide, high, deep), ground = result["blocks"], result["size"], result["ground"]
    floor = ground + 1
    solid = numpy.zeros((high, deep, wide), bool)
    empty = numpy.ones_like(solid)
    for (x, y, z), block in blocks.items():
        empty[y, z, x] = False
        solid[y, z, x] = not passable(block.split("[")[0])
    free = numpy.zeros_like(solid)

    def add(x, y, z, far=1, up=2):
        """A free place, as far as no wall is in between."""
        area, queue = {(x, z)}, collections.deque([(x, z)])
        while queue:
            a, b = queue.popleft()
            for c, d in ((a + 1, b), (a - 1, b), (a, b + 1), (a, b - 1)):
                if (c, d) not in area and 0 <= c < wide and 0 <= d < deep and abs(c - x) <= far and abs(d - z) <= far and 0 <= y < high and not solid[min(y + 1, high - 1), d, c]:
                    area.add((c, d))
                    queue.append((c, d))
        for a, b in area:
            if 0 <= a < wide and 0 <= b < deep:
                free[max(floor, y):max(floor, y) + up, b, a] = True

    routes = list(ways(result, entry.place))
    for route in routes:
        for x, y, z in route:
            add(x, y, z)
    for role, x, y, z in result["markers"]:
        if role in AROUND:
            add(x, max(y, floor), z, AROUND[role], 4)
    for (x, y, z), (kind, _) in result["data"].items():
        if kind == "loot":
            add(x, max(y, floor), z, AROUND["chest"], 3)
    # Rooms: something of the building is above them, and there is a wall or a floor not far below.
    roof = numpy.flip(numpy.logical_or.accumulate(numpy.flip(solid, 0), 0), 0)
    free[floor:] |= roof[floor:]
    free &= ~solid
    for y in range(floor, high - 1):
        layer = free[y]
        wider = layer.copy()
        for dz in (-1, 0, 1):
            for dx in (-1, 0, 1):
                wider[max(0, dz):deep + min(0, dz), max(0, dx):wide + min(0, dx)] |= layer[max(0, -dz):deep + min(0, -dz), max(0, -dx):wide + min(0, -dx)]
        free[y + 1] |= wider & ~solid[y + 1]
    free[:floor] = free[floor + HIGHEST:] = False
    for y, z, x in numpy.argwhere(free & empty):
        blocks[int(x), int(y), int(z)] = OPEN
    if entry.place == "ground":
        result["exits"] = [(x, y, z, side) for x, y, z, side in exits(routes, result) if (x, y, z) not in result["data"] and blocks.get((x, y, z)) != "lodestone"]
    return result
