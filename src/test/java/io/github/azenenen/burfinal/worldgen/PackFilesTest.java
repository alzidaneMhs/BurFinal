package io.github.azenenen.burfinal.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.azenenen.burfinal.config.DefaultFiles;
import io.github.azenenen.burfinal.sim.Nbt;
import io.github.azenenen.burfinal.structure.Blueprints;
import java.io.IOException;
import java.net.URI;
import java.net.URLClassLoader;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Looks for mistakes in the embedded datapack that would keep a server from starting. */
class PackFilesTest {

    /** Where Minecraft 1.21.11 looks for files. A file in another folder is ignored without a message. */
    private static final Set<String> FOLDERS = Set.of("dimension", "dimension_type", "loot_table", "structure", "tags/block", "tags/worldgen/biome", "worldgen/biome", "worldgen/configured_feature",
            "worldgen/density_function", "worldgen/noise", "worldgen/noise_settings", "worldgen/placed_feature", "worldgen/structure", "worldgen/structure_set", "worldgen/template_pool");

    private static Path root;
    /** Every file as {@code folder:name}, for example {@code worldgen/biome:void_wastes}. */
    private static final Map<String, Path> FILES = new TreeMap<>();
    private static final Map<String, JsonElement> JSON = new TreeMap<>();
    private final List<String> mistakes = new ArrayList<>();

    @BeforeAll
    static void findFiles() throws Exception {
        root = Path.of(EmbeddedPack.class.getResource(EmbeddedPack.FOLDER).toURI());
        var data = root.resolve("data/burfinal");
        try (var files = Files.walk(data)) {
            for (var file : files.filter(Files::isRegularFile).toList()) {
                var path = data.relativize(file).toString().replace('\\', '/');
                var folder = FOLDERS.stream().filter(known -> path.startsWith(known + "/")).findFirst();
                assertTrue(folder.isPresent(), "Minecraft does not read " + path);
                assertTrue(path.matches("[a-z0-9/._-]+"), "Not a valid name: " + path);
                assertTrue(path.endsWith(folder.get().equals("structure") ? ".nbt" : ".json"), path);
                var key = folder.get() + ":" + path.substring(folder.get().length() + 1, path.lastIndexOf('.'));
                FILES.put(key, file);
                if (path.endsWith(".json")) {
                    JSON.put(key, JsonParser.parseString(Files.readString(file)));
                }
            }
        }
    }

    private static List<String> names(String folder) {
        return FILES.keySet().stream().filter(key -> key.startsWith(folder + ":")).map(key -> key.substring(folder.length() + 1)).toList();
    }

    private static JsonObject json(String folder, String name) {
        assertTrue(JSON.containsKey(folder + ":" + name), folder + " " + name + " is missing");
        return JSON.get(folder + ":" + name).getAsJsonObject();
    }

    private void exists(String from, String folder, String id) {
        if (id.startsWith("burfinal:") && !FILES.containsKey(folder + ":" + id.substring("burfinal:".length()))) {
            mistakes.add(from + " needs " + folder + " " + id + ", which is missing");
        }
    }

    private void block(String from, String id) {
        var material = Material.matchMaterial(id);
        if (material == null || !material.name().equals(id.replace("minecraft:", "").toUpperCase(Locale.ROOT))) {
            mistakes.add(from + " needs the block " + id + ", which does not exist");
        }
    }

    private void noMistakes() {
        assertEquals("", String.join("\n", mistakes));
    }

    /** Calls the visitor for every named value, however deep it is. */
    private static void visit(JsonElement element, BiConsumer<String, JsonElement> visitor) {
        if (element instanceof JsonObject object) {
            object.entrySet().forEach(entry -> {
                visitor.accept(entry.getKey(), entry.getValue());
                visit(entry.getValue(), visitor);
            });
        } else if (element instanceof JsonArray array) {
            array.forEach(inner -> visit(inner, visitor));
        }
    }

    @Test
    void packHasTheFormatOfTheSupportedVersion() throws IOException {
        var pack = JsonParser.parseString(Files.readString(root.resolve("pack.mcmeta"))).getAsJsonObject().getAsJsonObject("pack");
        // Minecraft 1.21.11 has data pack format 94.1.
        assertEquals("[94,1]", pack.get("min_format").toString());
        assertEquals("[94,1]", pack.get("max_format").toString());
    }

    /** What the specification asks for. */
    @Test
    void thereIsAsMuchAsPlanned() throws IOException {
        for (var name : WorldgenKeys.SIGNATURE) {
            exists("the plugin", "worldgen/biome", "burfinal:" + name);
        }
        assertEquals(10, WorldgenKeys.SIGNATURE.size());
        assertEquals(65, WorldgenKeys.biomes().size());
        WorldgenKeys.biomes().forEach(biome -> exists("the plugin", "worldgen/biome", biome.asString()));
        assertEquals(152, Blueprints.load().size());
        Blueprints.load().keySet().forEach(id -> exists("the plugin", "worldgen/structure", id));
        noMistakes();
    }

