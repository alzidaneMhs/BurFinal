package io.github.azenenen.burfinal.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import javax.imageio.ImageIO;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** The resource pack with the models of the bosses. Whether it looks right can only be seen in a client. */
class ResourcePackTest {

    private static final Path PACK = Path.of("resourcepack");
    private static final Path CONTENT = Path.of("src/main/resources/content");

    private final Set<String> read = new HashSet<>();
    private final Map<String, BufferedImage> images = new HashMap<>();

    private JsonObject json(String file) throws IOException {
        assertTrue(Files.isRegularFile(PACK.resolve(file)), file + " is missing");
        read.add(file);
        return JsonParser.parseString(Files.readString(PACK.resolve(file))).getAsJsonObject();
    }

    private static String file(String id, String folder, String ending) {
        var parts = id.split(":");
        return "assets/" + parts[0] + "/" + folder + "/" + parts[1] + ending;
    }

    private static List<YamlConfiguration> yaml(String folder) throws IOException {
        try (var files = Files.walk(CONTENT.resolve(folder))) {
            return files.filter(Files::isRegularFile).map(file -> YamlConfiguration.loadConfiguration(file.toFile())).toList();
        }
    }

    @Test
    void itIsForTheSupportedVersion() throws IOException {
        var pack = json("pack.mcmeta").getAsJsonObject("pack");
        // Minecraft 1.21.11 has resource pack format 75.
        assertEquals(75, pack.get("min_format").getAsInt());
        assertEquals(75, pack.get("max_format").getAsInt());
    }

    /** The file with the version is how the plugin finds the models in a pack that was put together from several. */
    @Test
    void theVersionIsTheOneThatModelsAskFor() throws IOException {
        var needed = yaml("models").stream().mapToInt(model -> model.getInt("resource-pack.least-version")).max().orElseThrow();
        try (var files = Files.list(PACK.resolve("assets/burfinal/items"))) {
            assertEquals(List.of("pack_version_" + needed + ".json"), files.map(file -> file.getFileName().toString()).filter(name -> name.startsWith("pack_version")).toList());
        }
        assertEquals(needed, YamlConfiguration.loadConfiguration(CONTENT.resolve("resourcepacks/packs.yml").toFile()).getInt("burfinal:visuals.version"));
    }

    @Test
    void everyModelThatBossesUseIsComplete() throws IOException {
        var used = new TreeSet<String>();
        for (var model : yaml("models")) {
            for (var part : model.getMapList("parts")) {
                if (part.get("item-model") instanceof String id) {
                    used.add(id);
                }
            }
        }
        assertTrue(used.size() > 600, used.size() + " parts");
        for (var id : used) {
            var item = json(file(id, "items", ".json")).getAsJsonObject("model");
            assertEquals("minecraft:model", item.get("type").getAsString());
            var model = json(file(item.get("model").getAsString(), "models", ".json"));
            var textures = model.getAsJsonObject("textures");
            for (var texture : textures.entrySet()) {
                check(texture.getValue().getAsString());
            }
            assertTrue(!model.getAsJsonArray("elements").isEmpty(), id);
            for (var entry : model.getAsJsonArray("elements")) {
                check(id, entry.getAsJsonObject(), textures);
            }
        }
        // Whatever is left over would only make the download larger.
        try (var files = Files.walk(PACK.resolve("assets"))) {
            var unused = files.filter(Files::isRegularFile).map(file -> PACK.relativize(file).toString().replace('\\', '/')).filter(file -> !read.contains(file)
                    && !file.contains("/pack_version_")).toList();
            assertEquals(List.of(), unused);
        }
    }

