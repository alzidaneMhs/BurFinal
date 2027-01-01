"""How the bosses of structures are woken up, what they give, where the fights take place, and which of them come by themselves."""

from . import bosses, yamlish

HEX = {"void": "#8A2BE2", "fire": "#FF8C1A", "frost": "#9BE3FF", "echo": "#1FB5C4", "sea": "#2F9FD6", "nature": "#6BBF3B", "storm": "#F2E94E", "spore": "#A05BD6", "crystal": "#E79BFF",
       "astral": "#7FA8FF", "faith": "#FFD24A", "war": "#D85A4A", "treasure": "#FFD24A", "mine": "#C9B48A", "lore": "#B8C4FF"}

# How long a place rests after a victory, and how long a fight can take.
RESTS = {"UNCOMMON": ("1h", "10m"), "RARE": ("2h", "15m"), "EPIC": ("3h", "20m"), "LEGENDARY": ("6h", "30m"), "MYTHIC": ("12h", "45m")}

ALTAR = "<gray>Touch the altar when you are ready."


def touch(text=ALTAR, marker="altar", item=None, amount=1, **more):
    stage = {"type": "TOUCH", "marker": marker, "text": text}
    if item:
        stage["item"] = {"id": item, "amount": amount, "consumed": True}
    return {**stage, **more}


def creature(entity, count, health, damage, name="", hand="", head=""):
    wear = {**({"head": head} if head else {}), **({"main-hand": hand} if hand else {})}
    return {"entity": entity, "count": count, "health": health, "damage": damage, **({"name": name} if name else {}), **({"equipment": wear} if wear else {})}


def waves(marker, text, *groups):
    return {"type": "WAVES", "marker": marker, "text": text, "waves": [{"creatures": list(group)} for group in groups]}


def ritual(item, amount, text):
    """The altar wants something. The smaller bosses of the same biome have it."""
    return "BOSS_SUMMON", [touch(text, item=item, amount=amount)], {}


def simple(text=ALTAR):
    return "STRUCTURE_INTERACTION", [touch(text)], {}


def seals(text, last=ALTAR, **more):
    return "STRUCTURE_INTERACTION", [touch(text, "seal", keep=True), touch(last)], more