    /** Worlds of earlier versions refer to these. Without them such a world could not be opened any more. */
    @Test
    void nothingOfTheFirstVersionHasDisappeared() {
        exists("the first version", "worldgen/noise_settings", "burfinal:poc");
        exists("the first version", "worldgen/biome", "burfinal:void_wastes");
        exists("the first version", "worldgen/structure", "burfinal:rift_obelisk");
        noMistakes();
    }

    @Test
    void biomesLeadToFeaturesAndCreatures() {
        for (var name : names("worldgen/biome")) {
            var biome = json("worldgen/biome", name);
            assertTrue(biome.getAsJsonArray("features").size() <= 11, name);
            var features = new HashSet<String>();
            biome.getAsJsonArray("features").forEach(step -> step.getAsJsonArray().forEach(feature -> {
                if (!features.add(feature.getAsString())) {
                    mistakes.add(name + " lists " + feature + " twice");
                }
                exists(name, "worldgen/placed_feature", feature.getAsString());
            }));
            biome.getAsJsonObject("spawners").entrySet().forEach(category -> category.getValue().getAsJsonArray().forEach(spawn -> {
                var id = spawn.getAsJsonObject().get("type").getAsString();
                if (EntityType.fromName(id.replace("minecraft:", "")) == null) {
                    mistakes.add(name + " spawns " + id + ", which does not exist");
                }
                if (spawn.getAsJsonObject().get("minCount").getAsInt() > spawn.getAsJsonObject().get("maxCount").getAsInt()) {
                    mistakes.add(name + " spawns too few " + id);
                }
            }));
        }
        for (var name : names("worldgen/placed_feature")) {
            if (json("worldgen/placed_feature", name).get("feature").isJsonPrimitive()) {
                exists(name, "worldgen/configured_feature", json("worldgen/placed_feature", name).get("feature").getAsString());
            }
        }
        noMistakes();
    }

    @Test
    void worldsLeadToTerrainAndBiomes() {
        for (var name : WorldgenKeys.DIMENSIONS) {
            var dimension = json("dimension", name);
            exists(name, "dimension_type", dimension.get("type").getAsString());
            var generator = dimension.getAsJsonObject("generator");
            exists(name, "worldgen/noise_settings", generator.get("settings").getAsString());
            var biomes = new HashSet<String>();
            generator.getAsJsonObject("biome_source").getAsJsonArray("biomes").forEach(entry -> biomes.add(entry.getAsJsonObject().get("biome").getAsString()));
            biomes.forEach(id -> exists(name, "worldgen/biome", id));
            visit(json("worldgen/noise_settings", name), (key, value) -> {
                if (key.equals("biome_is")) {
                    value.getAsJsonArray().forEach(id -> {
                        if (!biomes.contains(id.getAsString())) {
                            mistakes.add(name + " has a surface for " + id + ", which never generates there");
                        }
                    });
                }
            });
        }
        noMistakes();
    }

    /** Every text in a formula that names something of ours. */
    @Test
    void formulasLeadToFormulas() {
        for (var folder : List.of("worldgen/density_function", "worldgen/noise_settings")) {
            for (var name : names(folder)) {
                visit(JSON.get(folder + ":" + name), (key, value) -> {
                    if (value.isJsonPrimitive() && value.getAsString().startsWith("burfinal:") && !Set.of("biome", "type").contains(key)) {
                        exists(folder + " " + name, key.equals("noise") ? "worldgen/noise" : "worldgen/density_function", value.getAsString());
                    }
                });
            }
        }
        noMistakes();
    }

    @Test
    void structuresLeadToTemplates() {
        var placed = new HashSet<String>();
        for (var name : names("worldgen/structure_set")) {
            var set = json("worldgen/structure_set", name);
            set.getAsJsonArray("structures").forEach(entry -> {
                var id = entry.getAsJsonObject().get("structure").getAsString();
                exists(name, "worldgen/structure", id);
                if (!placed.add(id)) {
                    mistakes.add(id + " is in two sets");
                }
            });
            var placement = set.getAsJsonObject("placement");
            assertTrue(placement.get("spacing").getAsInt() > placement.get("separation").getAsInt(), name);
        }
        for (var name : names("worldgen/structure")) {
            if (!placed.contains("burfinal:" + name)) {
                mistakes.add(name + " is in no set, so it never generates");
            }
            var structure = json("worldgen/structure", name);
            exists(name, "worldgen/template_pool", structure.get("start_pool").getAsString());
            if (structure.get("size").getAsInt() < 1) {
                mistakes.add(name + " has the size 0. Minecraft accepts that and then never places anything");
            }
            var biomes = structure.get("biomes").getAsString();
            assertTrue(biomes.startsWith("#"), name);
            exists(name, "tags/worldgen/biome", biomes.substring(1));
        }
        for (var name : names("tags/worldgen/biome")) {
            var values = json("tags/worldgen/biome", name).getAsJsonArray("values");
            assertFalse(values.isEmpty(), name);
            values.forEach(id -> exists(name, "worldgen/biome", id.getAsString()));
        }
        for (var name : names("worldgen/template_pool")) {
            json("worldgen/template_pool", name).getAsJsonArray("elements").forEach(entry -> exists(name, "structure",
                    entry.getAsJsonObject().getAsJsonObject("element").get("location").getAsString()));
        }
        noMistakes();
    }