    private void check(String texture) throws IOException {
        var file = file(texture, "textures", ".png");
        if (images.containsKey(file)) {
            return;
        }
        var image = ImageIO.read(PACK.resolve(file).toFile());
        images.put(file, image);
        read.add(file);
        var moving = Files.exists(PACK.resolve(file + ".mcmeta"));
        if (moving) {
            read.add(file + ".mcmeta");
        }
        assertEquals(moving, image.getHeight() != image.getWidth(), "only moving textures are taller");
        assertEquals(0, image.getHeight() % image.getWidth(), texture);
        // Anything else would be scaled, and larger ones do not fit together with those of other packs.
        assertTrue(Integer.bitCount(image.getWidth()) == 1 && image.getWidth() >= 16 && image.getWidth() <= 512, texture + " " + image.getWidth());
    }

    private static double number(JsonArray array, int index) {
        return array.get(index).getAsDouble();
    }

    private static void check(String id, JsonObject element, JsonObject textures) {
        for (int axis = 0; axis < 3; axis++) {
            var from = number(element.getAsJsonArray("from"), axis);
            var to = number(element.getAsJsonArray("to"), axis);
            assertTrue(from <= to && from >= -16 && to <= 32, id + " " + element);
        }
        var known = Set.of("from", "to", "faces", "rotation", "shade", "light_emission");
        assertTrue(known.containsAll(element.keySet()), id + " " + element);
        if (element.has("light_emission")) {
            var light = element.get("light_emission").getAsInt();
            assertTrue(light >= 0 && light <= 15, id);
        }
        if (element.has("rotation")) {
            var rotation = element.getAsJsonObject("rotation");
            // Either one axis and an angle, or all three.
            assertTrue(Set.of("axis", "angle", "origin").equals(rotation.keySet()) || Set.of("x", "y", "z", "origin").equals(rotation.keySet()), id + " " + rotation);
        }
        assertTrue(!element.getAsJsonObject("faces").isEmpty(), id);
        for (var face : element.getAsJsonObject("faces").entrySet()) {
            assertTrue(Set.of("north", "south", "east", "west", "up", "down").contains(face.getKey()), id);
            assertTrue(textures.has(face.getValue().getAsJsonObject().get("texture").getAsString().substring(1)), id + " " + face);
            face.getValue().getAsJsonObject().getAsJsonArray("uv").forEach(value -> assertTrue(value.getAsDouble() >= 0 && value.getAsDouble() <= 16, id));
        }
    }

    /** A wrong name would leave out a part of the boss without any message. */
    @Test
    void partsOnlyNamePhasesThatTheirBossHas() throws IOException {
        var models = new HashMap<String, YamlConfiguration>();
        yaml("models").forEach(model -> models.put(model.getString("id"), model));
        var bosses = 0;
        for (var boss : yaml("bosses")) {
            var phases = new HashSet<String>();
            for (var phase : boss.getMapList("phases")) {
                phases.add(String.valueOf(phase.containsKey("state") ? phase.get("state") : phase.get("id")));
            }
            for (var key : List.of("visual.model", "visual.with-pack")) {
                var id = boss.getString(key);
                if (id == null) {
                    continue;
                }
                bosses++;
                for (var part : models.remove(id).getMapList("parts")) {
                    if (part.get("states") instanceof List<?> states) {
                        assertTrue(phases.containsAll(states), id + " " + part.get("id") + " " + states + " " + phases);
                    }
                }
            }
        }
        assertEquals(73, bosses);
        assertEquals(Set.of(), models.keySet(), "no boss uses them");
    }

    /** All but those whose body has always been made of blocks. */
    @Test
    void everyBossHasALookOfItsOwn() throws IOException {
        var without = new TreeSet<String>();
        for (var boss : yaml("bosses")) {
            if (boss.getString("visual.with-pack") == null) {
                assertEquals("RESOURCE_PACK_MODEL", boss.getString("visual.mode"), boss.getString("id"));
                without.add(boss.getString("id").substring("burfinal:".length()));
            }
        }
        assertEquals(new TreeSet<>(List.of("ancient_treant", "crystalheart_sovereign", "heart_of_the_end", "hoard_dragon", "prism_golem", "relic_guardian", "shackled_star")), without);
    }
}
