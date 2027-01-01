package io.github.azenenen.burfinal.worldgen;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.papermc.paper.datapack.Datapack;
import io.papermc.paper.datapack.DatapackRegistrar;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.slf4j.Logger;

/** The datapack inside of the plugin, and what happened when the server was asked to load it. */
@SuppressWarnings("UnstableApiUsage")
public final class EmbeddedPack {

    /** The only version whose datapack format the files have. Another version could refuse to start with them. */
    public static final String MINECRAFT_VERSION = "1.21.11";

    /** The folder in the plugin that contains {@code pack.mcmeta}. */
    public static final String FOLDER = "/burfinal_worldgen";

    /** Together with the plugin name this is the name of the pack: {@code BurFinal/worldgen}. Worlds remember it. */
    static final String ID = "worldgen";

    /** The second pack, which only exists if the owner of the server has changed settings. */
    static final String SETTINGS_ID = "worldgen_settings";

    private volatile String name;
    private volatile String problem = "the server did not ask for datapacks";
    private volatile String skipReason;
    private volatile Path settings;
    private volatile int changes;
    private volatile String profile = "EXTREME";

    /** Keeps the pack from being loaded. */
    public void skip(String reason) {
        skipReason = reason;
        problem = reason;
    }

    public Optional<String> skipReason() {
        return Optional.ofNullable(skipReason);
    }

    /** Adds a folder whose files replace those of the embedded pack. */
    public void settings(Path folder, int files) {
        settings = folder;
        changes = files;
    }

    /** What was chosen before the server started. Later changes of the files do not count until the next start. */
    public void chosen(String profile) {
        this.profile = profile;
    }

    public String profile() {
        return profile;
    }

    /** A file of the pack as the server has got it: the one with the settings of the owner, if there is one. */
    public JsonObject read(String path) throws IOException {
        var changed = settings == null ? null : settings.resolve("data/burfinal").resolve(path);
        try (var stream = changed != null && Files.exists(changed) ? Files.newInputStream(changed) : EmbeddedPack.class.getResourceAsStream(FOLDER + "/data/burfinal/" + path)) {
            if (stream == null) {
                throw new IOException(path + " is missing in the embedded datapack");
            }
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    /** How many files the settings of the server owner replace. */
    public int changes() {
        return changes;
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
            if (settings != null) {
                registrar.discoverPack(settings, SETTINGS_ID, options -> options.autoEnableOnServerStart(true).position(true, Datapack.Position.TOP));
                logger.info("Your settings replace {} files of it.", changes);
            }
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
