"""All bosses: who they are, how they fight and what is special about them. Skills come from skills.py."""

from dataclasses import dataclass, field

from . import yamlish
from .skills import (beam, blink, bolt, cataclysm, charge, cleave, cross, eruption, fury, gaze, leap, mark, mend, nova, platform, pools, pull, rain, ring, shield, slam, strikes,
                     summon, wall)

# Health, strength of its skills and category.
RANKS = {
    "UNCOMMON": (500, 10, "MINI_BOSS"),
    "RARE": (950, 13, "MINI_BOSS"),
    "EPIC": (2000, 17, "DUNGEON_BOSS"),
    "LEGENDARY": (4000, 21, "RAID_BOSS"),
    "MYTHIC": (8000, 26, "WORLD_BOSS"),
}
# The part of its health that one hit can take away at most.
CAPS = {"MINI_BOSS": 0.15, "DUNGEON_BOSS": 0.1, "RAID_BOSS": 0.06, "WORLD_BOSS": 0.04}
BARS = {"void": "PURPLE", "ender": "PURPLE", "sun": "YELLOW", "magma": "RED", "soul": "BLUE", "frost": "BLUE", "sound": "BLUE", "sea": "BLUE", "blood": "RED", "nature": "GREEN",
        "storm": "YELLOW", "spore": "PINK", "crystal": "PINK", "star": "BLUE", "stone": "WHITE", "steel": "WHITE", "bone": "WHITE", "gold": "YELLOW"}
RESIST = {
    "void": {"VOID": 0.5, "MAGIC": 0.2}, "ender": {"MAGIC": 0.3}, "sun": {"FIRE": 1, "FROST": -0.3}, "magma": {"FIRE": 1, "FROST": -0.3}, "soul": {"FIRE": 0.8, "MAGIC": 0.2},
    "frost": {"FROST": 1, "FIRE": -0.3}, "sound": {"SOUND": 1}, "sea": {"FIRE": 0.5, "LIGHTNING": -0.3}, "blood": {"MAGIC": 0.2}, "nature": {"FIRE": -0.3, "MAGIC": 0.2},
    "storm": {"LIGHTNING": 1}, "spore": {"FIRE": -0.3, "MAGIC": 0.3}, "crystal": {"MAGIC": 0.4, "SOUND": -0.3, "PROJECTILE": 0.2}, "star": {"MAGIC": 0.3, "VOID": -0.2},
    "stone": {"PROJECTILE": 0.4, "EXPLOSION": -0.3}, "steel": {"MELEE": 0.15}, "bone": {"PROJECTILE": 0.4}, "gold": {"LIGHTNING": -0.2},
}
# Paths of BurPath that are good against an element.
PATHS = {"void": "sun", "sun": "tide", "magma": "frost", "frost": "sun", "sea": "storm", "nature": "nether", "spore": "nether", "storm": "stone", "stone": "wild", "sound": "wild",
         "soul": "sun", "ender": "echo", "star": "void", "crystal": "echo", "bone": "sun", "blood": "frost"}

ALL = {}


@dataclass
class Boss:
    id: str
    name: str
    title: str
    rank: str
    element: str
    body: dict
    ai: dict
    skills: list
    phases: list
    texts: tuple
    health: float = 1
    more: dict = field(default_factory=dict)


def boss(id, name, title, rank, element, body, ai, skills, phases, texts, health=1.0, **more):
    ALL[id] = Boss(id, name, title, rank, element, body, ai, skills, phases, texts, health, more)


def phase(name, when=100, text="", damage=1.0, speed=1.0, armor=1.0, haste=1.0, ai=None, color=None, change=2, **more):
    """when: percent of the health, or a text such as "time 3m", "adds 6", "players 4", "skill name" and "event name"."""
    if isinstance(when, (int, float)):
        trigger = {"type": "HEALTH_PERCENT", "value": when}
    else:
        kind, value = when.split(" ", 1)
        trigger = {"time": lambda: {"type": "ELAPSED_TIME", "value": value}, "adds": lambda: {"type": "ADD_DEFEATED", "value": int(value)},
                   "players": lambda: {"type": "PLAYER_COUNT", "value": int(value)}, "skill": lambda: {"type": "SKILL_COMPLETED", "name": value},
                   "event": lambda: {"type": "CUSTOM_ENCOUNTER_EVENT", "name": value}}[kind]()
    modifiers = {key: value for key, value in (("damage-multiplier", damage), ("speed-multiplier", speed), ("damage-taken-multiplier", armor), ("cooldown-multiplier", haste)) if value != 1}
    result = {"id": name, "trigger": trigger}
    if when != 100:
        result["transition"] = f"{change}s"
    actions = more.pop("actions", [])
    for key, value in more.items():
        result[key.replace("_", "-")] = value
    if modifiers:
        result["modifiers"] = modifiers
    if ai:
        result["ai"] = ai
    if color:
        result["bar-color"] = color
    if text:
        actions = [{"type": "MESSAGE", "text": text}, *actions]
    if when != 100:
        actions = [*actions, {"type": "PLAY_SOUND", "sound": "minecraft:entity.wither.spawn", "volume": 1.2, "pitch": 1.3}]
    if actions:
        result["actions"] = actions
    return result


def armor(head=None, chest=None, legs=None, feet=None, hand=None, off=None):
    names = {"head": head, "chest": chest, "legs": legs, "feet": feet, "main-hand": hand, "off-hand": off}
    return {key: value for key, value in names.items() if value}


def leather(color):
    return {"head": f"leather_helmet#{color}", "chest": f"leather_chestplate#{color}", "legs": f"leather_leggings#{color}", "feet": f"leather_boots#{color}"}


def plate(kind, hand=None, off=None, glint=False):
    star = "*" if glint else ""
    return armor(f"{kind}_helmet{star}", f"{kind}_chestplate{star}", f"{kind}_leggings{star}", f"{kind}_boots{star}", hand, off)


def body(type, scale=1.5, mode="FULLY_CUSTOM", wear=None, **more):
    return {"type": type, "scale": scale, "mode": mode, **({"equipment": wear} if wear else {}), **more}


GUARD = {"profile": "AGGRESSIVE_GUARDIAN"}
FAST = {"profile": "BERSERKER"}
MAGE = {"profile": "CASTER"}
DANCER = {"profile": "SKIRMISHER"}
STILL = {"profile": "SENTINEL"}
WING = {"profile": "FLYER"}
LOW = {"profile": "FLYER", "hover-height": 1, "preferred-range": "2-6"}


def wither_blast(name, **more):
    return bolt(name, item="WITHER_SKELETON_SKULL", **more)


# --- The Void Wastes ---

boss("null_herald", "Null Herald", "Voice of the Obelisk", "UNCOMMON", "void", body("ENDERMAN", 1.25), DANCER,
     [beam("Null Ray"), blink("Folded Step"), pools("Pools of Nothing", 2, p="2"), nova("Shards of Silence", 10, p="2")],
     [phase("Calling"), phase("Unbound", 45, "<#8A2BE2>The obelisk hums. The Herald no longer needs a mouth to speak.", haste=0.75, speed=1.1)],
     ("<gray>The runes on the obelisk go out, one after another. Something steps out of the dark between them.", "<gray>The Herald folds into itself until nothing is left."))

boss("hollow_sovereign", "The Hollow Sovereign", "Who Ruled Before the Light", "LEGENDARY", "void", body("WITHER_SKELETON", 2.2, wear=plate("netherite", "netherite_sword*", glint=True)), GUARD,
     [cleave("Crownless Cut", 7, 120), beam("Decree of Absence", 26, 4), pull("Throne of Gravity", 14, p="23"), summon("Call the Court", "WITHER_SKELETON", "2-3", 40, name="<dark_purple>Hollow Courtier",
      equipment={"main-hand": "stone_sword"}, p="12"), ring("Eclipse", 13, 4, p="23"), blink("Step Out of the World", p="3"), cataclysm("The Last Audience", 24, 5, "<#8A2BE2>Come closer.", p="3")],
     [phase("Audience"), phase("Judgement", 66, "<#8A2BE2><i>You have been heard. You have been found empty.", haste=0.9, color="BLUE"),
      phase("Hollow", 30, "<#8A2BE2><i>His armor stands on its own. There was never anybody inside.", damage=1.2, speed=1.2, haste=0.7, color="RED", ai={"profile": "BERSERKER", "skill-interval": "2s"}, reset_cooldowns=True)],
     ("<gray>An empty crown rises from the altar, and a body assembles below it.", "<gray>The crown falls to the floor. It does not make a sound."), **{"factors": {"akashic:void_reaver": 0.8}})

boss("void_stalker", "Void Stalker", "Hunter Between the Shards", "RARE", "void", body("SPIDER", 1.7, glowing=False), DANCER,
     [leap("Ambush", 4), blink("Behind You"), gaze("Smother the Light", 4), fury("Scent of Fear", 6, 0.4, p="2")],
     [phase("Stalking"), phase("Cornered", 40, "<#8A2BE2>It stops hiding.", haste=0.7, damage=1.15)],
     ("<gray>You are being watched. You have been for a while.", "<gray>The Stalker dissolves into dust that falls upward."), health=0.8)