# structure -> trigger, stages and other settings
WAYS = {
    # The Overworld
    "forgotten_chapel": simple("<gray>The altar is covered in dust, except for the print of a hand. Touch it."),
    "crownspine_citadel": ("STRUCTURE_INTERACTION", [touch("<gray>Three seals hold the oath of the mountain. Touch all of them.", "seal", keep=True)], {"delay": "5s"}),
    "floating_keep": ("ROOM_CLEAR", [
        waves("seal", "<gray>Sentries defend the anchors of the bridges.", [creature("VEX", "2-3", 14, 5, "<white>Sentry", "iron_sword")]),
        touch("<gray>Release both anchors.", "seal"), touch("<gray>The throne is free. Touch the altar in front of it.")],
        {"entry": {"marker": "seal", "radius": 14}, "arena": "islands"}),
    "dragons_rest": ("DUNGEON_ENTRY", [], {"entry": {"marker": "altar", "radius": 9}, "delay": "4s", "messages": {"warning": "<red>Something very large has noticed that its hoard has visitors."}}),
    "crystalheart_sanctum": ("STRUCTURE_INTERACTION", [touch("<gray>The heart lies behind a veil. Touch the altar to lift it.")],
                             {"wards": {"marker": "pylon", "hits": 5}, "messages": {"begins": "<#E79BFF>The pylons protect the heart. Destroy their crystals first!"}}),
    "lost_kings_palace": ("STRUCTURE_INTERACTION", [touch("<gray>The throne is empty. Pay your respects at the altar anyway."),
                          waves("altar", "<gold>The court still obeys. Defeat it.", [creature("HUSK", "3-4", 26, 7, "<gold>Courtier", "golden_sword")],
                                [creature("HUSK", "3", 34, 8, "<gold>Royal Guard", "iron_spear", "golden_helmet"), creature("SKELETON", "2", 22, 5, "<gold>Royal Archer", "bow")])], {}),
    "sunken_city": simple("<gray>The archive is sealed with wax and salt. Open it at the altar."),
    "drowned_archive": simple("<gray>An open book lies on the altar. Its ink is still wet."),
    "underground_dwarven_hall": ("STRUCTURE_DISCOVERY", [], {"entry": {"marker": "altar", "radius": 24}, "delay": "8s", "messages": {"warning": "<gold>Hammer blows, deep below. They stop, one by one, as you come closer."}}),
    "cathedral_of_roots": simple("<gray>A relic lies on the altar. Nobody has touched it for a very long time."),
    "desert_glass_pyramid": simple("<gray>Every ray of light in here ends at the altar."),
    "glacierheart_vault": simple("<gray>The lock of the vault is an altar of ice."),
    # The signature biomes
    "rift_obelisk": ritual("minecraft:ender_pearl", 1, "<gray>The altar of the obelisk wants an ender pearl."),
    "null_temple": ritual("rift_shard", 2, "<gray>There are two empty sockets in the altar. They look like rift shards."),
    "sunken_forge": simple("<gray>The forge is cold. Strike the altar to light it."),
    "solar_crucible": ritual("solar_ember", 2, "<gray>The crucible is empty. Two solar embers would be enough to light it."),
    "caldera_sanctum": ("DUNGEON_ENTRY", [], {"entry": {"marker": "altar", "radius": 10}, "delay": "4s", "messages": {"warning": "<red>The lava in the sanctum begins to rise."}}),
    "silent_bell_sanctum": ("STRUCTURE_INTERACTION", [
        {"type": "SEQUENCE", "marker": "bell", "text": "<gray>Four stones sing, one after another. Touch them in the same order.", "done": "<#1FB5C4>Something below repeats the melody."},
        touch("<gray>The altar waits for the last tone.")], {}),
    "frostbound_cathedral": ritual("winter_seal", 2, "<gray>Two seals are missing from the altar of the cathedral."),
    "winter_kings_tomb": simple("<gray>The name on the tomb is frozen over. Wipe the ice away."),
    "drowned_armada": simple("<gray>The altar on the flagship was made from an anchor."),
    "sunken_palace": simple("<gray>The altar is overgrown by a reef that seems to breathe."),
    "the_drowned_dominion": ("DUNGEON_ENTRY", [
        waves("room", "<#2F9FD6>The Dominion is still guarded.", [creature("DROWNED", "3-4", 26, 7, "<blue>Dominion Guard", "trident")],
              [creature("DROWNED", "3", 30, 8, "<blue>Dominion Guard", "trident"), creature("GUARDIAN", "2", 30, 7, "<blue>Tame Guardian")],
              [creature("DROWNED", "4", 34, 9, "<blue>Dominion Elite", "trident", "golden_helmet"), creature("GUARDIAN", "2", 30, 7, "<blue>Tame Guardian")]),
        touch("<#2F9FD6>Three keys open the gate. Each of them lies in another wing.", "key", keep=True),
        {"type": "BOSS", "boss": "coral_abomination", "text": "<#C2182B>The keys were not unguarded. Something grows toward you."},
        {"type": "OPEN", "marker": "gate", "text": "<#2F9FD6>The gate of the last chamber opens."},
        touch("<#2F9FD6>The altar in the last chamber is as warm as blood.")],
        {"entry": {"marker": "entrance", "radius": 12}, "arena": "deep_dungeon", "rules": {"empty-after": "60s", "pause-limit": "20m", "time-limit": "90m"}}),
    "worldroot_shrine": simple("<gray>Roots have grown over the altar. Pull them aside."),
    "verdant_reliquary": ritual("bloom_spore", 1, "<gray>The soil on the altar is fertile, but empty. Plant a bloom spore."),
    "stormglass_spire": ritual("storm_core", 2, "<gray>Two rods on the altar wait for storm cores."),
    "thunder_bastion": simple("<gray>A gauntlet lies on the altar. Take it, and you accept the duel."),
    "tempest_beacon": simple("<gray>Light the beacon at the altar. Somebody will see it."),
    "spore_cathedral": ritual("bloom_spore", 2, "<gray>The censer on the altar is empty. It needs two bloom spores."),
    "rotting_pilgrim_city": simple("<gray>The pilgrims have left offerings at the altar. Do not take any."),
    "fungus_kings_court": simple("<gray>The Fungus King's seat is empty. Touch the altar to ask for an audience."),
    "resonance_observatory": ("STRUCTURE_INTERACTION", [
        {"type": "SEQUENCE", "marker": "bell", "text": "<gray>The crystals play a melody. Repeat it.", "done": "<#E79BFF>The observatory is in tune."},
        touch("<gray>The altar has a socket for a prism lens.", item="prism_lens")], {}),
    "prism_bastion": simple("<gray>All light in the bastion falls onto the altar. Step into it."),
    "starfall_sanctuary": simple("<gray>A list of names lies on the altar. The last line is still empty."),
    "celestial_bridgeworks": simple("<gray>The toll for the bridge is paid at the altar."),
    "skygrave_citadel": ("BOSS_SUMMON", [touch("<gray>Four seals keep the throne locked. Touch all of them.", "seal", keep=True),
                                         touch("<gray>The throne asks for two star fragments.", item="star_fragment", amount=2)], {"arena": "citadel"}),
    # The Nether
    "infernal_warcamp": ("ROOM_CLEAR", [waves("altar", "<red>The camp has seen you. Fight!", [creature("PIGLIN", "3-4", 20, 6, "<red>Raider", "golden_sword")],
                         [creature("PIGLIN", "3", 24, 6, "<red>Raider", "golden_sword"), creature("PIGLIN_BRUTE", "1", 40, 9, "<red>Overseer", "golden_axe")],
                         [creature("HOGLIN", "2", 40, 7, "<red>War Hog"), creature("PIGLIN_BRUTE", "2", 40, 9, "<red>Overseer", "golden_axe")])], {"entry": {"marker": "altar", "radius": 16}}),
    "soulfire_cathedral": simple("<gray>One flame on the altar burns in the wrong color. Put it out."),
    "magma_kings_forge": simple("<gray>The great forge is ready. The switch is at the altar."),
    "crimson_throne_hall": ("ROOM_CLEAR", [waves("guard", "<red>The guards of the throne draw their weapons.", [creature("PIGLIN_BRUTE", "2", 60, 11, "<red>Guard of the Throne", "golden_axe", "golden_helmet")],
                            [creature("PIGLIN_BRUTE", "2", 60, 11, "<red>Guard of the Throne", "golden_axe", "golden_helmet"), creature("HOGLIN", "2", 50, 8, "<red>Palace Hog")])],
                            {"entry": {"marker": "guard", "radius": 12}}),
    "piglin_emperors_court": ("BOSS_SUMMON", [touch("<gray>An audience with the Emperor costs four gold blocks.", item="minecraft:gold_block", amount=4)], {}),
    "bonefire_colosseum": ("STRUCTURE_INTERACTION", [touch("<gray>Enter your name at the altar, and the games begin."),
                           waves("altar", "<yellow>The preliminary rounds! The crowd is restless.", [creature("SKELETON", "4", 20, 5, "<yellow>Contender", "stone_sword")],
                                 [creature("WITHER_SKELETON", "3", 34, 8, "<yellow>Veteran", "stone_axe")])], {"arena": "colosseum"}),
    "wither_reliquary": simple("<gray>The chains around the reliquary end at the altar."),
    "ember_vault": simple("<gray>The ashes on the altar are still warm."),
    "furnace_cathedral": simple("<gray>Feed the furnace at the altar. Any hand will do."),
    "the_first_flame_sanctum": ("DUNGEON_ENTRY", [
        touch("<gold>Four seals keep the First Flame small. Touch all of them within one minute.", "seal", within="60s"),
        waves("seal", "<gold>The fire defends itself.", [creature("BLAZE", "2-3", 30, 7, "<gold>Ember"), creature("MAGMA_CUBE", "2", 30, 6)],
              [creature("BLAZE", "3", 34, 8, "<gold>Ember"), creature("WITHER_SKELETON", "3", 40, 9, "<gold>Ash Walker", "stone_sword")]),
        {"type": "WAIT", "time": "4s", "text": "<gold>For a moment it is completely dark."}, touch("<gold>Only the altar still glows.")],
        {"entry": {"marker": "entrance", "radius": 10}, "arena": "deep_dungeon", "rules": {"empty-after": "60s", "pause-limit": "20m", "time-limit": "75m"}}),
    # The End
    "endstone_colosseum": ("STRUCTURE_INTERACTION", [touch("<gray>There is only one line left in the list of fighters. Sign at the altar.")], {"arena": "colosseum"}),
    "voidglass_citadel": simple("<gray>Your reflection in the altar moves a little too late."),
    "ender_dragon_reliquary": simple("<gray>The relics of dead dragons. Touch the altar only if you mean it."),
    "enderman_sovereign_court": simple("<gray>Whoever wants to see the Sovereign has to look into the altar."),
    "the_silent_archive": ritual("silent_chime", 1, "<gray>The altar wants something that makes no sound. A silent chime, perhaps."),
    "celestial_prison": simple("<gray>The altar is the lock. You could open it."),
    "astral_forge": simple("<gray>The hammer on the altar is warm."),
    "heart_of_the_end_sanctum": ("DUNGEON_ENTRY", [touch("<#C45CFF>The heart is asleep. Touch the altar to wake it.")],
                                 {"entry": {"marker": "entrance", "radius": 10}, "wards": {"marker": "pylon", "hits": 5}, "arena": "islands",
                                  "messages": {"begins": "<#C45CFF>Six crystals protect the heart. Destroy them, and watch your step!"}}),
    "the_outer_dark_citadel": ("DUNGEON_ENTRY", [
        touch("<dark_purple>Six seals, spread over the whole citadel. Break them.", "seal", keep=True),
        waves("seal", "<dark_purple>Something has noticed that the seals are gone.", [creature("ENDERMAN", "3", 50, 9, "<obfuscated>Nameless")],
              [creature("ENDERMAN", "3", 50, 9, "<obfuscated>Nameless"), creature("SHULKER", "2", 40, 6)]),
        {"type": "BOSS", "boss": "voidglass_sentinel", "text": "<dark_purple>The last guard of the citadel steps out of a mirror."},
        touch("<dark_purple>Two star fragments on the altar, or the light in here will not be enough.", item="star_fragment", amount=2)],
        {"entry": {"marker": "entrance", "radius": 12}, "arena": "citadel", "rules": {"least-players": 1, "empty-after": "60s", "pause-limit": "30m", "time-limit": "2h"}}),
}

