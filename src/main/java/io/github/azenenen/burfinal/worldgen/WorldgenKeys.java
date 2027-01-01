package io.github.azenenen.burfinal.worldgen;

import io.github.azenenen.burfinal.config.DefaultFiles;
import io.github.azenenen.burfinal.config.Node;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.key.Key;
import org.bukkit.NamespacedKey;

/** The names of what the embedded datapack adds. Worlds store them, so they must not change. */
public final class WorldgenKeys {

    /** The worlds, by the dimension whose biomes they have. */
    public static final Map<String, NamespacedKey> WORLDS = Map.of("overworld", world("overworld"), "nether", world("nether"), "end", world("end"));

    /** In the order in which they are shown. */
    public static final List<String> DIMENSIONS = List.of("overworld", "nether", "end");

    /** The ten biomes that everything else is built around. */
    public static final List<String> SIGNATURE = List.of("void_wastes", "sunscar_caldera", "frostfang_expanse", "echoing_deep", "scarlet_tide", "elderwild_reach",
            "tempest_crown", "mycelial_abyss", "crystal_reverie", "astral_skyreach");

    private WorldgenKeys() {}

    private static NamespacedKey world(String name) {
        return new NamespacedKey(Node.NAMESPACE, name);
    }

    /** Whether a world belongs to BurFinal. */
    public static boolean ours(Key world) {
        return world.namespace().equals(Node.NAMESPACE);
    }

    /** Every biome of the pack. Each of them has a file with the same name. */
    public static List<Key> biomes() throws IOException {
        return DefaultFiles.names().stream().filter(name -> name.startsWith("terrains/") && name.endsWith(".yml"))
                .map(name -> Key.key(Node.NAMESPACE, name.substring(name.lastIndexOf('/') + 1, name.length() - 4))).toList();
    }
}
