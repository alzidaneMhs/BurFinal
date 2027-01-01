"""What bosses can do. Every function describes one kind of attack; the boss gives it a name, its element and its strength.

A boss with the strength 10 hits about as hard as an iron sword. The numbers in here are shares of that.
"""

from dataclasses import dataclass


@dataclass(frozen=True)
class Element:
    color: str
    particle: str
    kind: tuple
    cast: str
    hit: str
    effect: str = ""
    fire: int = 0
    freeze: int = 0


ELEMENTS = {
    "void": Element("#8A2BE2", "REVERSE_PORTAL", ("VOID", "MAGIC"), "entity.enderman.stare", "entity.wither.shoot", "darkness"),
    "ender": Element("#C45CFF", "PORTAL", ("MAGIC",), "entity.enderman.scream", "entity.enderman.teleport", "slowness"),
    "sun": Element("#FF8C1A", "FLAME", ("FIRE",), "entity.blaze.ambient", "entity.blaze.shoot", fire=60),
    "magma": Element("#FF4E1A", "LAVA", ("FIRE",), "block.lava.pop", "entity.generic.explode", fire=80),
    "soul": Element("#35D6E6", "SOUL_FIRE_FLAME", ("FIRE", "MAGIC"), "particle.soul_escape", "entity.blaze.shoot", "wither", fire=40),
    "frost": Element("#9BE3FF", "SNOWFLAKE", ("FROST",), "block.powder_snow.step", "block.glass.break", "slowness", freeze=140),
    "sound": Element("#1FB5C4", "SCULK_SOUL", ("SOUND",), "block.sculk_shrieker.shriek", "entity.warden.sonic_boom", "darkness"),
    "sea": Element("#2F9FD6", "SPLASH", ("MAGIC",), "entity.elder_guardian.ambient", "entity.player.splash.high_speed", "slowness"),
    "blood": Element("#C2182B", "CRIMSON_SPORE", ("MAGIC",), "entity.ravager.ambient", "entity.player.attack.crit", "wither"),
    "nature": Element("#6BBF3B", "HAPPY_VILLAGER", ("MAGIC",), "block.big_dripleaf.tilt_down", "block.roots.break", "poison"),
    "storm": Element("#F2E94E", "ELECTRIC_SPARK", ("LIGHTNING",), "entity.breeze.charge", "entity.lightning_bolt.impact"),
    "spore": Element("#A05BD6", "WARPED_SPORE", ("MAGIC",), "entity.puffer_fish.blow_up", "block.fungus.break", "poison"),
    "crystal": Element("#E79BFF", "END_ROD", ("MAGIC",), "block.amethyst_block.resonate", "block.amethyst_block.break"),
    "star": Element("#7FA8FF", "END_ROD", ("MAGIC",), "block.beacon.ambient", "entity.firework_rocket.blast"),
    "stone": Element("#C9B48A", "CRIT", ("MELEE",), "entity.iron_golem.damage", "entity.iron_golem.attack"),
    "steel": Element("#E0E4EC", "CRIT", ("MELEE",), "item.armor.equip_netherite", "item.trident.hit"),
    "bone": Element("#E8E0C8", "SOUL", ("MAGIC",), "entity.skeleton.ambient", "entity.wither_skeleton.hurt", "weakness"),
    "gold": Element("#FFD24A", "WAX_ON", ("MELEE",), "entity.piglin.angry", "block.anvil.land"),
}


class Skill:
    """A named attack that still needs its boss."""

    def __init__(self, name, build, phases, more):
        self.name, self.build, self.phases, self.more = name, build, phases, more
        self.slug = "".join(c if c.isalnum() else "_" for c in name.lower().replace("'", "")).strip("_").replace("__", "_")

    def yaml(self, power, default):
        more = dict(self.more)
        element = ELEMENTS[more.pop("e", default)]
        result = {"name": self.name, **self.build(power * more.pop("m", 1), element)}
        for key, value in more.items():
            result[key.replace("_", "-")] = value
        order = ("name", "description", "avoid", "cooldown", "charges", "cast", "recover", "weight", "target", "area", "distance")
        return {**{key: result[key] for key in order if key in result}, **{key: value for key, value in result.items() if key not in order and key not in ("telegraph", "actions", "on-cancel")},
                **{key: result[key] for key in ("telegraph", "actions", "on-cancel") if key in result}}


