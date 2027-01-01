package io.github.azenenen.burfinal.combat;

import io.github.azenenen.burfinal.config.Node;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * How a boss takes damage. A resistance of 0.25 means a quarter less, -0.5 means half more, and 1 is immune.
 *
 * @param perHit      the most a single hit can do, or 0
 * @param perSecond   the most that one player can do within a second, or 0
 * @param resistances by tag, see {@link DamageTag}
 * @param factors     what other plugins have to do with a hit, by complete ID: a Path, an enchantment or a weapon
 */
public record DamageRules(double perHit, double perSecond, Map<DamageTag, Double> resistances, Map<String, Double> factors, boolean invulnerableInTransition) {

    private static final Pattern ID = Pattern.compile("(burpath|burenchant|akashic):[a-z0-9_./-]+");

    public static final DamageRules NONE = new DamageRules(0, 0, Map.of(), Map.of(), true);

    public static DamageRules read(Node node) {
        var cap = node.child("damage-cap");
        var enabled = cap.flag("enabled", true);
        var hit = cap.number("max-per-hit", 0, 0, 1_000_000);
        var second = cap.number("max-per-second", 0, 0, 10_000_000);
        cap.reportUnknown();
        var resistances = new HashMap<DamageTag, Double>();
        var section = node.child("resistances");
        for (var key : section.keys()) {
            try {
                resistances.put(DamageTag.valueOf(key.toUpperCase(Locale.ROOT)), section.number(key, 0, -10, 1));
            } catch (IllegalArgumentException exception) {
                section.problem(key, "is not one of " + Set.of(DamageTag.values()));
            }
        }
        var factors = new HashMap<String, Double>();
        var others = node.child("factors");
        for (var key : others.keys()) {
            if (ID.matcher(key).matches()) {
                factors.put(key, others.number(key, 1, 0, 10));
            } else {
                others.problem(key, "must be a complete ID such as burpath:sun, burenchant:lifesteal or akashic:echo_saber");
            }
        }
        return new DamageRules(enabled ? hit : 0, enabled ? second : 0, Map.copyOf(resistances), Map.copyOf(factors), node.flag("invulnerable-in-transition", true));
    }

    /** What is left of a hit after the resistances. They do not add up: the strongest and the weakest count. */
    public double factor(Set<DamageTag> tags) {
        double strongest = 0;
        double weakest = 0;
        for (var tag : tags) {
            var resistance = resistances.getOrDefault(tag, 0.0);
            strongest = Math.max(strongest, resistance);
            weakest = Math.min(weakest, resistance);
        }
        return (1 - strongest) * (1 - weakest);
    }

    /** What is left because of the Path, the weapon and the enchantments that take part in a hit. */
    public double factorOf(Set<String> sources) {
        double left = 1;
        for (var entry : factors.entrySet()) {
            left *= sources.contains(entry.getKey()) ? entry.getValue() : 1;
        }
        return left;
    }

    /** @param done what the same player has done within this second */
    public double cap(double damage, double done) {
        var result = Damage.valid(damage);
        if (perHit > 0) {
            result = Math.min(result, perHit);
        }
        return perSecond > 0 ? Math.clamp(perSecond - done, 0, result) : result;
    }
}
