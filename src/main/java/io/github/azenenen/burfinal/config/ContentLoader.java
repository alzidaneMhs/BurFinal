package io.github.azenenen.burfinal.config;

import io.github.azenenen.burfinal.arena.ArenaDefinition;
import io.github.azenenen.burfinal.biome.BiomeDefinition;
import io.github.azenenen.burfinal.boss.BossDefinition;
import io.github.azenenen.burfinal.boss.BossDefinition.VisualMode;
import io.github.azenenen.burfinal.dungeon.DungeonDefinition;
import io.github.azenenen.burfinal.encounter.EncounterDefinition;
import io.github.azenenen.burfinal.encounter.Stage;
import io.github.azenenen.burfinal.guide.GuideText;
import io.github.azenenen.burfinal.item.Items;
import io.github.azenenen.burfinal.loot.LootProfile;
import io.github.azenenen.burfinal.loot.LootTable;
import io.github.azenenen.burfinal.model.ModelDefinition;
import io.github.azenenen.burfinal.model.ResourcePacks;
import io.github.azenenen.burfinal.phase.Phase;
import io.github.azenenen.burfinal.reward.RewardTable;
import io.github.azenenen.burfinal.skill.SkillDefinition;
import io.github.azenenen.burfinal.spawn.ScheduleDefinition;
import io.github.azenenen.burfinal.structure.Blueprint;
import io.github.azenenen.burfinal.structure.StructureDefinition;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Reads all files. A file with a mistake is left out together with everything that needs it, and the rest still works. Whether
 * that is acceptable is up to whoever calls this: at the start it is, for a reload it is not.
 */
public final class ContentLoader {

    /** @param failed how many files were left out */
    public record Result(Content content, List<Problem> problems, int files, int failed) {}

    private final Path folder;
    private final Map<String, Blueprint> blueprints;
    private final List<Problem> problems = new ArrayList<>();
    private int files;
    private int failed;

    /** Where each definition comes from, for messages about references. */
    private final Map<Object, String> sources = new java.util.IdentityHashMap<>();

    public ContentLoader(Path folder, Map<String, Blueprint> blueprints) {
        this.folder = folder;
        this.blueprints = blueprints;
    }

