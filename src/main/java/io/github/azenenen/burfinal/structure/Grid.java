package io.github.azenenen.burfinal.structure;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.azenenen.burfinal.worldgen.WorldgenKeys;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import org.bukkit.NamespacedKey;
import org.bukkit.World;

/**
 * Knows in which chunks Minecraft begins its structures. It divides a world into cells, tries exactly one chunk in each of them, and which one follows from the
 * seed alone. To ask the server for the same would mean that it generates or loads chunks while everybody waits.
 */
public final class Grid {

    /** Reads a file of the datapack as the server has got it, with the settings of the owner. */
    public interface Files {
        JsonObject read(String path) throws IOException;
    }

    public record Start(int x, int z) {}

    /** One of the structures of a set. */
    record Choice(String structure, int weight, Set<String> biomes) {}

    /** @param apart chunks around the places of the other set in which nothing begins */
    record Rule(String name, int spacing, int separation, int salt, boolean used, List<Choice> choices, String other, int apart) {

        /** The only chunk of a cell in which something can begin. */
        Start start(long seed, int cellX, int cellZ) {
            var random = new Random(cellX * 341873128712L + cellZ * 132897987541L + seed + salt);
            int x = random.nextInt(spacing - separation);
            return new Start(cellX * spacing + x, cellZ * spacing + random.nextInt(spacing - separation));
        }
    }

    private final Map<String, Rule> rules = new LinkedHashMap<>();
    private final Map<NamespacedKey, List<Rule>> worlds = new HashMap<>();

    public Grid(Files files) throws IOException {
        for (var dimension : WorldgenKeys.WORLDS.entrySet()) {
            var sets = dimension.getKey().equals("overworld") ? List.of("overworld", "overworld_caves") : List.of(dimension.getKey());
            for (var set : sets) {
                var rule = read(files, set);
                rules.put(set, rule);
                worlds.computeIfAbsent(dimension.getValue(), key -> new ArrayList<>()).add(rule);
            }
        }
    }

    private static Rule read(Files files, String set) throws IOException {
        var json = files.read("worldgen/structure_set/" + set + ".json");
        var placement = json.getAsJsonObject("placement");
        var choices = new ArrayList<Choice>();
        for (var element : json.getAsJsonArray("structures")) {
            var entry = element.getAsJsonObject();
            var structure = entry.get("structure").getAsString();
            var biomes = new HashSet<String>();
            for (var value : files.read("tags/worldgen/biome/has_structure/" + structure.substring(structure.indexOf(':') + 1) + ".json").getAsJsonArray("values")) {
                biomes.add(id(value));
            }
            choices.add(new Choice(structure, entry.get("weight").getAsInt(), Set.copyOf(biomes)));
        }
        var zone = placement.getAsJsonObject("exclusion_zone");
        var other = zone == null ? null : zone.get("other_set").getAsString();
        return new Rule(set, placement.get("spacing").getAsInt(), placement.get("separation").getAsInt(), placement.get("salt").getAsInt(),
                !placement.has("frequency") || placement.get("frequency").getAsDouble() > 0, List.copyOf(choices),
                other == null ? null : other.substring(other.indexOf(':') + 1), zone == null ? 0 : zone.get("chunk_count").getAsInt());
    }

    /** An entry of a tag is a name, or an object if it does not have to exist. */
    private static String id(JsonElement value) {
        return value.isJsonObject() ? value.getAsJsonObject().get("id").getAsString() : value.getAsString();
    }

    Optional<Rule> rule(String set) {
        return Optional.ofNullable(rules.get(set)).filter(Rule::used);
    }

    /** Whether something can begin in this chunk. */
    boolean begins(Rule rule, long seed, Start start) {
        if (!rule.used() || !rule.start(seed, Math.floorDiv(start.x(), rule.spacing()), Math.floorDiv(start.z(), rule.spacing())).equals(start)) {
            return false;
        }
        var other = rule.other() == null ? null : rules.get(rule.other());
        return other == null || near(other, seed, start.x(), start.z(), rule.apart()).isEmpty();
    }

    private static List<Start> near(Rule rule, long seed, int x, int z, int reach) {
        var found = new ArrayList<Start>();
        for (int cellX = Math.floorDiv(x - reach, rule.spacing()); cellX <= Math.floorDiv(x + reach, rule.spacing()); cellX++) {
            for (int cellZ = Math.floorDiv(z - reach, rule.spacing()); cellZ <= Math.floorDiv(z + reach, rule.spacing()); cellZ++) {
                var start = rule.start(seed, cellX, cellZ);
                if (Math.max(Math.abs(start.x() - x), Math.abs(start.z() - z)) <= reach) {
                    found.add(start);
                }
            }
        }
        return found;
    }

    /** All chunks near this one in which something can begin. Empty in worlds that do not belong to BurFinal. */
    public List<Start> near(World world, int x, int z, int reach) {
        var found = new ArrayList<Start>();
        for (var rule : worlds.getOrDefault(world.getKey(), List.of())) {
            if (rule.used()) {
                found.addAll(near(rule, world.getSeed(), x, z, reach));
            }
        }
        return found;
    }

    /**
     * What begins in a chunk: Minecraft draws one structure after another until one fits to the biome. Whether it then really fits to the ground is only known once the
     * chunk exists, so the answer is right in almost all cases, but not in all.
     *
     * @return in the order in which Minecraft tries them, and only those that fit to the biome
     */
    static List<String> drawn(Rule rule, long seed, Start start, String biome) {
        var left = new ArrayList<>(rule.choices());
        var fits = new ArrayList<String>();
        var random = new Random(seed);
        long a = random.nextLong();
        long b = random.nextLong();
        random.setSeed(start.x() * a ^ start.z() * b ^ seed);
        int total = left.stream().mapToInt(Choice::weight).sum();
        while (!left.isEmpty()) {
            int number = left.size() == 1 && rule.choices().size() == 1 ? 0 : random.nextInt(total);
            int index = 0;
            for (number -= left.getFirst().weight(); number >= 0; number -= left.get(index).weight()) {
                index++;
            }
            var choice = left.remove(index);
            total -= choice.weight();
            if (choice.biomes().contains(biome)) {
                fits.add(choice.structure());
            }
        }
        return fits;
    }
}
