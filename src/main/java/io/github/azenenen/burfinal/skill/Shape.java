package io.github.azenenen.burfinal.skill;

import io.github.azenenen.burfinal.config.Node;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.util.Vector;

/**
 * The area of a skill on the ground. It lies around a center and looks into a direction, both of which are only known when the
 * skill is used.
 *
 * @param radius how far it reaches, also the length of a line
 * @param inner  the part in the middle of a ring that is safe
 * @param angle  the whole opening of a cone in degrees
 * @param width  of a line
 * @param height above and below the center
 */
public record Shape(Kind kind, double radius, double inner, double angle, double width, double height) {

    public enum Kind { POINT, CIRCLE, RING, CONE, LINE, CROSS }

    public static final Shape POINT = new Shape(Kind.POINT, 0, 0, 0, 0, 4);

    public static Shape read(Node node) {
        var kind = node.option("shape", Kind.class, Kind.CIRCLE);
        var radius = node.number("radius", 5, 0.5, 64);
        var shape = new Shape(kind, radius, node.number("inner-radius", kind == Kind.RING ? radius / 2 : 0, 0, 64), node.number("angle", 70, 5, 360),
                node.number("width", 3, 0.5, 32), node.number("height", 5, 1, 64));
        if (kind == Kind.RING && shape.inner() >= radius) {
            node.problem("inner-radius", "must be smaller than radius");
        }
        node.reportUnknown();
        return shape;
    }

    /**
     * Whether a place is inside.
     *
     * @param offset    from the center to the place
     * @param direction where the shape looks to, without its height
     */
    public boolean contains(Vector offset, Vector direction) {
        if (Math.abs(offset.getY()) > height) {
            return false;
        }
        var distance = Math.hypot(offset.getX(), offset.getZ());
        return switch (kind) {
            case POINT -> distance <= 1.5;
            case CIRCLE -> distance <= radius;
            case RING -> distance <= radius && distance >= inner;
            case CONE -> distance <= radius && (distance < 0.8 || cosine(offset, direction, distance) >= Math.cos(Math.toRadians(angle / 2)));
            case LINE -> along(offset, direction) >= -0.5 && along(offset, direction) <= radius && across(offset, direction) <= width / 2;
            case CROSS -> distance <= radius && (across(offset, direction) <= width / 2 || Math.abs(along(offset, direction)) <= width / 2);
        };
    }

    private static double along(Vector offset, Vector direction) {
        return offset.getX() * direction.getX() + offset.getZ() * direction.getZ();
    }

    private static double across(Vector offset, Vector direction) {
        return Math.abs(offset.getX() * direction.getZ() - offset.getZ() * direction.getX());
    }

    private static double cosine(Vector offset, Vector direction, double distance) {
        return along(offset, direction) / distance;
    }

    /** Points along the edge, about one block apart but never more than {@code most}. */
    public List<Vector> outline(Vector direction, int most) {
        var points = new ArrayList<Vector>();
        var heading = Math.atan2(direction.getZ(), direction.getX());
        switch (kind) {
            case POINT -> arc(points, 1, heading - Math.PI, heading + Math.PI);
            case CIRCLE -> arc(points, radius, heading - Math.PI, heading + Math.PI);
            case RING -> {
                arc(points, radius, heading - Math.PI, heading + Math.PI);
                arc(points, inner, heading - Math.PI, heading + Math.PI);
            }
            case CONE -> {
                var half = Math.toRadians(angle / 2);
                arc(points, radius, heading - half, heading + half);
                ray(points, 0, 0, heading - half, radius);
                ray(points, 0, 0, heading + half, radius);
            }
            case LINE -> {
                for (int side = -1; side <= 1; side += 2) {
                    ray(points, -direction.getZ() * side * width / 2, direction.getX() * side * width / 2, heading, radius);
                }
            }
            case CROSS -> {
                for (int turn = 0; turn < 4; turn++) {
                    var to = heading + turn * Math.PI / 2;
                    for (int side = -1; side <= 1; side += 2) {
                        ray(points, -Math.sin(to) * side * width / 2, Math.cos(to) * side * width / 2, to, radius);
                    }
                }
            }
        }
        return thin(points, most);
    }

    /** Points all over the area, for effects that fill it. */
    public List<Vector> filling(Vector direction, int most) {
        var points = new ArrayList<Vector>();
        var reach = kind == Kind.POINT ? 1 : radius;
        var step = Math.max(0.7, reach / 8);
        for (double x = -reach; x <= reach; x += step) {
            for (double z = -reach; z <= reach; z += step) {
                var point = new Vector(x, 0, z);
                if (contains(point, direction)) {
                    points.add(point);
                }
            }
        }
        return thin(points, most);
    }

    private static List<Vector> thin(List<Vector> points, int most) {
        if (points.size() <= most) {
            return points;
        }
        var fewer = new ArrayList<Vector>(most);
        for (int i = 0; i < most; i++) {
            fewer.add(points.get((int) ((long) i * points.size() / most)));
        }
        return fewer;
    }

    private static void arc(List<Vector> points, double radius, double from, double to) {
        var count = Math.max(6, (int) Math.ceil(radius * (to - from)));
        for (int i = 0; i < count; i++) {
            var angle = from + (to - from) * i / count;
            points.add(new Vector(Math.cos(angle) * radius, 0, Math.sin(angle) * radius));
        }
    }

    private static void ray(List<Vector> points, double x, double z, double heading, double length) {
        for (double at = 0; at <= length; at += 1) {
            points.add(new Vector(x + Math.cos(heading) * at, 0, z + Math.sin(heading) * at));
        }
    }
}
