package io.github.azenenen.burfinal.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.config.Problem;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** How much damage arrives, and whom a boss attacks. */
class CombatTest {

    private static DamageRules rules(double hit, double second, Map<DamageTag, Double> resistances, Map<String, Double> factors) {
        return new DamageRules(hit, second, resistances, factors, true);
    }

    @Test
    void resistancesDoNotAddUp() {
        var rules = rules(0, 0, Map.of(DamageTag.FIRE, 0.5, DamageTag.MAGIC, 0.2, DamageTag.MELEE, -0.5), Map.of());
        assertEquals(1, rules.factor(EnumSet.noneOf(DamageTag.class)));
        assertEquals(0.5, rules.factor(EnumSet.of(DamageTag.FIRE)));
        assertEquals(0.5, rules.factor(EnumSet.of(DamageTag.FIRE, DamageTag.MAGIC)), "only the strongest counts");
        assertEquals(0.75, rules.factor(EnumSet.of(DamageTag.FIRE, DamageTag.MELEE)), 1e-9);
        assertEquals(0, rules(0, 0, Map.of(DamageTag.VOID, 1.0), Map.of()).factor(EnumSet.of(DamageTag.VOID)), "immune");
    }

    @Test
    void everythingOfOtherPluginsIsMultiplied() {
        var rules = rules(0, 0, Map.of(), Map.of("burpath:sun", 1.5, "akashic:echo_saber", 0.5));
        assertEquals(1, rules.factorOf(Set.of()));
        assertEquals(1.5, rules.factorOf(Set.of("burpath:sun", "burenchant:lifesteal")));
        assertEquals(0.75, rules.factorOf(Set.of("burpath:sun", "akashic:echo_saber")));
    }

    @Test
    void theLimitsHold() {
        var rules = rules(50, 120, Map.of(), Map.of());
        assertEquals(30, rules.cap(30, 0));
        assertEquals(50, rules.cap(1e300, 0));
        assertEquals(20, rules.cap(50, 100));
        assertEquals(0, rules.cap(50, 120));
        assertEquals(0, rules.cap(50, 500));
        assertEquals(0, rules.cap(Double.NaN, 0));
        assertEquals(0, rules.cap(-5, 0));
        assertTrue(Double.isFinite(DamageRules.NONE.cap(Double.POSITIVE_INFINITY, 0)));
    }

    @Test
    void mistakesInTheFileAreFound() throws InvalidConfigurationException {
        var yaml = new YamlConfiguration();
        yaml.loadFromString("resistances: {FIRE: 2, WATER: 0.5}\nfactors: {sun: 2, burpath:sun: 99, burpath:tide: 1.2}\ndamage-cap: {max-per-hit: -1}\n");
        var problems = new ArrayList<Problem>();
        var rules = DamageRules.read(new Node(yaml, "boss.yml", "combat", problems));
        assertEquals(5, problems.size(), problems.toString());
        assertEquals(1.2, rules.factorOf(Set.of("burpath:tide")));
        assertEquals(0, rules.perHit());
    }

    private final UUID ayu = new UUID(0, 1);
    private final UUID budi = new UUID(0, 2);
    private final ThreatTable threat = new ThreatTable(new ThreatTable.Rules(0.1, 1.3, 60));

    @Test
    void theTargetDoesNotFlicker() {
        threat.add(ayu, 100);
        assertEquals(Optional.of(ayu), threat.choose(List.of(ayu, budi), 0));
        threat.add(budi, 120);
        assertEquals(Optional.of(ayu), threat.choose(List.of(ayu, budi), 100), "not clearly more");
        threat.add(budi, 100);
        assertEquals(Optional.of(budi), threat.choose(List.of(ayu, budi), 200));
        threat.add(ayu, 10_000);
        assertEquals(Optional.of(budi), threat.choose(List.of(ayu, budi), 230), "too early");
        assertEquals(Optional.of(ayu), threat.choose(List.of(ayu, budi), 260));
    }

    @Test
    void whoIsGoneIsNoTarget() {
        threat.add(ayu, 100);
        threat.choose(List.of(ayu, budi), 0);
        assertEquals(Optional.of(budi), threat.choose(List.of(budi), 1));
        assertEquals(Optional.empty(), threat.choose(List.of(), 2));
        threat.forget(ayu);
        assertEquals(0, threat.of(ayu));
    }

    @Test
    void aTauntHoldsForItsTime() {
        threat.add(ayu, 1000);
        threat.force(budi, 0, 40);
        assertEquals(Optional.of(budi), threat.choose(List.of(ayu, budi), 39));
        assertEquals(Optional.of(ayu), threat.choose(List.of(ayu, budi), 200));
    }

    @Test
    void angerIsForgotten() {
        threat.add(ayu, 100);
        threat.decay();
        assertEquals(90, threat.of(ayu), 1e-9);
        for (int i = 0; i < 100; i++) {
            threat.decay();
        }
        assertEquals(0, threat.of(ayu));
        threat.add(ayu, Double.NaN);
        threat.add(ayu, -5);
        assertEquals(0, threat.of(ayu));
        threat.add(ayu, Double.MAX_VALUE);
        threat.add(ayu, Double.MAX_VALUE);
        assertTrue(threat.of(ayu) <= 1e9);
    }
}
