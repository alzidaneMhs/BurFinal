package io.github.azenenen.burfinal.skill;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.skill.Shape.Kind;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** What a skill hits has to be what its warning shows. */
class ShapeTest {

    private static final Vector EAST = new Vector(1, 0, 0);

    private static boolean hits(Shape shape, double x, double z) {
        return shape.contains(new Vector(x, 0, z), EAST);
    }

    @Test
    void areas() {
        var ring = new Shape(Kind.RING, 8, 4, 0, 0, 5);
        assertFalse(hits(ring, 3, 0), "the middle is safe");
        assertTrue(hits(ring, 0, -6));
        assertFalse(hits(ring, 9, 0));

        var cone = new Shape(Kind.CONE, 10, 0, 90, 0, 5);
        assertTrue(hits(cone, 5, 4));
        assertFalse(hits(cone, 4, 5));
        assertFalse(hits(cone, -5, 0), "behind the boss is safe");

        var line = new Shape(Kind.LINE, 20, 0, 0, 4, 5);
        assertTrue(hits(line, 19, 1.9));
        assertFalse(hits(line, 10, 2.1));
        assertFalse(hits(line, -3, 0));

        var cross = new Shape(Kind.CROSS, 10, 0, 0, 2, 5);
        assertTrue(hits(cross, 0.5, -9));
        assertTrue(hits(cross, -9, 0));
        assertFalse(hits(cross, 5, 5));
    }

    @Test
    void whoIsHighAboveIsNotHit() {
        var circle = new Shape(Kind.CIRCLE, 6, 0, 0, 0, 4);
        assertTrue(circle.contains(new Vector(0, 4, 0), EAST));
        assertFalse(circle.contains(new Vector(0, 4.1, 0), EAST));
    }

    /** The edge that players see lies exactly where the danger ends, in every direction. */
    @ParameterizedTest
    @EnumSource(Kind.class)
    void theWarningIsHonest(Kind kind) {
        var shape = new Shape(kind, 9, 4, 80, 3, 5);
        for (int degrees = 0; degrees < 360; degrees += 35) {
            var direction = new Vector(Math.cos(Math.toRadians(degrees)), 0, Math.sin(Math.toRadians(degrees)));
            var outline = shape.outline(direction, 500);
            assertFalse(outline.isEmpty());
            for (var point : outline) {
                var near = false;
                for (double x = -0.6; x <= 0.6; x += 0.3) {
                    for (double z = -0.6; z <= 0.6; z += 0.3) {
                        near |= shape.contains(point.clone().add(new Vector(x, 0, z)), direction);
                    }
                }
                assertTrue(near, kind + " shows " + point + " at " + degrees + " degrees, but nothing is hit there");
            }
            for (var point : shape.filling(direction, 500)) {
                assertTrue(shape.contains(point, direction));
            }
        }
        assertEquals(20, shape.filling(EAST, 20).size() > 20 ? 0 : 20, "never more particles than allowed");
        assertTrue(shape.outline(EAST, 20).size() <= 20);
    }
}