DUNGEONS = {
    "null_temple": ("The light of your torch does not reach the walls.", "entity.enderman.stare", "0s"),
    "solar_crucible": ("It is warm in here, and it is getting warmer.", "entity.blaze.ambient", "0s"),
    "the_drowned_dominion": ("Three wings, three keys, one gate.", "ambient.underwater.enter", "20h"),
    "crystalheart_sanctum": ("The cave has a pulse.", "block.amethyst_block.resonate", "0s"),
    "the_first_flame_sanctum": ("Older than the Nether around it.", "block.portal.ambient", "20h"),
    "heart_of_the_end_sanctum": ("Listen. It beats.", "entity.warden.heartbeat", "0s"),
    "skygrave_citadel": ("Rulers of the sky are buried here. One of them is not dead.", "block.beacon.ambient", "20h"),
    "the_outer_dark_citadel": ("Bring light. Bring friends.", "ambient.cave", "20h"),
}

ARENAS = {
    "ruins": ({"margin": 10, "above": 16, "below": 6, "edge": "WARN", "edge-after": "5s"}, "Most structures: their box and a little more. Whoever leaves it is warned and is no longer a target."),
    "colosseum": ({"margin": 3, "above": 14, "below": 4, "edge": "PUSH", "edge-after": "3s", "building": False}, "Nobody leaves the ring during a fight, and nobody builds in it."),
    "citadel": ({"margin": 12, "above": 30, "below": 14, "edge": "PUSH", "edge-after": "8s", "building": False}, "Large places with towers and halls."),
    "islands": ({"margin": 20, "above": 36, "below": 48, "edge": "WARN", "edge-after": "10s"}, "Places in the sky. There is much room above and below."),
    "deep_dungeon": ({"margin": 8, "above": 12, "below": 10, "edge": "LEAVE", "edge-after": "20s", "building": False}, "Dungeons with many rooms. Players can go out and come back."),
    "wilds": ({"margin": 44, "above": 36, "below": 24, "edge": "LEAVE", "edge-after": "15s"}, "Around bosses that roam through a biome or come with an event. Running far away is allowed."),
}

