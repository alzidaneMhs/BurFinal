package io.github.azenenen.burfinal.model;

import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.skill.Telegraph;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * A file in {@code models/}: how a boss looks that is put together from parts. Every part is an item that is shown in the world.
 * It only changes what players see, never what can be hit.
 *
 * @param pack    the resource pack whose models it uses, or {@code null}
 * @param version of that pack, at least
 * @param tilts   whether all of it leans forward and backward together with the creature, as phantoms do
 * @param parts   parents come before their children
 */
public record ModelDefinition(String id, String pack, int version, double range, boolean tilts, List<Part> parts, Map<String, Animation> animations) {

    /**
     * @param item      shown to everybody, or only to those without the pack if there is an {@code itemModel}. May be {@code null}
     * @param itemModel the model in the resource pack, or {@code null}
     * @param plain     where the item is compared to the part, and how large, for those without the pack. {@code null} if it is like the model
     * @param states    phases in which it is visible. Empty for all
     * @param looks     whether it turns to where the boss looks. The rest of the model then follows more slowly
     */
    public record Part(String id, String parent, Material item, NamespacedKey itemModel, Pose pose, Pose plain, Vector3f pivot, Set<String> states, boolean looks,
                       boolean glowing, int light, Color color, boolean enchanted) {}

    /** Position in blocks, rotation in degrees. */
    public record Pose(Vector3f position, Vector3f rotation, Vector3f scale) {
        static final Pose NONE = new Pose(new Vector3f(), new Vector3f(), new Vector3f(1));

        /** This pose, changed by another one: positions and rotations are added, sizes multiplied. */
        Pose with(Pose change) {
            return new Pose(new Vector3f(position).add(change.position), new Vector3f(rotation).add(change.rotation), new Vector3f(scale).mul(change.scale));
        }

        Pose toward(Pose other, float part) {
            return new Pose(new Vector3f(position).lerp(other.position, part), new Vector3f(rotation).lerp(other.rotation, part), new Vector3f(scale).lerp(other.scale, part));
        }

        /** Without the size, because children do not inherit the size of their parent. */
        Matrix4f frame(Vector3f pivot) {
            return new Matrix4f().translate(position).translate(pivot).rotateYXZ((float) Math.toRadians(rotation.y), (float) Math.toRadians(rotation.x),
                    (float) Math.toRadians(rotation.z)).translate(-pivot.x, -pivot.y, -pivot.z);
        }
    }

    public record Frame(int at, Pose pose) {}

    /**
     * @param linear whether parts move with the same speed all the time, for things that turn. Otherwise they start and stop gently
     * @param smooth whether parts pass their frames without stopping there, for movements that repeat themselves
     * @param tracks frames by part, in the order of their time
     */
    public record Animation(int length, boolean loop, boolean linear, boolean smooth, Map<String, List<Frame>> tracks) {

        /** What a part looks like at a time, compared to its normal pose. */
        Pose at(String part, int time) {
            var frames = tracks.get(part);
            if (frames == null || frames.isEmpty()) {
                return Pose.NONE;
            }
            if (smooth && frames.size() > 2) {
                return curve(frames, time);
            }
            var before = frames.getFirst();
            for (var frame : frames) {
                if (frame.at() > time) {
                    var span = frame.at() - before.at();
                    return span <= 0 ? frame.pose() : before.pose().toward(frame.pose(), ease((float) (time - before.at()) / span));
                }
                before = frame;
            }
            return before.pose();
        }

        private static Pose curve(List<Frame> frames, int time) {
            var last = frames.size() - 1;
            var here = 0;
            while (here < last - 1 && frames.get(here + 1).at() <= time) {
                here++;
            }
            var before = around(frames, here - 1);
            var from = frames.get(here);
            var to = frames.get(here + 1);
            var after = around(frames, here + 2);
            float span = to.at() - from.at();
            if (span <= 0) {
                return to.pose();
            }
            var x = Math.clamp((time - from.at()) / span, 0, 1);
            // As fast at a frame as between its neighbors.
            var first = span / Math.max(1, to.at() - before.at());
            var second = span / Math.max(1, after.at() - from.at());
            return new Pose(curve(before, from, to, after, Pose::position, x, first, second), curve(before, from, to, after, Pose::rotation, x, first, second),
                    curve(before, from, to, after, Pose::scale, x, first, second));
        }

