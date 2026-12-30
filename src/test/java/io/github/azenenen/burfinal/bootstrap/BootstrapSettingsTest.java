package io.github.azenenen.burfinal.bootstrap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** No server exists here, just like when the plugin is bootstrapped. */
class BootstrapSettingsTest {

    @TempDir
    private Path folder;

    @Test
    void createsTheFile() throws Exception {
        var data = folder.resolve("plugins/BurFinal");
        assertTrue(BootstrapSettings.load(data).worldgen());
        assertTrue(Files.readString(data.resolve("config.yml")).contains("burfinal:poc"));
        assertTrue(BootstrapSettings.load(data).worldgen(), "and reads it again");
    }

    @Test
    void readsAndKeepsAnExistingFile() throws Exception {
        var file = folder.resolve("config.yml");
        Files.writeString(file, "worldgen:\n  enabled: false\n");
        assertFalse(BootstrapSettings.load(folder).worldgen());
        assertEquals("worldgen:\n  enabled: false\n", Files.readString(file));
        Files.writeString(file, "");
        assertTrue(BootstrapSettings.load(folder).worldgen(), "on when nothing is written");
    }

    @Test
    void tellsWhatIsWrong() throws Exception {
        var file = folder.resolve("config.yml");
        Files.writeString(file, "worldgen:\n  enabled: maybe\n");
        var wrong = assertThrows(BootstrapSettings.UnreadableException.class, () -> BootstrapSettings.load(folder));
        assertTrue(wrong.getMessage().contains("maybe"), wrong.getMessage());
        Files.writeString(file, "worldgen: [\n");
        assertThrows(BootstrapSettings.UnreadableException.class, () -> BootstrapSettings.load(folder));
    }
}
