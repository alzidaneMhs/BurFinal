package io.github.azenenen.burfinal.combat;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Who a boss is angry at, and how much. Time is counted in ticks. */
public final class ThreatTable {

    /**
     * @param decay     the part that is forgotten per second
     * @param advantage how many times more threat than the current target somebody needs to become the new one
     * @param retention ticks that a target is kept at least
     */
    public record Rules(double decay, double advantage, int retention) {
        public static final Rules DEFAULT = new Rules(0.03, 1.3, 60);
    }

    private static final double MOST = 1e9;

    private final Rules rules;
    private final Map<UUID, Double> threat = new HashMap<>();
    private UUID target;
    private long since;
    private UUID forced;
    private long forcedUntil;

    public ThreatTable(Rules rules) {
        this.rules = rules;
    }

    public void add(UUID id, double amount) {
        if (Double.isFinite(amount) && amount != 0) {
            threat.merge(id, amount, (old, added) -> Math.clamp(old + added, 0, MOST));
            if (threat.get(id) <= 0) {
                threat.remove(id);
            }
        }
    }

    public double of(UUID id) {
        return threat.getOrDefault(id, 0.0);
    }

    public void forget(UUID id) {
        threat.remove(id);
        if (id.equals(target)) {
            target = null;
        }
        if (id.equals(forced)) {
            forced = null;
        }
    }

    public void clear() {
        threat.clear();
        target = null;
        forced = null;
    }

    /** Makes the boss attack somebody for a while, whatever the others do. */
    public void force(UUID id, long now, int ticks) {
        forced = id;
        forcedUntil = now + ticks;
    }

    /** Call this once a second. */
    public void decay() {
        threat.replaceAll((id, value) -> value * (1 - rules.decay()));
        threat.values().removeIf(value -> value < 0.1);
    }

    /** Whoever has the most threat of these, or nothing if there are none. */
    public Optional<UUID> highest(Collection<UUID> candidates) {
        UUID best = null;
        for (var id : candidates) {
            // The ID decides between equal ones, so that the same situation always has the same result.
            if (best == null || of(id) > of(best) || of(id) == of(best) && id.compareTo(best) < 0) {
                best = id;
            }
        }
        return Optional.ofNullable(best);
    }

    /** Chooses the target. The current one is kept unless somebody else is clearly more dangerous. */
    public Optional<UUID> choose(Collection<UUID> candidates, long now) {
        if (forced != null) {
            if (now < forcedUntil && candidates.contains(forced)) {
                return Optional.of(set(forced, now));
            }
            forced = null;
        }
        var best = highest(candidates);
        if (best.isEmpty()) {
            target = null;
            return best;
        }
        if (target != null && candidates.contains(target)
                && (now - since < rules.retention() || of(best.get()) <= of(target) * rules.advantage())) {
            return Optional.of(target);
        }
        return Optional.of(set(best.get(), now));
    }

    private UUID set(UUID id, long now) {
        if (!id.equals(target)) {
            target = id;
            since = now;
        }
        return id;
    }
}