        private static Vector3f curve(Frame before, Frame from, Frame to, Frame after, Function<Pose, Vector3f> value, float x, float first, float second) {
            var a = value.apply(from.pose());
            var b = value.apply(to.pose());
            var start = new Vector3f(b).sub(value.apply(before.pose())).mul(first);
            var end = new Vector3f(value.apply(after.pose())).sub(a).mul(second);
            float square = x * x;
            float cube = square * x;
            return start.mul(cube - 2 * square + x).add(end.mul(cube - square)).fma(2 * cube - 3 * square + 1, a).fma(3 * square - 2 * cube, b);
        }

        /** The frames go on before the first and after the last one, as the animation does. */
        private static Frame around(List<Frame> frames, int number) {
            var last = frames.size() - 1;
            if (number >= 0 && number <= last) {
                return frames.get(number);
            }
            var turn = number < 0 ? -1 : 1;
            var frame = frames.get(number - turn * last);
            var start = frames.getFirst();
            var end = frames.getLast();
            return new Frame(frame.at() + turn * (end.at() - start.at()), new Pose(shift(frame, start, end, turn, Pose::position), shift(frame, start, end, turn, Pose::rotation),
                    shift(frame, start, end, turn, Pose::scale)));
        }

        private static Vector3f shift(Frame frame, Frame start, Frame end, int turn, Function<Pose, Vector3f> value) {
            return new Vector3f(value.apply(end.pose())).sub(value.apply(start.pose())).mul(turn).add(value.apply(frame.pose()));
        }

        private float ease(float part) {
            var x = Math.clamp(part, 0, 1);
            return linear ? x : x * x * (3 - 2 * x);
        }
    }

    /** The animations that BurFinal plays by itself. */
    public static final Set<String> KNOWN = Set.of("idle", "walk", "attack", "cast", "hurt", "phase-transition", "death");

    private static final int MOST_PARTS = 128;

    public static ModelDefinition read(Node node) {
        var parts = new LinkedHashMap<String, Part>();
        for (var child : node.children("parts")) {
            var part = part(child);
            if (parts.put(part.id(), part) != null) {
                child.problem("id", "is used twice");
            }
        }
        if (parts.isEmpty()) {
            node.problem("parts", "is missing");
        } else if (parts.size() > MOST_PARTS) {
            node.problem("parts", "must not be more than " + MOST_PARTS);
        }
        var animations = new HashMap<String, Animation>();
        var section = node.child("animations");
        for (var name : section.keys()) {
            animations.put(name, animation(section.child(name), parts.keySet()));
        }
        var pack = node.child("resource-pack");
        var model = new ModelDefinition(node.requiredId("id"), pack.id("pack-id"), pack.whole("least-version", 1, 1, 100_000), node.number("view-range", 1.5, 0.1, 8),
                node.flag("tilts", false), sorted(node, parts), Map.copyOf(animations));
        pack.reportUnknown();
        node.reportUnknown();
        if (model.pack() == null && parts.values().stream().anyMatch(part -> part.itemModel() != null)) {
            node.problem("resource-pack.pack-id", "is missing, but parts use an item-model");
        }
        return model;
    }

