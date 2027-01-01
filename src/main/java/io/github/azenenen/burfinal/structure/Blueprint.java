package io.github.azenenen.burfinal.structure;

import java.util.List;
import java.util.Map;
import org.bukkit.Material;

/**
 * What the plugin knows about the blocks of a structure. Written by the tools together with the templates, so it always fits
 * to them. Positions count from the lowest corner of the building before it is turned.
 *
 * @param ground  the layer that replaces the ground
 * @param joints  helper blocks of the templates, and what belongs there instead
 * @param prints  blocks that tell how the building was turned
 * @param rooms   places inside that have to be free. If there are blocks, something has grown into the building
 * @param markers places with a meaning, by their role
 */
public record Blueprint(String id, String dimension, Tier tier, String place, String theme, int wide, int high, int deep, int ground,
                        String boss, List<String> templates, List<Joint> joints, List<Print> prints, List<Spot> rooms, Map<String, List<Spot>> markers,
                        List<Chest> chests, String set, int weight) {

    public record Spot(int x, int y, int z) {}

    public record Joint(Spot spot, String block) {}

    public record Print(Spot spot, Material block) {}

    public record Chest(Spot spot, String profile) {}

    public List<Spot> markers(String role) {
        return markers.getOrDefault(role, List.of());
    }
}
