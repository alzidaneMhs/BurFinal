"""What happens in the terrains besides their shape: texts, dangers, roaming bosses. Written as YAML for the owner of the server."""

HEAT = """    - id: heat
      # Midday sun and lava. Water, shade or fire resistance help.
      when: {sky: true, time: DAY, dimension-weather: CLEAR}
      grace: 40s
      every: 6s
      warning: "<gold>The heat is unbearable.</gold> <gray>Find shade or water, or drink fire resistance."
      effects: [{effect: minecraft:hunger, level: 1, duration: 8s}, {effect: minecraft:slowness, level: 1, duration: 8s}]
      protection: {effects: [minecraft:fire_resistance, minecraft:water_breathing], armor: [], water: true}
      particle: minecraft:small_flame"""
COLD = """    - id: blizzard
      # Leather armor, a fire nearby or a roof help.
      when: {sky: true, dimension-weather: STORM}
      grace: 30s
      every: 5s
      warning: "<aqua>The blizzard bites.</aqua> <gray>Wear leather, light a fire or get under a roof."
      freeze: 100
      effects: [{effect: minecraft:slowness, level: 1, duration: 6s}]
      protection: {armor: [LEATHER_HELMET, LEATHER_CHESTPLATE, LEATHER_LEGGINGS, LEATHER_BOOTS], near: [CAMPFIRE, SOUL_CAMPFIRE, FIRE, LAVA], near-distance: 5}
      particle: minecraft:snowflake"""
VOID = """    - id: void_whispers
      # Light keeps the void away.
      when: {light-below: 5, time: NIGHT}
      grace: 25s
      every: 12s
      warning: "<dark_purple>Something looks at you from the dark.</dark_purple> <gray>Stay close to light."
      effects: [{effect: minecraft:darkness, level: 1, duration: 6s}]
      protection: {effects: [minecraft:night_vision], held: [TORCH, SOUL_TORCH, LANTERN, SOUL_LANTERN]}
      particle: minecraft:reverse_portal"""
SPORES = """    - id: spores
      # The air between the giant mushrooms is thick. A roof, a turtle helmet or a height above the ground help. Their caps count as a roof.
      when: {y-below: 100, time: ANY}
      grace: 60s
      every: 15s
      warning: "<dark_aqua>The spores get into your lungs.</dark_aqua> <gray>Climb higher, or wear a turtle shell."
      effects: [{effect: minecraft:nausea, level: 1, duration: 5s}, {effect: minecraft:weakness, level: 1, duration: 8s}]
      protection: {armor: [TURTLE_HELMET], effects: [minecraft:regeneration], roof: true}
      particle: minecraft:warped_spore"""
STORM = """    - id: charged_air
      # Never real lightning: it would set buildings on fire.
      when: {sky: true, dimension-weather: STORM, y-above: 150}
      grace: 25s
      every: 10s
      warning: "<yellow>Your hair stands on end.</yellow> <gray>Get off the ridge, or take off iron and gold."
      damage: 3
      strike: true
      protection: {without-armor: [IRON, GOLDEN, CHAINMAIL, COPPER], roof: true}
      particle: minecraft:electric_spark"""
SILENCE = """    - id: silence
      # Only noise is dangerous. Sneaking is always safe.
      when: {sprinting: true}
      grace: 12s
      every: 10s
      warning: "<dark_aqua>The ground listens.</dark_aqua> <gray>Sneak."
      effects: [{effect: minecraft:darkness, level: 1, duration: 8s}]
      protection: {sneaking: true}
      particle: minecraft:sculk_soul"""
THIN_AIR = """    - id: thin_air
      # A warning before the drop: whoever falls off an island lands softly once in a while.
      when: {falling: 12}
      grace: 0s
      every: 90s
      warning: "<light_purple>The stars catch you.</light_purple> <gray>Not every time."
      effects: [{effect: minecraft:slow_falling, level: 1, duration: 10s}]
      particle: minecraft:end_rod"""

HAZARDS = {"sunscar_caldera": HEAT, "frostfang_expanse": COLD, "void_wastes": VOID, "mycelial_abyss": SPORES, "tempest_crown": STORM,
           "echoing_deep": SILENCE, "astral_skyreach": THIN_AIR, "glacierfall_basin": COLD, "glassfrost_summit": COLD, "thunderhead_highlands": STORM}

# Bosses that live in the open: boss, chance per try, time between two tries, when.
ROAMING = {
    "void_wastes": [("void_stalker", 0.25, "6m", "{time: NIGHT}")],
    "frostfang_expanse": [("glacial_behemoth", 0.18, "8m", "{}"), ("pale_huntress", 0.15, "8m", "{time: NIGHT}")],
    "glacierfall_basin": [("glacial_behemoth", 0.08, "10m", "{}")],
    "elderwild_reach": [("ancient_treant", 0.2, "8m", "{}")],
    "elderwood_expanse": [("ancient_treant", 0.08, "10m", "{}")],
    "crystal_reverie": [("shardwing", 0.2, "7m", "{}")],
    "crystalback_range": [("shardwing", 0.08, "10m", "{}")],
}


def write_yaml(folder, terrains, structures):
    folder.mkdir(parents=True, exist_ok=True)
    for terrain in terrains:
        name, dimension = terrain["id"], terrain["dimension"]
        lines = [f"id: burfinal:{name}", f'name: "{terrain["name"]}"', f"dimension: {dimension.upper()}", f"signature: {str(terrain['signature']).lower()}",
                 "discovery:", "  enabled: true", "  first-visit-only: true", f'  subtitle: "{terrain["purpose"]}."']
        if terrain["signature"]:
            lines.append("  sound: minecraft:ui.toast.challenge_complete")
        lines += ["# Given once, for the first visit.", f"first-visit-experience: {120 if terrain['signature'] else 30}"]
        if name in HAZARDS:
            lines += ["# Dangers of this place. Every one of them warns first and can be avoided.", "hazards:", HAZARDS[name]]
        if name in ROAMING:
            lines += ["# Bosses that live here. A try only happens while somebody explores this biome, never when they cross its border.", "roaming-bosses:"]
            for boss, chance, every, when in ROAMING[name]:
                lines += [f"  - boss: burfinal:{boss}", f"    chance: {chance}", f"    every: {every}", "    after-entering: 90s", "    cooldown: 90m",
                          "    distance: 28-44", "    limit: 1", f"    when: {when}"]
        if name == "echoing_deep":
            lines += ["# Wardens spawn here by themselves, through the biome. This keeps their number small.",
                      "warden:", "  limit-per-world: 3", "  distance: 96", "  cooldown: 10m"]
        found = [entry.id for entry in structures if name in entry.biomes]
        lines += ["# For information only. The biomes of a structure are chosen in its own file.", f"structures: [{', '.join('burfinal:' + one for one in found)}]"]
        (folder / f"{name}.yml").write_text("\n".join(lines) + "\n", "utf-8", newline="\n")
