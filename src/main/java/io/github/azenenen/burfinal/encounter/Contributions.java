package io.github.azenenen.burfinal.encounter;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Who has done what in a fight. */
public final class Contributions {

    /**
     * How much every kind counts. They do not have to add up to 1.
     *
     * @param tankCap     the most damage a player gets credit for per minute, so that nobody profits from being hit on purpose
     * @param leastShare  the part of the whole that is needed for a reward
     * @param leastTime   seconds in the fight that are needed for a reward
     */
    public record Weights(double damage, double tanked, double objectives, double time, double tankCap, double leastShare, int leastTime) {
        public static final Weights DEFAULT = new Weights(0.6, 0.15, 0.15, 0.1, 80, 0.03, 15);
    }

    private static final class Entry {
        private double damage;
        private double tanked;
        private double objectives;
        private int seconds;
    }

    /** @param share the part of the whole contribution, from 0 to 1 */
    public record Part(double damage, double tanked, double objectives, int seconds, double share, boolean eligible) {}

    private final Weights weights;
    private final Map<UUID, Entry> entries = new HashMap<>();

    public Contributions(Weights weights) {
        this.weights = weights;
    }

    private Entry of(UUID player) {
        return entries.computeIfAbsent(player, id -> new Entry());
    }

    private static boolean counts(double amount) {
        return Double.isFinite(amount) && amount > 0;
    }

    public void damage(UUID player, double amount) {
        if (counts(amount)) {
            of(player).damage += amount;
        }
    }

    public void tanked(UUID player, double amount) {
        if (counts(amount)) {
            of(player).tanked += amount;
        }
    }

    /** Something that brings the fight forward: a seal, a helper of the boss, an interrupted skill. */
    public void objective(UUID player, double points) {
        if (counts(points)) {
            of(player).objectives += points;
        }
    }

    /** Call this once a second for everybody who is there and not away from the keyboard. */
    public void second(UUID player) {
        of(player).seconds++;
    }

    /** The result for everybody. The shares add up to 1 if anybody has done anything. */
    public Map<UUID, Part> parts() {
        double damage = 0;
        double tanked = 0;
        double objectives = 0;
        double seconds = 0;
        for (var entry : entries.values()) {
            damage += entry.damage;
            tanked += capped(entry);
            objectives += entry.objectives;
            seconds += entry.seconds;
        }
        // A kind that nobody has done does not count, or the shares would not add up.
        double whole = (damage > 0 ? weights.damage() : 0) + (tanked > 0 ? weights.tanked() : 0) + (objectives > 0 ? weights.objectives() : 0)
                + (seconds > 0 ? weights.time() : 0);
        var result = new HashMap<UUID, Part>();
        for (var entry : entries.entrySet()) {
            var one = entry.getValue();
            var share = whole == 0 ? 0 : (part(one.damage, damage) * weights.damage() + part(capped(one), tanked) * weights.tanked()
                    + part(one.objectives, objectives) * weights.objectives() + part(one.seconds, seconds) * weights.time()) / whole;
            // Whoever was only there has not earned anything.
            var active = one.damage > 0 || one.objectives > 0 || one.tanked > 0;
            result.put(entry.getKey(), new Part(one.damage, one.tanked, one.objectives, one.seconds, share,
                    active && share >= weights.leastShare() && one.seconds >= weights.leastTime()));
        }
        return result;
    }

    private double capped(Entry entry) {
        return Math.min(entry.tanked, weights.tankCap() * Math.max(1, entry.seconds / 60.0));
    }

    private static double part(double one, double all) {
        return all <= 0 ? 0 : one / all;
    }

    /** Continues with what was saved. */
    public void restore(UUID player, double damage, double tanked, double objectives, int seconds) {
        var entry = of(player);
        entry.damage = damage;
        entry.tanked = tanked;
        entry.objectives = objectives;
        entry.seconds = seconds;
    }
}
