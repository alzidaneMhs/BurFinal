package io.github.azenenen.burfinal.arena;

import io.github.azenenen.burfinal.structure.Site;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

/** The place of one fight. */
public record Arena(ArenaDefinition rules, World world, BoundingBox box) {

    /** The surroundings of a structure. */
    public static Arena around(ArenaDefinition rules, World world, Site site) {
        var box = new BoundingBox(site.x(), site.y(), site.z(), site.x() + site.wide(), site.y() + site.blueprint().high(), site.z() + site.deep());
        return new Arena(rules, world, grow(rules, box));
    }

    /** The surroundings of a boss in the open. */
    public static Arena around(ArenaDefinition rules, Location center, double radius) {
        var box = BoundingBox.of(center, radius, 1, radius);
        return new Arena(rules, center.getWorld(), grow(new ArenaDefinition(rules.id(), null, null, null, null, 0, Math.max(rules.above(), radius), Math.max(rules.below(), radius / 2),
                rules.edge(), rules.edgeAfter(), rules.closed(), rules.build(), rules.atOnce(), rules.cooldown()), box));
    }

    public static Arena fixed(ArenaDefinition rules, World world) {
        return new Arena(rules, world, new BoundingBox(rules.from()[0], rules.from()[1], rules.from()[2], rules.to()[0], rules.to()[1], rules.to()[2]));
    }

    private static BoundingBox grow(ArenaDefinition rules, BoundingBox box) {
        return box.expand(rules.margin(), rules.below(), rules.margin(), rules.margin(), rules.above(), rules.margin());
    }

    public boolean contains(Location location) {
        return world.equals(location.getWorld()) && box.contains(location.toVector());
    }

    /** Whether a place is at most this far away from the arena. */
    public boolean near(Location location, double distance) {
        return world.equals(location.getWorld()) && box.clone().expand(distance).contains(location.toVector());
    }

    /** The way back for somebody outside. */
    public Vector inward(Location location) {
        var middle = box.getCenter();
        var way = middle.subtract(location.toVector()).setY(0);
        return way.lengthSquared() < 0.01 ? new Vector(0, 0, 0) : way.normalize();
    }
}