def attack(function):
    """Lets an attack be written with its name first. p says in which phases it is used, such as "23". Everything else replaces a setting."""
    known = set(function.__code__.co_varnames[2:function.__code__.co_argcount])
    if function.__name__ == "summon":
        known |= {"name", "equipment", "baby", "scale", "glowing", "speed"}

    def make(name, /, *values, p="", **more):
        own = {key: more.pop(key) for key in list(more) if key in known}
        return Skill(name, lambda power, element: function(power, element, *values, **own), p, more)
    return make


def n(value):
    return round(value * 2) / 2


def damage(power, element, share, **more):
    return {"type": "DAMAGE", "amount": n(power * share), "kind": list(element.kind), **({"fire": f"{element.fire}t"} if element.fire else {}),
            **({"freeze": f"{element.freeze}t"} if element.freeze else {}), **more}


def sound(name, **more):
    return {"type": "PLAY_SOUND", "sound": f"minecraft:{name}", "volume": 1.4, **more}


def burst(element, count=1, at="AREA", **more):
    return {"type": "PARTICLE", "particle": element.particle, "at": at, "count": count, "spread": 0.3, **more}


def warn(element, **more):
    return {"color": element.color, "sound": f"minecraft:{element.cast}", **more}


def effect(element, seconds, level=1):
    return [{"type": "APPLY_POTION_EFFECT", "effect": f"minecraft:{element.effect}", "duration": f"{seconds}s", "level": level}] if element.effect else []


@attack
def slam(power, element, radius=6, push=1.0):
    return {"description": "Strikes the ground around itself.", "avoid": "Leave the circle before it hits, or jump back in right afterwards.",
            "cooldown": "9s", "cast": "28t", "recover": "24t", "target": "AREA_AROUND_BOSS", "area": {"shape": "CIRCLE", "radius": radius}, "distance": f"0-{radius + 1}",
            "telegraph": warn(element, fill=True), "actions": [damage(power, element, 1.1, **{"at-edge": 0.7}), {"type": "KNOCKBACK", "strength": push, "lift": 0.45}, burst(element, 2),
                                                               sound(element.hit)]}


@attack
def cleave(power, element, radius=6, angle=100, push=0.5):
    return {"description": "A wide blow to the front.", "avoid": "Get behind it. The direction no longer changes once the cone is drawn.", "cooldown": "6s", "cast": "20t",
            "recover": "14t", "target": "AREA_AROUND_BOSS", "area": {"shape": "CONE", "radius": radius, "angle": angle}, "distance": f"0-{radius}",
            "telegraph": warn(element), "actions": [damage(power, element, 1.0), {"type": "KNOCKBACK", "strength": push, "lift": 0.25}, burst(element), sound(element.hit)]}


@attack
def beam(power, element, length=20, width=3):
    return {"description": "A line that reaches far.", "avoid": "Step aside. It hits only along the drawn line.", "cooldown": "10s", "cast": "28t", "recover": "18t",
            "target": "AREA_AROUND_BOSS", "area": {"shape": "LINE", "radius": length, "width": width}, "distance": f"3-{length}", "telegraph": warn(element, fill=True),
            "actions": [damage(power, element, 1.25), {"type": "KNOCKBACK", "strength": 0.8, "lift": 0.3}, burst(element, 2), sound(element.hit)] + effect(element, 3)}


