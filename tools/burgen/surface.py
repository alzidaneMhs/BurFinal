"""Which blocks the ground is made of."""

from .features import state


def rule(block):
    return {"type": "minecraft:block", "result_state": state(block)}


def when(condition, then):
    return {"type": "minecraft:condition", "if_true": condition, "then_run": then}


def first(*rules):
    rules = [entry for entry in rules if entry]
    return rules[0] if len(rules) == 1 else {"type": "minecraft:sequence", "sequence": rules}


def depth(extra, thick=False, ceiling=False):
    return {"type": "minecraft:stone_depth", "offset": extra, "add_surface_depth": thick, "secondary_depth_range": 0,
            "surface_type": "ceiling" if ceiling else "floor"}


def above(y):
    return {"type": "minecraft:y_above", "anchor": {"absolute": y}, "surface_depth_multiplier": 0, "add_stone_depth": False}


def speckles(name, low, high=10.0):
    return {"type": "minecraft:noise_threshold", "noise": name, "min_threshold": low, "max_threshold": high}


def biomes(names):
    return {"type": "minecraft:biome", "biome_is": sorted(f"burfinal:{name}" for name in names)}


DRY = {"type": "minecraft:water", "offset": 0, "surface_depth_multiplier": 0, "add_stone_depth": False}
STEEP = {"type": "minecraft:steep"}
BEDROCK = when({"type": "minecraft:vertical_gradient", "random_name": "minecraft:bedrock_floor", "true_at_and_below": {"above_bottom": 0},
                "false_at_and_above": {"above_bottom": 5}}, rule("bedrock"))
DEEPSLATE = when({"type": "minecraft:vertical_gradient", "random_name": "minecraft:deepslate", "true_at_and_below": {"absolute": 0},
                  "false_at_and_above": {"absolute": 8}}, rule("deepslate[axis=y]"))


def ground(look):
    """The rule of one kind of ground.

    top: the uppermost block, under: the blocks below it, wet: instead of both under water, steep: on cliffs,
    deep: everything else near the surface, patches: other blocks on top where a noise is high, low: below a height,
    bands: the coloured layers of badlands.
    """
    top = [when(STEEP, rule(look["steep"]))] if "steep" in look else []
    if "low" in look:
        y, block = look["low"]
        top.append(when({"type": "minecraft:not", "invert": above(y)}, rule(block)))
    if "high" in look:
        y, block = look["high"]
        top.append(when(above(y), rule(block)))
    top += [when(speckles(f"minecraft:{noise}", low, high), rule(block)) for block, noise, low, high in look.get("patches", [])]
    top.append(rule(look["top"]))
    surface = when(depth(0), first(when(DRY, first(*top)), rule(look.get("wet", look.get("under", look["top"])))))
    below = when(depth(0, thick=True), first(when(STEEP, rule(look["steep"])) if "steep" in look else None, rule(look.get("under", look["top"]))))
    rest = {"type": "minecraft:bandlands"} if look.get("bands") else rule(look["deep"]) if "deep" in look else None
    return first(surface, below, rest)


def grouped(terrains):
    """Terrains with the same ground share a rule, so that fewer biomes have to be compared."""
    groups = {}
    for terrain in terrains:
        groups.setdefault(repr(terrain["ground"]), (terrain["ground"], []))[1].append(terrain["id"])
    # The most common ones are asked first.
    ordered = sorted(groups.values(), key=lambda group: -len(group[1]))
    return [when(biomes(names), ground(look)) for look, names in ordered]


def overworld(terrains):
    return first(BEDROCK, when({"type": "minecraft:above_preliminary_surface"}, first(*grouped(terrains))), DEEPSLATE)


def nether(terrains):
    return first(BEDROCK, *grouped(terrains))


def end(terrains):
    return first(*grouped(terrains))
