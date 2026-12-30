package io.github.azenenen.burfinal.worldgen;

import net.kyori.adventure.key.Key;

/** The names of what the embedded datapack adds. Worlds store them, so they must not change. */
public final class WorldgenKeys {

    public static final Key WORLD = Key.key("burfinal", "poc");
    public static final Key BIOME = Key.key("burfinal", "void_wastes");
    public static final Key STRUCTURE = Key.key("burfinal", "rift_obelisk");

    private WorldgenKeys() {}
}
