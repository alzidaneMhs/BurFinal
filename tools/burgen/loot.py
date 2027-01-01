"""What lies in the chests. The plugin reads the YAML tables; the loot tables of the datapack are only used without the plugin's own chests."""

from .catalog import TIERS

# item, weight, least, most. "burenchant:random/RARE" is any book of BurEnchant with this rarity; without BurEnchant, something else is chosen instead. BurEnchant sells
# SUPREME only through librarians, so no chest has it. "~20" enchants the item as if on level 20. Items that start with "burfinal:" are described in items.yml.
THEMES = {
    "ruin": "bread 8 1 4, iron_ingot 7 1 4, string 6 1 5, arrow 8 4 12, moss_block 4 2 6, lantern 4 1 2, iron_pickaxe~12 2, map 2, name_tag 2",
    "war": "arrow 10 6 20, spectral_arrow 5 4 10, iron_sword~14 5, iron_axe~14 4, bow~16 4, crossbow~16 4, shield 4, iron_chestplate~14 3, iron_helmet~14 3, "
           "chainmail_leggings~10 3, golden_apple 3 1 2, gunpowder 5 2 6, saddle 2, goat_horn 1",
    "camp": "bread 10 2 5, baked_potato 8 2 6, cooked_beef 6 1 4, torch 10 6 16, leather_boots~8 4, compass 4, map 3, rope 0, lead 4 1 2, fishing_rod~10 3, "
            "campfire 4, coal 8 3 10, bundle 2, iron_shovel~8 3",
    "faith": "candle 8 1 4, gold_nugget 8 4 14, experience_bottle 7 1 4, golden_apple 5 1 2, book~18 4, gold_ingot 6 1 4, bell 1, totem_of_undying 0, amethyst_shard 6 2 6, "
             "golden_helmet~16 3, glow_ink_sac 3 1 3",
    "lore": "book 9 1 4, paper 9 3 9, book~22 7, experience_bottle 7 2 5, lapis_lazuli 8 3 10, ink_sac 6 1 4, spyglass 3, clock 3, map 4, writable_book 4, "
            "ender_pearl 4 1 2, glowstone_dust 5 2 6",
    "treasure": "gold_ingot 10 2 8, iron_ingot 8 3 9, emerald 7 1 5, diamond 4 1 2, golden_carrot 6 2 5, golden_apple 5 1 2, lapis_lazuli 6 3 9, gold_block 2, "
                "diamond_horse_armor 2, golden_horse_armor 3, music_disc_13 1, music_disc_cat 1, saddle 3",
    "mine": "iron_pickaxe~16 6, rail 8 4 14, powered_rail 5 2 6, tnt 5 1 4, coal 10 4 14, raw_iron 9 3 10, raw_gold 6 2 6, redstone 8 4 12, minecart 3, torch 8 6 16, "
            "diamond 3 1 2, iron_shovel~12 3, lapis_lazuli 5 2 8",
    "nature": "oak_sapling 5 1 4, cherry_sapling 4 1 3, glow_berries 8 2 8, honey_bottle 7 1 3, moss_block 6 2 8, bone_meal 8 3 12, golden_carrot 6 2 5, shears~10 4, "
              "spore_blossom 3, torchflower_seeds 3 1 2, pitcher_pod 3 1 2, enchanted_golden_apple 0, golden_hoe~18 2, flowering_azalea 4 1 3",
    "sea": "prismarine_shard 9 2 8, prismarine_crystals 8 2 6, nautilus_shell 5 1 2, trident~14 1, cooked_cod 8 2 6, fishing_rod~18 5, heart_of_the_sea 1, gold_ingot 6 1 5, "
           "emerald 5 1 4, sponge 3 1 2, turtle_scute 3 1 2, glow_ink_sac 5 1 4, leather_boots~20 3",
    "void": "ender_pearl 8 1 3, obsidian 8 2 6, crying_obsidian 6 1 4, amethyst_shard 6 2 6, book~24 5, experience_bottle 7 2 5, netherite_scrap 1, blackstone 5 4 12, "
            "potion 0, iron_sword~22 3, ender_eye 3 1 2, burfinal:rift_shard 3",
    "fire": "magma_cream 8 1 4, blaze_powder 7 1 4, fire_charge 7 1 5, gold_ingot 7 2 7, golden_sword~18 4, coal_block 5 1 3, iron_chestplate~20 3, lava_bucket 3, "
            "netherite_scrap 1, golden_apple 4 1 2, burfinal:solar_ember 3",
    "echo": "echo_shard 7 1 3, sculk 7 2 8, disc_fragment_5 4 1 2, book~26 6, experience_bottle 9 2 7, amethyst_shard 7 3 8, soul_torch 6 4 10, sculk_sensor 4 1 2, "
            "diamond_leggings~24 1, recovery_compass 1, music_disc_otherside 1, burfinal:silent_chime 3",
    "frost": "packed_ice 7 3 10, blue_ice 4 1 4, snow_block 6 3 9, powder_snow_bucket 3, leather_chestplate~18 5, cooked_salmon 8 2 6, iron_boots~20 4, diamond 4 1 2, "
             "golden_carrot 6 2 5, bow~22 3, rabbit_hide 4 2 6, burfinal:winter_seal 3",
    "storm": "lightning_rod 5 1 2, copper_ingot 9 4 14, wind_charge 7 2 8, breeze_rod 4 1 3, trident~18 1, feather 7 3 9, iron_ingot 8 3 9, diamond 4 1 2, phantom_membrane 5 1 3, "
             "crossbow~24 4, mace 0, burfinal:storm_core 3",
    "spore": "red_mushroom 8 2 7, brown_mushroom 8 2 7, mushroom_stew 5, suspicious_stew 4, slime_ball 7 2 6, fermented_spider_eye 6 1 3, spider_eye 6 1 4, "
             "poisonous_potato 4 1 4, experience_bottle 7 2 5, book~22 4, diamond 3 1 2, burfinal:bloom_spore 3",
    "crystal": "amethyst_shard 10 4 14, quartz 8 3 12, diamond 5 1 3, spyglass 4, lapis_lazuli 7 3 10, glowstone 5 1 4, prismarine_crystals 5 1 5, book~24 5, emerald 5 1 4, "
               "tinted_glass 4 1 4, burfinal:prism_lens 3",
    "astral": "end_rod 7 1 5, ender_pearl 7 1 4, chorus_fruit 7 2 8, shulker_shell 2, diamond 6 1 3, book~28 6, experience_bottle 8 3 8, firework_rocket 7 3 10, "
              "diamond_boots~26 2, dragon_breath 3 1 2, ender_eye 5 1 3, burfinal:star_fragment 3",
}