# --- The Sunscar Caldera ---

boss("solforged_colossus", "Solforged Colossus", "The Anvil's Masterpiece", "EPIC", "sun", body("IRON_GOLEM", 1.6), GUARD,
     [slam("Hammer of Noon", 7, 1.3), beam("Weld", 18, 3), eruption("Slag Burst", 3, 5), charge("Unstoppable", 16, 4, p="2"), shield("Tempered Skin", 8, 12, "<gold>The metal cracks. Strike now!", p="23"),
      ring("Open the Furnace", 12, 4, p="3")],
     [phase("Cold Iron"), phase("Red Hot", 70, "<gold>The seams of the Colossus begin to glow.", damage=1.1), phase("Molten", 30, "<red>Its shell melts. It is faster now, and softer.", speed=1.3, armor=1.25, haste=0.75, color="RED")],
     ("<gray>The hammers of the forge strike once more, all by themselves.", "<gray>The Colossus cools down where it stands. It will make a fine statue."))

boss("dying_sun", "The Dying Sun", "Last Light of an Older Sky", "LEGENDARY", "sun", body("BLAZE", 2.6, on_fire=True), WING,
     [nova("Corona", 18, 2), bolt("Solar Flare", 3, 30, homing=0.04), rain("Falling Embers", 12, 2.5, 16, p="23"), beam("Zenith", 28, 4), mend("Drink the Light", 7, 60, p="2"),
      summon("Sparks", "BLAZE", "2", 20, 0.3, 4, p="2"), cataclysm("Supernova", 26, 6, "<gold>Too bright to look at.", p="3")],
     [phase("Dawn"), phase("Noon", 65, "<gold>Shadows disappear. There is no place left to hide.", haste=0.85), phase("Dusk", 25, "<red>The light turns red. It wants to take the sky with it.", damage=1.25, haste=0.65, color="RED",
      reset_cooldowns=True)],
     ("<gray>The crucible is no longer empty. A small, angry sun hangs above it.", "<gray>For a moment it is night, everywhere. Then the crucible goes cold."), **{"factors": {"akashic:eclipse_twinblade": 1.2}})

boss("magma_tyrant", "Magma Tyrant", "Master of the Caldera", "EPIC", "magma", body("MAGMA_CUBE", 1, "VANILLA_ENHANCED", size=7), GUARD,
     [slam("Crushing Weight", 8, 1.2), pools("Lava Spill", 3, 3), rain("Eruption", 9, 2.5, 13, p="23"), summon("Split Off", "MAGMA_CUBE", "2-3", 16, 0.3, p="23"), ring("Heat Wave", 12, 4, p="3")],
     [phase("Simmering"), phase("Boiling", 60, "<red>The caldera answers. The ground is no longer safe.", haste=0.85), phase("Bursting", 25, "<red>It swells. Something in it wants out.", damage=1.2, haste=0.7, color="YELLOW")],
     ("<gray>The lava in the sanctum rises, and keeps its shape.", "<gray>The Tyrant spills across the floor and becomes ordinary stone."))

# --- The Echoing Deep ---

boss("resonant_matriarch", "The Resonant Matriarch", "Mother of Echoes", "EPIC", "sound", body("WARDEN", 1.15), {"profile": "FLYER", "hover-height": 0, "preferred-range": "3-8", "speed": 0.8},
     [beam("Shriek", 22, 3), ring("Resonance", 14, 5), pull("Undertow of Sound", 13, 5, p="23"), gaze("Deafen", 5), mark("Every Heartbeat", p="23"), summon("Nestlings", "SILVERFISH", "3-5", 10, 0.2, 8, p="2"),
      cataclysm("The Fifth Bell", 22, 5, "<#1FB5C4>...", p="3")],
     [phase("Listening"), phase("Answering", 65, "<#1FB5C4>She repeats every word you have said today.", haste=0.85), phase("Screaming", 30, "<#1FB5C4>The bells ring by themselves.", damage=1.2, haste=0.7, color="RED",
      actions=[{"type": "PLAY_SOUND", "sound": "minecraft:block.bell.use", "volume": 2, "pitch": 0.6, "times": 4, "every": "8t"}])],
     ("<gray>The last bell fades. Something below repeats it, a little too late.", "<gray>Silence. Real silence, for the first time in ages."), **{"factors": {"akashic:echo_saber": 1.2, "burpath:echo": 0.8}})

# --- The Frostfang Expanse ---

boss("glacial_behemoth", "Glacial Behemoth", "The Walking Glacier", "EPIC", "frost", body("RAVAGER", 1.7), GUARD,
     [charge("Avalanche", 18, 5), slam("Shatter the Ice", 8, 1.4), wall("Frozen Cage", "packed_ice", 5, 3), rain("Icefall", 9, 2.5, 13, p="2")],
     [phase("Wandering"), phase("Thaw", 40, "<#9BE3FF>Its armor of ice breaks open. It is angry, and it bleeds.", speed=1.25, armor=1.2, haste=0.75)],
     ("<gray>The glacier in front of you turns its head.", "<gray>The Behemoth lies down in the snow. Next winter it will be a hill."), health=0.9)

boss("pale_huntress", "The Pale Huntress", "She Who Follows Tracks", "RARE", "frost", body("STRAY", 1.3, wear={**leather("DDE9F2"), "main-hand": "bow*"}), DANCER,
     [bolt("Winter Arrow", 1, homing=0.03, item="SPECTRAL_ARROW", cooldown="3s"), bolt("Volley", 5, 40, item="ARROW"), leap("Pounce", 4), summon("Release the Pack", "WOLF", "2", 24, 0.35, 4, p="2"),
      gaze("Snow Blindness", 5, "RANDOM_VALID_PLAYER", ("blindness",), p="2")],
     [phase("The Hunt"), phase("The Kill", 45, "<#9BE3FF>She whistles. The snow around you begins to growl.", speed=1.15, haste=0.75)],
     ("<gray>There are footprints next to yours. They were not there before.", "<gray>She bows, as one hunter to another, and is gone with the wind."), health=0.85)

boss("winter_sovereign", "Winter Sovereign", "The King Under the Ice", "LEGENDARY", "frost", body("SKELETON", 2.1, wear=plate("diamond", "diamond_sword*", glint=True)), GUARD,
     [cleave("Blade of Hoarfrost", 7, 110), cross("Four Winds", 16, 3), wall("Tomb of Ice", "blue_ice", 4, 4), rain("Hail", 11, 2.5, 15, p="23"),
      summon("Frozen Guard", "STRAY", "2-3", 34, 0.35, name="<aqua>Frozen Guard", equipment={"head": "iron_helmet", "main-hand": "iron_sword"}, p="2"), mend("Endless Winter", 6, 55, p="2"),
      cataclysm("Absolute Zero", 24, 5, "<#9BE3FF>Everything stands still.", p="3")],
     [phase("First Snow"), phase("Deep Winter", 65, "<#9BE3FF>The doors freeze shut. There is still a way out, but it will be cold.", haste=0.85),
      phase("Last Frost", 28, "<#9BE3FF>He throws away his shield. Kings do not need one twice.", damage=1.2, speed=1.2, haste=0.7, color="WHITE", ai={"profile": "BERSERKER", "skill-interval": "50t"})],
     ("<gray>The ice on the altar cracks from the inside.", "<gray>The Sovereign becomes snow. Outside, it stops falling."), **{"factors": {"akashic:winters_grasp": 0.8, "akashic:phoenix_lance": 1.2}})

# --- The Scarlet Tide ---

boss("drowned_admiral", "Drowned Admiral", "Still at His Post", "EPIC", "sea", body("DROWNED", 1.6, wear={**leather("7A1220"), "head": "leather_helmet#1A1A24", "main-hand": "trident*"}), GUARD,
     [bolt("Harpoon", 1, speed=1.4, item="TRIDENT"), cleave("Boarding Cut", 6), eruption("Broadside", 3, 6, 10), summon("All Hands on Deck", "DROWNED", "3", 24, 0.35, name="<blue>Drowned Sailor"),
      charge("Ramming Speed", 14, 3, p="2"), rain("Cannonade", 10, 2.5, 14, p="2")],
     [phase("On Watch"), phase("Going Down", 50, "<#2F9FD6><i>All cannons! She sinks with everyone aboard!", damage=1.15, haste=0.75)],
     ("<gray>The ship's bell rings for a watch that ended centuries ago.", "<gray>He salutes. The sea takes him back, gently this time."))

boss("coral_abomination", "Coral Abomination", "What the Reef Became", "EPIC", "sea", body("GUARDIAN", 2.6), LOW,
     [beam("Bleaching Ray", 24, 3), nova("Spines", 16, 2), wall("Growing Reef", "red_nether_bricks", 5, 3), pools("Stinging Cloud", 3, 3, e="blood"), mend("Overgrow", 7, 45, p="2"), pull("Riptide", 13, 5, p="2")],
     [phase("Dormant Reef"), phase("Blooming Reef", 50, "<#C2182B>Red growth covers its wounds.", haste=0.75)],
     ("<gray>The reef opens hundreds of small eyes, and one large one.", "<gray>The Abomination falls apart into coral, and small fish move in at once."))

