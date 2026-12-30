package io.github.azenenen.burfinal.worldgen;

import io.papermc.paper.ServerBuildInfo;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.Server;

/** Asks the running server what has become of the embedded datapack. Loads no chunks. */
@SuppressWarnings("UnstableApiUsage")
public final class WorldgenInspector {

    private final Server server;
    private final EmbeddedPack pack;

    public WorldgenInspector(Server server, EmbeddedPack pack) {
        this.server = server;
        this.pack = pack;
    }

    /** Must be called on the main thread. */
    public WorldgenReport inspect() {
        var build = ServerBuildInfo.buildInfo();
        var name = pack.name().orElse(null);
        var loaded = name == null ? null : server.getDatapackManager().getPack(name);
        var registries = RegistryAccess.registryAccess();
        var world = server.getWorld(WorldgenKeys.WORLD);
        return WorldgenReport.of(new WorldgenReport.Facts(
                build.brandName(), build.minecraftVersionId(),
                build.buildNumber().isPresent() ? String.valueOf(build.buildNumber().getAsInt()) : "unknown",
                build.brandId().equals(ServerBuildInfo.BRAND_PAPER_ID),
                name, pack.problem().orElse(null), loaded != null && loaded.isEnabled(),
                registries.getRegistry(RegistryKey.BIOME).get(WorldgenKeys.BIOME) != null,
                registries.getRegistry(RegistryKey.STRUCTURE).get(WorldgenKeys.STRUCTURE) != null,
                world == null ? null : world.getWorldFolder().getPath()));
    }
}
