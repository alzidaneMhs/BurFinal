package io.github.azenenen.burfinal.model;

import io.github.azenenen.burfinal.model.ModelDefinition.Animation;
import io.github.azenenen.burfinal.model.ModelDefinition.Part;
import io.github.azenenen.burfinal.model.ModelDefinition.Pose;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The parts of one boss. They ride on it, so the client moves them exactly together with the boss, and the server only sends
 * something when a part moves compared to it.
 */
public final class ModelInstance {

    /** Ticks between two updates. The client fills in what is between them. */
    private static final int EVERY = 2;

    /** How far a head turns before the body has to follow, in degrees, and how far it looks up and down. */
    private static final float TURN = 50;
    private static final float NOD = 35;

    /** @param custom whether it shows the model of the resource pack. The same part without the pack is another entity */
    record Shown(Part part, ItemDisplay display, boolean custom) {}

    /** Where a part is at a moment, and how much its size has changed. */
    private record Placed(Matrix4f frame, Vector3f size) {}

    private final ModelDefinition definition;
    private final Entity carrier;
    private final List<Shown> shown;
    private final Runnable whenRemoved;
    private final boolean looksAround;
    private final Map<ItemDisplay, Matrix4f> last = new HashMap<>();

    private String state = "";
    private String playing;
    private long started;
    private long age;
    private double seat;
    private boolean measured;
    private float yaw = Float.NaN;
    /** Where the head looks compared to the body, and up or down. */
    private float turned;
    private float pitch;
    private boolean removed;

    ModelInstance(ModelDefinition definition, Entity carrier, List<Shown> shown, Runnable whenRemoved) {
        this.definition = definition;
        this.carrier = carrier;
        this.shown = shown;
        this.whenRemoved = whenRemoved;
        this.looksAround = definition.looksAround();
        this.seat = carrier.getHeight();
        update(false);
    }

    public ModelDefinition definition() {
        return definition;
    }

    /** Changes which parts are visible. */
    public void state(String next) {
        state = next;
    }

    /** Starts an animation that is played once. */
    public void play(String name) {
        if (definition.animations().containsKey(name) && !"death".equals(playing)) {
            playing = name;
            started = age;
        }
    }

    public void hurt() {
        // Anything else is more important than flinching.
        if (playing == null) {
            play("hurt");
        }
    }

    public void tick(long now, boolean moving) {
        if (removed) {
            return;
        }
        age++;
        if (!measured && age >= 3) {
            // Every creature carries its passengers at another height, and only the server knows where.
            measured = true;
            var display = shown.getFirst().display();
            if (display.isInsideVehicle()) {
                seat = display.getY() - carrier.getY();
            }
        }
        if (!looksAround && carrier.isValid()) {
            turn(carrier.getYaw());
        }
        if (age % EVERY == 0) {
            if (carrier.isValid()) {
                pitch += (Math.clamp(carrier.getPitch(), -NOD, NOD) - pitch) / 2;
                if (looksAround) {
                    look(moving);
                }
            }
            update(moving);
        }
    }

    private void turn(float to) {
        if (Float.isNaN(yaw) || Math.abs(to - yaw) > 1) {
            yaw = to;
            shown.forEach(one -> one.display().setRotation(yaw, 0));
        }
    }

    /** The head goes first, and the body follows. */
    private void look(boolean moving) {
        if (Float.isNaN(yaw)) {
            turn(carrier.getYaw());
        }
        var away = Location.normalizeYaw(carrier.getYaw() - yaw);
        var left = Math.clamp(away * (moving ? 0.4f : 0.7f), -TURN, TURN);
        turn(Location.normalizeYaw(yaw + away - left));
        turned = Math.clamp(Location.normalizeYaw(carrier.getYaw() - yaw), -TURN, TURN);
    }

    private void update(boolean moving) {
        var animation = playing == null ? null : definition.animations().get(playing);
        var time = (int) (age - started);
        if (animation != null && time >= animation.length()) {
            if (animation.loop()) {
                time %= animation.length();
            } else if ("death".equals(playing)) {
                time = animation.length();
            } else {
                animation = null;
                playing = null;
            }
        }
        if (animation == null) {
            animation = definition.animations().get(moving ? "walk" : "idle");
            if (animation == null) {
                animation = definition.animations().get("idle");
            }
            time = animation == null ? 0 : (int) (age % animation.length());
        }
        var places = new HashMap<String, Placed>();
        for (var one : shown) {
            var part = one.part();
            var place = places.get(part.id());
            if (place == null) {
                place = place(part, animation == null ? Pose.NONE : animation.at(part.id(), time), places);
                places.put(part.id(), place);
            }
            var matrix = new Matrix4f(place.frame());
            if (!part.states().isEmpty() && !part.states().contains(state)) {
                matrix.scale(0);
            } else if (part.plain() != null && !one.custom()) {
                matrix.scale(place.size()).mul(part.plain().frame(new Vector3f())).scale(part.plain().scale());
            } else {
                matrix.scale(place.size()).scale(part.pose().scale());
            }
            set(one.display(), matrix);
        }
    }

    private Placed place(Part part, Pose change, Map<String, Placed> places) {
        var pose = part.pose().with(change);
        if (part.looks()) {
            // Seen from above, Minecraft counts the other way round.
            pose = pose.with(new Pose(new Vector3f(), new Vector3f(pitch, -turned, 0), new Vector3f(1)));
        }
        var above = part.parent() == null ? null : places.get(part.parent());
        return new Placed((above == null ? root() : new Matrix4f(above.frame())).mul(pose.frame(part.pivot())), change.scale());
    }

    private Matrix4f root() {
        // They ride on the top of the boss, but their positions count from its feet.
        var root = new Matrix4f().translate(0, (float) -seat, 0);
        return definition.tilts() ? root.rotateX((float) Math.toRadians(-pitch)) : root;
    }

    private void set(ItemDisplay display, Matrix4f matrix) {
        var before = last.get(display);
        if (before != null && before.equals(matrix, 0.0005f)) {
            return;
        }
        last.put(display, matrix);
        display.setInterpolationDelay(0);
        display.setInterpolationDuration(before == null ? 0 : EVERY + 1);
        display.setTransformationMatrix(matrix);
    }

    /** Everything that has to be shown only to some players. */
    List<Shown> parts() {
        return shown;
    }

    public List<ItemDisplay> displays() {
        var all = new ArrayList<ItemDisplay>();
        shown.forEach(one -> all.add(one.display()));
        return all;
    }

    public void remove() {
        if (!removed) {
            removed = true;
            shown.forEach(one -> one.display().remove());
            whenRemoved.run();
        }
    }
}