    public Result load() {
        // The same loader is used again for every reload.
        problems.clear();
        sources.clear();
        files = 0;
        failed = 0;
        var settings = single("config.yml", Settings::read);
        var messages = messages();
        var items = single("items.yml", Items::read);
        var packs = single("resourcepacks/packs.yml", ResourcePacks::read);
        var guide = single("guide.yml", GuideText::read);
        var structures = all("structures", node -> {
            var id = node.requiredId("id");
            if (!blueprints.containsKey(id)) {
                node.problem("id", "is not one of the structures of BurFinal. New buildings need their own templates in the plugin");
            }
            return StructureDefinition.read(node, blueprints.get(id));
        }, StructureDefinition::id);
        var biomes = all("terrains", BiomeDefinition::read, BiomeDefinition::id);
        var lootTables = all("loot/tables", LootTable::read, LootTable::id);
        var lootProfiles = many("loot/profiles", "profiles", LootProfile::read);
        var skills = many("skills", "skills", SkillDefinition::read);
        var models = all("models", ModelDefinition::read, ModelDefinition::id);
        var rewards = all("rewards", RewardTable::read, RewardTable::id);
        var arenas = all("arenas", ArenaDefinition::read, ArenaDefinition::id);
        var bosses = all("bosses", BossDefinition::read, BossDefinition::id);
        var encounters = all("encounters", EncounterDefinition::read, EncounterDefinition::id);
        var dungeons = all("dungeons", DungeonDefinition::read, DungeonDefinition::id);
        var schedules = all("spawns", ScheduleDefinition::read, ScheduleDefinition::id);

        // Whatever is left out here can be missing somewhere else, so this goes on until nothing changes any more.
        boolean changed;
        do {
            changed = drop(lootTables, table -> firstMissing(table.entries().stream().map(entry -> entry.item()).filter(id -> !items.knows(id)).toList(), "item"))
                    | drop(lootProfiles, profile -> first(missing(profile.tables().stream().map(LootProfile.Rolls::table).toList(), lootTables, "loot table"),
                            missing(one(profile.bookTable()), lootTables, "loot table")))
                    | drop(structures, structure -> missing(one(structure.lootProfile()), lootProfiles, "loot profile"))
                    | drop(rewards, table -> reward(table, items, settings))
                    | drop(models, model -> missing(one(model.pack()), packs, "resource pack"))
                    | drop(skills, skill -> missing(skill.everything().stream().map(action -> action.boss()).filter(java.util.Objects::nonNull).toList(), bosses, "boss"))
                    | drop(bosses, boss -> boss(boss, skills, models, rewards, arenas, packs, bosses))
                    | drop(encounters, encounter -> encounter(encounter, bosses, arenas, items))
                    | drop(dungeons, dungeon -> first(missing(one(dungeon.encounter()), encounters, "encounter"), missing(one(dungeon.structure()), blueprints, "structure")))
                    | drop(schedules, schedule -> encounters.containsKey(schedule.encounter()) || bosses.containsKey(schedule.encounter()) ? null
                            : "encounter \"" + schedule.encounter() + "\" is neither an encounter nor a boss")
                    | drop(biomes, biome -> first(missing(biome.roaming().stream().map(BiomeDefinition.Roaming::boss).toList(), bosses, "boss"),
                            missing(biome.structures(), blueprints, "structure")));
        } while (changed);

        var twice = new LinkedHashMap<String, String>();
        encounters.values().removeIf(encounter -> {
            var before = encounter.structure() == null ? null : twice.putIfAbsent(encounter.structure(), encounter.id());
            if (before != null) {
                problems.add(new Problem(source(encounter), "structure", "already has the encounter " + before));
                failed++;
            }
            return before != null;
        });
        var content = new Content(settings, messages, guide, items, Content.fixed(structures), Content.fixed(biomes), Content.fixed(lootTables), Content.fixed(lootProfiles),
                Content.fixed(skills), Content.fixed(models), Content.fixed(rewards), Content.fixed(arenas), Content.fixed(bosses), Content.fixed(encounters), Content.fixed(dungeons),
                Content.fixed(schedules), Content.fixed(packs), Content.byStructure(encounters));
        return new Result(content, List.copyOf(problems), files, failed);
    }

    // --- References ---

    private static String first(String... found) {
        for (var one : found) {
            if (one != null) {
                return one;
            }
        }
        return null;
    }

    private static List<String> one(String id) {
        return id == null ? List.of() : List.of(id);
    }

    private static String missing(java.util.Collection<String> ids, Map<String, ?> known, String kind) {
        return firstMissing(ids.stream().filter(id -> !known.containsKey(id)).toList(), kind);
    }

    private static String firstMissing(List<String> ids, String kind) {
        return ids.isEmpty() ? null : "the " + kind + " \"" + ids.getFirst() + "\" does not exist or has a mistake";
    }

    private static String reward(RewardTable table, Items items, Settings settings) {
        for (var entry : table.all()) {
            if (entry.type() == RewardTable.Type.ITEM && !items.knows(entry.item().item())) {
                return "the item \"" + entry.item().item() + "\" does not exist";
            }
            if (entry.type() == RewardTable.Type.COMMAND && !settings.commands().containsKey(entry.command())) {
                return "the command \"" + entry.command() + "\" is not in rewards.commands in config.yml";
            }
        }
        return null;
    }

