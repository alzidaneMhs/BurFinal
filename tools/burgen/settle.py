"""The last look at a building: what Minecraft would not leave as it is. Rooms are put into each other, so a chest can stand where half a bed was."""

from .architecture import AIR, STEP

SOFT = {"none", "air", "cave_air", "light", "water", "lava", "fire", "soul_fire", "structure_void"}
# What falls, and what looks like it but stays.
FALLS = {"sand": "sandstone", "red_sand": "red_sandstone", "gravel": "cobblestone", "suspicious_sand": "sandstone", "suspicious_gravel": "cobblestone"}
WALL = {"north": (0, 0, 1), "south": (0, 0, -1), "west": (1, 0, 0), "east": (-1, 0, 0)}
# Cannot hold anything that hangs on it or stands on it.
FRAIL = ("carpet", "torch", "_button", "candle", "flower", "tulip", "roots", "fern", "grass", "vine", "lichen", "vein", "cobweb", "_sign", "banner", "rail", "pressure_plate", "sapling",
         "snow", "lantern", "petals", "sprouts", "coral_fan", "pickle", "bush", "allium", "bluet", "ladder")
FULL = ("sea_lantern", "jack_o_lantern", "grass_block", "snow_block", "mushroom_block", "_roots_block", "muddy_mangrove_roots", "mangrove_roots", "flowering_azalea_leaves")

# What some plants grow on, and what replaces a floor on which they would not stay.
DIRT = ("dirt", "coarse_dirt", "rooted_dirt", "grass_block", "podzol", "mycelium", "moss_block", "pale_moss_block", "mud", "muddy_mangrove_roots", "farmland")
SOILS = {"moss_block": (("short_grass", "fern", "tall_grass", "large_fern", "poppy", "dandelion", "allium", "azure_bluet", "blue_orchid", "cornflower", "oxeye_daisy", "lily_of_the_valley",
                         "red_tulip", "orange_tulip", "white_tulip", "pink_tulip", "sweet_berry_bush", "azalea", "flowering_azalea", "pink_petals", "wildflowers", "bush", "firefly_bush",
                         "wither_rose", "torchflower", "closed_eyeblossom", "open_eyeblossom"), DIRT),
         "podzol": (("red_mushroom", "brown_mushroom"), ("mycelium", "podzol", "crimson_nylium", "warped_nylium")),
         "crimson_nylium": (("crimson_roots", "crimson_fungus"), (*DIRT, "crimson_nylium", "warped_nylium", "soul_soil")),
         "warped_nylium": (("warped_roots", "warped_fungus", "nether_sprouts"), (*DIRT, "crimson_nylium", "warped_nylium", "soul_soil")),
         "coarse_dirt": (("dead_bush",), (*DIRT, "sand", "red_sand", "terracotta", "suspicious_sand")),
         "snow_block": (("snow",), ())}
SOIL = {plant: (soil, fine) for soil, (plants, fine) in SOILS.items() for plant in plants}
SHAPED = ("slab", "stairs", "_wall", "fence", "pane", "bars", "chain", "door", "carpet", "leaves", "chest", "barrel", "anvil", "campfire", "path", "farmland", "jigsaw", "lodestone")


def parts(state):
    name, _, rest = state.removeprefix("minecraft:").partition("[")
    return name, dict(part.split("=") for part in rest.rstrip("]").split(",") if part)


def state(name, properties):
    return f"{name}[{','.join(f'{key}={value}' for key, value in properties.items())}]" if properties else name


def holds(name):
    return name not in SOFT and (name in FULL or not any(part in name for part in FRAIL))


def settle(blocks, fixed, wet=False, grounded=True):
    """Repairs a building that is under water (wet), or has the ground below its floor (grounded). Nothing is changed at the positions in fixed, where chests and markers are. Returns the building and what was wrong."""
    blocks, wrong = dict(blocks), []

    def name(x, y, z):
        # Below the floor there is the ground, everywhere else only air.
        return parts(blocks[x, y, z])[0] if (x, y, z) in blocks else "stone" if y <= 0 and grounded else "none"

    for pos in sorted(blocks, key=lambda pos: (pos[1], pos)):
        x, y, z = pos
        block, has = parts(blocks[pos])
        if block.endswith("_bed"):
            dx, dz = STEP[has["facing"]]
            way = 1 if has["part"] == "foot" else -1
            other = x + dx * way, y, z + dz * way
            wanted = state(block, {"facing": has["facing"], "part": "head" if has["part"] == "foot" else "foot"})
            if parts(blocks.get(other, AIR)) != parts(wanted):
                wrong.append((block, pos))
                if name(*other) in SOFT and other not in fixed and holds(name(other[0], y - 1, other[2])):
                    blocks[other] = wanted
                else:
                    blocks[pos] = AIR
        elif block in ("lantern", "soul_lantern"):
            up, down = holds(name(x, y + 1, z)), holds(name(x, y - 1, z))
            hangs = has.get("hanging") == "true"
            if not (up if hangs else down):
                wrong.append((block, pos))
                if up or down:
                    blocks[pos] = state(block, {**has, "hanging": "true" if up else "false"})
                    continue
                # Too low for its ceiling: a chain, if the ceiling is near.
                far = next((far for far in range(2, 7) if holds(name(x, y + far, z))), None)
                if far and all((x, y + step, z) not in fixed for step in range(1, far)):
                    for step in range(1, far):
                        blocks[x, y + step, z] = "iron_chain[axis=y]"
                    blocks[pos] = state(block, {**has, "hanging": "true"})
                else:
                    blocks[pos] = AIR
        elif block == "ladder":
            dx, _, dz = WALL[has["facing"]]
            if not holds(name(x + dx, y, z + dz)):
                wrong.append((block, pos))
                other = next((facing for facing, (ox, _, oz) in WALL.items() if holds(name(x + ox, y, z + oz)) and name(x + ox, y, z + oz) != "ladder"), None)
                blocks[pos] = state(block, {**has, "facing": other}) if other else AIR
        elif block.endswith("_carpet") or block in SOIL or block.endswith(("rail", "redstone_wire", "_pressure_plate")):
            soil, fine = SOIL.get(block, (None, ()))
            under = name(x, y - 1, z)
            if wet and block.endswith(("_carpet", "rail")) or not holds(under):
                # Water washes it away.
                wrong.append((block, pos))
                blocks[pos] = AIR
            elif soil and under not in fine and (x, y - 1, z) in blocks and (block != "snow" or under.endswith("ice")):
                wrong.append((block, pos))
                if (x, y - 1, z) in fixed or any(part in under for part in SHAPED):
                    blocks[pos] = AIR
                else:
                    blocks[x, y - 1, z] = soil
        elif wet and block == "cobweb":
            blocks[pos] = AIR
        elif block in FALLS or block.endswith("concrete_powder"):
            if name(x, y - 1, z) in SOFT:
                wrong.append((block, pos))
                blocks[pos] = FALLS.get(block) or block.removesuffix("_powder")
    return blocks, wrong