    private static Part part(Node node) {
        var model = node.id("item-model");
        var item = node.material("item", null);
        if (model == null && item == null) {
            node.problem("item", "is missing. Give an item, an item-model, or both");
        } else if (item != null && !item.isItem()) {
            node.problem("item", "is a block that does not exist as an item");
        }
        var plain = node.has("without-pack") ? node.child("without-pack") : null;
        if (plain != null && (model == null || item == null)) {
            node.problem("without-pack", "only makes sense for a part with an item and an item-model");
        }
        var part = new Part(node.requiredText("id"), node.text("parent", null), item, model == null ? null : NamespacedKey.fromString(model), pose(node),
                plain == null ? null : pose(plain), vector(node, "pivot", 0), Set.copyOf(node.texts("states")), node.flag("looks", false), node.flag("glowing", false),
                node.whole("light", -1, -1, 15),
                node.find("color", null, Telegraph::color, "a color such as #FF3B30"), node.flag("enchanted", false));
        if (plain != null) {
            plain.reportUnknown();
        }
        node.reportUnknown();
        return part;
    }

    private static Vector3f vector(Node node, String key, double fallback) {
        var values = node.vector(key, fallback, fallback, fallback);
        return new Vector3f((float) values[0], (float) values[1], (float) values[2]);
    }

    private static Pose pose(Node node) {
        var pose = new Pose(vector(node, "position", 0), vector(node, "rotation", 0), vector(node, "scale", 1));
        for (var value : new float[] {pose.position().x, pose.position().y, pose.position().z}) {
            if (Math.abs(value) > 32) {
                node.problem("position", "must not be further away than 32 blocks");
                break;
            }
        }
        for (var value : new float[] {pose.scale().x, pose.scale().y, pose.scale().z}) {
            if (value < 0 || value > 32) {
                node.problem("scale", "must be from 0 to 32");
                break;
            }
        }
        return pose;
    }

    private static Animation animation(Node node, Set<String> parts) {
        var length = node.ticks("length", 20);
        var tracks = new HashMap<String, List<Frame>>();
        var section = node.child("tracks");
        for (var part : section.keys()) {
            if (!parts.contains(part)) {
                section.problem(part, "is not a part of this model");
            }
            var frames = new ArrayList<Frame>();
            for (var frame : section.children(part)) {
                var at = frame.ticks("at", 0);
                if (at > length || !frames.isEmpty() && at < frames.getLast().at()) {
                    frame.problem("at", "must be in order and not after the end of the animation");
                }
                frames.add(new Frame(at, pose(frame)));
                frame.reportUnknown();
            }
            tracks.put(part, List.copyOf(frames));
        }
        if (length < 1) {
            node.problem("length", "must be at least 1t");
        }
        var animation = new Animation(Math.max(1, length), node.flag("loop", false), node.flag("linear", false), node.flag("smooth", false), Map.copyOf(tracks));
        node.reportUnknown();
        return animation;
    }

    /** Brings parents before their children, and finds parts that are their own parent. */
    private static List<Part> sorted(Node node, Map<String, Part> parts) {
        var result = new ArrayList<Part>();
        var done = new HashSet<String>();
        for (var part : parts.values()) {
            place(node, part, parts, result, done, new HashSet<>());
        }
        return List.copyOf(result);
    }

    private static void place(Node node, Part part, Map<String, Part> parts, List<Part> result, Set<String> done, Set<String> way) {
        if (done.contains(part.id())) {
            return;
        }
        if (!way.add(part.id())) {
            node.problem("parts", "\"" + part.id() + "\" is its own parent");
            return;
        }
        if (part.parent() != null) {
            var parent = parts.get(part.parent());
            if (parent == null) {
                node.problem("parts", "\"" + part.id() + "\" has the unknown parent \"" + part.parent() + "\"");
            } else {
                place(node, parent, parts, result, done, way);
            }
        }
        if (done.add(part.id())) {
            result.add(part);
        }
    }

    /** Whether parts of it look around by themselves. */
    public boolean looksAround() {
        return parts.stream().anyMatch(Part::looks);
    }

    /** Whether somebody without the resource pack sees anything of it. */
    public boolean visibleWithoutPack() {
        return parts.stream().anyMatch(part -> part.item() != null);
    }

    /** How many entities it needs. */
    public int displays() {
        return parts.stream().mapToInt(part -> part.item() != null && part.itemModel() != null ? 2 : 1).sum();
    }
}