    private static String boss(BossDefinition boss, Map<String, SkillDefinition> skills, Map<String, ModelDefinition> models, Map<String, RewardTable> rewards,
                               Map<String, ArenaDefinition> arenas, Map<String, ResourcePacks.Pack> packs, Map<String, BossDefinition> bosses) {
        var visual = boss.visual();
        var model = visual.model() == null ? null : models.get(visual.model());
        if (visual.mode() == VisualMode.RESOURCE_PACK_MODEL && model != null && !model.visibleWithoutPack()) {
            return invisible(visual.model());
        }
        var dressed = visual.withPack() == null ? null : models.get(visual.withPack());
        if (dressed != null && !dressed.visibleWithoutPack()) {
            return invisible(visual.withPack());
        }
        for (var phase : boss.phases()) {
            if (phase.trigger().type() == Phase.Trigger.Type.SKILL_COMPLETED && !skills.containsKey(phase.trigger().name())) {
                return "the skill \"" + phase.trigger().name() + "\" does not exist or has a mistake";
            }
            var summoned = phase.actions().stream().map(action -> action.boss()).filter(id -> id != null && !bosses.containsKey(id)).findFirst();
            if (summoned.isPresent()) {
                return "the boss \"" + summoned.get() + "\" does not exist or has a mistake";
            }
        }
        return first(missing(boss.allSkills(), skills, "skill"), missing(one(visual.model()), models, "model"), missing(one(visual.withPack()), models, "model"),
                missing(one(visual.pack()), packs, "resource pack"),
                missing(one(boss.rewards()), rewards, "reward table"), missing(one(boss.arena()), arenas, "arena"));
    }

    private static String invisible(String model) {
        return "the model \"" + model + "\" has no part with an item, so the boss would be invisible for players without the resource pack";
    }

    private String encounter(EncounterDefinition encounter, Map<String, BossDefinition> bosses, Map<String, ArenaDefinition> arenas, Items items) {
        var blueprint = encounter.structure() == null ? null : blueprints.get(encounter.structure());
        if (encounter.structure() != null && blueprint == null) {
            return "the structure \"" + encounter.structure() + "\" does not exist";
        }
        for (var stage : encounter.stages()) {
            if (stage.item() != null && !items.knows(stage.item().id())) {
                return "the item \"" + stage.item().id() + "\" does not exist";
            }
            if (stage.boss() != null && !bosses.containsKey(stage.boss())) {
                return "the boss \"" + stage.boss() + "\" does not exist or has a mistake";
            }
            var needsPlaces = stage.type() == Stage.Type.TOUCH || stage.type() == Stage.Type.SEQUENCE || stage.type() == Stage.Type.OPEN;
            if (needsPlaces && (blueprint == null || blueprint.markers(stage.marker()).isEmpty())) {
                return "a stage uses the places \"" + stage.marker() + "\", but " + (blueprint == null ? "there is no structure" : encounter.structure() + " only has "
                        + blueprint.markers().keySet().stream().sorted().toList());
            }
        }
        if (blueprint != null && !encounter.entry().isEmpty() && blueprint.markers(encounter.entry()).isEmpty()) {
            return "the entry uses the places \"" + encounter.entry() + "\", which the structure does not have";
        }
        return first(missing(one(encounter.boss()), bosses, "boss"), missing(one(encounter.arena()), arenas, "arena"));
    }

    private String source(Object definition) {
        return sources.getOrDefault(definition, "?");
    }

    /** Removes what has a wrong reference. @return whether anything was removed */
    private <T> boolean drop(Map<String, T> definitions, Function<T, String> check) {
        return definitions.values().removeIf(definition -> {
            var problem = check.apply(definition);
            if (problem != null) {
                problems.add(new Problem(source(definition), "", problem));
                failed++;
            }
            return problem != null;
        });
    }

    // --- Files ---

    private YamlConfiguration read(String name, List<Problem> found) {
        try {
            var yaml = new YamlConfiguration();
            yaml.loadFromString(Files.readString(folder.resolve(name), StandardCharsets.UTF_8));
            return yaml;
        } catch (IOException exception) {
            found.add(new Problem(name, "", "cannot be read: " + exception.getMessage()));
        } catch (InvalidConfigurationException exception) {
            found.add(new Problem(name, "", "is not valid YAML: " + String.valueOf(exception.getMessage()).lines().map(String::strip).filter(line -> !line.isEmpty())
                    .limit(4).collect(java.util.stream.Collectors.joining(" "))));
        }
        return null;
    }

