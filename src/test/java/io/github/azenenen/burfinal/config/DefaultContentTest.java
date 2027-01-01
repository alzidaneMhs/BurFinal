package io.github.azenenen.burfinal.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.azenenen.burfinal.structure.Blueprints;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;

/** Everything that comes with the plugin has to be right, because nobody has changed it yet. */
class DefaultContentTest {

    @TempDir
    Path folder;

    @BeforeEach
    void start() {
        MockBukkit.mock();
    }

    @AfterEach
    void stop() {
        MockBukkit.unmock();
    }

    @Test
    void hasNoMistakes() throws IOException {
        DefaultFiles.install(folder);
        var result = new ContentLoader(folder, Blueprints.load()).load();
        assertEquals(List.of(), result.problems());
        assertEquals(0, result.failed());
    }
}
