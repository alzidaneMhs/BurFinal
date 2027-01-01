package io.github.azenenen.burfinal.arena;

import io.github.azenenen.burfinal.config.Node;
import org.bukkit.NamespacedKey;

/**
 * A file in {@code arenas/}: where a fight takes place.
 *
 * <p>With a world and two corners it is a fixed place. Without them it is a rule for places that are only known later: the box of
 * a structure, or the surroundings of a boss, made larger by the margin.
 *
 * @param edge       what happens to fighters who leave it
 * @param edgeAfter  ticks outside until it happens
 * @param closed     whether nobody else can come in during the fight
 * @param build      whether players can change blocks during the fight
 * @param atOnce     how many fights can take place here at the same time
 */
public record ArenaDefinition(String id, NamespacedKey world, double[] from, double[] to, double[] spawn, double margin, double above, double below, Edge edge, int edgeAfter,
                              boolean closed, boolean build, int atOnce, long cooldown) {

    public enum Edge {
        /** Nothing. They only stop being targets. */
        IGNORE,
        WARN,
        /** They are pushed back. */
        PUSH,
        /** They no longer take part until they come back. */
        LEAVE
    }

    public static final ArenaDefinition DEFAULT = new ArenaDefinition("burfinal:default", null, null, null, null, 10, 16, 6, Edge.WARN, 100, false, true, 1, 0);

    public static ArenaDefinition read(Node node) {
        var world = node.find("world", null, NamespacedKey::fromString, "the key of a world, such as minecraft:overworld");
        double[] from = null;
        double[] to = null;
        double[] spawn = null;
        if (node.has("bounds")) {
            var bounds = node.child("bounds");
            var one = bounds.vector("from", 0, 0, 0);
            var other = bounds.vector("to", 0, 0, 0);
            bounds.reportUnknown();
            from = new double[] {Math.min(one[0], other[0]), Math.min(one[1], other[1]), Math.min(one[2], other[2])};
            to = new double[] {Math.max(one[0], other[0]) + 1, Math.max(one[1], other[1]) + 1, Math.max(one[2], other[2]) + 1};
            if (world == null) {
                node.problem("world", "is missing");
            }
            if (to[0] - from[0] > 512 || to[2] - from[2] > 512) {
                node.problem("bounds", "must not be wider than 512 blocks");
            }
            spawn = node.vector("spawn", (from[0] + to[0]) / 2, from[1] + 1, (from[2] + to[2]) / 2);
        }
        var arena = new ArenaDefinition(node.requiredId("id"), world, from, to, spawn, node.number("margin", DEFAULT.margin(), 0, 128),
                node.number("above", DEFAULT.above(), 0, 256), node.number("below", DEFAULT.below(), 0, 256), node.option("edge", Edge.class, DEFAULT.edge()),
                node.ticks("edge-after", DEFAULT.edgeAfter()), node.flag("closed", false), node.flag("building", true), node.whole("fights-at-once", 1, 1, 100),
                node.millis("cooldown", 0));
        node.reportUnknown();
        return arena;
    }

    public boolean fixed() {
        return from != null;
    }
}