ROAMING = ("void_stalker", "glacial_behemoth", "pale_huntress", "ancient_treant", "shardwing")

# What a boss leaves behind that wakes another one.
KEYS = {"null_herald": "rift_shard", "void_stalker": "rift_shard", "solforged_colossus": "solar_ember", "magma_tyrant": "solar_ember", "infernal_warlord": "solar_ember", "resonant_matriarch": "silent_chime",
        "glacial_behemoth": "winter_seal", "pale_huntress": "winter_seal", "glacierheart_keeper": "winter_seal", "storm_roc": "storm_core", "thunderbound_knight": "storm_core",
        "spore_matriarch": "bloom_spore", "rotmire_abomination": "bloom_spore", "rootbound_guardian": "bloom_spore", "ancient_treant": "bloom_spore", "shardwing": "prism_lens", "prism_golem": "prism_lens",
        "starforged_sentinel": "star_fragment", "astral_warden": "star_fragment", "shackled_star": "star_fragment", "astral_smith": "star_fragment"}

# Something to put on a wall, for the first victory over the greatest bosses: name, item and text.
TROPHIES = {
    "hollow_sovereign": ("Hollow Crown", "GOLDEN_HELMET", "It is always a little too large for whoever wears it."),
    "dying_sun": ("Last Ember of the Sun", "FIRE_CHARGE", "It will be warm for another million years."),
    "crimson_leviathan": ("Leviathan Scale", "NAUTILUS_SHELL", "On stormy nights, it is wet."),
    "winter_sovereign": ("Sovereign's Snowflake", "SNOWBALL", "It does not melt. It has been tried."),
    "first_bloom": ("Petal of the First Spring", "PINK_PETALS", "It still smells of that morning."),
    "crown_of_the_tempest": ("Bottled Tempest", "WIND_CHARGE", "Do not open."),
    "blooming_horror": ("Hymnal of Spores", "WRITTEN_BOOK".replace("WRITTEN_BOOK", "BOOK"), "The notes have grown since yesterday."),
    "resonant_architect": ("Architect's Tuning Fork", "AMETHYST_SHARD", "Every tone it makes is the right one."),
    "astral_regent": ("Regent's Star Chart", "NETHER_STAR", "One star on it has your name."),
    "aerial_sentinel": ("Sentinel's Feather", "FEATHER", "It falls upward."),
    "hoard_dragon": ("The Missing Coin", "GOLD_NUGGET", "So it was you."),
    "crystalheart_sovereign": ("Shard of the Heart", "HEART_OF_THE_SEA", "It beats when nobody is looking."),
    "lost_king": ("Ring of the Lost King", "GOLD_INGOT", "There is a name engraved on the inside. It is scratched out."),
    "drowned_monarch": ("Monarch's Last Page", "PAPER", "Dry, for the first time in centuries."),
    "piglin_emperor": ("Imperial Decree", "PAPER", "You are hereby declared to be gold."),
    "soulflame_hierophant": ("Blue Candle", "BLUE_CANDLE", "It has burned for a thousand years and is not one bit shorter."),
    "magma_king": ("Cooled Crown", "NETHERITE_SCRAP", "His best work."),
    "crimson_throne": ("Splinter of the Throne", "CRIMSON_FUNGUS", "It grows, very slowly, back into a throne."),
    "first_flame": ("Spark of the First Flame", "BLAZE_POWDER", "All other fires are its children."),
    "voidglass_sentinel": ("Certificate of the Third Trial", "PURPLE_STAINED_GLASS_PANE", "Your reflection in it salutes."),
    "relic_guardian": ("Dragon's Milk Tooth", "BONE", "She was only four hundred years old."),
    "enderman_sovereign": ("Sovereign's Gaze", "ENDER_EYE", "Do not look at it for too long."),
    "heart_of_the_end": ("Echo of a Heartbeat", "ECHO_SHARD", "Hold it to your ear."),
    "outer_dark": ("A Piece of Nothing", "BLACK_DYE", "It weighs exactly as much as you think it does."),
}