    /** The file that comes with the plugin. */
    private static YamlConfiguration included(String name) {
        try {
            var yaml = new YamlConfiguration();
            yaml.loadFromString(new String(DefaultFiles.content(name), StandardCharsets.UTF_8));
            return yaml;
        } catch (IOException | InvalidConfigurationException exception) {
            throw new IllegalStateException(name + " in the plugin is damaged", exception);
        }
    }

    /** A file that has to be there. If it has a mistake, the one from the plugin is used instead. */
    private <T> T single(String name, Function<Node, T> reader) {
        files++;
        var found = new ArrayList<Problem>();
        if (Files.exists(folder.resolve(name))) {
            var yaml = read(name, found);
            if (yaml != null) {
                var result = reader.apply(new Node(yaml, name, "", found));
                if (found.isEmpty()) {
                    return result;
                }
            }
            problems.addAll(found);
            failed++;
        }
        return reader.apply(new Node(included(name), name, "", new ArrayList<>()));
    }

    private Messages messages() {
        var name = "messages.yml";
        files++;
        var found = new ArrayList<Problem>();
        var yaml = Files.exists(folder.resolve(name)) ? read(name, found) : new YamlConfiguration();
        var messages = Messages.read(yaml == null ? new YamlConfiguration() : yaml, included(name), found);
        if (!found.isEmpty()) {
            problems.addAll(found);
            failed++;
        }
        return messages;
    }

    private List<String> names(String below) {
        var start = folder.resolve(below);
        if (!Files.isDirectory(start)) {
            return List.of();
        }
        try (var walk = Files.walk(start, 4)) {
            return walk.filter(file -> file.getFileName().toString().endsWith(".yml") && Files.isRegularFile(file))
                    .map(file -> folder.relativize(file).toString().replace('\\', '/')).sorted().toList();
        } catch (IOException exception) {
            problems.add(new Problem(below, "", "cannot be read: " + exception.getMessage()));
            return List.of();
        }
    }

    /** A folder in which every file describes one thing. */
    private <T> Map<String, T> all(String below, Function<Node, T> reader, Function<T, String> id) {
        var result = new LinkedHashMap<String, T>();
        for (var name : names(below)) {
            files++;
            var found = new ArrayList<Problem>();
            var yaml = read(name, found);
            var definition = yaml == null ? null : reader.apply(new Node(yaml, name, "", found));
            if (found.isEmpty()) {
                add(result, id.apply(definition), definition, name);
            } else {
                problems.addAll(found);
                failed++;
            }
        }
        return result;
    }

    /** A folder in which every file describes several things. A mistake in one of them does not matter for the others. */
    private <T> Map<String, T> many(String below, String section, java.util.function.BiFunction<String, Node, T> reader) {
        var result = new LinkedHashMap<String, T>();
        for (var name : names(below)) {
            files++;
            var found = new ArrayList<Problem>();
            var yaml = read(name, found);
            if (yaml != null) {
                var top = new Node(yaml, name, "", found);
                var list = top.child(section);
                top.reportUnknown();
                for (var key : list.keys()) {
                    var own = new ArrayList<Problem>();
                    var definition = reader.apply(Node.full(key), new Node(yaml, name, "", own).child(section).child(key));
                    if (own.isEmpty()) {
                        add(result, Node.full(key), definition, name);
                    }
                    found.addAll(own);
                }
            }
            if (!found.isEmpty()) {
                problems.addAll(found);
                failed++;
            }
        }
        return result;
    }

    private <T> void add(Map<String, T> result, String id, T definition, String name) {
        var before = result.putIfAbsent(id, definition);
        if (before != null) {
            problems.add(new Problem(name, "", "has the same ID " + id + " as " + source(before)));
            failed++;
        } else {
            sources.put(definition, name);
        }
    }
}