boss("crimson_leviathan", "The Crimson Leviathan", "Heart of the Red Sea", "MYTHIC", "blood", body("ELDER_GUARDIAN", 2.4), {**LOW, "speed": 1.2},
     [beam("Blood Current", 30, 5, e="sea"), pull("Maelstrom", 18, 6), nova("Scales", 20, 2), mark("Scent of Blood", p="234"), summon("Brood", "GUARDIAN", "2-3", 40, 0.35, 6, p="23"),
      pools("Red Tide", 4, 4, 12, p="234"), shield("Coils", 5, 14, "<red>Its coils open. Everything you have, now!", p="3"), charge("Breach", 24, 5, p="34"), cataclysm("The Sea Closes", 28, 7, "<#C2182B>The water turns black.", p="4")],
     [phase("Depths"), phase("Hunger", 75, "<#C2182B>It has noticed that you taste of land.", haste=0.9), phase("Coils", 50, "<#C2182B>It wraps itself around the chamber.", haste=0.85, armor=0.9, color="PURPLE"),
      phase("Red Sea", 22, "<#C2182B>The Leviathan bleeds, and the whole sea with it.", damage=1.25, haste=0.65, color="WHITE", reset_cooldowns=True)],
     ("<gray>Three keys turn. Behind the gate, the water breathes in.", "<gray>The Leviathan sinks. Above, for one evening, the sea is blue."), to_whole_server=True, **{"factors": {"akashic:leviathan": 1.25, "akashic:tidecaller": 1.15}})

# --- The Elderwild Reach ---

boss("rootbound_guardian", "Rootbound Guardian", "Keeper of the Shrine", "UNCOMMON", "nature", body("CREAKING", 1.2), {**LOW, "hover-height": 0},
     [eruption("Roots", 3), slam("Stamp", 5), wall("Bramble Ring", "mangrove_roots", 5, 2), pools("Thorns", 2, 3, p="2")],
     [phase("Asleep"), phase("Awake", 45, "<#6BBF3B>The roots of the shrine begin to move.", haste=0.75)],
     ("<gray>The shrine was not empty. It was only standing very still.", "<gray>The Guardian takes root again. You are allowed to pass."), **{"factors": {"akashic:elderwood": 0.8, "burpath:wild": 0.85}})

boss("ancient_treant", "Ancient Treant", "Oldest of the Forest", "EPIC", "nature", body("IRON_GOLEM", 2), GUARD,
     [slam("Falling Trunk", 8, 1.3), eruption("Root Spears", 3, 6), summon("Saplings", "BOGGED", "2-3", 18, 0.3, name="<green>Sapling"), mend("Photosynthesis", 8, 45), charge("Stampede", 14, 5, p="2")],
     [phase("Slow to Anger"), phase("Angry", 50, "<#6BBF3B>Birds leave the trees for miles around.", speed=1.25, haste=0.75)],
     ("<gray>One of the trees has turned around.", "<gray>The Treant falls. Next year there will be a hundred small ones."), health=0.9)

boss("first_bloom", "The First Bloom", "Flower of the First Spring", "LEGENDARY", "nature", body("EVOKER", 1.9, wear={"head": "pink_petals"}), MAGE,
     [bolt("Petal Storm", 7, 60), pools("Pollen", 4, 3), mark("Seeds", 3), summon("Bees of Paradise", "BEE", "3-4", 14, 0.25, 8), mend("Second Spring", 9, 60, p="23"), wall("Living Hedge", "flowering_azalea_leaves", 5, 3, p="23"),
      ring("Full Bloom", 14, 4, p="3")],
     [phase("Bud"), phase("Blossom", 66, "<#FF9ED8>It smells of summer. Your eyelids become heavy.", haste=0.85), phase("Wither", 30, "<#8A6B3B>The petals fall. Now you can see the thorns.", damage=1.3, haste=0.7, color="YELLOW", armor=1.15)],
     ("<gray>In the middle of the reliquary, a bud opens for the first time in a thousand years.", "<gray>The Bloom closes. Somewhere, a seed begins to wait."))

# --- The Tempest Crown ---

boss("storm_roc", "Storm Roc", "Rider of the Upper Winds", "RARE", "storm", body("PHANTOM", 1, size=12), {**WING, "hover-height": 8},
     [strikes("Thunder Feathers", 5), leap("Dive", 5), bolt("Static", 3, 30), nova("Wingbeat", 12, p="2"), pull("Eye of the Storm", 14, 4, p="2")],
     [phase("Circling"), phase("Storming", 45, "<#F2E94E>The clouds come down to where the Roc is.", haste=0.7, ai={"profile": "FLYER", "hover-height": 4, "speed": 1.3})],
     ("<gray>The beacon is lit. Something up there has seen it.", "<gray>The Roc falls through its own thunder and is gone before it hits the ground."), health=0.8)

boss("thunderbound_knight", "Thunderbound Knight", "Sworn to the Storm", "EPIC", "storm", body("ZOMBIFIED_PIGLIN", 1.7, wear=plate("iron", "mace*", "shield", glint=True)), GUARD,
     [cleave("Thunderclap", 6, 110), charge("Lightning Charge", 18, 3), strikes("Call the Storm", 6), shield("Oath", 7, 10, "<yellow>His oath breaks. So does his guard!"), leap("Hammerfall", 6, p="2"), cross("Forked Lightning", 15, 3, p="2")],
     [phase("Bound"), phase("Unleashed", 50, "<#F2E94E><i>Then let the sky decide!", speed=1.2, haste=0.75)],
     ("<gray>The armor on the wall raises its hammer.", "<gray>His helmet is empty. A last spark jumps from it to the iron door."), **{"factors": {"akashic:stormcaller": 0.8}})

boss("crown_of_the_tempest", "Crown of the Tempest", "The Storm Itself", "LEGENDARY", "storm", body("BREEZE", 2.4), {**WING, "hover-height": 5},
     [strikes("Judgement", 8, area=15), nova("Gale", 16, 2), beam("Arc", 26, 3), pull("Low Pressure", 16, 6, p="23"), mark("Conductors", p="23"), summon("Gusts", "BREEZE", "1-2", 26, 0.3, 3, p="2"),
      cataclysm("The Sky Falls", 26, 6, "<#F2E94E>Count the seconds.", p="3")],
     [phase("Breeze"), phase("Gale", 66, "<#F2E94E>The spire sings in the wind.", haste=0.85), phase("Hurricane", 30, "<#F2E94E>The storm has found its center. It is you.", damage=1.2, haste=0.6, color="WHITE",
      ai={"profile": "FLYER", "speed": 1.5, "hover-height": 3})],
     ("<gray>The glass of the spire begins to glow. All hair stands on end.", "<gray>The clouds open. From up here you can see everything."))

# --- The Mycelial Abyss ---

boss("spore_matriarch", "Spore Matriarch", "Mother of the Colony", "EPIC", "spore", body("MOOSHROOM", 2.6), {**GUARD, "speed": 0.9},
     [pools("Spore Vents", 4, 3), nova("Burst", 14), summon("Offspring", "MOOSHROOM", "2-3", 20, 0.25, baby=True), mend("Feed the Colony", 8, 45), slam("Trample", 6, p="2"), mark("Infection", p="2")],
     [phase("Nursing"), phase("Protecting", 50, "<#A05BD6>She stands in front of her offspring. It was a mistake to come between them.", damage=1.2, speed=1.3, haste=0.75)],
     ("<gray>The court of the Fungus King is empty. His mother is not.", "<gray>The Matriarch sinks into the mycelium, which has already begun to grow a new one."))

boss("rotmire_abomination", "Rotmire Abomination", "What the Pilgrims Became", "EPIC", "spore", body("ZOMBIE", 2.6, wear=leather("4B5A2A")), GUARD,
     [slam("Heavy Hands", 7), pools("Rotmire", 4, 4, 12), bolt("Bile", 3, 24), summon("Pilgrims", "ZOMBIE", "3-4", 18, 0.25, 8, name="<dark_green>Lost Pilgrim"), pull("Join Us", 13, 5, p="2"), eruption("Burst Boils", 3, 6, p="2")],
     [phase("Procession"), phase("Collapse", 45, "<#7A8B3B><i>We walked so far. Walk with us.", armor=1.2, haste=0.65)],
     ("<gray>The pilgrims in the streets turn toward the altar. Then they become one.", "<gray>Dozens of voices say thank you, all at once."), **{"factors": {"burenchant:lifesteal": 0.8}})

