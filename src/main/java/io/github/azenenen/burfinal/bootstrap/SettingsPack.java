package io.github.azenenen.burfinal.bootstrap;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import io.github.azenenen.burfinal.structure.Tier;
import io.github.azenenen.burfinal.worldgen.EmbeddedPack;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Turns the settings of the server owner into a second, small datapack that lies above the embedded one. It only contains the
 * files that differ, so with the settings that come with the plugin there is no second datapack at all.
 */
final class SettingsPack {

    private static final String DATA = "data/burfinal/";

    private SettingsPack() {}

    /** The files of the datapack, by their path. Empty if nothing was changed. */
    static Map<String, String> files(BootstrapSettings settings, Map<String, Tier> structures) throws IOException {
        var files = new TreeMap<String, String>();
        profile(files, "relief", settings.relief());
        profile(files, "islands", settings.islands());
        for (var entry : settings.dimensions().entrySet()) {
            var name = entry.getKey();
            var dimension = entry.getValue();
            if (dimension.regionSize() != 1) {
                for (var climate : new String[] {"region_t", "region_c"}) {
                    change(files, "worldgen/density_function/" + name + "/" + climate + ".json", function -> function.getAsJsonObject("argument")
                            .addProperty("xz_scale", Math.round(10_000 / dimension.regionSize()) / 10_000.0));
                }
            }
            if (!dimension.disabledBiomes().isEmpty()) {
                change(files, "dimension/" + name + ".json", file -> {
                    var source = file.getAsJsonObject("generator").getAsJsonObject("biome_source");
                    var left = new JsonArray();
                    source.getAsJsonArray("biomes").forEach(biome -> {
                        if (!dimension.disabledBiomes().contains(biome.getAsJsonObject().get("biome").getAsString())) {
                            left.add(biome);
                        }
                    });
                    // A world without any biome could not be generated.
                    if (!left.isEmpty()) {
                        source.add("biomes", left);
                    }
                });
            }
        }
        for (var set : new String[] {"overworld", "overworld_caves", "nether", "end"}) {
            change(files, "worldgen/structure_set/" + set + ".json", file -> set(file, set, settings, structures));
        }
        for (var structure : structures.keySet()) {
            var placement = settings.structures().get(structure);
            if (placement != null && !placement.biomes().isEmpty()) {
                var name = structure.substring(structure.indexOf(':') + 1);
                change(files, "tags/worldgen/biome/has_structure/" + name + ".json", file -> biomes(file, placement));
            }
        }
        if (!files.isEmpty()) {
            files.put("pack.mcmeta", embedded("pack.mcmeta").toString());
        }
        return files;
    }

    private interface Change {
        void apply(JsonObject file);
    }

    private static void profile(Map<String, String> files, String name, double value) {
        if (value != 1) {
            files.put(DATA + "worldgen/density_function/profile/" + name + ".json", new JsonPrimitive(value).toString());
        }
    }

    private static void change(Map<String, String> files, String name, Change change) throws IOException {
        var original = embedded(DATA + name).getAsJsonObject();
        var changed = original.deepCopy();
        change.apply(changed);
        if (!changed.equals(original)) {
            files.put(DATA + name, new GsonBuilder().disableHtmlEscaping().create().toJson(changed));
        }
    }

    private static JsonElement embedded(String name) throws IOException {
        try (var stream = SettingsPack.class.getResourceAsStream(EmbeddedPack.FOLDER + "/" + name)) {
            if (stream == null) {
                throw new IOException(name + " is missing in the embedded datapack");
            }
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
        }
    }

    private static void set(JsonObject file, String name, BootstrapSettings settings, Map<String, Tier> structures) {
        var dimension = settings.dimensions().get(name.replace("_caves", ""));
        var placement = file.getAsJsonObject("placement");
        if (dimension != null && dimension.sets().containsKey(name)) {
            var space = dimension.sets().get(name);
            number(placement, "spacing", space[0]);
            number(placement, "separation", space[1]);
        }
        var all = file.getAsJsonArray("structures");
        var left = new JsonArray();
        for (var element : all) {
            var entry = element.getAsJsonObject().deepCopy();
            var id = entry.get("structure").getAsString();
            var chosen = settings.structures().get(id);
            if (chosen != null) {
                var weight = chosen.weight() < 0 ? entry.get("weight").getAsInt() : chosen.weight();
                var factor = dimension == null ? 1 : dimension.rarity().getOrDefault(structures.getOrDefault(id, chosen.tier()), 1.0);
                weight = (int) Math.min(1_000_000, Math.round(weight * factor));
                if (!chosen.enabled() || weight == 0) {
                    continue;
                }
                number(entry, "weight", weight);
            }
            left.add(entry);
        }
        if (left.isEmpty()) {
            // Minecraft does not accept an empty list, so one is left and never placed.
            left.add(all.get(0));
            placement.addProperty("frequency", 0.0);
        }
        file.add("structures", left);
    }

    /** Numbers are compared by their type as well, so an equal one stays as it is. */
    private static void number(JsonObject object, String name, int value) {
        if (object.get(name).getAsInt() != value) {
            object.addProperty(name, value);
        }
    }

    private static void biomes(JsonObject file, BootstrapSettings.Placement placement) {
        var known = new HashSet<String>();
        file.getAsJsonArray("values").forEach(value -> known.add(value.getAsString()));
        if (known.equals(Set.copyOf(placement.biomes()))) {
            return;
        }
        var values = new JsonArray();
        for (var biome : placement.biomes()) {
            // A biome that does not exist must not keep the server from starting.
            var entry = new JsonObject();
            entry.addProperty("id", biome);
            entry.addProperty("required", false);
            values.add(entry);
        }
        file.addProperty("replace", true);
        file.add("values", values);
    }

    /** Replaces the folder by one with exactly these files. */
    static void write(Path folder, Map<String, String> files) throws IOException {
        if (Files.exists(folder)) {
            try (var old = Files.walk(folder)) {
                for (var path : old.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(path);
                }
            }
        }
        for (var file : files.entrySet()) {
            var target = folder.resolve(file.getKey());
            Files.createDirectories(target.getParent());
            Files.writeString(target, file.getValue());
        }
    }
}
