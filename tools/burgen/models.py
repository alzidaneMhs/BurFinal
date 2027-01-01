"""Bodies and ornaments of bosses, put together from ordinary items, so that nobody needs a resource pack to see them.

Positions are in blocks and count from the middle of the part above, x to its left, y up and z to the front. Rotations are in degrees, first y, then x, then z.
"""

import math

from . import looks, yamlish

PACK = {"pack-id": "burfinal:visuals", "least-version": 1}


class Model:
    def __init__(self, id, mode, comment):
        self.id, self.mode, self.comment = id, mode, comment
        self.parts = []
        self.moves = {}
        self.settings = {}

    def part(self, id, item, at=(0, 0, 0), size=(1, 1, 1), turn=(0, 0, 0), parent=None, pivot=None, **more):
        part = {"id": id, **({"parent": parent} if parent else {}), "item": item, "position": list(at)}
        if any(turn):
            part["rotation"] = list(turn)
        part["scale"] = list(size) if isinstance(size, (tuple, list)) else [size] * 3
        if pivot:
            part["pivot"] = list(pivot)
        self.parts.append({**part, **{key.replace("_", "-"): value for key, value in more.items()}})
        return id

    def pair(self, id, item, at, size, turn=(0, 0, 0), pivot=None, parent=None, **more):
        """The same on both sides."""
        for side, sign in (("left", 1), ("right", -1)):
            above = parent.replace("*", side) if parent else None
            self.part(f"{id}_{side}", item, (at[0] * sign, at[1], at[2]), size, (turn[0], turn[1] * sign, turn[2] * sign), above, (pivot[0] * sign, pivot[1], pivot[2]) if pivot else None, **more)

    def move(self, name, length, tracks, loop=False, linear=False):
        """tracks: part -> list of (time in ticks, what changes)"""
        known = {part["id"] for part in self.parts}
        assert tracks.keys() <= known, tracks.keys() - known
        old = self.moves.get(name, {"tracks": {}})["tracks"]
        self.moves[name] = {"length": f"{length}t", "loop": loop, **({"linear": True} if linear else {}),
                            "tracks": {**old, **{part: [{"at": f"{at}t", **{key: list(value) if isinstance(value, (tuple, list)) else [value] * 3 for key, value in change.items()}} for at, change in frames]
                                                 for part, frames in tracks.items()}}}

    def ring(self, id, items, radius, height, size, turn=(0, 0, 0), upright=(0, 0, 0), parent=None, **more):
        """Things around a middle that is not visible itself, so that they can turn together."""
        self.part(id, "minecraft:stone", (0, height, 0), 0, turn, parent)
        for number, item in enumerate(items):
            angle = math.tau * number / len(items)
            self.part(f"{id}_{number + 1}", item, (round(math.sin(angle) * radius, 3), 0, round(math.cos(angle) * radius, 3)), size, (upright[0], round(math.degrees(angle), 1) + upright[1], upright[2]), id, **more)
        return id

    def yaml(self):
        uses_pack = any("item-model" in part for part in self.parts)
        return {"id": f"burfinal:{self.id}", **({"resource-pack": PACK} if uses_pack else {}), **self.settings, "parts": self.parts, "animations": self.moves}


ALL = {}


def model(id, mode, comment):
    ALL[id] = Model(id, mode, comment)
    return ALL[id]


def spin(model, seconds, *rings):
    """Lets rings turn all the time. Every second one goes the other way."""
    ticks = seconds * 20
    model.move("idle", ticks, {ring: [(0, {"rotation": (0, 0, 0)}), (ticks, {"rotation": (0, 360 if number % 2 == 0 else -360, 0)})] for number, ring in enumerate(rings)}, loop=True, linear=True)