    @Test
    void blocksExist() {
        JSON.forEach((key, json) -> visit(json, (name, value) -> {
            if (name.equals("Name")) {
                block(key, value.getAsString());
            }
        }));
        noMistakes();
    }

    @Test
    void templatesCanBeRead() throws IOException {
        var tables = new HashSet<String>();
        for (var name : names("structure")) {
            Map<?, ?> template;
            try (var input = Files.newInputStream(FILES.get("structure:" + name))) {
                template = (Map<?, ?>) Nbt.read(input);
            }
            assertEquals(4671, template.get("DataVersion"), "the data version of 1.21.11");
            var size = (List<?>) template.get("size");
            var palette = (List<?>) template.get("palette");
            palette.forEach(state -> block(name, (String) ((Map<?, ?>) state).get("Name")));
            var positions = new HashSet<Object>();
            for (var one : (List<?>) template.get("blocks")) {
                var values = (Map<?, ?>) one;
                assertTrue((int) values.get("state") < palette.size());
                var position = (List<?>) values.get("pos");
                for (int axis = 0; axis < 3; axis++) {
                    assertTrue((int) position.get(axis) >= 0 && (int) position.get(axis) < (int) size.get(axis), name + " " + position);
                }
                assertTrue(positions.add(position), name + " has two blocks at " + position);
                if (values.get("nbt") instanceof Map<?, ?> nbt && nbt.get("LootTable") instanceof String table && tables.add(table)) {
                    exists(name, "loot_table", table);
                }
            }
            assertEquals(name.equals("landmark/nothing"), positions.isEmpty(), name);
            // The largest template that Minecraft places, and one that a feature may reach.
            var most = name.startsWith("void_spire/") || name.startsWith("landmark/") ? 32 : 128;
            assertTrue((int) size.get(0) <= most && (int) size.get(2) <= most, name + " " + size);
        }
        noMistakes();
    }

    /** Opens the finished JAR in the way that Paper does. */
    @Test
    void jarContainsEverything() throws Exception {
        var jar = Path.of(System.getProperty("burfinal.jar"));
        try (var files = FileSystems.newFileSystem(URI.create("jar:" + jar.toUri()), Map.of())) {
            for (var name : DefaultFiles.names()) {
                assertTrue(Files.isRegularFile(files.getPath("content/" + name)), name);
            }
            assertTrue(DefaultFiles.names().containsAll(List.of("config.yml", "messages.yml", "items.yml", "worldgen/profiles.yml", "resourcepacks/packs.yml")));
            assertTrue(Files.isRegularFile(files.getPath("structure-index.json")));
            assertFalse(Files.exists(files.getPath("plugin.yml")), "a Bukkit plugin could not add a datapack");
            var description = Files.readString(files.getPath("paper-plugin.yml"));
            assertFalse(description.contains("${"), description);
            for (var line : description.lines().filter(line -> line.startsWith("main:") || line.startsWith("bootstrapper:")).toList()) {
                var type = line.substring(line.indexOf(' ') + 1).replace('.', '/') + ".class";
                assertTrue(Files.isRegularFile(files.getPath(type)), type);
            }
            // Nothing of the other plugins may be in it, or there would be two copies of their classes on the server.
            for (var other : List.of("burcore", "burpath", "burenchant", "akashic")) {
                assertFalse(Files.exists(files.getPath("io/github/azenenen/" + other)), other);
            }
            assertEquals(contents(root), contents(files.getPath(EmbeddedPack.FOLDER)));
        }
        // Without an entry for the folder itself, the plugin could not find it.
        try (var loader = new URLClassLoader(new java.net.URL[] {jar.toUri().toURL()}, null)) {
            var folder = loader.getResource(EmbeddedPack.FOLDER.substring(1));
            assertNotNull(folder, "the JAR has no entry for the folder");
            assertEquals("jar", folder.toURI().getScheme());
        }
    }

    private static Map<String, Integer> contents(Path folder) throws IOException {
        try (var files = Files.walk(folder)) {
            return files.filter(Files::isRegularFile).collect(Collectors.toMap(
                    file -> folder.relativize(file).toString().replace('\\', '/'), file -> {
                        try {
                            return java.util.Arrays.hashCode(Files.readAllBytes(file));
                        } catch (IOException exception) {
                            throw new java.io.UncheckedIOException(exception);
                        }
                    }));
        }
    }
}
