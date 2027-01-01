package io.github.azenenen.burfinal.skill;

import io.github.azenenen.burfinal.config.Node;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * A file in {@code skills/}, or an entry below {@code skills} in one.
 *
 * @param cooldown  ticks until it can be used again
 * @param charges   how often it can be used before it has to recover
 * @param cast      ticks between the warning and the first action
 * @param recover   ticks after the last action in which the boss does nothing, so that players can hit back
 * @param interrupt damage during the cast that stops it, or 0 if nothing does
 * @param least     distance to the target from which it is used
 * @param tracks    whether the area follows the target until the end of the cast
 * @param phases    phases in which it can be used. Empty for all
 * @param avoid     what players can do against it, in words
 */
public record SkillDefinition(String id, String name, String description, int cooldown, int charges, int cast, int recover, double interrupt,
                              Targeting targeting, Shape shape, double least, double most, boolean sight, boolean tracks, double[] offset, int weight,
                              Condition condition, Set<String> phases, Telegraph telegraph, List<Action> actions, List<Action> cancelled, Set<String> tags,
                              String avoid) {

    /** When a boss may use a skill, besides distance and cooldown. Health is in percent. */
    public record Condition(double healthBelow, double healthAbove, int leastPlayers, int mostPlayers, int mostAdds, int leastAdds) {
        public static final Condition NONE = new Condition(100, 0, 0, 1_000, 1_000, 0);

        static Condition read(Node node) {
            var condition = new Condition(node.number("health-below", 100, 0, 100), node.number("health-above", 0, 0, 100), node.whole("players-min", 0, 0, 1_000),
                    node.whole("players-max", 1_000, 1, 1_000), node.whole("adds-max", 1_000, 0, 1_000), node.whole("adds-min", 0, 0, 1_000));
            node.reportUnknown();
            return condition;
        }

        public boolean test(double health, int players, int adds) {
            return health <= healthBelow && health >= healthAbove && players >= leastPlayers && players <= mostPlayers && adds <= mostAdds && adds >= leastAdds;
        }
    }

    public static SkillDefinition read(String id, Node node) {
        var targeting = node.option("target", Targeting.class, Targeting.CURRENT_TARGET);
        var hasArea = node.has("area");
        var shape = hasArea ? Shape.read(node.child("area")) : targeting.area() ? new Shape(Shape.Kind.CIRCLE, 5, 0, 0, 0, 5) : Shape.POINT;
        var distance = node.span("distance", new io.github.azenenen.burfinal.config.Span(0, 24), 128);
        var actions = Action.readAll(node, "actions");
        var skill = new SkillDefinition(id, node.requiredText("name"), node.text("description", ""), Math.max(1, node.ticks("cooldown", 200)),
                node.whole("charges", 1, 1, 20), node.ticks("cast", 20), node.ticks("recover", 10), node.number("interrupt-damage", 0, 0, 1_000_000), targeting, shape,
                distance.least(), distance.most(), node.flag("line-of-sight", false), node.flag("tracks-target", false), node.vector("offset", 0, 0, 0),
                node.whole("weight", 10, 0, 10_000), Condition.read(node.child("condition")), Set.copyOf(node.texts("phases")),
                node.has("telegraph") ? Telegraph.read(node.child("telegraph")) : Telegraph.DEFAULT, actions, Action.readAll(node, "on-cancel"),
                Set.copyOf(node.texts("tags")), node.text("avoid", ""));
        if (actions.isEmpty()) {
            node.problem("actions", "is missing");
        }
        if (skill.harmful() && skill.cast() < 10 && !skill.tags().contains("quick")) {
            node.problem("cast", "must be at least 10t for a skill that hurts, so that players can react. Give it the tag \"quick\" if you really want that");
        }
        if (skill.harmful() && skill.avoid().isBlank()) {
            node.problem("avoid", "is missing. Write down what players can do against this skill");
        }
        node.reportUnknown();
        return skill;
    }

    private boolean harmful() {
        return actions.stream().anyMatch(action -> action.type() == Action.Type.DAMAGE || action.type() == Action.Type.EXPLOSION);
    }

    /** Actions inside of other actions belong to the list as well. */
    public List<Action> everything() {
        var all = new ArrayList<Action>();
        collect(actions, all);
        collect(cancelled, all);
        return all;
    }

    private static void collect(List<Action> actions, List<Action> all) {
        for (var action : actions) {
            all.add(action);
            collect(action.inner(), all);
        }
    }
}