boss("blooming_horror", "The Blooming Horror", "Saint of the Spore Cathedral", "LEGENDARY", "spore", body("WITCH", 2.3), MAGE,
     [pools("Incense", 4, 3), nova("Choir", 16, 2), beam("Sermon", 24, 4), mark("Blessing", p="23"), summon("Congregation", "BOGGED", "2-4", 22, 0.3, 8, name="<light_purple>Devoted"),
      gaze("Vision", 6, "LOWEST_HEALTH_PLAYER", ("nausea", "slowness"), p="23"), mend("Communion", 8, 60, p="2"), cataclysm("Last Rites", 24, 5, "<#A05BD6>Breathe in.", p="3")],
     [phase("Prayer"), phase("Revelation", 65, "<#A05BD6>The windows of the cathedral begin to glow from the inside.", haste=0.85),
      phase("Ascension", 28, "<#A05BD6>It opens like a flower. There is another one in it.", damage=1.2, haste=0.65, color="RED", ai={"profile": "SKIRMISHER", "skill-interval": "30t"})],
     ("<gray>The organ plays a single, very long note.", "<gray>The Horror closes its petals. The cathedral is only a building again."))

# --- The Crystal Reverie ---

boss("shardwing", "Shardwing", "Glint in the Distance", "RARE", "crystal", body("PHANTOM", 1, size=9), {**WING, "speed": 1.4, "hover-height": 5},
     [bolt("Splinter", 5, 40), leap("Swoop", 4), nova("Refraction", 12, p="2"), blink("Flash", p="2")],
     [phase("Shimmer"), phase("Glare", 40, "<#E79BFF>It splits the light. You see it everywhere.", haste=0.7)],
     ("<gray>One of the crystals on the ridge spreads its wings.", "<gray>It bursts into a rain of small lights."), health=0.75)

boss("prism_golem", "Prism Golem", "Guardian of the Bastion", "EPIC", "crystal", body("IRON_GOLEM", 1.7), {**GUARD, "speed": 0.9},
     [beam("Refracted Light", 24, 3), cross("Spectrum", 16, 3), slam("Facet Break", 7), shield("Polished", 9, 14, "<light_purple>The facets shatter. It is blind for a moment!"), nova("Shatter", 16, 2, p="2"), eruption("Growing Shards", 3, 6, p="2")],
     [phase("Clear"), phase("Cracked", 50, "<#E79BFF>Light escapes from the cracks, in all colors.", armor=1.15, haste=0.7)],
     ("<gray>The light in the bastion bends toward one point.", "<gray>The Golem breaks, very cleanly, along every facet."))

boss("resonant_architect", "The Resonant Architect", "Builder of the Choir", "LEGENDARY", "crystal", body("ILLUSIONER", 1.8), MAGE,
     [bolt("Tuning Fork", 3, 24, homing=0.03), wall("Blueprint", "amethyst_block", 5, 4), cross("Harmony", 18, 3), ring("Octave", 14, 5), blink("Rearrange", p="23"),
      summon("Echo", "VEX", "2-3", 14, 0.3, name="<light_purple>Echo", p="2"), mark("Chord", p="23"), cataclysm("Finale", 24, 5, "<#E79BFF>Da capo.", p="3")],
     [phase("Prelude"), phase("Fugue", 66, "<#E79BFF><i>You found the melody. Now listen to the second voice.", haste=0.85), phase("Finale", 28, "<#E79BFF><i>No more rests.", haste=0.55, damage=1.1, color="WHITE", reset_cooldowns=True)],
     ("<gray>The four tones hang in the air and take the shape of a man.", "<gray>The last chord fades. It was in tune."))

# --- The Astral Skyreach ---

boss("starforged_sentinel", "Starforged Sentinel", "Watcher of the Bridge", "EPIC", "star", body("WITHER_SKELETON", 1.8, wear={**plate("iron", "diamond_spear", "shield", glint=True)}), {**GUARD, "preferred-range": "2-5", "melee-reach": 3.5},
     [charge("Meteor Lance", 18, 3), beam("Starline", 24, 3), cleave("Sweep", 7, 130, 0.4), shield("Constellation", 8, 12, "<aqua>The stars on his shield go out!"), rain("Shooting Stars", 9, 2.5, 12, p="2")],
     [phase("On Guard"), phase("Falling Star", 45, "<#7FA8FF>His armor begins to burn, as if he were falling.", damage=1.15, speed=1.2, haste=0.75)],
     ("<gray>One of the statues on the bridge lowers its lance.", "<gray>The Sentinel steps off the bridge. A moment later there is one more star.")
     , **{"cap": 0.08})

boss("astral_warden", "Astral Warden", "Keeper of Fallen Stars", "RARE", "star", body("EVOKER", 1.5, wear={"head": "end_rod"}), MAGE,
     [bolt("Starlight", 3, 20, homing=0.05), rain("Starfall", 8, 2.5, 12), blink("Twinkle"), shield("Orbit", 8, 10, p="2")],
     [phase("Counting"), phase("Collecting", 45, "<#7FA8FF><i>One is missing. You will do.", haste=0.7)],
     ("<gray>He looks up from his list. You are not on it.", "<gray>The Warden crosses out his own name."))

boss("astral_regent", "The Astral Regent", "Last Ruler of the Skyreach", "MYTHIC", "star", body("WITHER_SKELETON", 2.4, wear=plate("diamond", "netherite_sword*", glint=True)), {**GUARD, "skill-interval": "50t"},
     [cleave("Edge of Night", 8, 120), beam("Meridian", 30, 4), nova("Constellations", 20, 2), rain("Meteor Shower", 14, 3, 17, p="234"), pull("Event Horizon", 18, 6, e="void", p="34"),
      summon("Court of Stars", "VEX", "3", 20, 0.3, name="<aqua>Falling Star", p="2"), shield("Firmament", 6, 14, "<aqua>The firmament breaks!", p="3"), blink("Parallax", p="24"), mark("Named Stars", p="34"),
      cataclysm("Collapse of the Sky", 28, 7, "<#7FA8FF>Look up.", p="4")],
     [phase("Regent"), phase("Zodiac", 75, "<#7FA8FF><i>Every star has a name. I gave it to them.", haste=0.9), phase("Eclipse", 48, "<#7FA8FF><i>And I can take it back.", haste=0.8, damage=1.1, color="PURPLE",
      ai={"profile": "CASTER", "movement": "FLYING", "hover-height": 4, "skill-interval": "40t"}),
      phase("Starless", 20, "<#7FA8FF>The last star over the citadel goes out.", damage=1.25, speed=1.25, haste=0.6, color="RED", ai={"profile": "BERSERKER", "skill-interval": "40t"}, reset_cooldowns=True)],
     ("<gray>Four seals break. The throne at the top of the citadel is no longer empty.", "<gray>The Regent kneels, and the stars come back, one by one."), to_whole_server=True, **{"factors": {"akashic:astral_devourer": 1.25, "akashic:seraphim": 1.15}})

# --- The Overworld ---

boss("chapel_warden", "Chapel Warden", "Who Stayed to Pray", "RARE", "bone", body("SKELETON", 1.5, "HYBRID", wear=plate("golden", "golden_sword*", "shield")), GUARD,
     [cleave("Penance", 5, 100), eruption("Open Grave", 3), summon("Parish", "SKELETON", "2", 16, 0.3, 4, name="<gray>Parishioner"), gaze("Confession", 4, "CURRENT_TARGET", ("weakness", "slowness"), p="2")],
     [phase("Vigil"), phase("Requiem", 40, "<gold>The bell of the chapel rings, although it has no rope.", haste=0.75, damage=1.1)],
     ("<gray>The candles on the altar light themselves.", "<gray>The Warden folds his hands. The candles go out."), health=0.85)

boss("crownspine_guardian", "Crownspine Guardian", "The Mountain's Oath", "EPIC", "stone", body("IRON_GOLEM", 2.1), GUARD,
     [slam("Landslide", 8, 1.5), charge("Rockfall", 16, 4), rain("Falling Stones", 10, 2.5, 14), wall("Raise the Ramparts", "stone_bricks", 6, 3), cross("Fault Lines", 18, 3, p="23"), fury("Mountain's Wrath", 8, 0.3, p="3")],
     [phase("First Seal"), phase("Second Seal", 66, "<#C9B48A>The peak trembles. Snow slides from the towers.", haste=0.85), phase("Third Seal", 33, "<#C9B48A>The crown of the citadel breaks. So does his patience.", damage=1.2, haste=0.7,
      armor=1.15, color="RED")],
     ("<gray>Three seals, three horns. The mountain stands up.", "<gray>The Guardian becomes part of the mountain again, a little lower than before."))

boss("aerial_sentinel", "Aerial Sentinel", "Wings of the Floating Keep", "LEGENDARY", "steel", body("VEX", 3.2, wear={"main-hand": "diamond_sword*"}), {**WING, "hover-height": 3, "preferred-range": "4-10"},
     [leap("Stoop", 5), bolt("Feather Blades", 6, 50), beam("Sun Lance", 26, 3, e="sun"), nova("Whirl of Steel", 16, 2, p="23"), summon("Sentries", "VEX", "2-3", 18, 0.3, name="<white>Sentry"), pull("Downdraft", 14, 5, p="23"),
      shield("Folded Wings", 6, 12, "<white>Its wings are open. Strike!", p="2"), strikes("Skyfall", 8, e="storm", p="3")],
     [phase("Patrol"), phase("Pursuit", 66, "<white>It has locked on to you.", haste=0.8, ai={"profile": "FLYER", "speed": 1.4, "hover-height": 3}), phase("Broken Wing", 30, "<white>It can no longer stay up. It does not need to.", damage=1.25, haste=0.7,
      color="RED", ai={"profile": "FLYER", "hover-height": 0, "preferred-range": "1-4", "speed": 1.2, "order": ["SKILL", "MELEE", "CHASE"]})],
     ("<gray>Both bridge anchors are free. Above the throne, something unfolds its wings.", "<gray>The Sentinel falls, for a very long time."))

