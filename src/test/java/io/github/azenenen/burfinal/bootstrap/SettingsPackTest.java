package io.github.azenenen.burfinal.bootstrap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.azenenen.burfinal.config.DefaultFiles;
import io.github.azenenen.burfinal.config.Problem;
import io.github.azenenen.burfinal.structure.Blueprints;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** What the owner of a server can change about the world generation. No server exists here, just like when the plugin is bootstrapped. */
class SettingsPackTest {

    @TempDir
    Path folder;
    private final List<Problem> problems = new ArrayList<>();

    @BeforeEach
    void write() throws IOException {
        DefaultFiles.install(folder);
    }

    private void replace(String file, String old, String text) throws IOException {
        var path = folder.resolve(file);
        var before = Files.readString(path);
        assertTrue(before.contains(old), old + " is not in " + file);
        Files.writeString(path, before.replace(old, text));
    }

    private Map<String, String> files() throws IOException {
        problems.clear();
        return SettingsPack.files(BootstrapSettings.load(folder, problems), Blueprints.tiers());
    }

    private static JsonObject json(Map<String, String> files, String name) {
        assertTrue(files.containsKey("data/burfinal/" + name), name + " is not in " + files.keySet());
        return JsonParser.parseString(files.get("data/burfinal/" + name)).getAsJsonObject();
    }

    @Test
    void theFilesOfThePluginChangeNothing() throws IOException {
        assertEquals(Set.of(), files().keySet());
        assertEquals(List.of(), problems);
    }

    @Test
    void aCalmerProfile() throws IOException {
        replace("config.yml", "profile: EXTREME", "profile: DEFAULT");
        var files = files();
        assertEquals(List.of(), problems);
        assertEquals(Set.of("pack.mcmeta", "data/burfinal/worldgen/density_function/profile/relief.json", "data/burfinal/worldgen/density_function/profile/islands.json"), files.keySet());
        assertEquals("0.65", files.get("data/burfinal/worldgen/density_function/profile/relief.json"));
    }

    @Test
    void theDistanceBetweenStructures() throws IOException {
        replace("worldgen/dimensions/nether.yml", "{spacing: 20, separation: 9}", "{spacing: 40, separation: 12}");
        var files = files();
        assertEquals(Set.of("pack.mcmeta", "data/burfinal/worldgen/structure_set/nether.json"), files.keySet());
        var placement = json(files, "worldgen/structure_set/nether.json").getAsJsonObject("placement");
        assertEquals(40, placement.get("spacing").getAsInt());
        assertEquals(12, placement.get("separation").getAsInt());
        assertTrue(placement.has("salt"));
    }

    @Test
    void impossibleDistancesAreRefused() throws IOException {
        replace("worldgen/dimensions/nether.yml", "{spacing: 20, separation: 9}", "{spacing: 20, separation: 20}");
        assertEquals(Set.of(), files().keySet());
        assertEquals(1, problems.size());
        assertTrue(problems.getFirst().toString().contains("separation"), problems.toString());
    }

    @Test
    void aStructureThatIsTurnedOff() throws IOException {
        var file = folder.resolve("structures");
        try (var all = Files.walk(file)) {
            file = all.filter(path -> path.getFileName().toString().equals("rift_obelisk.yml")).findFirst().orElseThrow();
        }
        var name = folder.relativize(file).toString().replace('\\', '/');
        replace(name, "enabled: true", "enabled: false");
        assertFalse(json(files(), "worldgen/structure_set/overworld.json").get("structures").toString().contains("rift_obelisk"));
    }

    @Test
    void withoutAnyStructureTheSetStaysValid() throws IOException {
        replace("worldgen/dimensions/end.yml", ": 1\n", ": 0\n");
        problems.clear();
        // "region-size: 1" is changed too, which is not possible with 0.
        var files = files();
        assertEquals(1, problems.size(), problems.toString());
        var set = json(files, "worldgen/structure_set/end.json");
        assertEquals(1, set.getAsJsonArray("structures").size(), "Minecraft needs at least one");
        assertEquals(0, set.getAsJsonObject("placement").get("frequency").getAsDouble());
    }

    @Test
    void aBiomeThatIsTurnedOff() throws IOException {
        replace("worldgen/dimensions/overworld.yml", "disabled-biomes: []", "disabled-biomes: [burfinal:void_wastes]");
        var biomes = json(files(), "dimension/overworld.json").getAsJsonObject("generator").getAsJsonObject("biome_source").getAsJsonArray("biomes");
        assertFalse(biomes.isEmpty());
        assertFalse(biomes.toString().contains("void_wastes"));
    }

    @Test
    void largerRegions() throws IOException {
        replace("worldgen/dimensions/end.yml", "region-size: 1", "region-size: 2");
        var before = new String(SettingsPackTest.class.getResourceAsStream("/burfinal_worldgen/data/burfinal/worldgen/density_function/end/region_t.json").readAllBytes());
        var scale = JsonParser.parseString(before).getAsJsonObject().getAsJsonObject("argument").get("xz_scale").getAsDouble();
        assertEquals(scale / 2, json(files(), "worldgen/density_function/end/region_t.json").getAsJsonObject("argument").get("xz_scale").getAsDouble(), 1e-3);
    }

