package io.github.azenenen.burfinal.integration;

import org.bukkit.Location;
import org.bukkit.entity.Player;

/** What a plugin for protected regions says. Without one, everything is allowed. */
public interface Regions {

    Regions NONE = new Regions() {
        @Override
        public boolean allowsBosses(Location location) {
            return true;
        }

        @Override
        public boolean allowsBlocks(Location location) {
            return true;
        }

        @Override
        public boolean allowsHazards(Player player) {
            return true;
        }
    };

    /** Whether fights can begin at a place. */
    boolean allowsBosses(Location location);

    /** Whether skills can change blocks for a while. */
    boolean allowsBlocks(Location location);

    /** Whether the dangers of a biome are active for a player. */
    boolean allowsHazards(Player player);
}