# The rarer the structure, the better this second table. The numbers behind it: draws from the theme, draws from the tier, experience, hours.
VALUES = {
    "COMMON": ("apple 8 1 4, iron_nugget 9 3 12, copper_ingot 7 2 8, coal 8 2 8, emerald 2 1 2, iron_ingot 5 1 3", (2, 4), (1, 2), (3, 8), 6),
    "UNCOMMON": ("iron_ingot 9 2 6, gold_ingot 6 1 4, emerald 5 1 3, golden_carrot 6 1 4, book~12 4, experience_bottle 5 1 3, diamond 1", (3, 5), (1, 3), (6, 14), 8),
    "RARE": ("gold_ingot 8 2 7, diamond 5 1 2, emerald 7 2 5, golden_apple 5, book~20 6, iron_sword~20 4, experience_bottle 6 2 5, ender_pearl 5 1 2", (3, 6), (2, 3), (12, 24), 12),
    "EPIC": ("diamond 8 1 4, golden_apple 7 1 2, book~28 8, diamond_sword~22 3, diamond_pickaxe~22 3, diamond_helmet~22 3, diamond_leggings~22 3, "
             "netherite_scrap 2, emerald 7 3 8, experience_bottle 7 3 7", (4, 6), (2, 4), (22, 40), 24),
    "LEGENDARY": ("diamond 9 2 6, book~34 8, diamond_chestplate~30 4, diamond_sword~30 4, diamond_axe~30 3, diamond_boots~30 4, netherite_scrap 4 1 2, "
                  "enchanted_golden_apple 1, totem_of_undying 2, golden_apple 7 2 3, experience_bottle 7 4 10, netherite_upgrade_smithing_template 1", (4, 7), (3, 4), (35, 60), 48),
    "MYTHIC": ("diamond 9 3 8, book~40 9, netherite_ingot 3, netherite_scrap 6 1 3, diamond_chestplate~38 4, diamond_sword~38 4, netherite_upgrade_smithing_template 3, "
               "enchanted_golden_apple 3, totem_of_undying 4, elytra 1, diamond_block 4 1 2, experience_bottle 7 6 14", (5, 7), (3, 5), (60, 100), 72),
}


