package io.github.azenenen.burfinal.worldgen;

import io.papermc.paper.ServerBuildInfo;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.io.IOException;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import net.kyori.adventure.key.Key;
import org.bukkit.NamespacedKey;
import org.bukkit.Server;

/** Asks the running server what has become of the embedded datapack. Loads no chunks. */
@SuppressWarnings("UnstableApiUsage")
public final class WorldgenInspector {

    private final Server server;
    private final EmbeddedPack pack;
    private final Collection<String> structures;

    /** @param structures the IDs of all structures of the pack */
    public WorldgenInspector(Server server, EmbeddedPack pack, Collection<String> structures) {
        this.server = server;
        this.pack = pack;
        this.structures = structures;
    }

    /** Must be called on the main thread. */
    public WorldgenReport inspect() {
        var build = ServerBuildInfo.buildInfo();
        var name = pack.name().orElse(null);
        var loaded = name == null ? null : server.getDatapackManager().getPack(name);
        var worlds = new LinkedHashMap<String, String>();
        for (var dimension : WorldgenKeys.DIMENSIONS) {
            var world = server.getWorld(WorldgenKeys.WORLDS.get(dimension));
            worlds.put(WorldgenKeys.WORLDS.get(dimension).asString(), world == null ? null : world.getWorldFolder().getPath());
        }
        List<Key> biomes;
        try {
            biomes = WorldgenKeys.biomes();
        } catch (IOException exception) {
            biomes = List.of();
        }
        var registries = RegistryAccess.registryAccess();
        var biomeRegistry = registries.getRegistry(RegistryKey.BIOME);
        var structureRegistry = registries.getRegistry(RegistryKey.STRUCTURE);
        var missingBiomes = biomes.stream().filter(key -> biomeRegistry.get(key) == null).map(Key::asString).toList();
        var missingStructures = structures.stream().filter(id -> structureRegistry.get(Key.key(id)) == null).sorted().toList();
        return WorldgenReport.of(new WorldgenReport.Facts(build.brandName(), build.minecraftVersionId(),
                build.buildNumber().isPresent() ? String.valueOf(build.buildNumber().getAsInt()) : "unknown",
                build.brandId().equals(ServerBuildInfo.BRAND_PAPER_ID), name, pack.problem().orElse(null), loaded != null && loaded.isEnabled(), pack.profile(), pack.changes(),
                biomes.size(), missingBiomes, structures.size(), missingStructures, worlds));
    }

    /** Whether Minecraft knows a loot table. The world generation would otherwise create empty chests. */
    public boolean hasLootTable(NamespacedKey key) {
        return server.getLootTable(key) != null;
    }
}
