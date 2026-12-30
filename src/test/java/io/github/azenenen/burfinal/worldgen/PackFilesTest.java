package io.github.azenenen.burfinal.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.DataInputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import java.util.zip.GZIPInputStream;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Looks for mistakes in the embedded datapack that would keep a server from starting. */
class PackFilesTest {

    /** Where Minecraft 1.21.11 looks for files. A file in another folder is ignored without a message. */
    private static final Set<String> FOLDERS = Set.of("dimension", "structure", "tags/worldgen/biome", "worldgen/biome",
            "worldgen/configured_feature", "worldgen/noise_settings", "worldgen/placed_feature", "worldgen/structure",
            "worldgen/structure_set", "worldgen/template_pool");

    private static Path root;
    /** Every file as {@code folder:name}, for example {@code worldgen/biome:void_wastes}. */
    private static final Map<String, Path> FILES = new TreeMap<>();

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
                FILES.put(folder.get() + ":" + path.substring(folder.get().length() + 1, path.lastIndexOf('.')), file);
            }
        }
    }

    private static JsonObject json(String key) throws IOException {
        assertTrue(FILES.containsKey(key), key + " is missing");
        return JsonParser.parseString(Files.readString(FILES.get(key))).getAsJsonObject();
    }

    private static void assertExists(String folder, String id) {
        if (id.startsWith("burfinal:")) {
            assertTrue(FILES.containsKey(folder + ":" + id.substring("burfinal:".length())), folder + " " + id + " is missing");
        }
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

    @Test
    void everythingThatThePluginLooksForExists() {
        assertTrue(FILES.containsKey("dimension:" + WorldgenKeys.WORLD.value()));
        assertTrue(FILES.containsKey("worldgen/biome:" + WorldgenKeys.BIOME.value()));
        assertTrue(FILES.containsKey("worldgen/structure:" + WorldgenKeys.STRUCTURE.value()));
    }

    @Test
    void referencesLeadToFiles() throws IOException {
        var biome = json("worldgen/biome:void_wastes");
        assertEquals(11, biome.getAsJsonArray("features").size(), "one list for every generation step");
        var features = new HashSet<String>();
        biome.getAsJsonArray("features").forEach(step -> step.getAsJsonArray().forEach(feature -> {
            assertTrue(features.add(feature.getAsString()), feature + " is listed twice");
            assertExists("worldgen/placed_feature", feature.getAsString());
        }));
        assertTrue(features.contains("burfinal:void_spire"));
        assertExists("worldgen/configured_feature", json("worldgen/placed_feature:void_spire").get("feature").getAsString());

        var generator = json("dimension:poc").getAsJsonObject("generator");
        assertExists("worldgen/noise_settings", generator.get("settings").getAsString());
        var biomes = new HashSet<String>();
        generator.getAsJsonObject("biome_source").getAsJsonArray("biomes")
                .forEach(entry -> biomes.add(entry.getAsJsonObject().get("biome").getAsString()));
        assertTrue(biomes.contains("burfinal:void_wastes"));
        biomes.forEach(id -> assertExists("worldgen/biome", id));
        visit(json("worldgen/noise_settings:poc"), (name, value) -> {
            if (name.equals("biome_is")) {
                value.getAsJsonArray().forEach(id -> {
                    assertExists("worldgen/biome", id.getAsString());
                    assertTrue(biomes.contains(id.getAsString()), "The surface is for a biome that never generates: " + id);
                });
            }
        });

        json("worldgen/structure_set:rift_obelisk").getAsJsonArray("structures").forEach(entry ->
                assertExists("worldgen/structure", entry.getAsJsonObject().get("structure").getAsString()));
        var structure = json("worldgen/structure:rift_obelisk");
        assertExists("worldgen/template_pool", structure.get("start_pool").getAsString());
        assertTrue(structure.get("biomes").getAsString().startsWith("#"));
        assertExists("tags/worldgen/biome", structure.get("biomes").getAsString().substring(1));
        json("tags/worldgen/biome:has_structure/rift_obelisk").getAsJsonArray("values")
                .forEach(id -> assertExists("worldgen/biome", id.getAsString()));
        json("worldgen/template_pool:rift_obelisk").getAsJsonArray("elements").forEach(entry -> assertExists("structure",
                entry.getAsJsonObject().getAsJsonObject("element").get("location").getAsString()));
    }

    @Test
    void spiresHaveCracksOfTheSameSize() throws IOException {
        var config = json("worldgen/configured_feature:void_spire").getAsJsonObject("config");
        var rocks = config.getAsJsonArray("fossil_structures");
        var veins = config.getAsJsonArray("overlay_structures");
        assertFalse(rocks.isEmpty());
        assertEquals(rocks.size(), veins.size());
        for (int index = 0; index < rocks.size(); index++) {
            assertEquals(template(rocks.get(index).getAsString()).get("size"), template(veins.get(index).getAsString()).get("size"));
        }
    }

    @Test
    void structuresAreFarEnoughApart() throws IOException {
        var placement = json("worldgen/structure_set:rift_obelisk").getAsJsonObject("placement");
        assertTrue(placement.get("spacing").getAsInt() > placement.get("separation").getAsInt());
        assertTrue(placement.get("separation").getAsInt() >= 4);
    }

    @Test
    void blocksAndCreaturesExist() throws IOException {
        for (var entry : FILES.entrySet()) {
            if (entry.getKey().startsWith("structure:")) {
                continue;
            }
            visit(JsonParser.parseString(Files.readString(entry.getValue())), (name, value) -> {
                if (name.equals("Name")) {
                    assertBlock(value.getAsString());
                }
            });
        }
        var spawners = json("worldgen/biome:void_wastes").getAsJsonObject("spawners");
        spawners.entrySet().forEach(category -> category.getValue().getAsJsonArray().forEach(spawn -> {
            var id = spawn.getAsJsonObject().get("type").getAsString();
            assertNotNull(EntityType.fromName(id.replace("minecraft:", "")), id);
            assertTrue(spawn.getAsJsonObject().get("minCount").getAsInt() <= spawn.getAsJsonObject().get("maxCount").getAsInt(), id);
        }));
    }

    @Test
    void templatesCanBeRead() throws IOException {
        for (var key : FILES.keySet().stream().filter(name -> name.startsWith("structure:")).toList()) {
            var template = template("burfinal:" + key.substring("structure:".length()));
            assertEquals(4671, template.get("DataVersion"), "the data version of 1.21.11");
            var size = ((List<?>) template.get("size")).stream().map(Integer.class::cast).toList();
            var palette = (List<?>) template.get("palette");
            palette.forEach(state -> assertBlock((String) ((Map<?, ?>) state).get("Name")));
            var positions = new HashSet<Object>();
            for (var block : (List<?>) template.get("blocks")) {
                var values = (Map<?, ?>) block;
                assertTrue((int) values.get("state") < palette.size());
                var position = (List<?>) values.get("pos");
                for (int axis = 0; axis < 3; axis++) {
                    assertTrue((int) position.get(axis) >= 0 && (int) position.get(axis) < size.get(axis), key + " " + position);
                }
                assertTrue(positions.add(position), key + " has two blocks at " + position);
            }
            assertFalse(positions.isEmpty(), key);
            // A feature can only reach the chunks next to its own.
            assertTrue(size.get(0) <= 32 && size.get(2) <= 32, key);
        }
    }

    private static void assertBlock(String id) {
        var material = Material.matchMaterial(id);
        assertNotNull(material, id + " does not exist");
        assertTrue(material.name().equals(id.replace("minecraft:", "").toUpperCase(java.util.Locale.ROOT)), id);
    }

    private static Map<String, Object> template(String id) throws IOException {
        assertExists("structure", id);
        try (var input = new DataInputStream(new GZIPInputStream(
                Files.newInputStream(FILES.get("structure:" + id.substring("burfinal:".length())))))) {
            assertEquals(10, input.readByte());
            input.readUTF();
            @SuppressWarnings("unchecked")
            var root = (Map<String, Object>) read(input, 10);
            return root;
        }
    }

    /** Reads the NBT types that structure templates use. */
    private static Object read(DataInputStream input, int type) throws IOException {
        return switch (type) {
            case 3 -> input.readInt();
            case 8 -> input.readUTF();
            case 9 -> {
                var inner = input.readByte();
                var count = input.readInt();
                var list = new ArrayList<>(count);
                for (int index = 0; index < count; index++) {
                    list.add(read(input, inner));
                }
                yield list;
            }
            case 10 -> {
                var compound = new TreeMap<String, Object>();
                for (int inner = input.readByte(); inner != 0; inner = input.readByte()) {
                    var name = input.readUTF();
                    compound.put(name, read(input, inner));
                }
                yield compound;
            }
            default -> throw new IOException("Unexpected type " + type);
        };
    }

    /** Opens the finished JAR in the way that Paper does. */
    @Test
    void jarContainsEverything() throws Exception {
        var jar = Path.of(System.getProperty("burfinal.jar"));
        try (var files = java.nio.file.FileSystems.newFileSystem(URI.create("jar:" + jar.toUri()), Map.of())) {
            for (var name : List.of("paper-plugin.yml", "config.yml")) {
                assertTrue(Files.isRegularFile(files.getPath(name)), name);
            }
            assertFalse(Files.exists(files.getPath("plugin.yml")), "a Bukkit plugin could not add a datapack");
            var description = Files.readString(files.getPath("paper-plugin.yml"));
            assertFalse(description.contains("${"), description);
            for (var line : description.lines().filter(line -> line.startsWith("main:") || line.startsWith("bootstrapper:")).toList()) {
                var type = line.substring(line.indexOf(' ') + 1).replace('.', '/') + ".class";
                assertTrue(Files.isRegularFile(files.getPath(type)), type);
            }
            var packed = files.getPath(EmbeddedPack.FOLDER);
            assertEquals(contents(root), contents(packed));
        }
        // Without an entry for the folder itself, the plugin could not find it.
        try (var loader = new java.net.URLClassLoader(new java.net.URL[] {jar.toUri().toURL()}, null)) {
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