def entries(text):
    """[(item, enchanting level or 0, weight, least, most)]"""
    result = []
    for part in text.split(","):
        words = part.split()
        name, _, level = words[0].partition("~")
        weight, *amounts = map(int, words[1:])
        if weight:
            least, most = amounts or (1, 1)
            result.append((name if ":" in name else f"minecraft:{name}", int(level or 0), weight, least, most))
    return result


def items():
    return {name for text in [*THEMES.values(), *(row[0] for row in VALUES.values())] for name, *_ in entries(text)}


def fallback(theme, tier):
    """The same loot as a loot table of Minecraft."""
    def pool(rows, rolls):
        result = []
        for name, level, weight, least, most in rows:
            if name.startswith("minecraft:"):
                functions = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": least, "max": most}}] if most > 1 else []
                if level:
                    functions.append({"function": "minecraft:enchant_with_levels", "levels": level, "options": "#minecraft:on_random_loot"})
                result.append({"type": "minecraft:item", "name": name, "weight": weight, **({"functions": functions} if functions else {})})
        return {"rolls": {"type": "minecraft:uniform", "min": rolls[0], "max": rolls[1]}, "entries": result}

    text, draws, better, _, _ = VALUES[tier]
    return {"type": "minecraft:chest", "pools": [pool(entries(THEMES[theme]), draws), pool(entries(text), better)]}


# Which books of BurEnchant are in the chests. How often there is one is decided by loot.enchantment-books in config.yml.
BOOKS = {
    "COMMON": {"COMMON": 6, "RARE": 2}, "UNCOMMON": {"COMMON": 5, "RARE": 3, "EPIC": 1}, "RARE": {"COMMON": 3, "RARE": 5, "EPIC": 2}, "EPIC": {"RARE": 5, "EPIC": 4, "SAINT": 1},
    "LEGENDARY": {"RARE": 2, "EPIC": 5, "SAINT": 2}, "MYTHIC": {"EPIC": 5, "SAINT": 4},
}


def table(name, title, text):
    lines = [f"# {title}", f"id: burfinal:{name}", "entries:"]
    for item, level, weight, least, most in entries(text):
        amount = f", amount: {least}-{most}" if most > 1 else ""
        enchanted = f", enchant-level: {level}" if level else ""
        item, _, rarity = item.partition("/")
        enchanted += f", rarity: {rarity}" if rarity else ""
        lines.append(f"  - {{item: {item}, weight: {weight}{amount}{enchanted}}}")
    return "\n".join(lines) + "\n"


def write_yaml(folder):
    """loot/tables and loot/profiles of the plugin."""
    def write(path, text):
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text, "utf-8", newline="\n")

    for theme, text in THEMES.items():
        write(folder / f"tables/{theme}.yml", table(theme, f"What fits to structures with the theme '{theme}'.", text))
    for tier in TIERS:
        name = tier.lower()
        text, draws, better, experience, hours = VALUES[tier]
        write(folder / f"tables/tier_{name}.yml", table(f"tier_{name}", f"The better part of the loot of {name} structures.", text))
        write(folder / f"tables/books_{name}.yml", table(f"books_{name}", f"The books of BurEnchant in chests of {name} structures. How often: loot.enchantment-books in config.yml.",
                                                         ", ".join(f"burenchant:random/{rarity} {weight}" for rarity, weight in BOOKS[tier].items())))
        lines = [f"# The chests of {name} structures. One profile per theme.",
                 "# mode: PER_PLAYER (everybody finds their own loot), PER_PARTY or SHARED (first come, first served).",
                 "# reset.mode: INSTANCE (every structure has its own time), GLOBAL_PROFILE (all structures of a profile together) or DAILY_WINDOW (daily at 'time').",
                 "# enchantment-books: which chance of loot.enchantment-books in config.yml counts for a book of BurEnchant. Leave it out for none.",
                 "profiles:"]
        for theme in THEMES:
            lines += [f"  burfinal:{theme}_{name}:",
                      "    mode: PER_PLAYER",
                      f"    tables: [{{table: burfinal:{theme}, rolls: {draws[0]}-{draws[1]}}}, {{table: burfinal:tier_{name}, rolls: {better[0]}-{better[1]}}}]",
                      f"    enchantment-books: {tier}",
                      f"    experience: {experience[0]}-{experience[1]}",
                      f"    reset: {{enabled: true, mode: INSTANCE, interval: {hours}h}}"]
        write(folder / f"profiles/{name}.yml", "\n".join(lines) + "\n")