    @Test
    void mistakesNeverStopTheServer() throws IOException {
        Files.writeString(folder.resolve("config.yml"), "worldgen:\n  enabled: maybe\n  profile: HUGE\n");
        Files.writeString(folder.resolve("worldgen/dimensions/end.yml"), "structures: [\n");
        assertEquals(Set.of(), files().keySet());
        assertTrue(BootstrapSettings.load(folder, new ArrayList<>()).worldgen(), "on when the value is wrong");
        assertEquals(3, problems.size(), problems.toString());
        Files.writeString(folder.resolve("config.yml"), "worldgen:\n  enabled: false\n");
        assertFalse(BootstrapSettings.load(folder, new ArrayList<>()).worldgen());
    }

    @Test
    void worksWithoutAnyFile() throws IOException {
        var settings = BootstrapSettings.load(folder.resolve("nothing"), problems);
        assertTrue(settings.worldgen());
        assertEquals(List.of(), problems);
        assertEquals(Set.of(), SettingsPack.files(settings, Blueprints.tiers()).keySet());
    }

    @Test
    void oldFilesDisappear() throws IOException {
        var target = folder.resolve("data/worldgen-settings");
        SettingsPack.write(target, Map.of("a/b.json", "1", "c.json", "2"));
        SettingsPack.write(target, Map.of("a/d.json", "3"));
        try (var all = Files.walk(target)) {
            assertEquals(List.of("d.json"), all.filter(Files::isRegularFile).map(path -> path.getFileName().toString()).toList());
        }
        SettingsPack.write(target, Map.of());
        assertFalse(Files.exists(target));
    }

    /** A new version of the plugin on a server that has the files of the version before. */
    @Test
    void filesNobodyTouchedAreUpdated() throws Exception {
        var untouched = folder.resolve("loot/tables/tier_rare.yml");
        var changed = folder.resolve("loot/tables/tier_epic.yml");
        var deleted = folder.resolve("loot/tables/tier_mythic.yml");
        var now = Files.readString(untouched);
        assertTrue(now.contains("ender_pearl"), now);
        var record = folder.resolve(".delivered");
        var lines = new ArrayList<>(Files.readAllLines(record));
        for (var file : List.of(untouched, changed, deleted)) {
            var old = Files.readString(file).lines().filter(line -> !line.contains("ender_pearl") && !line.contains("diamond_sword")).collect(Collectors.joining("\n", "", "\n"));
            var name = folder.relativize(file).toString().replace('\\', '/');
            var current = lines.stream().filter(line -> line.endsWith(" " + name)).findFirst().orElseThrow();
            Files.writeString(file, old);
            var hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file)), 0, 12);
            assertEquals(hash.length(), current.indexOf(' '), current);
            lines.set(lines.indexOf(current), hash + " " + name);
        }
        Files.write(record, lines);
        Files.writeString(changed, "# mine\n", StandardOpenOption.APPEND);
        Files.delete(deleted);

        assertEquals(1, DefaultFiles.install(folder));
        assertEquals(now, Files.readString(untouched));
        assertTrue(Files.readString(changed).endsWith("# mine\n"));
        assertFalse(Files.readString(changed).contains("diamond_sword"));
        assertFalse(Files.exists(deleted));
        assertEquals(0, DefaultFiles.install(folder));
    }

    /** What the owner has changed is theirs, also after an update of the plugin. */
    @Test
    void filesOfTheOwnerAreNeverReplaced() throws IOException {
        replace("config.yml", "profile: EXTREME", "profile: DRAMATIC");
        Files.delete(folder.resolve("messages.yml"));
        assertEquals(0, DefaultFiles.install(folder) - (Files.exists(folder.resolve("messages.yml")) ? 1 : 0));
        assertTrue(Files.readString(folder.resolve("config.yml")).contains("profile: DRAMATIC"));
    }

    /** What {@code tools/check_settings.py} gives to the real engine. It lies in {@code build/settings-check}. */
    private void keep(String name) throws IOException {
        var files = files();
        assertEquals(List.of(), problems);
        assertFalse(files.isEmpty());
        SettingsPack.write(Path.of("build/settings-check", name), files);
    }

    @Test
    void theEngineGetsWhatOwnersWouldWrite() throws IOException {
        replace("config.yml", "profile: EXTREME", "profile: DEFAULT");
        keep("default");
        replace("config.yml", "profile: DEFAULT", "profile: DRAMATIC");
        keep("dramatic");
        replace("config.yml", "profile: DRAMATIC", "profile: EXTREME");
        replace("worldgen/dimensions/overworld.yml", "disabled-biomes: []", "disabled-biomes: [burfinal:void_wastes]");
        replace("worldgen/dimensions/overworld.yml", "{spacing: 23, separation: 9}", "{spacing: 16, separation: 8}");
        replace("worldgen/dimensions/overworld.yml", "MYTHIC: 1", "MYTHIC: 0");
        replace("worldgen/dimensions/nether.yml", "{spacing: 20, separation: 9}", "{spacing: 30, separation: 12}");
        replace("worldgen/dimensions/nether.yml", "region-size: 1", "region-size: 2");
        replace("worldgen/dimensions/end.yml", "region-size: 1", "region-size: 0.5");
        for (var tier : List.of("COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC")) {
            replace("worldgen/dimensions/end.yml", "  " + tier + ": 1", "  " + tier + ": 0");
        }
        replace("structures/end/astral_archive.yml", "biomes: [burfinal:astral_skyreach]", "biomes: [burfinal:astral_skyreach, burfinal:not_a_biome]");
        keep("changed");
    }
}