ITEMS = {
    "guide": ("Wanderer's Guide", "BOOK", "UNCOMMON", "Right-click to read what there is to do. It knows the way."),
    "rift_shard": ("Rift Shard", "AMETHYST_SHARD", "RARE", "A splinter of the obelisk. Two of them wake the Hollow Sovereign in a Null Temple."),
    "solar_ember": ("Solar Ember", "BLAZE_POWDER", "RARE", "It never goes out. Two of them light the Solar Crucible."),
    "silent_chime": ("Silent Chime", "BELL", "EPIC", "You can see that it rings. The Silent Archive collects such things."),
    "winter_seal": ("Winter Seal", "HEART_OF_THE_SEA", "RARE", "Two of these are missing from the altar of a Frostbound Cathedral."),
    "storm_core": ("Storm Core", "HEAVY_CORE", "RARE", "It hums when clouds come up. A Stormglass Spire needs two of them."),
    "bloom_spore": ("Bloom Spore", "SPORE_BLOSSOM", "RARE", "It wants to be planted, in a Verdant Reliquary or a Spore Cathedral."),
    "prism_lens": ("Prism Lens", "PRISMARINE_CRYSTALS", "RARE", "Fits into the altar of a Resonance Observatory."),
    "star_fragment": ("Star Fragment", "NETHER_STAR", "EPIC", "The throne of the Skygrave Citadel asks for two, and so does the Outer Dark."),
}