boss("hoard_dragon", "Vharos, Keeper of the Hoard", "The Dragon at Rest", "LEGENDARY", "magma", body("RAVAGER", 2.2, glowing=False), {**GUARD, "melee-reach": 3},
     [cleave("Claws", 7, 110), beam("Breath of Fire", 24, 5), charge("Bull Rush", 18, 4), rain("Burning Gold", 11, 2.5, 15, e="gold", p="23"), ring("Tail Sweep", 11, 3, p="23"), pools("Smoldering Ground", 4, 3, 10),
      fury("Greed", 8, 0.35, p="3"), cataclysm("Dragonfire", 25, 5, "<red>It takes a very deep breath.", p="3")],
     [phase("Awake"), phase("Robbed", 66, "<red><i>One. Coin. Is. Missing.", haste=0.85, damage=1.1), phase("Furious", 30, "<red>It no longer cares about the gold. Only about you.", damage=1.25, speed=1.2, haste=0.65, color="YELLOW")],
     ("<gray>The hill of gold breathes in.", "<gray>Vharos lies down on the hoard for the last time. It looks almost peaceful."), **{"factors": {"akashic:wyrmcleaver": 1.3}})

boss("halls_forgekeeper", "Forgekeeper Dorrim", "Last of the Halls", "EPIC", "magma", body("ZOMBIE", 1.5, "HYBRID", wear={**plate("netherite", "netherite_axe*"), "head": "blast_furnace"}), GUARD,
     [cleave("Anvil Swing", 6, 120), pools("Spilled Metal", 3, 3), leap("Down the Shaft", 5), summon("Apprentices", "ZOMBIE", "2-3", 18, 0.3, baby=True, name="<gold>Apprentice", equipment={"main-hand": "iron_pickaxe"}),
      wall("Shore Up", "deepslate_bricks", 5, 2, p="2"), eruption("Blast Mining", 3, 6, p="2")],
     [phase("Night Shift"), phase("Overtime", 50, "<gold><i>Nobody leaves before the work is done!", speed=1.15, haste=0.75)],
     ("<gray>In the depths of the hall, somebody pumps the bellows.", "<gray>Dorrim puts his hammer back in its place. The shift is over."))

boss("crystalheart_sovereign", "Crystalheart Sovereign", "The Mountain's Pulse", "LEGENDARY", "crystal", body("SHULKER", 3, "FULLY_CUSTOM"), STILL,
     [bolt("Heartbeat", 5, 60, homing=0.05), cross("Veins", 20, 4), nova("Pulse", 18, 2), ring("Inner Light", 16, 6), eruption("Crystal Growth", 3, 7), summon("Shards", "VEX", "2-3", 14, 0.25, name="<light_purple>Shard", p="23"),
      mark("Fractures", p="23"), cataclysm("Heartbreak", 26, 6, "<#E79BFF>The light goes out for a moment.", p="3")],
     [phase("Slow Pulse"), phase("Racing Pulse", 60, "<#E79BFF>The heart beats faster. The whole cave beats with it.", haste=0.75), phase("Arrhythmia", 25, "<#E79BFF>There is no rhythm left.", haste=0.55, armor=1.2, color="RED")],
     ("<gray>Four pylons light up. Whatever lies in the middle is well protected.", "<gray>The heart stops. The crystals keep glowing, for now."))

boss("cathedral_colossus", "Colossus of the Roots", "Pillar of the Deep Cathedral", "EPIC", "stone", body("IRON_GOLEM", 1.9), {**GUARD, "speed": 0.85},
     [slam("Collapse", 8, 1.2), eruption("Roots of Stone", 3, 6, e="nature"), beam("Shockwave", 20, 4), rain("Loose Ceiling", 9, 2.5, 12), wall("Pillars", "polished_deepslate", 6, 4, p="2"), pull("Hollow Ground", 12, 5, p="2")],
     [phase("Statue"), phase("Rubble", 45, "<#C9B48A>Half of it lies on the floor. The other half keeps coming.", armor=1.2, speed=1.3, haste=0.7)],
     ("<gray>You should not have touched the relic. The statue thinks so, too.", "<gray>The Colossus kneels and becomes a pillar. The ceiling holds."))

boss("lost_king", "The Lost King", "Whose Name Nobody Knows", "LEGENDARY", "gold", body("HUSK", 1.8, "HYBRID", wear={**plate("golden", "golden_sword*", glint=True)}), GUARD,
     [cleave("Royal Verdict", 7, 110), summon("Royal Guard", "HUSK", "2-3", 36, 0.35, name="<gold>Royal Guard", equipment={"head": "golden_helmet", "main-hand": "iron_spear"}), cross("Four Kingdoms", 17, 3),
      gaze("Forget", 6, "HIGHEST_THREAT", ("weakness", "slowness", "darkness")), rain("Tribute", 10, 2.5, 14, p="23"), shield("Divine Right", 7, 14, "<gold>The crown slips. Now!", p="23"), blink("Abdication", e="void", p="3")],
     [phase("On the Throne"), phase("The Uprising", 66, "<gold><i>Guards! ... Guards?", haste=0.85), phase("No Crown", 28, "<gold>He takes off the crown and looks at it for a long time. Then he looks at you.", damage=1.3, speed=1.25, haste=0.65, color="RED",
      ai={"profile": "BERSERKER", "skill-interval": "45t"})],
     ("<gray>Dust falls from the throne. Somebody has been sitting there all along.", "<gray>For a moment, he remembers his name. He does not say it."))

boss("drowned_monarch", "The Drowned Monarch", "Ruler of the Sunken City", "LEGENDARY", "sea", body("DROWNED", 2.2, wear={**plate("golden", "trident*", glint=True), "chest": "diamond_chestplate*", "legs": "diamond_leggings*"}), {**LOW, "preferred-range": "2-7"},
     [bolt("Royal Trident", 3, 20, speed=1.3, item="TRIDENT"), pull("Whirlpool", 15, 5), summon("Palace Guard", "DROWNED", "2-3", 34, 0.35, name="<blue>Palace Guard", equipment={"main-hand": "trident"}), beam("Tidal Cut", 24, 4),
      nova("Pressure Wave", 18, 2, p="23"), eruption("Geysers", 3, 6, p="23"), gaze("Weight of the Sea", 6, "FARTHEST_PLAYER", ("mining_fatigue", "slowness"), p="2"),
      cataclysm("The Second Flood", 25, 6, "<#2F9FD6>The sea remembers this place.", p="3")],
     [phase("Archive"), phase("Flood", 66, "<#2F9FD6><i>You read what was not meant to be read.", haste=0.85), phase("Abyss", 28, "<#2F9FD6>The lights of the city go out, street by street.", damage=1.2, speed=1.2, haste=0.65, color="PURPLE")],
     ("<gray>The archive opens, and the city wakes up under water.", "<gray>The Monarch closes the last book. The city may sleep now."))

boss("abyssal_archivist", "Abyssal Archivist", "Reader of Wet Pages", "EPIC", "sea", body("EVOKER", 1.6), {**MAGE, "movement": "FLYING", "hover-height": 1, "preferred-range": "6-14"},
     [bolt("Ink", 3, 24), gaze("Blot Out", 5, "RANDOM_VALID_PLAYER", ("blindness",)), wall("Shelves", "chiseled_bookshelf", 4, 3), nova("Loose Pages", 14), summon("Footnotes", "VEX", "2", 14, 0.25, name="<blue>Footnote", p="2"),
      cross("Index", 16, 3, p="2")],
     [phase("Reading"), phase("Overdue", 50, "<#2F9FD6><i>That book was due back four hundred years ago.", haste=0.7)],
     ("<gray>Somebody turns a page behind you.", "<gray>The Archivist files himself under 'E', for 'ended'."))

boss("glass_pharaoh", "The Glass Pharaoh", "He Who Melted the Desert", "EPIC", "sun", body("HUSK", 1.7, "VANILLA_ENHANCED", wear={**plate("golden", "blaze_rod*", glint=True), "head": "yellow_stained_glass"}), GUARD,
     [beam("Burning Glass", 24, 3), pools("Molten Sand", 3, 3), summon("Servants", "HUSK", "2-4", 18, 0.25, 8, name="<yellow>Servant"), nova("Splinters", 16, 1), blink("Mirage", p="2"), rain("Rain of Glass", 10, 2, 13, p="2")],
     [phase("Sealed"), phase("Shattered", 50, "<gold>His mask breaks. Behind it there is only light.", damage=1.15, haste=0.7)],
     ("<gray>The sun falls through the tip of the pyramid, directly onto the sarcophagus.", "<gray>The Pharaoh turns to glass, and the glass to sand."))

