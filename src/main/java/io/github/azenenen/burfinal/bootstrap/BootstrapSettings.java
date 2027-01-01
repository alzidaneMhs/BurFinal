package io.github.azenenen.burfinal.bootstrap;

import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.config.Problem;
import io.github.azenenen.burfinal.structure.Tier;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * The settings that are needed before the server has loaded its worlds. No part of the server exists at that moment.
 *
 * @param worldgen   whether the embedded datapack is loaded
 * @param relief     how much of the height differences is left, 1 is the most extreme
 * @param islands    how much of the floating islands is left
 * @param dimensions by {@code overworld}, {@code nether} and {@code end}
 * @param structures by ID, only those that have a file
 */
public record BootstrapSettings(boolean worldgen, String profile, double relief, double islands, Map<String, Dimension> dimensions,
                                Map<String, Placement> structures) {

    /** @param sets spacing and separation of the structure sets, by their name in the datapack */
    public record Dimension(double regionSize, Set<String> disabledBiomes, Map<String, int[]> sets, Map<Tier, Double> rarity) {}

    public record Placement(boolean enabled, int weight, List<String> biomes, Tier tier) {}

    private static final Map<String, List<String>> SETS = Map.of("overworld", List.of("overworld", "overworld_caves"),
            "nether", List.of("nether"), "end", List.of("end"));

    /** Reads everything as well as possible. Wrong values are replaced by the default and reported. */
    public static BootstrapSettings load(Path folder, List<Problem> problems) {
        var config = read(folder, "config.yml", problems);
        var worldgen = true;
        var profile = "EXTREME";
        if (config != null) {
            var section = config.child("worldgen");
            worldgen = section.flag("enabled", true);
            profile = section.text("profile", profile);
        }
        double relief = 1;
        double islands = 1;
        var profiles = read(folder, "worldgen/profiles.yml", problems);
        if (profiles != null) {
            var all = profiles.child("profiles");
            if (all.keys().contains(profile)) {
                var chosen = all.child(profile);
                relief = chosen.number("relief", 1, 0.3, 1.2);
                islands = chosen.number("islands", 1, 0, 1.2);
                chosen.text("description", "");
                chosen.reportUnknown();
            } else {
                problems.add(new Problem("config.yml", "worldgen.profile", "\"" + profile + "\" is not in worldgen/profiles.yml, which has " + all.keys()));
            }
        }
        var dimensions = new HashMap<String, Dimension>();
        SETS.forEach((name, sets) -> {
            var file = read(folder, "worldgen/dimensions/" + name + ".yml", problems);
            if (file != null) {
                dimensions.put(name, dimension(file, sets));
            }
        });
        return new BootstrapSettings(worldgen, profile, relief, islands, Map.copyOf(dimensions), structures(folder, problems));
    }

    private static Dimension dimension(Node file, List<String> sets) {
        file.text("dimension", "");
        var size = file.number("region-size", 1, 0.4, 4);
        var disabled = Set.copyOf(file.ids("disabled-biomes"));
        var spaces = new HashMap<String, int[]>();
        var section = file.child("structures");
        for (var set : sets) {
            if (section.keys().contains(set)) {
                var values = section.child(set);
                var spacing = values.whole("spacing", 0, 6, 200);
                var separation = values.whole("separation", 0, 3, 199);
                values.reportUnknown();
                if (separation >= spacing) {
                    values.problem("separation", "must be smaller than spacing");
                } else {
                    spaces.put(set, new int[] {spacing, separation});
                }
            }
        }
        section.reportUnknown();
        var rarity = new EnumMap<Tier, Double>(Tier.class);
        var factors = file.child("rarity-multipliers");
        for (var tier : Tier.values()) {
            rarity.put(tier, factors.number(tier.name(), 1, 0, 100));
        }
        factors.reportUnknown();
        file.reportUnknown();
        return new Dimension(size, disabled, Map.copyOf(spaces), rarity);
    }

    private static Map<String, Placement> structures(Path folder, List<Problem> problems) {
        var result = new HashMap<String, Placement>();
        var root = folder.resolve("structures");
        if (!Files.isDirectory(root)) {
            return result;
        }
        var seen = new HashSet<String>();
        try (var files = Files.walk(root)) {
            for (var file : files.filter(path -> path.toString().endsWith(".yml")).sorted().toList()) {
                var node = read(folder, folder.relativize(file).toString().replace('\\', '/'), problems);
                if (node == null) {
                    continue;
                }
                var id = node.requiredId("id");
                var placement = node.child("placement");
                var biomes = placement.ids("biomes");
                if (seen.add(id)) {
                    result.put(id, new Placement(placement.flag("enabled", true), placement.whole("weight", -1, 0, 100_000), biomes,
                            node.option("rarity", Tier.class, Tier.COMMON)));
                }
            }
        } catch (IOException exception) {
            problems.add(new Problem("structures", "", "could not be read: " + exception.getMessage()));
        }
        return result;
    }

    private static Node read(Path folder, String name, List<Problem> problems) {
        var file = folder.resolve(name);
        if (Files.notExists(file)) {
            return null;
        }
        var configuration = new YamlConfiguration();
        try {
            configuration.loadFromString(Files.readString(file));
        } catch (IOException | InvalidConfigurationException exception) {
            problems.add(new Problem(name, "", "cannot be read: " + exception.getMessage()));
            return null;
        }
        return new Node(configuration, name, "", problems);
    }
}