# Things that fit to a boss, besides what every boss of its rank gives.
EXTRAS = {
    "void": ("minecraft:crying_obsidian", "4-10"), "ender": ("minecraft:shulker_shell", "1-2"), "sun": ("minecraft:blaze_rod", "4-8"), "magma": ("minecraft:magma_cream", "4-10"),
    "soul": ("minecraft:soul_lantern", "3-6"), "frost": ("minecraft:blue_ice", "8-20"), "sound": ("minecraft:echo_shard", "2-4"), "sea": ("minecraft:prismarine_crystals", "8-20"),
    "blood": ("minecraft:nautilus_shell", "2-4"), "nature": ("minecraft:golden_carrot", "8-16"), "storm": ("minecraft:wind_charge", "8-16"), "spore": ("minecraft:shroomlight", "6-12"),
    "crystal": ("minecraft:amethyst_shard", "12-32"), "star": ("minecraft:end_crystal", "1-2"), "stone": ("minecraft:iron_block", "2-4"), "steel": ("minecraft:iron_block", "3-6"),
    "bone": ("minecraft:bone_block", "8-16"), "gold": ("minecraft:gold_block", "2-5"),
}

GIFTS = {
    "UNCOMMON": ("120-200", [("minecraft:diamond", "1-2")], "1-2", [("minecraft:golden_apple", "1", 0), ("minecraft:book", "1", 22)]),
    "RARE": ("250-400", [("minecraft:diamond", "2-3")], "1-2", [("minecraft:golden_apple", "1-2", 0), ("minecraft:book", "1", 28), ("minecraft:diamond_sword", "1", 26)]),
    "EPIC": ("600-900", [("minecraft:diamond", "3-6")], "2-3", [("minecraft:golden_apple", "2-3", 0), ("minecraft:book", "1", 34), ("minecraft:netherite_scrap", "1-2", 0), ("minecraft:diamond_chestplate", "1", 32),
                                                                 ("minecraft:totem_of_undying", "1", 0)]),
    "LEGENDARY": ("1400-2000", [("minecraft:diamond", "6-10"), ("minecraft:netherite_scrap", "1-2")], "2-4",
                  [("minecraft:enchanted_golden_apple", "1", 0), ("minecraft:book", "1", 42), ("minecraft:netherite_ingot", "1", 0), ("minecraft:totem_of_undying", "1", 0), ("minecraft:diamond_pickaxe", "1", 40),
                   ("minecraft:netherite_upgrade_smithing_template", "1", 0)]),
    "MYTHIC": ("3500-5000", [("minecraft:diamond_block", "2-3"), ("minecraft:netherite_ingot", "1-2")], "3-5",
               [("minecraft:enchanted_golden_apple", "1-2", 0), ("minecraft:book", "1", 50), ("minecraft:netherite_upgrade_smithing_template", "1", 0), ("minecraft:elytra", "1", 0), ("minecraft:nether_star", "1", 0),
                ("minecraft:netherite_sword", "1", 48), ("minecraft:netherite_chestplate", "1", 48)]),
}


