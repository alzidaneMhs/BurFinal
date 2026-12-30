package io.github.azenenen.burfinal.worldgen;

import io.papermc.paper.datapack.DatapackRegistrar;
import java.io.IOException;
import java.net.URISyntaxException;
import java.util.Optional;
import org.slf4j.Logger;

/** The datapack inside of the plugin, and what happened when the server was asked to load it. */
@SuppressWarnings("UnstableApiUsage")
public final class EmbeddedPack {

    /** The only version whose datapack format the files have. Another version could refuse to start with them. */
    public static final String MINECRAFT_VERSION = "1.21.11";

    /** The folder in the plugin that contains {@code pack.mcmeta}. */
    static final String FOLDER = "/burfinal_worldgen";

    /** Together with the plugin name this is the name of the pack: {@code BurFinal/worldgen}. Worlds remember it. */
    static final String ID = "worldgen";

    private volatile String name;
    private volatile String problem = "the server did not ask for datapacks";
    private volatile String skipReason;

    /** Keeps the pack from being loaded. */
    public void skip(String reason) {
        skipReason = reason;
        problem = reason;
    }

    public Optional<String> skipReason() {
        return Optional.ofNullable(skipReason);
    }

    /** Hands the pack to the server. Problems are logged and remembered, but never thrown. */
    public void discover(DatapackRegistrar registrar, Logger logger) {
        if (skipReason != null) {
            return;
        }
        name = null;
        try {
            var folder = EmbeddedPack.class.getResource(FOLDER);
            if (folder == null) {
                fail(logger, "the folder " + FOLDER + " is missing in the plugin, so the JAR is damaged or was built wrongly", null);
                return;
            }
            var pack = registrar.discoverPack(folder.toURI(), ID, options -> options.autoEnableOnServerStart(true));
            if (pack == null) {
                fail(logger, "the server did not accept it, see the messages above", null);
                return;
            }
            name = pack.getName();
            problem = null;
            logger.info("Found the embedded datapack {} ({}).", name, pack.getCompatibility());
        } catch (IOException | URISyntaxException | RuntimeException exception) {
            fail(logger, "it could not be read: " + exception, exception);
        }
    }

    private void fail(Logger logger, String reason, Exception cause) {
        problem = reason;
        logger.error("The world generation is not loaded: {}. Do not create a BurFinal world before this is solved.", reason, cause);
    }

    /** The name in {@code /datapack list}, if the server has found the pack. */
    public Optional<String> name() {
        return Optional.ofNullable(name);
    }

    /** Why the pack was not found. */
    public Optional<String> problem() {
        return Optional.ofNullable(problem);
    }
}
