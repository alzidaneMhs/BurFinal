package io.github.azenenen.burfinal.bootstrap;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * The settings that are needed before the server has loaded its worlds.
 *
 * @param worldgen whether the embedded datapack is loaded
 */
record BootstrapSettings(boolean worldgen) {

    /** Reads {@code config.yml} and creates it first when it does not exist yet. */
    static BootstrapSettings load(Path folder) throws UnreadableException {
        var file = folder.resolve("config.yml");
        try {
            if (Files.notExists(file)) {
                Files.createDirectories(folder);
                try (var content = BootstrapSettings.class.getResourceAsStream("/config.yml")) {
                    Files.copy(content, file);
                }
            }
            var configuration = new YamlConfiguration();
            configuration.loadFromString(Files.readString(file));
            var enabled = configuration.get("worldgen.enabled", true);
            if (!(enabled instanceof Boolean worldgen)) {
                throw new UnreadableException("worldgen.enabled in " + file + " has to be true or false, not '" + enabled + "'.",
                        null);
            }
            return new BootstrapSettings(worldgen);
        } catch (IOException | InvalidConfigurationException exception) {
            throw new UnreadableException("Could not read " + file + ".", exception);
        }
    }

    static final class UnreadableException extends Exception {
        private static final long serialVersionUID = 1L;

        UnreadableException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