def entry(item, amount="1", enchant=0, **more):
    return {"item": item, **({"amount": amount} if amount != "1" else {}), **({"enchant-level": enchant} if enchant else {}), **more}


def rewards(one):
    experience, sure, rolls, bonus = GIFTS[one.rank]
    guaranteed = [{"experience": experience}, *(entry(*thing) for thing in sure), entry(*EXTRAS[one.element])]
    if one.id in KEYS:
        guaranteed.append(entry(f"burfinal:{KEYS[one.id]}"))
    table = {"id": f"burfinal:{one.id}", "guaranteed": guaranteed, "bonus-rolls": rolls, "bonus": [entry(item, amount, enchant, weight=max(1, 10 - 2 * number)) for number, (item, amount, enchant) in enumerate(bonus)]}
    first = []
    if one.id in TROPHIES:
        first.append(entry(f"burfinal:{one.id}_trophy"))
    if one.rank in ("LEGENDARY", "MYTHIC"):
        first.append(entry("minecraft:netherite_ingot", "1" if one.rank == "LEGENDARY" else "2-3"))
    if first:
        table["first-clear"] = first
    if one.rank == "MYTHIC":
        # Whoever did next to nothing still gets the ordinary things, but not the rarest one.
        table["bonus"].append(entry("minecraft:dragon_head" if one.element != "blood" else "minecraft:conduit", weight=2, **{"minimum-share": 0.05}))
    return table


def encounter(structure, shape):
    trigger, stages, more = WAYS[structure]
    more = dict(more)
    rests, limit = RESTS[shape["tier"]]
    settings = {"on-empty": "PAUSE" if shape["tier"] in ("EPIC", "LEGENDARY", "MYTHIC") else "RESET", "empty-after": "20s", "pause-limit": "5m", "time-limit": limit, "cooldown": rests,
                "failure-cooldown": "1m", "locks-loot": shape["tier"] in ("LEGENDARY", "MYTHIC"), **more.pop("rules", {})}
    arena = more.pop("arena", None) or ("islands" if shape["place"] == "sky" else "citadel" if shape["tier"] == "MYTHIC" else "ruins")
    lost = more.get("messages", {})
    messages = {**lost, "won": f"<{HEX[shape['theme']]}>The place is quiet. It will stay like this for a while.", "lost": "<gray>The place falls asleep again. It will remember you."}
    result = {"id": f"burfinal:{structure}", "structure": f"burfinal:{structure}", "boss": f"burfinal:{shape['boss'].removeprefix('burfinal:')}", "trigger": trigger}
    for key in ("entry", "delay", "wards"):
        if key in more:
            result[key] = more[key]
    if stages:
        result["stages"] = stages
    return {**result, "arena": f"burfinal:{arena}", "rules": settings, "messages": messages}


