package io.github.azenenen.burfinal.combat;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * One hit of a skill on its way from the file to the player. The stages are always applied in their order, whatever the order in
 * which they were added.
 *
 * <p>What happens afterwards belongs to the server: {@code EntityDamageEvent}, in which BurCore and other plugins take part, then
 * armor, resistance, absorption and shields of Minecraft.
 */
public final class Damage {

    public enum Stage {
        /** Difficulty and number of players. */
        ATTACKER,
        /** The skill itself: distance, charge. */
        SKILL,
        /** The phase the boss is in. */
        PHASE,
        /** What the target is protected by in BurFinal. */
        TARGET
    }

    private static final double MOST = 1_000_000;

    private final UUID boss;
    private final UUID encounter;
    private final String skill;
    private final String phase;
    private final Set<DamageTag> tags;
    private final double base;
    private final Map<Stage, Double> factors = new EnumMap<>(Stage.class);

    public Damage(UUID boss, UUID encounter, String skill, String phase, Set<DamageTag> tags, double base) {
        this.boss = boss;
        this.encounter = encounter;
        this.skill = skill;
        this.phase = phase;
        this.tags = Set.copyOf(tags);
        this.base = valid(base);
    }

    /** A number that damage can have. Everything that is not one becomes 0. */
    public static double valid(double damage) {
        return Double.isNaN(damage) ? 0 : Math.clamp(damage, 0, MOST);
    }

    /** Multiplies the damage. Several factors of one stage are multiplied with each other. */
    public Damage times(Stage stage, double factor) {
        factors.merge(stage, valid(factor), (old, added) -> old * added);
        return this;
    }

    /** @param cap the most that is allowed, or 0 */
    public double result(double cap) {
        var result = base;
        for (var stage : Stage.values()) {
            result = valid(result * factors.getOrDefault(stage, 1.0));
        }
        return cap > 0 ? Math.min(result, cap) : result;
    }

    public UUID boss() {
        return boss;
    }

    public UUID encounter() {
        return encounter;
    }

    public String skill() {
        return skill;
    }

    public String phase() {
        return phase;
    }

    public Set<DamageTag> tags() {
        return tags;
    }
}
