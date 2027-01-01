package io.github.azenenen.burfinal.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.Game;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.bukkit.GameMode;
import org.junit.jupiter.api.Test;

/** The examples in the guides have to work exactly as they are written there. */
class DocumentationTest {

    private static final Pattern EXAMPLE = Pattern.compile("(?ms)^ *```yaml\\n(.*?)^ *```$");

    /** What a kind of file always has, and where it belongs. */
    private static final Map<String, String> FOLDERS = new LinkedHashMap<>(Map.of("\nentity:", "bosses", "\nbounds:", "arenas", "\nguaranteed:", "rewards", "\ntrigger:", "encounters",
            "\nparts:", "models"));

    private static void write(Path folder, String text, int number) {
        var kind = text.startsWith("skills:") ? "skills" : FOLDERS.entrySet().stream().filter(entry -> text.contains(entry.getKey())).map(Map.Entry::getValue).findFirst().orElse(null);
        if (text.startsWith("burfinal:visuals:")) {
            try {
                Files.writeString(folder.resolve("resourcepacks/packs.yml"), text.replace("isi dari BurFinal-ResourcePack.sha1", "0123456789abcdef0123456789abcdef01234567"));
            } catch (IOException exception) {
                throw new UncheckedIOException(exception);
            }
        }
        if (kind != null) {
            try {
                Files.writeString(folder.resolve(kind + "/example_" + number + ".yml"), text.replace("minecraft:overworld", "test:arena").replace("burfinal:kepala", "burfinal:prism_core"));
            } catch (IOException exception) {
                throw new UncheckedIOException(exception);
            }
        }
    }

    @Test
    void theExamplesWork() throws Exception {
        var examples = new java.util.ArrayList<String>();
        for (var guide : List.of("docs/KONTEN-YAML.md", "docs/RESOURCE-PACK.md")) {
            var matcher = EXAMPLE.matcher(Files.readString(Path.of(guide)).replace("\r", ""));
            while (matcher.find()) {
                examples.add(matcher.group(1).stripIndent());
            }
        }
        assertTrue(examples.size() >= 6);
        try (var game = new Game(folder -> {
            for (int i = 0; i < examples.size(); i++) {
                write(folder, examples.get(i), i);
            }
            try {
                var config = Files.readString(folder.resolve("config.yml"));
                assertTrue(config.contains("  commands: {}"));
                Files.writeString(folder.resolve("config.yml"), config.replace("  commands: {}", "  commands: {coins: \"eco give {player} 500\"}"));
            } catch (IOException exception) {
                throw new UncheckedIOException(exception);
            }
        })) {
            assertEquals(List.of(), game.complaints());
            assertTrue(game.api().boss("burfinal:penjaga_batu").isPresent());
            var ayu = game.player("Ayu", 125, 122);
            ayu.setGameMode(GameMode.SURVIVAL);
            ayu.setOp(true);
            game.server.dispatchCommand(ayu, "burfinal encounter start burfinal:duel_kolosseum");
            game.run(200);
            var boss = game.api().activeBosses();
            assertEquals(1, boss.size());
            assertEquals("burfinal:penjaga_batu", boss.iterator().next().definition());
            assertEquals(125, boss.iterator().next().location().getX(), 6);
            assertEquals(List.of(), game.complaints());
        }
    }
}
