package io.github.azenenen.burfinal.bootstrap;

import io.github.azenenen.burfinal.BurFinalPlugin;
import io.github.azenenen.burfinal.config.DefaultFiles;
import io.github.azenenen.burfinal.config.Problem;
import io.github.azenenen.burfinal.structure.Blueprints;
import io.github.azenenen.burfinal.worldgen.EmbeddedPack;
import io.papermc.paper.ServerBuildInfo;
import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.plugin.bootstrap.PluginProviderContext;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.io.IOException;
import java.util.ArrayList;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Runs before the server loads its registries. This is the only moment at which a plugin can still add a biome.
 *
 * <p>Nothing in here may stop the plugin from loading: without world generation, everything else still has to work.
 */
@SuppressWarnings("UnstableApiUsage")
public final class BurFinalBootstrap implements PluginBootstrap {

    private final EmbeddedPack pack = new EmbeddedPack();

    @Override
    public void bootstrap(BootstrapContext context) {
        var logger = context.getLogger();
        var folder = context.getDataDirectory();
        try {
            var written = DefaultFiles.install(folder);
            if (written > 0) {
                logger.info("Wrote {} configuration files into {}.", written, folder);
            }
        } catch (IOException exception) {
            logger.error("The configuration files could not be written into {}.", folder, exception);
        }
        var problems = new ArrayList<Problem>();
        var settings = BootstrapSettings.load(folder, problems);
        problems.forEach(problem -> logger.error("{} The value that comes with the plugin is used for the world generation.", problem));
        pack.chosen(settings.profile());
        if (!settings.worldgen()) {
            pack.skip("it is turned off in config.yml (worldgen.enabled)");
        }
        var version = ServerBuildInfo.buildInfo().minecraftVersionId();
        if (!EmbeddedPack.MINECRAFT_VERSION.equals(version)) {
            pack.skip("it is made for Minecraft " + EmbeddedPack.MINECRAFT_VERSION + ", but this server runs " + version);
        }
        pack.skipReason().ifPresent(reason -> logger.warn("The world generation is not loaded: {}.", reason));
        if (pack.skipReason().isEmpty()) {
            try {
                var files = SettingsPack.files(settings, Blueprints.tiers());
                var overlay = folder.resolve("data/worldgen-settings");
                SettingsPack.write(overlay, files);
                if (!files.isEmpty()) {
                    pack.settings(overlay, files.size() - 1);
                }
            } catch (IOException | RuntimeException exception) {
                logger.error("The settings for the world generation are not used. It works as it comes with the plugin.", exception);
            }
        }

        // The server asks again on every reload and forgets packs that are not discovered again.
        context.getLifecycleManager().registerEventHandler(LifecycleEvents.DATAPACK_DISCOVERY,
                event -> pack.discover(event.registrar(), logger));
    }

    @Override
    public JavaPlugin createPlugin(PluginProviderContext context) {
        return new BurFinalPlugin(pack);
    }
}