def flash(model, ring, seconds=1):
    """A ring that opens while the boss casts something."""
    ticks = int(seconds * 20)
    model.move("cast", ticks, {ring: [(0, {"rotation": (0, 0, 0)}), (ticks // 2, {"rotation": (0, 120, 0), "position": (0, 0.5, 0)}), (ticks, {"rotation": (0, 360, 0)})]})


# --- Ornaments: the creature of Minecraft stays visible ---

m = model("null_herald", "HYBRID", "Splinters of the obelisk that circle around the Herald.")
m.ring("shards", ["crying_obsidian", "obsidian", "crying_obsidian", "obsidian"], 1.5, 2.2, (0.28, 0.9, 0.28), upright=(12, 0, 8))
spin(m, 8, "shards")
flash(m, "shards")

m = model("hollow_sovereign", "HYBRID", "A crown that floats above an empty helmet, and pieces of a throne.")
m.ring("crown", ["gilded_blackstone"] * 6, 0.55, 5.7, (0.16, 0.6, 0.16), upright=(-14, 0, 0))
m.ring("throne", ["blackstone", "polished_blackstone_bricks", "crying_obsidian"] * 2, 2.6, 2.6, (0.5, 1.4, 0.35), upright=(0, 0, 10), states=["judgement", "hollow"])
spin(m, 14, "crown", "throne")
flash(m, "crown")

m = model("dying_sun", "HYBRID", "Two rings of fire around the small sun.")
m.ring("inner", ["shroomlight", "magma_block"] * 4, 2.4, 2.6, (0.9, 0.3, 0.3), turn=(0, 0, 22), light=15)
m.ring("outer", ["magma_block"] * 10, 3.6, 2.6, (1.1, 0.25, 0.35), turn=(0, 0, -28), light=15)
m.ring("flares", ["shroomlight"] * 5, 4.6, 2.6, (0.4, 1.3, 0.4), turn=(70, 0, 0), light=15, states=["dusk"])
spin(m, 10, "inner", "outer", "flares")
flash(m, "outer")

m = model("glacial_behemoth", "HYBRID", "Ice that has grown on its back.")
for number, (x, y, z, size, tilt) in enumerate(((0, 4.3, 0.6, 1.5, 8), (0.8, 4.0, -0.5, 1.1, -16), (-0.8, 4.0, -0.3, 1.2, 18), (0.3, 3.9, -1.5, 0.9, -8), (-0.5, 4.1, 1.6, 0.9, 12)), 1):
    m.part(f"spike_{number}", "blue_ice" if number % 2 else "packed_ice", (x, y, z), (0.45, size * 1.5, 0.45), (-18, 30 * number, tilt), states=["wandering"])
    m.part(f"stump_{number}", "packed_ice", (x, y - 0.4, z), (0.5, 0.6, 0.5), (-18, 30 * number, tilt), states=["thaw"])

m = model("winter_sovereign", "HYBRID", "A crown of icicles and a collar of frost.")
m.ring("crown", ["blue_ice", "packed_ice"] * 4, 0.6, 4.9, (0.13, 0.8, 0.13), upright=(-16, 0, 0))
m.ring("frost", ["ice"] * 6, 2.4, 1.6, (0.22, 1.1, 0.22), upright=(0, 0, 14), states=["deep_winter", "last_frost"])
spin(m, 16, "crown", "frost")
flash(m, "crown")

m = model("crown_of_the_tempest", "HYBRID", "Lightning rods that hold the storm together.")
m.ring("rods", ["lightning_rod"] * 8, 2.4, 3.2, (0.9, 1.5, 0.9), upright=(-20, 0, 0))
m.ring("clouds", ["white_wool", "light_gray_wool", "gray_wool"] * 3, 3.2, 1.0, (1.3, 0.35, 0.8), turn=(8, 0, 0))
m.ring("sparks", ["sea_lantern"] * 6, 3.0, 4.6, 0.25, light=15, states=["gale", "hurricane"])
spin(m, 6, "rods", "clouds", "sparks")
flash(m, "rods", 0.8)

m = model("astral_regent", "HYBRID", "A halo of stars behind the head, and small moons.")
m.part("halo", "minecraft:stone", (0, 5.2, -0.7), 0, (90, 0, 0))
for number in range(12):
    angle = math.tau * number / 12
    long = number % 3 == 0
    m.part(f"ray_{number + 1}", "end_rod", (round(math.sin(angle) * (1.7 if long else 1.5), 3), 0, round(math.cos(angle) * (1.7 if long else 1.5), 3)), (1.2, 1.4 if long else 0.8, 1.2),
           (90, round(math.degrees(angle), 1), 0), "halo", light=15)
m.ring("moons", ["sea_lantern", "end_stone", "purpur_block", "sea_lantern", "calcite", "obsidian"], 3.4, 3.0, 0.5, turn=(14, 0, 0), light=12)
m.ring("eclipse", ["black_concrete"] * 8, 4.2, 2.2, (0.35, 1.2, 0.35), upright=(0, 0, 20), states=["eclipse", "starless"])
spin(m, 18, "halo", "moons", "eclipse")
flash(m, "moons")

m = model("voidglass_sentinel", "HYBRID", "Panes of voidglass that follow the Sentinel.")
m.ring("panes", ["purple_stained_glass", "magenta_stained_glass", "purple_stained_glass", "black_stained_glass"] * 2, 2.5, 2.4, (1.0, 1.9, 0.1))
spin(m, 12, "panes")
flash(m, "panes")

m = model("lost_king", "HYBRID", "A crown that is too heavy.")
m.ring("crown", ["gold_block", "redstone_block"] * 4, 0.62, 4.0, (0.2, 0.55, 0.2), upright=(-12, 0, 0), states=["on_the_throne", "the_uprising"])
spin(m, 30, "crown")

m = model("crownspine_guardian", "HYBRID", "Shoulders of stone, with the three seals of the mountain.")
m.pair("shoulder", "stone_bricks", (2.0, 4.9, 0), (1.3, 0.9, 1.4), (0, 0, -12))
m.pair("tower", "chiseled_stone_bricks", (2.1, 5.8, 0), (0.7, 1.0, 0.7), (0, 0, -12))
for number, state in enumerate((["first_seal"], ["first_seal", "second_seal"], ["first_seal", "second_seal", "third_seal"]), 1):
    m.part(f"seal_{number}", "gold_block", ((number - 2) * 0.8, 4.2, 1.25), (0.5, 0.5, 0.15), (0, 0, 45), states=state)

m = model("blooming_horror", "HYBRID", "Petals that open further in every part of the fight.")
for state, tilt, color in (("prayer", -68, "purple_wool"), ("revelation", -35, "magenta_wool"), ("ascension", -6, "pink_wool")):
    m.ring(state, [color] * 8, 1.9 if tilt > -40 else 1.2, 1.1 if tilt > -40 else 1.8, (0.9, 0.1, 2.2), upright=(tilt, 0, 0), states=[state])
spin(m, 40, "prayer", "revelation", "ascension")

m = model("first_bloom", "HYBRID", "A bud, a flower, and what is left of it.")
for state, tilt, color, leaf in (("bud", -72, "pink_wool", "moss_block"), ("blossom", -22, "pink_wool", "white_wool"), ("wither", 24, "brown_wool", "dead_bush")):
    m.ring(state, [color] * 8, 1.7 if tilt > -40 else 0.95, 0.8 if tilt > -40 else 1.5, (0.8, 0.08, 1.9), upright=(tilt, 0, 0), states=[state])
    m.ring(f"{state}_inner", [leaf if leaf != "dead_bush" else "coarse_dirt"] * 6, 1.0 if tilt > -40 else 0.7, 1.2, (0.5, 0.08, 1.1), upright=(tilt - 18, 30, 0), states=[state])
spin(m, 40, "bud", "blossom", "wither", "bud_inner", "blossom_inner", "wither_inner")

m = model("first_flame", "HYBRID", "Three rings around the oldest fire. The last one burns blue.")
m.ring("ember", ["magma_block"] * 6, 2.4, 3.0, (0.9, 0.3, 0.3), turn=(0, 0, 20), light=15)
m.ring("flame", ["shroomlight"] * 8, 3.4, 3.0, (1.0, 0.3, 0.3), turn=(0, 0, -26), light=15, states=["flame", "wildfire", "soulfire"])
m.ring("wildfire", ["gilded_blackstone"] * 10, 4.4, 3.0, (1.0, 0.35, 0.35), turn=(24, 0, 0), states=["wildfire", "soulfire"])
m.ring("soulfire", ["sea_lantern"] * 6, 5.2, 3.0, (0.4, 1.4, 0.4), light=15, states=["soulfire"])
spin(m, 9, "ember", "flame", "wildfire", "soulfire")
flash(m, "ember")

m = model("outer_dark", "HYBRID", "Holes in the world. The deeper the night, the more there are.")
m.ring("holes", ["black_concrete"] * 5, 2.8, 4.0, 0.7, turn=(10, 0, 0))
m.ring("night", ["black_concrete", "obsidian"] * 4, 3.9, 2.4, (0.4, 1.8, 0.4), upright=(0, 0, 25), states=["night", "midnight", "the_outer_dark"])
m.ring("eyes", ["pearlescent_froglight"] * 9, 3.3, 5.2, (0.35, 0.1, 0.1), light=15, states=["midnight", "the_outer_dark"])
m.ring("horizon", ["black_concrete"] * 14, 5.4, 0.4, (1.6, 0.15, 0.5), states=["the_outer_dark"])
spin(m, 11, "holes", "night", "eyes", "horizon")
flash(m, "night")

# --- Whole bodies: the creature of Minecraft is only there to be hit ---


def beating(m, strong):
    m.move("idle", 40, {"heart": [(0, {"scale": 1}), (6, {"scale": strong}), (12, {"scale": 1}), (18, {"scale": 1 + (strong - 1) * 0.6}), (26, {"scale": 1}), (40, {"scale": 1})],
                        "facet_1": [(0, {"scale": 1}), (7, {"scale": strong}), (14, {"scale": 1}), (40, {"scale": 1})], "facet_2": [(0, {"scale": 1}), (8, {"scale": strong}), (16, {"scale": 1}), (40, {"scale": 1})]}, loop=True)
    m.move("hurt", 8, {"heart": [(0, {"scale": 1}), (3, {"scale": 0.85}), (8, {"scale": 1})]})
    m.move("cast", 24, {"heart": [(0, {"scale": 1}), (18, {"scale": 0.75}), (24, {"scale": 1.25})], "shards": [(0, {"rotation": (0, 0, 0)}), (24, {"rotation": (0, 180, 0)})]})
    m.move("death", 40, {part: [(0, {"scale": 1}), (12, {"scale": 1.4}), (40, {"scale": 0})] for part in ("heart", "facet_1", "facet_2")})


def heart(id, comment, core, shell, last, shards, last_state, strong):
    m = model(id, "RESOURCE_PACK_MODEL", comment)
    m.part("heart", core, (0, 1.9, 0), 1.7, (45, 0, 35), light=15)
    m.part("facet_1", shell, (0, 1.9, 0), 1.75, (20, 45, 0), light=12)
    m.part("facet_2", shell, (0, 1.9, 0), 1.75, (0, 20, 45), light=12)
    m.part("crack", last, (0, 1.9, 0), 1.95, (10, 70, 20), light=15, states=[last_state])
    m.ring("shards", shards, 2.4, 1.9, (0.3, 1.0, 0.3), turn=(12, 0, 0), upright=(15, 0, 20), light=12)
    beating(m, strong)


heart("crystalheart_sovereign", "A crystal that beats. Made from ordinary blocks.", "pearlescent_froglight", "amethyst_block", "magenta_stained_glass", ["amethyst_block", "purple_stained_glass"] * 4, "arrhythmia", 1.2)
heart("heart_of_the_end", "The heart that carries the islands.", "ochre_froglight", "purpur_block", "red_stained_glass", ["end_stone", "purpur_pillar", "crying_obsidian"] * 3, "panic", 1.25)

m = model("shackled_star", "RESOURCE_PACK_MODEL", "A star, held by chains until half of its power is gone.")
m.part("heart", "sea_lantern", (0, 1.2, 0), 1.3, (45, 0, 35), light=15)
m.part("facet_1", "pearlescent_froglight", (0, 1.2, 0), 1.3, (0, 45, 0), light=15)
m.part("facet_2", "white_stained_glass", (0, 1.2, 0), 1.6, (30, 15, 45), light=15)
m.ring("shards", ["end_rod"] * 8, 1.6, 1.2, (1.4, 1.3, 1.4), upright=(90, 0, 0), light=15)
for number, (yaw, pitch) in enumerate(((45, 35), (135, 35), (225, 35), (315, 35)), 1):
    m.part(f"chain_{number}", "netherite_block", (round(math.sin(math.radians(yaw)) * 1.9, 2), -0.3, round(math.cos(math.radians(yaw)) * 1.9, 2)), (0.14, 3.0, 0.14), (40, yaw, 0), states=["shackled"])
beating(m, 1.1)

m = model("prism_golem", "RESOURCE_PACK_MODEL", "Made from amethyst. With the resource pack of BurFinal its heart and its shoulders have models of their own.")
m.part("body", "amethyst_block", (0, 2.9, 0), (1.7, 1.6, 1.0))
m.part("waist", "purple_stained_glass", (0, -1.05, 0), (1.0, 0.6, 0.7), parent="body")
m.part("core", "pearlescent_froglight", (0, 0.1, 0.42), 0.62, (0, 0, 45), "body", light=15, item_model="burfinal:prism_core")
m.part("head", "amethyst_block", (0, 1.15, 0.15), (0.75, 0.75, 0.75), (0, 0, 0), "body", (0, -0.35, 0))
m.pair("eye", "sea_lantern", (0.2, 0.05, 0.36), (0.16, 0.1, 0.06), parent="head", light=15)
for number, (x, turn, tall) in enumerate(((0, 0, 0.8), (0.25, -18, 0.55), (-0.25, 18, 0.55)), 1):
    m.part(f"crest_{number}", "purple_stained_glass", (x, 0.55, -0.05), (0.16, tall, 0.16), (-14, 0, turn), "head")
m.pair("shoulder", "amethyst_block", (1.15, 0.6, 0), (0.85, 0.8, 0.95), (0, 0, -14), parent="body", item_model="burfinal:prism_shoulder")
m.pair("arm", "purple_stained_glass", (1.25, -0.45, 0), (0.5, 1.5, 0.5), pivot=(0, 0.75, 0), parent="body")
m.pair("fist", "amethyst_block", (0, -1.05, 0.05), (0.75, 0.8, 0.8), parent="arm_*")
m.pair("leg", "amethyst_block", (0.5, -2.05, 0), (0.6, 1.6, 0.7), pivot=(0, 0.8, 0), parent="body")
m.part("glow", "magenta_stained_glass", (0, 0, 0), (1.85, 1.75, 1.15), (0, 0, 0), "body", light=15, states=["cracked"])
m.move("idle", 60, {"body": [(0, {"position": (0, 0, 0)}), (30, {"position": (0, 0.06, 0)}), (60, {"position": (0, 0, 0)})], "head": [(0, {"rotation": (0, 0, 0)}), (20, {"rotation": (0, 8, 0)}), (42, {"rotation": (0, -8, 0)}), (60, {"rotation": (0, 0, 0)})],
                    "arm_left": [(0, {"rotation": (0, 0, 4)}), (30, {"rotation": (0, 0, 8)}), (60, {"rotation": (0, 0, 4)})], "arm_right": [(0, {"rotation": (0, 0, -4)}), (30, {"rotation": (0, 0, -8)}), (60, {"rotation": (0, 0, -4)})]}, loop=True)


def walking(m, ticks, swing, arms=()):
    tracks = {"leg_left": swing, "leg_right": -swing}
    tracks.update({arm: (-swing if arm.endswith("left") else swing) * 0.8 for arm in arms})
    m.move("walk", ticks, {part: [(0, {"rotation": (0, 0, 0)}), (ticks // 4, {"rotation": (angle, 0, 0)}), (ticks // 2, {"rotation": (0, 0, 0)}), (ticks * 3 // 4, {"rotation": (-angle, 0, 0)}), (ticks, {"rotation": (0, 0, 0)})]
                           for part, angle in tracks.items()}, loop=True)


def striking(m, body="body"):
    """Both arms go up while it casts and come down when it hits."""
    m.move("cast", 24, {"arm_left": [(0, {"rotation": (0, 0, 0)}), (20, {"rotation": (-160, 0, 0)}), (24, {"rotation": (-160, 0, 0)})], "arm_right": [(0, {"rotation": (0, 0, 0)}), (20, {"rotation": (-160, 0, 0)}), (24, {"rotation": (-160, 0, 0)})]})
    m.move("attack", 16, {"arm_left": [(0, {"rotation": (-160, 0, 0)}), (4, {"rotation": (-35, 0, 0)}), (16, {"rotation": (0, 0, 0)})], "arm_right": [(0, {"rotation": (-160, 0, 0)}), (4, {"rotation": (-35, 0, 0)}), (16, {"rotation": (0, 0, 0)})],
                          body: [(0, {"rotation": (0, 0, 0)}), (4, {"rotation": (18, 0, 0)}), (16, {"rotation": (0, 0, 0)})]})
    m.move("hurt", 6, {body: [(0, {"rotation": (0, 0, 0)}), (2, {"rotation": (-6, 0, 0)}), (6, {"rotation": (0, 0, 0)})]})
    m.move("phase-transition", 40, {body: [(0, {"rotation": (0, 0, 0)}), (10, {"rotation": (22, 0, 0), "position": (0, -0.4, 0)}), (30, {"rotation": (22, 0, 0), "position": (0, -0.4, 0)}), (40, {"rotation": (0, 0, 0)})]})
    m.move("death", 40, {body: [(0, {"rotation": (0, 0, 0)}), (30, {"rotation": (80, 0, 0), "position": (0, -2.2, 1)}), (40, {"rotation": (84, 0, 0), "position": (0, -2.4, 1)})]})


walking(m, 28, 28, ("arm_left", "arm_right"))
striking(m)

m = model("ancient_treant", "RESOURCE_PACK_MODEL", "A tree that has learned to walk.")
m.part("body", "dark_oak_log", (0, 3.1, 0), (1.5, 2.6, 1.3))
m.part("bark", "oak_wood", (0, -0.9, 0), (1.8, 0.9, 1.6), (0, 20, 0), "body")
m.pair("eye", "ochre_froglight", (0.35, 0.55, 0.64), (0.24, 0.16, 0.08), (0, 0, 14), parent="body", light=15)
m.part("mouth", "black_concrete", (0, -0.05, 0.63), (0.7, 0.2, 0.08), (0, 0, 4), "body")
m.part("beard", "moss_block", (0, -0.6, 0.62), (0.8, 0.7, 0.2), (6, 0, 0), "body")
for number, (x, y, z, size) in enumerate(((0, 1.9, 0, 2.6), (1.2, 1.5, 0.4, 1.7), (-1.2, 1.6, -0.3, 1.8), (0.2, 1.7, -1.2, 1.6), (-0.1, 2.9, 0.1, 1.7)), 1):
    m.part(f"crown_{number}", "oak_leaves" if number % 2 else "azalea_leaves", (x, y, z), (size, size * 0.7, size), (0, 17 * number, 0), "body")
m.pair("arm", "oak_log", (1.15, -0.1, 0.1), (0.5, 2.3, 0.5), (0, 0, 14), (0, 1.1, 0), "body")
m.pair("hand", "dark_oak_wood", (0, -1.3, 0.1), (0.75, 0.6, 0.75), (0, 25, 0), parent="arm_*")
m.pair("leg", "dark_oak_log", (0.45, -2.1, 0), (0.65, 1.9, 0.7), pivot=(0, 0.9, 0), parent="body")
m.pair("root", "mangrove_roots", (0, -0.85, 0.25), (0.95, 0.35, 1.1), parent="leg_*")
m.move("idle", 80, {"body": [(0, {"rotation": (0, 0, 0)}), (40, {"rotation": (0, 0, 2)}), (80, {"rotation": (0, 0, 0)})], "crown_1": [(0, {"rotation": (0, 0, 0)}), (40, {"rotation": (0, 0, -3)}), (80, {"rotation": (0, 0, 0)})]}, loop=True)
walking(m, 40, 24, ("arm_left", "arm_right"))
striking(m)


def dragon(id, comment, skin, belly, bone, membrane, eye, wild=(), torn=False):
    m = model(id, "RESOURCE_PACK_MODEL", comment)
    m.part("body", skin, (0, 2.3, 0), (1.7, 1.6, 3.2))
    m.part("chest", belly, (0, -0.6, 0.2), (1.3, 0.7, 2.9), (-3, 0, 0), "body")
    m.part("neck", skin, (0, 0.75, 1.9), (0.95, 0.95, 1.7), (-38, 0, 0), "body", (0, -0.2, -0.75))
    m.part("throat", belly, (0, -0.35, 0.05), (0.7, 0.4, 1.6), parent="neck")
    m.part("head", skin, (0, 0.2, 1.25), (1.05, 0.7, 1.3), (42, 0, 0), "neck", (0, 0, -0.5))
    m.part("snout", skin, (0, -0.08, 0.95), (0.75, 0.42, 0.8), parent="head")
    m.part("jaw", bone, (0, -0.42, 0.55), (0.65, 0.2, 1.4), (6, 0, 0), "head", (0, 0, -0.6))
    m.pair("eye", eye, (0.5, 0.12, 0.3), (0.1, 0.16, 0.26), parent="head", light=15)
    m.pair("horn", bone, (0.38, 0.5, -0.65), (0.2, 0.2, 1.1), (28, 12, 0), parent="head")
    for number, z in enumerate((1.1, 0.35, -0.4, -1.15), 1):
        m.part(f"spine_{number}", bone, (0, 0.98, z), (0.16, 0.6, 0.45), (-24, 0, 0), "body")
    size, above, back = 1.05, "body", -2.2
    for number in range(1, 6):
        m.part(f"tail_{number}", skin, (0, 0.1 if number == 1 else -0.02, back), (size, size * 0.85, 1.3), (-8 if number == 1 else 5, 0, 0), above, (0, 0, 0.6))
        above, back, size = f"tail_{number}", -1.15, size * 0.78
    m.part("tail_tip", bone, (0, 0, -0.95), (0.7, 0.14, 0.7), (0, 45, 0), "tail_5")
    for place, z in (("front", 1.05), ("back", -1.05)):
        m.pair(f"{place}_leg", skin, (0.85, -1.05, z), (0.6, 1.5, 0.75), pivot=(0, 0.65, 0), parent="body")
        m.pair(f"{place}_claw", bone, (0, -0.75, 0.3), (0.7, 0.25, 0.9), parent=f"{place}_leg_*")
    m.pair("wing", bone, (1.75, 0.95, 0.75), (2.4, 0.2, 0.28), (0, 12, 26), (-1.15, 0, 0), "body")
    m.pair("tip", bone, (2.25, 0, -0.1), (2.3, 0.15, 0.22), (0, 26, -20), (-1.1, 0, 0), "wing_*")
    if torn:
        for number, x in enumerate((-0.7, 0.1, 0.9), 1):
            m.pair(f"rib_{number}", bone, (x, -0.05, -0.75), (0.1, 0.08, 1.4), (0, -10, 0), parent="wing_*")
            m.pair(f"rag_{number}", membrane, (x, -0.06, -0.5), (0.7, 0.03, 0.9), (0, -10, 0), parent="wing_*") if number == 2 else None
    else:
        m.pair("sail", membrane, (0.05, -0.05, -0.95), (2.3, 0.05, 1.8), parent="wing_*")
        m.pair("sail_tip", membrane, (-0.1, -0.05, -0.75), (2.1, 0.05, 1.4), parent="tip_*")
    for number, (item, at, scale) in enumerate(wild, 1):
        m.part(f"extra_{number}", item, at, scale, (0, 30 * number, 10), "body")
    sway = {f"tail_{number}": [(0, {"rotation": (0, 0, 0)}), (20, {"rotation": (0, 7, 0)}), (60, {"rotation": (0, -7, 0)}), (80, {"rotation": (0, 0, 0)})] for number in range(1, 6)}
    breathe = {"neck": [(0, {"rotation": (0, 0, 0)}), (40, {"rotation": (4, 0, 0)}), (80, {"rotation": (0, 0, 0)})],
               **{f"wing_{side}": [(0, {"rotation": (0, 0, 0)}), (40, {"rotation": (0, 0, 8 * sign)}), (80, {"rotation": (0, 0, 0)})] for side, sign in (("left", 1), ("right", -1))}}
    m.move("idle", 80, {**sway, **breathe}, loop=True)
    steps = {f"{place}_leg_{side}": 26 * (1 if (place == "front") == (side == "left") else -1) for place in ("front", "back") for side in ("left", "right")}
    m.move("walk", 32, {**{leg: [(0, {"rotation": (0, 0, 0)}), (8, {"rotation": (angle, 0, 0)}), (16, {"rotation": (0, 0, 0)}), (24, {"rotation": (-angle, 0, 0)}), (32, {"rotation": (0, 0, 0)})] for leg, angle in steps.items()},
                        **{f"tail_{number}": [(0, {"rotation": (0, 0, 0)}), (8, {"rotation": (0, 8, 0)}), (24, {"rotation": (0, -8, 0)}), (32, {"rotation": (0, 0, 0)})] for number in range(1, 6)}}, loop=True)
    wings = {f"wing_{side}": [(0, {"rotation": (0, 0, 0)}), (18, {"rotation": (0, 0, 45 * sign)}), (28, {"rotation": (0, 0, 45 * sign)})] for side, sign in (("left", 1), ("right", -1))}
    m.move("cast", 28, {"neck": [(0, {"rotation": (0, 0, 0)}), (22, {"rotation": (-28, 0, 0)}), (28, {"rotation": (-28, 0, 0)})], "jaw": [(0, {"rotation": (0, 0, 0)}), (22, {"rotation": (26, 0, 0)}), (28, {"rotation": (26, 0, 0)})], **wings})
    m.move("attack", 20, {"neck": [(0, {"rotation": (-28, 0, 0)}), (5, {"rotation": (34, 0, 0)}), (20, {"rotation": (0, 0, 0)})], "jaw": [(0, {"rotation": (26, 0, 0)}), (8, {"rotation": (34, 0, 0)}), (20, {"rotation": (0, 0, 0)})],
                          **{f"wing_{side}": [(0, {"rotation": (0, 0, 45 * sign)}), (5, {"rotation": (0, 0, -20 * sign)}), (20, {"rotation": (0, 0, 0)})] for side, sign in (("left", 1), ("right", -1))}})
    m.move("hurt", 8, {"neck": [(0, {"rotation": (0, 0, 0)}), (3, {"rotation": (0, 14, 0)}), (8, {"rotation": (0, 0, 0)})]})
    m.move("phase-transition", 40, {"neck": [(0, {"rotation": (0, 0, 0)}), (12, {"rotation": (-40, 0, 0)}), (32, {"rotation": (-40, 0, 0)}), (40, {"rotation": (0, 0, 0)})], "jaw": [(0, {"rotation": (0, 0, 0)}), (12, {"rotation": (34, 0, 0)}), (32, {"rotation": (34, 0, 0)}), (40, {"rotation": (0, 0, 0)})],
                                    **{f"wing_{side}": [(0, {"rotation": (0, 0, 0)}), (12, {"rotation": (0, 0, 50 * sign)}), (32, {"rotation": (0, 0, 50 * sign)}), (40, {"rotation": (0, 0, 0)})] for side, sign in (("left", 1), ("right", -1))}})
    m.move("death", 40, {"body": [(0, {"position": (0, 0, 0)}), (24, {"position": (0, -1.3, 0), "rotation": (0, 0, 12)}), (40, {"position": (0, -1.4, 0), "rotation": (0, 0, 14)})], "neck": [(0, {"rotation": (0, 0, 0)}), (30, {"rotation": (62, 10, 0)}), (40, {"rotation": (64, 10, 0)})],
                         **{f"wing_{side}": [(0, {"rotation": (0, 0, 0)}), (30, {"rotation": (0, 0, -40 * sign)}), (40, {"rotation": (0, 0, -42 * sign)})] for side, sign in (("left", 1), ("right", -1))}})


dragon("hoard_dragon", "Vharos, a dragon made from nether bricks and gold.", "red_nether_bricks", "gold_block", "polished_blackstone", "red_wool", "shroomlight",
       (("gold_block", (0.5, 0.85, 0.7), (0.3, 0.1, 0.3)), ("gold_block", (-0.4, 0.85, -0.7), (0.3, 0.1, 0.3))))
dragon("relic_guardian", "What is left of a dragon, and still on duty.", "bone_block", "end_stone_bricks", "calcite", "purple_wool", "pearlescent_froglight", torn=True)


def full(item):
    return item if ":" in item else f"minecraft:{item}"


def visuals():
    """What the files of the bosses say about their looks."""
    result = {name: {"mode": "VANILLA", "with-pack": f"burfinal:{name}_pack"} for name in looks.names()}
    for name, one in ALL.items():
        pack = any("item-model" in part for part in one.parts)
        result[name] = {"mode": one.mode, "model": f"burfinal:{name}", "fallback": "VANILLA", **({"with-pack": f"burfinal:{name}_pack"} if name in looks.names() else {}),
                        **({"resource-pack": {"pack-id": "burfinal:visuals", "required": False}} if pack else {})}
    return result


def write(content):
    for name, one in ALL.items():
        data = one.yaml()
        for part in data["parts"]:
            part["item"] = full(part["item"])
        yamlish.write(content / "models" / f"{name}.yml", data, one.comment)
