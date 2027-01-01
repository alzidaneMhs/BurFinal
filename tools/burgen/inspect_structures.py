"""Checks the buildings without a server: valid blocks, no copies, things that can be reached, room for the bosses."""

import collections

from .architecture import AIR

OPEN = ("air", "carpet", "torch", "rail", "banner", "_door", "button", "pressure_plate", "sapling", "grass", "fern", "poppy", "mushroom", "roots", "vine",
        "dead_bush", "candle", "snow", "cobweb", "sign", "ladder", "scaffolding", "water", "tripwire", "sensor_none", "petals", "bush", "sprouts", "azalea_none",
        "flower", "lichen", "vein", "lantern", "chain", "end_rod", "skull", "head", "fan", "seagrass", "kelp", "pointed", "berry", "firefly")
FULL = ("block", "grass_block", "mushroom_block", "mushroom_stem", "snow_block", "roots_none")
CLIMB = ("ladder", "scaffolding", "water", "vine")


def passable(name):
    if name.endswith(("_block", "_stem", "_leaves")) or name in ("grass_block", "waterlogged"):
        return False
    return any(part in name for part in OPEN)


def reach(result, place, parents=None):
    """All positions where the feet of a player can get to: walking, jumping one block, falling, climbing and swimming.

    parents gets the position from which each of them is reached, beginning outside."""
    blocks, (wide, high, deep), ground = result["blocks"], result["size"], result["ground"]
    names = {pos: block.split("[")[0] for pos, block in blocks.items()}
    outside = "water" if place == "sea" else AIR

    def at(x, y, z):
        name = names.get((x, y, z))
        if name is None:
            return "stone" if y <= ground and place != "sky" else outside
        return name

    def free(x, y, z):
        return passable(at(x, y, z)) and passable(at(x, y + 1, z))

    def held(x, y, z):
        return not passable(at(x, y - 1, z)) or any(part in at(x, y, z) for part in CLIMB) or any(part in at(x, y - 1, z) for part in CLIMB)

    if place in ("sky", "cave"):
        # People arrive from above, or through any tunnel.
        start = [(x, ground + 1, z) for x in range(-1, wide + 1) for z in range(-1, deep + 1)
                 if place == "sky" and free(x, ground + 1, z) and held(x, ground + 1, z) or not (0 <= x < wide and 0 <= z < deep)]
        if place == "sky":
            start = []
            for x in range(wide):
                for z in range(deep):
                    top = max((y for y in range(high) if not passable(at(x, y, z))), default=None)
                    if top is not None and top < ground + 13:
                        start.append((x, top + 1, z))
    else:
        start = [(x, ground + 1, z) for x in range(-1, wide + 1) for z in range(-1, deep + 1) if not (0 <= x < wide and 0 <= z < deep)]
        start += [(x, ground + 1, z) for x in range(wide) for z in range(deep) if (x, ground + 1, z) not in names and (x, ground, z) not in names]
    if parents is not None:
        # Only from outside, and the closest positions first.
        start = [pos for pos in start if not (0 <= pos[0] < wide and 0 <= pos[2] < deep)]
        parents.update(dict.fromkeys(start))
    seen, queue = set(start), collections.deque(start)
    while queue:
        x, y, z = queue.popleft()
        steps = [(x + 1, y, z), (x - 1, y, z), (x, y, z + 1), (x, y, z - 1)]
        climbing = any(part in at(x, y, z) for part in CLIMB) or any(part in at(x, y - 1, z) for part in CLIMB)
        moves = []
        for step in steps:
            if free(*step):
                moves.append(step)
            elif free(step[0], y + 1, step[2]) and passable(at(x, y + 2, z)) and (held(x, y, z)):
                moves.append((step[0], y + 1, step[2]))
        if climbing and free(x, y + 1, z):
            moves.append((x, y + 1, z))
        if free(x, y - 1, z):
            moves = [(x, y - 1, z)] + (moves if held(x, y, z) or climbing else [])
        elif not held(x, y, z) and not climbing:
            moves = []
        for pos in moves:
            if pos not in seen and -3 <= pos[0] <= wide + 2 and -3 <= pos[2] <= deep + 2 and -2 <= pos[1] <= high + 3:
                seen.add(pos)
                queue.append(pos)
                if parents is not None:
                    parents[pos] = (x, y, z)
    return seen


def near(seen, pos, far=3):
    """Whether somebody who stands on one of the positions can touch the block."""
    x, y, z = pos
    return any((x + dx, y + dy, z + dz) in seen for dx in range(-far, far + 1) for dz in range(-far, far + 1) for dy in range(-1, 2)
               if abs(dx) + abs(dz) <= far)


def check(entry, result, known):
    problems = []
    for block in set(result["blocks"].values()):
        name, _, rest = block.partition("[")
        definition = known.get("minecraft:" + name)
        if definition is None:
            problems.append(f"unknown block {name}")
            continue
        for part in filter(None, rest.rstrip("]").split(",")):
            key, value = part.split("=")
            if value not in definition.get("properties", {}).get(key, ()):
                problems.append(f"{name} has no {part}")
    seen = reach(result, entry.place)
    containers = [pos for pos, (kind, _) in result["data"].items() if kind == "loot"]
    if not containers:
        problems.append("no container")
    for pos in containers:
        if not result["blocks"].get(pos, "").startswith(("chest", "barrel")):
            problems.append(f"no container left at {pos}")
        elif not near(seen, pos, 2):
            problems.append(f"cannot reach the container at {pos}")
    for role, x, y, z in result["markers"]:
        if role in ("altar", "seal", "relic", "bell", "key"):
            if result["blocks"].get((x, y, z)) != "lodestone":
                problems.append(f"no stone for the {role} at {x, y, z}")
            elif not near(seen, (x, y, z)):
                problems.append(f"cannot reach the {role} at {x, y, z}")
        elif role in ("boss", "room", "entrance", "guard"):
            room = sum(passable(result["blocks"].get((x + dx, y + dy, z + dz), AIR).split("[")[0]) for dx in (-1, 0, 1) for dz in (-1, 0, 1) for dy in range(4))
            if room < (18 if role == "entrance" else 28) or (x, y, z) not in seen and not near(seen, (x, y, z), 2):
                problems.append(f"no room for the {role} at {x, y, z} ({room}/36, {'reached' if near(seen, (x, y, z), 2) else 'closed off'})")
    size = result["size"]
    if max(size[0], size[2]) > 112 or size[1] > 100:
        problems.append(f"too large {size}")
    if not 0 <= result["ground"] < size[1]:
        problems.append(f"no floor on the ground ({result['ground']})")
    return problems


def inspect(results, known):
    """results is [(entry, result)]. Returns {id: [problem]}."""
    problems, copies = {}, {}
    for entry, result in results:
        found = check(entry, result, known)
        shape = hash(frozenset(result["blocks"].items()))
        if shape in copies:
            found.append(f"copy of {copies[shape]}")
        copies[shape] = entry.id
        if found:
            problems[entry.id] = found
    return problems
