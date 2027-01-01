package io.github.azenenen.burfinal.config;

import io.github.azenenen.burfinal.arena.ArenaDefinition;
import io.github.azenenen.burfinal.biome.BiomeDefinition;
import io.github.azenenen.burfinal.boss.BossDefinition;
import io.github.azenenen.burfinal.dungeon.DungeonDefinition;
import io.github.azenenen.burfinal.encounter.EncounterDefinition;
import io.github.azenenen.burfinal.guide.GuideText;
import io.github.azenenen.burfinal.item.Items;
import io.github.azenenen.burfinal.loot.LootProfile;
import io.github.azenenen.burfinal.loot.LootTable;
import io.github.azenenen.burfinal.model.ModelDefinition;
import io.github.azenenen.burfinal.model.ResourcePacks;
import io.github.azenenen.burfinal.reward.RewardTable;
import io.github.azenenen.burfinal.skill.SkillDefinition;
import io.github.azenenen.burfinal.spawn.ScheduleDefinition;
import io.github.azenenen.burfinal.structure.StructureDefinition;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Everything from the files, checked and ready to use. It never changes: after a reload there is a new one, and what is already
 * going on keeps the old one. All maps go by complete IDs.
 */
public record Content(Settings settings, Messages messages, GuideText guide, Items items, Map<String, StructureDefinition> structures, Map<String, BiomeDefinition> biomes,
                      Map<String, LootTable> lootTables, Map<String, LootProfile> lootProfiles, Map<String, SkillDefinition> skills, Map<String, ModelDefinition> models,
                      Map<String, RewardTable> rewards, Map<String, ArenaDefinition> arenas, Map<String, BossDefinition> bosses, Map<String, EncounterDefinition> encounters,
                      Map<String, DungeonDefinition> dungeons, Map<String, ScheduleDefinition> schedules, Map<String, ResourcePacks.Pack> packs,
                      Map<String, String> encounterByStructure) {

    /** The fight that belongs to a structure, or {@code null}. */
    public EncounterDefinition encounterOf(String structure) {
        var id = encounterByStructure.get(structure);
        return id == null ? null : encounters.get(id);
    }

    static Map<String, String> byStructure(Map<String, EncounterDefinition> encounters) {
        var result = new HashMap<String, String>();
        encounters.values().stream().filter(encounter -> encounter.structure() != null).forEach(encounter -> result.put(encounter.structure(), encounter.id()));
        return Map.copyOf(result);
    }

    /** Keeps the order, so that lists look the same every time. */
    static <T> Map<String, T> fixed(Map<String, T> map) {
        return Collections.unmodifiableMap(new LinkedHashMap<>(map));
    }

    /** How much of everything there is, for the log and the command. */
    public Map<String, Integer> counts() {
        var counts = new LinkedHashMap<String, Integer>();
        counts.put("bosses", bosses.size());
        counts.put("skills", skills.size());
        counts.put("encounters", encounters.size());
        counts.put("dungeons", dungeons.size());
        counts.put("structures", structures.size());
        counts.put("biomes", biomes.size());
        counts.put("reward tables", rewards.size());
        counts.put("loot tables", lootTables.size());
        counts.put("loot profiles", lootProfiles.size());
        counts.put("arenas", arenas.size());
        counts.put("models", models.size());
        counts.put("schedules", schedules.size());
        counts.put("items", items.custom().size());
        return counts;
    }
}
