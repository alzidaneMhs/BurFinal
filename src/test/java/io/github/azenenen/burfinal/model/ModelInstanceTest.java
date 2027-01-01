package io.github.azenenen.burfinal.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.Game;
import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.config.Problem;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Stray;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** Where the parts of a model are and where they look, without a fight. */
class ModelInstanceTest {

    private static ModelDefinition model(String text) throws Exception {
        var yaml = new YamlConfiguration();
        yaml.loadFromString(text);
        var problems = new ArrayList<Problem>();
        var model = ModelDefinition.read(new Node(yaml, "model.yml", "", problems));
        assertEquals(List.of(), problems);
        return model;
    }

    private static ModelInstance.Shown shown(Game game, ModelDefinition model, int part, boolean custom) {
        return new ModelInstance.Shown(model.parts().get(part), game.world.spawn(game.ground(0, 0), ItemDisplay.class), custom);
    }

    /** What the plugin has sent. MockBukkit takes a matrix apart in a way that does not always give the same matrix again. */
    private static Matrix4f matrix(ModelInstance instance, ItemDisplay display) throws ReflectiveOperationException {
        var field = ModelInstance.class.getDeclaredField("last");
        field.setAccessible(true);
        return (Matrix4f) ((Map<?, ?>) field.get(instance)).get(display);
    }

    /** Which way the front of a part points in the world. */
    private static void points(double yaw, double pitch, ModelInstance instance, ModelInstance.Shown part, double tolerance) throws ReflectiveOperationException {
        var way = matrix(instance, part.display()).transformDirection(new Vector3f(0, 0, 1)).rotateY((float) Math.toRadians(-part.display().getYaw())).normalize();
        var wanted = new Location(null, 0, 0, 0, (float) yaw, (float) pitch).getDirection().toVector3f();
        assertTrue(way.angle(wanted) < Math.toRadians(tolerance), way + " instead of " + wanted);
    }

    @Test
    void theHeadGoesFirstAndTheBodyFollows() throws Exception {
        try (var game = new Game()) {
            var model = model("""
                    id: burfinal:test
                    parts:
                      - {id: body, item: minecraft:stone, position: [0, 1, 0]}
                      - {id: head, parent: body, item: minecraft:stone, position: [0, 1, 0], looks: true}
                    """);
            var stray = game.world.spawn(game.ground(0, 0), Stray.class);
            var body = shown(game, model, 0, false);
            var head = shown(game, model, 1, false);
            var instance = new ModelInstance(model, stray, List.of(body, head), () -> {});
            for (int time = 0; time < 10; time++) {
                instance.tick(time, false);
            }
            points(0, 0, instance, body, 1);
            stray.setRotation(90, 20);
            instance.tick(10, false);
            instance.tick(11, false);
            points(90, 10, instance, head, 2);
            points(40, 0, instance, body, 2);
            for (int time = 12; time < 80; time++) {
                instance.tick(time, false);
            }
            points(90, 20, instance, head, 2);
            points(90, 0, instance, body, 4);

            // Once around the back, by the shorter way.
            stray.setRotation(-170, -80);
            instance.tick(80, true);
            instance.tick(81, true);
            assertTrue(Math.abs(Location.normalizeYaw(body.display().getYaw() - 150)) < 5, "" + body.display().getYaw());
            for (int time = 82; time < 140; time++) {
                instance.tick(time, true);
            }
            points(-170, -35, instance, head, 3);
        }
    }

    /** Phantoms are drawn with their front up when they look down. The plugin turns them the other way round for that reason. */
    @Test
    void aFlyerLeansWithItsWholeBody() throws Exception {
        try (var game = new Game()) {
            var model = model("""
                    id: burfinal:test
                    tilts: true
                    parts:
                      - {id: body, item: minecraft:stone, position: [0, 1, 0]}
                    """);
            var stray = game.world.spawn(game.ground(0, 0), Stray.class);
            var body = shown(game, model, 0, false);
            var instance = new ModelInstance(model, stray, List.of(body), () -> {});
            stray.setRotation(30, -25);
            for (int time = 0; time < 30; time++) {
                instance.tick(time, false);
            }
            points(30, 25, instance, body, 2);
        }
    }

    /** The block for those without the pack has its own place and size. Both move together. */
    @Test
    void theBlockIsWhereThePartIs() throws Exception {
        try (var game = new Game()) {
            var model = model("""
                    id: burfinal:test
                    resource-pack: {pack-id: burfinal:visuals}
                    parts:
                      - id: arm
                        item: minecraft:stone
                        item-model: burfinal:arm
                        position: [1, 2, 0]
                        rotation: [90, 0, 0]
                        scale: [2, 2, 2]
                        without-pack: {position: [0, -0.5, 0], scale: [0.5, 1, 0.25]}
                    animations:
                      idle: {length: 20t, loop: true, tracks: {arm: [{at: 0t, scale: [2, 2, 2]}, {at: 20t, scale: [2, 2, 2]}]}}
                    """);
            var stray = game.world.spawn(game.ground(0, 0), Stray.class);
            var part = shown(game, model, 0, true);
            var block = shown(game, model, 0, false);
            new ModelInstance(model, stray, List.of(part, block), () -> {}).tick(0, false);
            var feet = new Vector3f(0, (float) -stray.getHeight(), 0);
            var custom = part.display().getTransformation();
            assertTrue(custom.getTranslation().distance(new Vector3f(1, 2, 0).add(feet)) < 1e-4, custom.toString());
            assertTrue(custom.getScale().distance(4, 4, 4) < 1e-4, custom.toString());
            var plain = block.display().getTransformation();
            // Below the shoulder, but the arm is stretched out to the back, and everything is twice as large.
            assertTrue(plain.getTranslation().distance(new Vector3f(1, 2, -1).add(feet)) < 1e-4, plain.toString());
            assertTrue(plain.getScale().distance(1, 2, 0.5f) < 1e-4, plain.toString());
        }
    }
}