SPAWNS = {
    "falling_star": ("A star falls on Saturday evening. Its keeper comes to get it back.", {
        "id": "burfinal:falling_star", "name": "Falling Star", "enabled": True, "encounter": "burfinal:astral_warden", "trigger": "WORLD_EVENT", "times": ["20:00"], "days": ["saturday"],
        "least-players-online": 2, "warn-minutes-before": [10, 1], "retries": 5, "retry-after": "2m", "place": {"world": "burfinal:end", "distance-to-player": "24-40"}}),
    "cold_front": ("Every few hours, if enough players are online, the walking glacier passes by.", {
        "id": "burfinal:cold_front", "name": "Cold Front", "enabled": True, "encounter": "burfinal:glacial_behemoth", "trigger": "WORLD_EVENT", "every": "6h", "least-players-online": 3,
        "warn-minutes-before": [5], "retries": 3, "retry-after": "5m", "place": {"world": "burfinal:overworld", "distance-to-player": "32-48"}}),
    "watcher_of_the_center": ("An example for an area: whoever stays around the middle of the world for a minute is found. Turned off.", {
        "id": "burfinal:watcher_of_the_center", "name": "Watcher of the Center", "enabled": False, "encounter": "burfinal:void_stalker", "trigger": "WORLD_REGION", "every": "3h",
        "place": {"world": "burfinal:overworld", "from": [-150, -60, -150], "to": [150, 320, 150], "presence": "1m", "distance-to-player": "16-28"}}),
}


def write(content, index):
    """Everything about fights that is not a boss itself."""
    with_boss = {name.removeprefix("burfinal:"): shape for name, shape in index.items() if shape["boss"]}
    assert with_boss.keys() == WAYS.keys(), with_boss.keys() ^ WAYS.keys()
    used = {shape["boss"].removeprefix("burfinal:") for shape in with_boss.values()} | set(ROAMING)
    assert used == bosses.ALL.keys(), used ^ bosses.ALL.keys()
    for structure, shape in with_boss.items():
        data = encounter(structure, shape)
        for stage in WAYS[structure][1]:
            assert stage["type"] in ("BOSS", "WAIT") or shape["markers"].get(stage["marker"]), (structure, stage["marker"])
        yamlish.write(content / "encounters" / shape["dimension"].lower() / f"{structure}.yml", data)
    for structure, (subtitle, sound, lockout) in DUNGEONS.items():
        name = structure.replace("_", " ").title().replace("Of The", "of the")
        yamlish.write(content / "dungeons" / f"{structure}.yml", {
            "id": f"burfinal:{structure}", "name": name, "structure": f"burfinal:{structure}", "encounter": f"burfinal:{structure}", "entry": {
                "marker": "entrance", "radius": 10, "title": f"<{HEX[with_boss[structure]['theme']]}>{name}", "subtitle": f"<gray>{subtitle}", "sound": f"minecraft:{sound}"}, "lockout": lockout},
            "lockout: how long somebody who has finished it gets no rewards here again. 0s for no limit.")
    for name, (settings, comment) in ARENAS.items():
        yamlish.write(content / "arenas" / f"{name}.yml", {"id": f"burfinal:{name}", **settings}, comment)
    for one in bosses.ALL.values():
        yamlish.write(content / "rewards" / f"{one.id}.yml", rewards(one), f"What everybody gets who has helped to defeat {one.name}.")
    for name, (comment, data) in SPAWNS.items():
        yamlish.write(content / "spawns" / f"{name}.yml", data, comment)
    items = {name: {"name": title, "material": material, "rarity": rarity, "description": text} for name, (title, material, rarity, text) in ITEMS.items()}
    items["guide"]["max-stack"] = 1
    for name, (title, material, text) in TROPHIES.items():
        items[f"{name}_trophy"] = {"name": title, "material": material, "rarity": "MYTHIC" if bosses.ALL[name].rank == "MYTHIC" else "LEGENDARY", "description": text, "max-stack": 1}
    yamlish.write(content / "items.yml", items, "Items of BurFinal. Other files use them as burfinal:<name>, and /burfinal give hands them out.",
                  "Each can have an item-model from a resource pack. Items that players already own keep the look they had.")