@attack
def cross(power, element, radius=14, width=3):
    return {"description": "Four lines at once, in the shape of a cross.", "avoid": "Stand between the lines.", "cooldown": "12s", "cast": "32t", "recover": "18t",
            "target": "AREA_AROUND_BOSS", "area": {"shape": "CROSS", "radius": radius, "width": width}, "distance": f"0-{radius}", "telegraph": warn(element, fill=True),
            "actions": [damage(power, element, 1.2), {"type": "KNOCKBACK", "strength": 0.6}, burst(element, 2), sound(element.hit)]}


@attack
def ring(power, element, radius=11, inner=4):
    return {"description": "Everything burns except for the ground right next to it.", "avoid": "Go close to the boss, into the middle of the ring.", "cooldown": "13s", "cast": "36t",
            "recover": "20t", "target": "AREA_AROUND_BOSS", "area": {"shape": "RING", "radius": radius, "inner-radius": inner}, "distance": f"0-{radius}",
            "telegraph": warn(element, fill=True), "actions": [damage(power, element, 1.35), burst(element, 2), sound(element.hit)] + effect(element, 4)}


@attack
def eruption(power, element, radius=4, count=1, every=14):
    """At the feet of its target. With a count, it follows them."""
    actions = [damage(power, element, 1.15), {"type": "KNOCKBACK", "strength": 0.3, "lift": 0.8}, burst(element, 3), sound(element.hit)]
    result = {"description": "The ground breaks open below its target.", "avoid": "Keep moving. The circle stays where you were.", "cooldown": "8s", "cast": "24t", "recover": "10t",
              "target": "AREA_AT_TARGET", "area": {"shape": "CIRCLE", "radius": radius}, "distance": "0-28", "telegraph": warn(element, fill=True), "actions": actions}
    if count > 1:
        result["description"] = "The ground breaks open again and again around the place where its target was."
        result["area"] = {"shape": "CIRCLE", "radius": radius * 2}
        result["avoid"] = "Leave the area. Each small circle shows a moment before where it will hit."
        result["actions"] = [zone(element, radius * 0.7, 18, 4, [damage(power, element, 1.0), {"type": "KNOCKBACK", "strength": 0.2, "lift": 0.6}], at="RANDOM", times=count, every=f"{every}t"),
                             sound(element.hit)]
    return result


def zone(element, radius, arm, duration, actions, **more):
    return {"type": "CREATE_TEMPORARY_HAZARD", "radius": n(radius), "arm": f"{arm}t", "duration": f"{duration}t", "every": "20t", "particle": element.particle, "color": element.color, **more,
            "actions": actions}