boss("glacierheart_keeper", "Glacierheart Keeper", "Warden of the Frozen Vault", "EPIC", "frost", body("STRAY", 1.7, wear={**plate("chainmail", "diamond_axe*"), "head": "blue_ice"}), GUARD,
     [cleave("Ice Axe", 6, 110), wall("Lock the Vault", "blue_ice", 5, 3), eruption("Cold Snap", 3, 5), beam("Winter's Breath", 20, 4), shield("Permafrost", 8, 12, "<aqua>The ice bursts. He is stunned!", p="2"), nova("Icicles", 16, 1, p="2")],
     [phase("Locked"), phase("Broken Lock", 50, "<#9BE3FF>He breaks the key in two and swallows both halves.", haste=0.7, damage=1.1)],
     ("<gray>The vault is open. Its keeper is still inside.", "<gray>The Keeper hands you the key. It melts in your hand."))

# --- The Nether ---

boss("infernal_warlord", "Infernal Warlord", "Scourge of the Warcamp", "RARE", "gold", body("PIGLIN_BRUTE", 1.5, "VANILLA_ENHANCED", wear=plate("golden", "golden_axe*")), GUARD,
     [cleave("Butcher", 5, 100), charge("Raid", 13, 3), summon("Reinforcements", "PIGLIN_BRUTE", "1-2", 26, 0.3, 4, name="<red>Warcamp Veteran", equipment={"main-hand": "golden_axe"}), fury("War Drums", 7, 0.35, p="2")],
     [phase("Command"), phase("Last Stand", 40, "<red><i>Stand and fight, you cowards! All of you!", damage=1.2, haste=0.75)],
     ("<gray>The last wave falls. The drums in the camp do not stop.", "<gray>The drums stop."), health=0.9)

boss("piglin_emperor", "Emperor of the Piglins", "Golden, Greedy and Eternal", "LEGENDARY", "gold", body("PIGLIN", 2.2, "VANILLA_ENHANCED", wear=plate("golden", "golden_sword*", glint=True)), GUARD,
     [cleave("Golden Edge", 7, 120), rain("Taxes", 11, 2.5, 15), summon("Imperial Guard", "PIGLIN_BRUTE", "2", 40, 0.35, 4, name="<gold>Imperial Guard", equipment={"main-hand": "golden_axe"}), leap("Stamp of Approval", 6),
      gaze("Decree", 5, "FARTHEST_PLAYER", ("slowness", "weakness"), p="23"), shield("Imperial Regalia", 7, 14, "<gold>The regalia falls apart!", p="2"), pools("Molten Gold", 4, 3, p="23"), nova("Coin Toss", 20, 2, p="3")],
     [phase("Audience"), phase("Displeasure", 66, "<gold><i>You bring no gold? Then you are the gold.", haste=0.85), phase("Bankruptcy", 28, "<gold>The Emperor counts his guards. It does not take long.", damage=1.25, speed=1.15, haste=0.65, color="RED")],
     ("<gray>Gold coins roll across the floor toward the throne, uphill.", "<gray>The Emperor dies rich."))

boss("soulflame_hierophant", "Soulflame Hierophant", "Priest of the Blue Fire", "LEGENDARY", "soul", body("EVOKER", 2, wear={"head": "soul_lantern"}), MAGE,
     [bolt("Soulbrand", 3, 24, homing=0.04), pools("Hallowed Ground", 4, 4, 12), eruption("Pyres", 3, 6), summon("Choir of Ash", "WITHER_SKELETON", "2", 34, 0.3, name="<aqua>Ashen Chorister", equipment={"main-hand": "stone_sword"}),
      beam("Litany", 24, 4, p="23"), mark("Last Sacrament", p="23"), mend("Burnt Offering", 8, 60, p="2"), ring("Circle of Souls", 15, 5, p="3")],
     [phase("Sermon"), phase("Sacrifice", 66, "<#35D6E6><i>Everything that burns belongs to Him.", haste=0.85), phase("Immolation", 28, "<#35D6E6>He sets himself on fire. He is laughing.", damage=1.25, haste=0.65, color="RED",
      ai={"profile": "SKIRMISHER", "skill-interval": "35t"})],
     ("<gray>The fire on the altar turns blue, and then it turns around.", "<gray>One flame after another goes out, until the cathedral is dark."))

boss("bonefire_champion", "Bonefire Champion", "Undefeated for a Thousand Fights", "EPIC", "bone", body("WITHER_SKELETON", 1.7, "HYBRID", wear={"head": "carved_pumpkin", "chest": "netherite_chestplate", "main-hand": "netherite_axe*", "off-hand": "shield"}), FAST,
     [cleave("Crowd Pleaser", 6, 130), leap("Showstopper", 6), charge("Opening Move", 15, 3), shield("Taunt", 7, 8, "<yellow>The crowd roars. He is open!"), pools("Burning Sand", 3, 3, e="magma", p="2"), nova("Encore", 14, 2, e="soul", p="2")],
     [phase("Round One"), phase("Round Two", 60, "<yellow>The crowd of bones begins to stamp.", haste=0.8), phase("Final Round", 25, "<yellow><i>THIS is what they came to see!", damage=1.25, speed=1.15, haste=0.65, color="RED")],
     ("<gray>The gates of the arena fall shut, just for show. The champion bows.", "<gray>A thousand and one fights. The crowd is silent, and then it cheers for you."))

boss("reliquary_wither", "Bound Wither", "Relic of an Older War", "EPIC", "void", body("WITHER", 0.9), {**WING, "hover-height": 4},
     [wither_blast("Black Skulls", count=3, spread=24), nova("Decay", 16, 1), eruption("Wilt", 3, 5), shield("Wither Armor", 8, 12, "<gray>The bones are bare. Strike!"), summon("Reliquary Guard", "WITHER_SKELETON", "2", 28, 0.3, equipment={"main-hand": "stone_sword"}, p="2"),
      beam("Lifeless", 24, 4, p="2")],
     [phase("In Chains"), phase("Unchained", 50, "<dark_gray>The last chain breaks.", haste=0.7, damage=1.1)],
     ("<gray>The bones in the reliquary are not as dead as the inscription says.", "<gray>The Wither falls into its own shrine. Lock it well this time."))

boss("magma_king", "The Magma King", "Smith of the Burning Crown", "LEGENDARY", "magma", body("ZOMBIFIED_PIGLIN", 2.3, wear={**plate("netherite", "mace*"), "head": "magma_block"}, on_fire=True), GUARD,
     [slam("Forge Hammer", 8, 1.3), eruption("Quench", 3, 6), beam("Pour the Metal", 24, 4), summon("Castings", "MAGMA_CUBE", "2-3", 20, 0.3), pools("Slag", 4, 4, 12, p="23"), shield("Fresh Alloy", 8, 14, "<gold>The alloy shatters!", p="2"),
      ring("Blast Furnace", 15, 5, p="23"), cataclysm("Masterwork", 25, 5, "<red>He raises the hammer with both hands.", p="3")],
     [phase("Heating"), phase("Hammering", 66, "<gold>The forge runs at full power.", haste=0.85, damage=1.1), phase("Tempering", 28, "<red>He puts on the crown while it is still liquid.", damage=1.2, speed=1.2, haste=0.7, color="YELLOW")],
     ("<gray>The forge comes to life, and so does its king.", "<gray>The King cools down. His crown is his best work."))

boss("ember_warden", "Ember Warden", "Guard of the Vault", "EPIC", "sun", body("BLAZE", 1.9), {**WING, "hover-height": 2, "preferred-range": "5-12"},
     [bolt("Ember Shot", 4, 30), ring("Ring of Fire", 13, 4), nova("Sparks", 14, 1), summon("Cinders", "BLAZE", "1-2", 18, 0.25, 3), wall("Fireproof Door", "nether_bricks", 5, 3, p="2"), beam("Cutting Torch", 24, 3, p="2")],
     [phase("Embers"), phase("Open Flame", 50, "<gold>The Warden burns white.", haste=0.7, damage=1.1)],
     ("<gray>The ashes in the vault glow, and gather.", "<gray>The Warden burns out. The vault is yours, and still very warm."))

boss("furnace_hierarch", "Furnace Hierarch", "Voice of the Burning Choir", "EPIC", "magma", body("ILLUSIONER", 1.8, wear={"head": "blast_furnace"}), MAGE,
     [beam("Bellows", 20, 5), pools("Coals", 3, 4), bolt("Cinder Psalm", 5, 50), pull("Draft", 13, 5), summon("Stokers", "ZOMBIFIED_PIGLIN", "2-3", 20, 0.3, name="<gold>Stoker", equipment={"main-hand": "iron_shovel"}, p="2"), mark("Overheat", p="2")],
     [phase("Kindling"), phase("Blaze", 50, "<gold><i>More coal! The Lord of Fire is cold!", haste=0.7)],
     ("<gray>The furnaces along the nave open their doors, all at once.", "<gray>The choir falls silent. Only the crackling remains."))

