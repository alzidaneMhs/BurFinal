package io.github.azenenen.burfinal.ai;

import io.github.azenenen.burfinal.combat.ThreatTable;
import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.config.Span;
import java.util.List;
import java.util.Locale;

/**
 * How a boss behaves.
 *
 * @param order       what it tries first
 * @param speed       of its movement, compared to its attribute
 * @param range       the distance to its target that it likes
 * @param melee       how far its blows reach, measured from the edge of its body
 * @param meleeEvery  ticks between two blows
 * @param skillEvery  ticks between two skills
 * @param decide      ticks between two decisions
 * @param refresh     ticks between two looks for a target
 * @param defendBelow health in percent below which it may defend itself
 * @param reposition  chance per decision to look for a better place
 */
public record AiProfile(Preset preset, Movement movement, List<Step> order, double speed, Span range, double melee, int meleeEvery, int skillEvery, int decide,
                        int refresh, boolean sight, double defendBelow, double reposition, double hover, ThreatTable.Rules threat) {

    /** Things a boss can do, in the order of the file. */
    public enum Step { SKILL, DEFEND, REPOSITION, MELEE, CHASE }

    public enum Movement { GROUND, FLYING, STATIONARY }

    public enum Preset {
        /** Goes to its target and mixes blows and skills. */
        AGGRESSIVE_GUARDIAN,
        /** Fast, always close, skills only in between. */
        BERSERKER,
        /** Keeps its distance and prefers skills. */
        CASTER,
        /** Circles around its target and comes close for a moment. */
        SKIRMISHER,
        /** Does not move. */
        SENTINEL,
        /** Flies above its target. */
        FLYER
    }

    private static AiProfile of(Preset preset) {
        var all = List.of(Step.SKILL, Step.DEFEND, Step.REPOSITION, Step.MELEE, Step.CHASE);
        var threat = ThreatTable.Rules.DEFAULT;
        return switch (preset) {
            case AGGRESSIVE_GUARDIAN -> new AiProfile(preset, Movement.GROUND, all, 1, new Span(0, 3), 2.2, 24, 60, 5, 10, false, 0, 0.01, 0, threat);
            case BERSERKER -> new AiProfile(preset, Movement.GROUND, List.of(Step.MELEE, Step.SKILL, Step.CHASE), 1.35, new Span(0, 2), 2.4, 14, 70, 5, 10, false, 0, 0, 0, threat);
            case CASTER -> new AiProfile(preset, Movement.GROUND, List.of(Step.SKILL, Step.REPOSITION, Step.DEFEND, Step.MELEE, Step.CHASE), 1, new Span(8, 16), 2, 30, 36, 5, 10,
                    true, 30, 0.08, 0, threat);
            case SKIRMISHER -> new AiProfile(preset, Movement.GROUND, List.of(Step.SKILL, Step.MELEE, Step.REPOSITION, Step.CHASE), 1.25, new Span(3, 9), 2.2, 20, 44, 5, 10, false,
                    0, 0.12, 0, threat);
            case SENTINEL -> new AiProfile(preset, Movement.STATIONARY, List.of(Step.SKILL, Step.DEFEND, Step.MELEE), 0, new Span(0, 48), 3.5, 26, 34, 5, 10, false, 25, 0, 0, threat);
            case FLYER -> new AiProfile(preset, Movement.FLYING, all, 1, new Span(5, 12), 2.5, 24, 44, 5, 10, false, 0, 0.06, 6, threat);
        };
    }

    public static final AiProfile DEFAULT = of(Preset.AGGRESSIVE_GUARDIAN);

    /** @param base where values come from that are not in the file, or {@code null} for the ones of the profile */
    public static AiProfile read(Node node, AiProfile base) {
        var preset = node.option("profile", Preset.class, base == null ? Preset.AGGRESSIVE_GUARDIAN : base.preset());
        var start = base == null || node.has("profile") ? of(preset) : base;
        var order = node.each("order", name -> {
            try {
                return Step.valueOf(name.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException exception) {
                return null;
            }
        }, "one of " + List.of(Step.values()));
        var threat = node.child("threat");
        var rules = new ThreatTable.Rules(threat.number("decay-per-second", start.threat().decay(), 0, 1), threat.number("switch-advantage", start.threat().advantage(), 1, 100),
                threat.ticks("keep-target", start.threat().retention()));
        threat.reportUnknown();
        var profile = new AiProfile(preset, node.option("movement", Movement.class, start.movement()), order.isEmpty() ? start.order() : List.copyOf(order),
                node.number("speed", start.speed(), 0, 4), node.span("preferred-range", start.range(), 64), node.number("melee-reach", start.melee(), 0, 16),
                Math.max(5, node.ticks("melee-interval", start.meleeEvery())), node.ticks("skill-interval", start.skillEvery()),
                Math.clamp(node.ticks("decision-interval", start.decide()), 1, 40), Math.clamp(node.ticks("target-refresh", start.refresh()), 1, 200),
                node.flag("line-of-sight", start.sight()), node.number("defend-below", start.defendBelow(), 0, 100),
                node.number("reposition-chance", start.reposition(), 0, 1), node.number("hover-height", start.hover(), 0, 32), rules);
        node.reportUnknown();
        return profile;
    }
}