@attack
def rain(power, element, count=10, radius=2.5, area=14):
    return {"description": "Many small strikes all over the arena.", "avoid": "Watch the ground: every circle shows where something comes down a second later.", "cooldown": "18s",
            "cast": "30t", "recover": "30t", "target": "AREA_AROUND_BOSS", "area": {"shape": "CIRCLE", "radius": area}, "distance": f"0-{area + 8}",
            "telegraph": warn(element, outline=False), "actions": [zone(element, radius, 22, 4, [damage(power, element, 1.1), {"type": "KNOCKBACK", "strength": 0.4, "lift": 0.4}],
                                                                       at="RANDOM", times=count, every="6t"), sound(element.hit, times=max(1, count // 3), every="18t")]}


@attack
def bolt(power, element, count=1, spread=0, homing=0.0, speed=0.9, item=""):
    look = {"particle": element.particle, "color": element.color, **({"item": item} if item else {})}
    return {"description": "Shoots at its target.", "avoid": "Strafe or hide behind something solid." if not homing else "It follows you, but slowly. Let it hit a wall or a pillar.",
            "cooldown": "5s", "cast": "16t", "recover": "8t", "target": "CURRENT_TARGET", "distance": "4-32", "line-of-sight": True, "telegraph": warn(element, outline=False),
            "actions": [{"type": "PROJECTILE", "count": count, "spread": spread, "speed": speed, "homing": homing, "range": 36, **look,
                         "on-hit": [damage(power, element, 0.75)] + effect(element, 3)}, sound(element.hit)]}


@attack
def nova(power, element, count=14, waves=1):
    return {"description": "Shots into all directions" + (", in several waves." if waves > 1 else "."), "avoid": "Stand between two shots. The further away you are, the wider the gaps.",
            "cooldown": "14s", "cast": "30t", "recover": "18t", "target": "AREA_AROUND_BOSS", "area": {"shape": "CIRCLE", "radius": 12}, "distance": "0-24",
            "telegraph": warn(element, outline=False), "actions": [{"type": "PROJECTILE", "count": count, "spread": 360, "speed": 0.5, "range": 22, "times": waves, "every": "14t",
                                                                    "particle": element.particle, "color": element.color, "on-hit": [damage(power, element, 0.7)]},
                                                                   sound(element.hit, times=waves, every="14t")]}


@attack
def pools(power, element, count=3, radius=3, seconds=10, area=10):
    return {"description": "Leaves places on the ground that hurt for a while.", "avoid": "Do not stay in the colored circles. Fight somewhere else until they are gone.", "cooldown": "20s",
            "cast": "20t", "recover": "8t", "target": "AREA_AT_TARGET", "area": {"shape": "CIRCLE", "radius": area}, "distance": "0-28", "telegraph": warn(element, outline=False),
            "actions": [zone(element, radius, 24, seconds * 20, [damage(power, element, 0.3)] + effect(element, 2), at="RANDOM", count=count), sound(element.hit)]}


@attack
def mark(power, element, radius=3.5):
    """Everybody gets a circle, so standing together is a mistake."""
    return {"description": "Marks the place of every fighter at once.", "avoid": "Spread out before it comes, then leave your circle.", "cooldown": "16s", "cast": "20t", "recover": "14t",
            "target": "ENCOUNTER_PARTICIPANTS", "distance": "0-48", "telegraph": warn(element, outline=False),
            "actions": [zone(element, radius, 26, 4, [damage(power, element, 1.2), {"type": "KNOCKBACK", "strength": 0.2, "lift": 0.7}], at="TARGETS", count=16), sound(element.hit, delay="26t")]}


@attack
def pull(power, element, radius=12, slam_radius=5):
    return {"description": "Draws everybody close and strikes right afterwards.", "avoid": "Run away from the middle as soon as you have been pulled. There is a second to do it.",
            "cooldown": "18s", "cast": "24t", "recover": "24t", "target": "AREA_AROUND_BOSS", "area": {"shape": "CIRCLE", "radius": radius}, "distance": f"0-{radius}",
            "telegraph": warn(element), "actions": [{"type": "KNOCKBACK", "pull": True, "strength": 2.2, "lift": 0.35}, burst(element, 1),
                                                    zone(element, slam_radius, 24, 4, [damage(power, element, 1.3), {"type": "KNOCKBACK", "strength": 1.2, "lift": 0.5}], at="BOSS"),
                                                    sound(element.hit, delay="24t")]}


@attack
def blink(power, element, radius=5, angle=120):
    """Appears behind its target. The blow comes later than the jump."""
    return {"description": "Vanishes, appears behind its target and strikes.", "avoid": "Turn around and step back when it vanishes. The circle shows where it will hit.", "cooldown": "11s",
            "cast": "14t", "recover": "18t", "target": "CURRENT_TARGET", "distance": "4-24", "telegraph": warn(element, outline=False),
            "actions": [burst(element, 12, at="BOSS"), {"type": "TELEPORT", "to": "BEHIND_TARGET", "distance": 2.5}, sound("entity.enderman.teleport"),
                        zone(element, radius * 0.7, 16, 4, [damage(power, element, 1.05)], at="TARGETS"), sound(element.hit, delay="16t")]}


@attack
def leap(power, element, radius=5, back=False):
    return {"description": "Jumps at its target and lands hard.", "avoid": "Leave the circle while it is in the air.", "cooldown": "10s", "cast": "16t", "recover": "20t",
            "target": "AREA_AT_TARGET", "area": {"shape": "CIRCLE", "radius": radius}, "distance": "5-22", "telegraph": warn(element, fill=True),
            "actions": [{"type": "LEAP", "lift": 0.75, "speed": 1.7}, damage(power, element, 1.15, delay="18t"), {"type": "KNOCKBACK", "strength": 0.9, "lift": 0.45, "delay": "18t"},
                        burst(element, 2, delay="18t"), sound(element.hit, delay="18t")]}


@attack
def charge(power, element, length=14, width=3):
    """Runs along a line. It only hurts those who stay on the line."""
    return {"description": "Lowers its head and runs through everything in its way.", "avoid": "Step off the line. It cannot turn while it runs.", "cooldown": "11s", "cast": "24t",
            "recover": "30t", "target": "AREA_AROUND_BOSS", "area": {"shape": "LINE", "radius": length, "width": width}, "distance": f"4-{length}", "telegraph": warn(element, fill=True),
            "actions": [{"type": "LEAP", "lift": 0.2, "speed": 2.4}, damage(power, element, 1.3, delay="4t"), {"type": "KNOCKBACK", "strength": 1.4, "lift": 0.4, "delay": "4t"},
                        sound(element.hit)]}


@attack
def summon(power, element, creature, number="2-3", health=20, strength=0.4, most=6, **more):
    return {"description": "Calls helpers.", "avoid": "Defeat them quickly, or lead them away from the others.", "cooldown": "28s", "cast": "30t", "recover": "12t", "target": "SELF",
            "distance": "0-48", "condition": {"adds-max": most - 1}, "telegraph": warn(element, outline=False),
            "actions": [{"type": "SUMMON_ENTITY", "entity": creature, "count": number, "radius": 6, "health": health, "damage": n(power * strength), "most-alive": most, "lifetime": "90s", **more},
                        sound(element.hit, volume=0.8)]}


@attack
def shield(power, element, percent=8, seconds=12, broken=""):
    """While it holds, nothing else hurts. Breaking it stuns the boss."""
    result = [{"type": "MODIFY_BOSS_ATTRIBUTE", "attribute": "minecraft:movement_speed", "value": -0.9, "duration": "4s"}, sound("item.shield.break"), burst(element, 20, at="BOSS")]
    if broken:
        result.append({"type": "ACTION_BAR", "text": broken})
    return {"description": f"A shield that holds back damage worth {percent} percent of its health.", "avoid": "Hit it with everything you have. When the shield breaks, it can hardly move.",
            "cooldown": "40s", "cast": "20t", "recover": "4t", "target": "SELF", "distance": "0-48", "tags": ["defense"], "telegraph": warn(element, outline=False),
            "actions": [{"type": "SHIELD", "percent": percent, "duration": f"{seconds}s", "on-break": result}, burst(element, 20, at="BOSS"), sound("block.beacon.activate")]}


@attack
def mend(power, element, percent=6, stop=30):
    """Interrupting it is the only way to stop it."""
    return {"description": f"Heals {percent} percent of its health if nobody stops it.", "avoid": f"Deal {stop} damage while it casts, and it is interrupted.", "cooldown": "45s", "cast": "80t",
            "recover": "10t", "target": "SELF", "distance": "0-48", "interrupt-damage": stop, "condition": {"health-below": 70},
            "telegraph": warn(element, outline=False, **{"action-bar": "<yellow>It is healing. Interrupt it!"}),
            "actions": [{"type": "HEAL", "percent": percent}, burst(element, 25, at="BOSS"), sound("block.beacon.power_select")],
            "on-cancel": [sound("entity.item.break"), burst(element, 10, at="BOSS")]}


@attack
def wall(power, element, block, radius=5, height=3, seconds=6):
    return {"description": "Locks its target in for a moment.", "avoid": "Break through or jump over it with help. It falls down by itself after a few seconds.", "cooldown": "24s", "cast": "22t",
            "recover": "8t", "target": "AREA_AT_TARGET", "area": {"shape": "CIRCLE", "radius": radius}, "distance": "3-26", "telegraph": warn(element),
            "actions": [{"type": "SET_BLOCK_WITH_REVERT", "block": f"minecraft:{block}", "at": "OUTLINE", "height": height, "duration": f"{seconds}s", "most": 40},
                        sound(element.hit)]}


@attack
def gaze(power, element, seconds=5, on="FARTHEST_PLAYER", effects=("darkness", "slowness")):
    return {"description": "Weakens somebody who thinks they are far enough away.", "avoid": "Stay in the middle of the group, or drink milk.", "cooldown": "16s", "cast": "14t", "recover": "6t",
            "target": on, "distance": "0-40", "telegraph": warn(element, outline=False),
            "actions": [{"type": "APPLY_POTION_EFFECT", "effect": f"minecraft:{one}", "duration": f"{seconds}s", "level": 1} for one in effects]
            + [{"type": "PARTICLE", "particle": element.particle, "at": "TARGETS", "count": 20, "spread": 0.6}, sound(element.cast, pitch=1.4)]}


@attack
def fury(power, element, seconds=8, speed=0.35):
    return {"description": "Becomes much faster for a moment.", "avoid": "Keep your distance until it calms down.", "cooldown": "30s", "cast": "16t", "recover": "0t", "target": "SELF",
            "distance": "0-48", "telegraph": warn(element, outline=False),
            "actions": [{"type": "MODIFY_BOSS_ATTRIBUTE", "attribute": "minecraft:movement_speed", "value": speed, "duration": f"{seconds}s"},
                        burst(element, 6, at="BOSS", times=seconds * 2, every="10t", height=1), sound(element.cast, pitch=0.7)]}


@attack
def strikes(power, element, count=6, radius=2.5, area=13):
    """Lightning that shows first where it comes down."""
    return {"description": "Lightning all over the arena. It never sets anything on fire.", "avoid": "Leave the circles. Lightning comes one second after they appear.", "cooldown": "15s",
            "cast": "24t", "recover": "20t", "target": "AREA_AROUND_BOSS", "area": {"shape": "CIRCLE", "radius": area}, "distance": f"0-{area + 10}", "telegraph": warn(element, outline=False),
            "actions": [zone(element, radius, 22, 4, [damage(power, element, 1.15), {"type": "LIGHTNING", "at": "CENTER"}], at="RANDOM", times=count, every="8t")]}


@attack
def cataclysm(power, element, radius=22, inner=0, text=""):
    """The big one. With an inner radius there is a safe place in the middle."""
    area = {"shape": "RING", "radius": radius, "inner-radius": inner} if inner else {"shape": "CIRCLE", "radius": radius}
    return {"description": "Gathers all of its power for one enormous strike.",
            "avoid": "Go to the boss: right next to it is the only safe place." if inner else "Run out of the circle at once, or hide behind the others with a shield potion.",
            "cooldown": "50s", "cast": "70t", "recover": "60t", "weight": 14, "target": "AREA_AROUND_BOSS", "area": area, "distance": "0-32",
            "telegraph": warn(element, fill=True, **({"title": text} if text else {})),
            "actions": [damage(power, element, 1.8, **{"at-edge": 0.5}), {"type": "KNOCKBACK", "strength": 1.6, "lift": 0.7}, burst(element, 4), sound(element.hit),
                        sound("entity.generic.explode", pitch=0.6)]}


@attack
def platform(power, element, block, seconds=10):
    """For fights above nothing: gives ground instead of taking it."""
    return {"description": "Old stones rise around it for a while.", "avoid": "Use them: they are the way to the boss, and they fall again.", "cooldown": "22s", "cast": "16t", "recover": "4t",
            "target": "AREA_AROUND_BOSS", "area": {"shape": "CIRCLE", "radius": 6}, "distance": "0-32", "telegraph": warn(element, outline=False),
            "actions": [{"type": "SET_BLOCK_WITH_REVERT", "block": f"minecraft:{block}", "at": "AREA", "height": 1, "duration": f"{seconds}s", "replace-ground": False, "most": 60},
                        sound("block.stone.place")]}