boss("crimson_throne", "Heir of the Crimson Throne", "Born of Nylium and Blood", "LEGENDARY", "blood", body("HOGLIN", 2.1, "VANILLA_ENHANCED"), GUARD,
     [charge("Gore", 18, 4), slam("Tremor", 8, 1.6), wall("Crimson Growth", "crimson_hyphae", 6, 4), pools("Blood Spores", 4, 4), summon("Throne Guard", "PIGLIN_BRUTE", "1-2", 40, 0.35, 3, name="<red>Throne Guard", equipment={"main-hand": "golden_axe"}, p="23"),
      mend("Royal Blood", 8, 60, p="2"), fury("Bloodlust", 8, 0.35, p="3"), eruption("Weeping Vines", 3, 7, p="23")],
     [phase("Heir"), phase("Pretender", 66, "<#C2182B>The throne bleeds. The Heir drinks.", haste=0.85), phase("Usurper", 28, "<#C2182B>There is no throne left to defend. Only pride.", damage=1.3, speed=1.15, haste=0.65, color="WHITE")],
     ("<gray>Both guards have fallen. What sits on the throne is not a piglin.", "<gray>The Heir falls down the stairs of his own throne."))

boss("first_flame", "The First Flame", "Older Than the Nether", "MYTHIC", "sun", body("BLAZE", 3.2, on_fire=True), {**WING, "hover-height": 3},
     [nova("First Spark", 20, 2), beam("Prometheus", 30, 4), eruption("Hearths", 3, 8), pools("Eternal Fire", 4, 4, 14), rain("Burning Sky", 14, 3, 17, p="234"), summon("Children of Flame", "BLAZE", "2-3", 30, 0.3, 5, name="<gold>Child of the Flame", p="23"),
      ring("Hearthfire", 17, 6, p="234"), mend("Rekindle", 6, 80, p="3"), mark("Everything Burns", e="soul", p="4"), cataclysm("Before the Dark", 28, 7, "<gold>Let there be light.", p="4")],
     [phase("Ember"), phase("Flame", 78, "<gold>It remembers how to burn.", haste=0.9), phase("Wildfire", 52, "<gold>The four seals melt. Nothing holds it any longer.", haste=0.75, damage=1.1, color="RED", ai={"profile": "FLYER", "hover-height": 5, "speed": 1.3}),
      phase("Soulfire", 24, "<#35D6E6>The Flame turns blue. This is how it began.", damage=1.25, haste=0.6, color="BLUE", reset_cooldowns=True)],
     ("<gray>All fires in the sanctum bend toward the altar.", "<gray>The First Flame goes out. Every torch in the world flickers once."), to_whole_server=True, **{"factors": {"akashic:phoenix_lance": 0.7, "akashic:tidecaller": 1.2}})

# --- The End ---

boss("endstone_gladiator", "Endstone Gladiator", "Fighter Without an Audience", "RARE", "ender", body("ENDERMAN", 1.3, "FULLY_CUSTOM"), FAST,
     [cleave("Backhand", 5, 120), blink("Feint"), leap("Crash", 5), charge("Rush", 13, 3, p="2")],
     [phase("Warm-Up"), phase("For Real", 45, "<#C45CFF>He tears off his last piece of armor.", speed=1.15, damage=1.15, haste=0.7)],
     ("<gray>The seats of the colosseum are empty. He bows to them anyway.", "<gray>He falls. Somewhere in the empty rows, somebody claps."))

boss("voidglass_sentinel", "Voidglass Sentinel", "Trial of the Citadel", "LEGENDARY", "void", body("WITHER_SKELETON", 2.1, wear={**plate("netherite", "netherite_spear*", "shield", glint=True), "head": "purple_stained_glass"}), GUARD,
     [cleave("Glass Edge", 7, 110), beam("Refraction", 26, 3, e="crystal"), wall("Panes", "purple_stained_glass", 6, 4), cross("Fracture Lines", 18, 3), blink("Reflection", p="23"), nova("Shrapnel", 20, 2, p="23"),
      shield("Tempered Glass", 7, 14, "<light_purple>Shattered! Now!", p="2"), rain("Raining Panes", 12, 2.5, 16, p="3")],
     [phase("First Trial"), phase("Second Trial", 66, "<#8A2BE2><i>You can fight. But can you follow?", haste=0.85, ai={"profile": "SKIRMISHER", "skill-interval": "45t"}),
      phase("Third Trial", 33, "<#8A2BE2><i>And can you stand your ground?", damage=1.25, haste=0.7, color="RED", ai={"profile": "BERSERKER", "skill-interval": "45t"})],
     ("<gray>Your reflection in the voidglass draws its weapon first.", "<gray><i>Passed.</i> The Sentinel cracks from top to bottom."))

boss("relic_guardian", "Reliquary Guardian", "Who Buried the Dragons", "LEGENDARY", "ender", body("RAVAGER", 1.9), GUARD,
     [beam("Dragon's Breath", 24, 5), pools("Lingering Breath", 4, 4, 12), charge("Wing Beat", 17, 4), slam("Bone Crusher", 8, 1.3), summon("Endermites", "ENDERMITE", "4-6", 12, 0.2, 10, p="23"), ring("Tail of Bones", 13, 4, p="23"),
      mend("Relic's Blessing", 7, 60, p="2"), cataclysm("Elegy", 25, 5, "<#C45CFF>It sings for the dead.", p="3")],
     [phase("Mourning"), phase("Rage", 66, "<#C45CFF>You are standing on a grave.", haste=0.85), phase("Grief", 28, "<#C45CFF>It picks up a skull, carefully, and puts it down behind itself.", damage=1.25, speed=1.2, haste=0.65, color="RED")],
     ("<gray>The relics are only bones. Their guardian disagrees.", "<gray>The Guardian lies down between the dragons. There was still a place free."))

boss("silent_archivist", "Silent Archivist", "Keeper of Unspoken Words", "EPIC", "ender", body("EVOKER", 1.7), MAGE,
     [gaze("Hush", 6, "RANDOM_VALID_PLAYER", ("weakness", "slowness")), bolt("Unwritten", 3, 24, homing=0.04), wall("Restricted Section", "bookshelf", 5, 4), blink("Between the Lines"), cross("Marginalia", 17, 3, p="2"), mark("Erase", e="void", p="2")],
     [phase("Quiet"), phase("Silence", 50, "<#C45CFF>He puts a finger to his lips. You can no longer hear your own steps.", haste=0.7)],
     ("<gray>A sign on the wall asks for silence. Somebody enforces it.", "<gray>He says a single word. It is the last one in the archive."))

boss("enderman_sovereign", "Enderman Sovereign", "Do Not Look at the King", "LEGENDARY", "ender", body("ENDERMAN", 1.7), DANCER,
     [blink("Royal Prerogative"), beam("Stare", 26, 3), summon("Courtiers", "ENDERMAN", "2", 40, 0.35, 4, name="<light_purple>Courtier"), pull("Bow Before Me", 15, 5), nova("Pearls", 18, 2), mark("Banishment", e="void", p="23"),
      pools("Purple Carpet", 4, 4, p="23"), gaze("Look Away", 5, "RANDOM_VALID_PLAYER", ("blindness", "nausea"), p="3")],
     [phase("Court"), phase("Insulted", 66, "<#C45CFF><i>You looked.", haste=0.8), phase("Exile", 28, "<#C45CFF>The court disappears. He stays.", damage=1.25, haste=0.6, speed=1.2, color="RED")],
     ("<gray>Everybody in the hall turns away. It would be wise to do the same.", "<gray>The Sovereign closes his eyes. Now you may look."))

boss("shackled_star", "The Shackled Star", "Prisoner of the Sky", "EPIC", "star", body("VEX", 3, glowing=True), {"profile": "SENTINEL", "skill-interval": "30t"},
     [nova("Flare", 18, 2), beam("Ray", 26, 3), cross("Chains", 18, 3, e="steel"), eruption("Falling Light", 3, 6), pull("Gravity", 15, 5, p="2"), rain("Stardust", 12, 2.5, 14, p="2")],
     [phase("Shackled"), phase("Free", 50, "<#7FA8FF>The chains fall. It could leave now. It stays.", haste=0.7, damage=1.1, ai={"profile": "FLYER", "hover-height": 4, "skill-interval": "35t"})],
     ("<gray>The cell is bright. Whoever built this prison was afraid of light.", "<gray>The Star rises through the roof. It does not look back."))

boss("astral_smith", "Astral Smith", "He Forges Constellations", "EPIC", "star", body("PIGLIN_BRUTE", 1.8, "VANILLA_ENHANCED", wear={"head": "smithing_table", "chest": "netherite_chestplate*", "main-hand": "mace*"}), GUARD,
     [slam("Starhammer", 7, 1.3), eruption("Hot Stars", 3, 5), leap("Meteor Strike", 6), summon("Unfinished Stars", "VEX", "2", 14, 0.25, name="<aqua>Unfinished Star"), shield("Star Metal", 8, 12, "<aqua>The star metal breaks!", p="2"), rain("Sparks of the Anvil", 10, 2.5, 13, p="2")],
     [phase("At Work"), phase("Disturbed", 50, "<#7FA8FF><i>That star was almost finished!", damage=1.15, haste=0.7)],
     ("<gray>Each blow of the hammer makes a new star. Then the hammering stops.", "<gray>His last star hangs above the forge. It is a little crooked."))

