package io.github.azenenen.burfinal.bootstrap;

import io.github.azenenen.burfinal.BurFinalPlugin;
import io.github.azenenen.burfinal.worldgen.EmbeddedPack;
import io.papermc.paper.ServerBuildInfo;
import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.plugin.bootstrap.PluginProviderContext;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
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
        try {
            if (!BootstrapSettings.load(context.getDataDirectory()).worldgen()) {
                pack.skip("it is turned off in config.yml (worldgen.enabled)");
            }
        } catch (BootstrapSettings.UnreadableException exception) {
            // Without the world generation, the server would drop a world that already exists. So it stays on.
            logger.error("{} The world generation stays turned on.", exception.getMessage(), exception.getCause());
        }
        var version = ServerBuildInfo.buildInfo().minecraftVersionId();
        if (!EmbeddedPack.MINECRAFT_VERSION.equals(version)) {
            pack.skip("it is made for Minecraft " + EmbeddedPack.MINECRAFT_VERSION + ", but this server runs " + version);
        }
        pack.skipReason().ifPresent(reason -> logger.warn("The world generation is not loaded: {}.", reason));

        // The server asks again on every reload and forgets packs that are not discovered again.
        context.getLifecycleManager().registerEventHandler(LifecycleEvents.DATAPACK_DISCOVERY,
                event -> pack.discover(event.registrar(), logger));
    }

    @Override
    public JavaPlugin createPlugin(PluginProviderContext context) {
        return new BurFinalPlugin(pack);
    }
}