boss("heart_of_the_end", "Heart of the End", "What Keeps the Islands Afloat", "LEGENDARY", "ender", body("SHULKER", 3.4), STILL,
     [platform("Rising Stones", "end_stone_bricks"), bolt("Levitating Pulse", 4, 60, homing=0.06), nova("Beat", 20, 2), mark("Void Below", e="void"), ring("Contraction", 18, 7), summon("Antibodies", "ENDERMITE", "3-5", 14, 0.2, 10, p="23"),
      cross("Arteries", 22, 4, p="23"), cataclysm("Last Beat", 28, 8, "<#C45CFF>The islands sink a little.", p="3")],
     [phase("Resting Heart"), phase("Awake", 60, "<#C45CFF>The islands begin to shake.", haste=0.8), phase("Panic", 25, "<#C45CFF>It beats so fast that you can no longer hear the pauses.", haste=0.55, armor=1.2, color="RED")],
     ("<gray>Six crystals protect the heart. It beats once, and the ground beats with it.", "<gray>The heart slows down, but it does not stop. The islands stay where they are."))

boss("outer_dark", "The Outer Dark", "It Was Here First", "MYTHIC", "void", body("ENDERMAN", 2.6), {**MAGE, "skill-interval": "40t"},
     [beam("Absence", 32, 5), pull("Fall Inward", 19, 6), mark("Forgotten"), nova("Unlight", 22, 2), summon("Things Without Names", "ENDERMAN", "2-3", 50, 0.35, 5, name="<obfuscated>Nameless", p="123"),
      pools("Holes", 4, 5, 14, p="234"), blink("Everywhere at Once", p="24"), shield("Night", 5, 14, "<white>For a moment there is light. Use it!", p="3"), gaze("Unmake", 6, "LOWEST_HEALTH_PLAYER", ("darkness", "weakness", "slowness"), p="34"),
      ring("Horizon", 20, 7, p="234"), cataclysm("The Long Night", 30, 8, "<dark_purple>There is only one light left. It is next to him.", p="4")],
     [phase("Dusk"), phase("Night", 78, "<#8A2BE2>You can no longer see the walls.", haste=0.9), phase("Midnight", 52, "<#8A2BE2>It has stopped pretending to be somebody.", haste=0.75, damage=1.1, color="BLUE",
      ai={"profile": "CASTER", "movement": "FLYING", "hover-height": 3, "skill-interval": "35t"}),
      phase("The Outer Dark", 24, "<#8A2BE2>There is no citadel. There is no End. There is only this.", damage=1.3, haste=0.55, color="WHITE", ai={"profile": "SKIRMISHER", "skill-interval": "30t"}, reset_cooldowns=True)],
     ("<gray>Six seals. Six lights go out. What remains is not darkness, but something that looks like it.", "<gray>Slowly, one after another, the stars dare to come back."), to_whole_server=True, health=1.25,
     **{"factors": {"akashic:seraphim": 1.2, "akashic:void_reaver": 0.7, "burpath:void": 0.8}})


# --- Writing them down ---

GROUND_SPEED = {"AGGRESSIVE_GUARDIAN": 0.28, "BERSERKER": 0.27, "CASTER": 0.26, "SKIRMISHER": 0.28}
# How large a creature is, for finding a place for it.
SIZES = {"RAVAGER": (1.95, 2.2), "IRON_GOLEM": (1.4, 2.7), "HOGLIN": (1.4, 1.4), "MAGMA_CUBE": (0.52, 0.52), "ELDER_GUARDIAN": (2, 2), "GUARDIAN": (0.85, 0.85), "SHULKER": (1, 1), "PHANTOM": (0.9, 0.5),
         "ENDERMAN": (0.6, 2.9), "WITHER": (0.9, 3.5), "WITHER_SKELETON": (0.7, 2.4), "SPIDER": (1.4, 0.9), "VEX": (0.4, 0.8), "WARDEN": (0.9, 2.9), "CREAKING": (0.9, 2.7), "MOOSHROOM": (0.9, 1.4),
         "BREEZE": (0.6, 1.8), "BLAZE": (0.6, 1.8)}


def yaml(one, models):
    from .skills import ELEMENTS
    health, power, category = RANKS[one.rank]
    health = round(health * one.health, -1)
    look = dict(one.body)
    kind, scale, mode = look.pop("type"), look.pop("scale"), look.pop("mode")
    equipment = look.pop("equipment", None)
    width, height = SIZES.get(kind, (0.6, 1.95))
    grown = scale * (look.get("size", 1) if kind == "MAGMA_CUBE" else 1 + 0.15 * look.get("size", 0) if kind == "PHANTOM" else 1)
    entity = {"type": kind, "scale": scale, "width": round(width * grown, 1), "height": round(height * grown, 1), **{key.replace("_", "-"): value for key, value in look.items()},
              **({"equipment": equipment} if equipment else {})}
    attributes = {"max-health": health, "attack-damage": round(power * 0.8 * 2) / 2, "armor": {"MINI_BOSS": 4, "DUNGEON_BOSS": 8, "RAID_BOSS": 10, "WORLD_BOSS": 12}[category],
                  "knockback-resistance": 0.6 if category == "MINI_BOSS" else 1}
    flying = one.ai.get("movement") == "FLYING" or one.ai["profile"] in ("FLYER", "SENTINEL")
    if not flying:
        attributes["movement-speed"] = GROUND_SPEED[one.ai["profile"]]
        attributes["step-height"] = 1.2
    more = dict(one.more)
    cap = more.pop("cap", CAPS[category])
    rules = {"mode": mode, "target-range": 40 if category in ("MINI_BOSS", "DUNGEON_BOSS") else 56, "leash-range": 48 if category in ("MINI_BOSS", "DUNGEON_BOSS") else 64,
             "damage-cap": {"enabled": True, "max-per-hit": round(max(60, health * cap)), "max-per-second": round(max(150, health * cap * 2.5))}, "resistances": RESIST[one.element]}
    factors = dict(more.pop("factors", {}))
    if one.element in PATHS:
        factors.setdefault(f"burpath:{PATHS[one.element]}", 1.15)
    rules["factors"] = factors
    names = [skill.slug for skill in one.skills]
    assert len(set(names)) == len(names), one.id
    phases = []
    for number, each in enumerate(one.phases, 1):
        used = [f"{one.id}/{skill.slug}" for skill in one.skills if not skill.phases or str(number) in skill.phases]
        each = {**each, "id": each["id"].lower().replace(" ", "_").replace("'", "")}
        first = {key: each.pop(key) for key in ("id", "trigger", "transition") if key in each}
        phases.append({**first, "skills": used, **each})
    unused = {digit for skill in one.skills for digit in skill.phases} - {str(number + 1) for number in range(len(phases))}
    assert not unused, (one.id, unused)
    color = ELEMENTS[one.element].color
    return {
        "id": f"burfinal:{one.id}", "name": one.name, "display-name": f"<{color}><bold>{one.name}", "title": one.title, "category": category, "entity": entity, "attributes": attributes, "combat": rules,
        **({"visual": models[one.id]} if one.id in models else {}), "ai": one.ai, "skills": [f"{one.id}/{name}" for name in names], "phases": phases,
        "boss-bar": {"color": BARS[one.element], "overlay": "PROGRESS" if len(phases) < 3 else "NOTCHED_6", "darken-sky": category == "WORLD_BOSS", "fog": category == "WORLD_BOSS",
                     "range": 64 if category in ("MINI_BOSS", "DUNGEON_BOSS") else 96},
        **({"arena": "burfinal:wilds"} if one.id in ROAMING else {}), "rewards": {"table": f"burfinal:{one.id}"}, "limit": 5 if category in ("MINI_BOSS", "DUNGEON_BOSS") else 2,
        "messages": {"appears": one.texts[0], "defeated": one.texts[1], **({"to-whole-server": True} if more.pop("to_whole_server", False) else {})},
    }


# They also appear in the open, where no building says how far the fight reaches.
ROAMING = {"ancient_treant", "glacial_behemoth", "pale_huntress", "shardwing", "void_stalker", "astral_warden"}


def write(content, models):
    order = {"MINI_BOSS": "mini", "DUNGEON_BOSS": "dungeon", "RAID_BOSS": "raid", "WORLD_BOSS": "world"}
    for one in ALL.values():
        power = RANKS[one.rank][1]
        yamlish.write(content / "skills" / f"{one.id}.yml", {"skills": {f"{one.id}/{skill.slug}": skill.yaml(power, one.element) for skill in one.skills}}, f"What {one.name} can do.")
        data = yaml(one, models)
        yamlish.write(content / "bosses" / order[data["category"]] / f"{one.id}.yml", data, f"{one.name}, {one.title[0].lower() + one.title[1:]}")
