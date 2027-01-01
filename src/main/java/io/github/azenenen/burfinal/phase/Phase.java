package io.github.azenenen.burfinal.phase;

import io.github.azenenen.burfinal.ai.AiProfile;
import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.skill.Action;
import java.util.List;
import net.kyori.adventure.bossbar.BossBar;

/**
 * A part of a fight.
 *
 * @param priority       decides if several could begin at once. The highest wins, then the first in the file
 * @param revisit        whether it can begin more than once
 * @param transition     ticks in which the boss changes and cannot be hurt
 * @param skills         the skills of this phase, or empty for all of the boss
 * @param resetCooldowns whether all skills are ready at the beginning
 * @param ai             what is different about the AI, or {@code null}
 * @param state          the name of the visual state, for parts of the model that only belong to some phases
 */
public record Phase(String id, Trigger trigger, int priority, boolean revisit, int transition, List<String> skills, boolean resetCooldowns, double damage,
                    double speed, double defense, double cooldowns, AiProfile ai, BossBar.Color color, String state, List<Action> actions) {

    /**
     * What starts a phase.
     *
     * @param value percent of the health, seconds, players or defeated helpers
     * @param name  the skill or event
     */
    public record Trigger(Type type, double value, String name) {

        public enum Type { HEALTH_PERCENT, ELAPSED_TIME, PLAYER_COUNT, ADD_DEFEATED, SKILL_COMPLETED, CUSTOM_ENCOUNTER_EVENT }

        static Trigger read(Node node) {
            var type = node.requiredOption("type", Type.class);
            var named = type == Type.SKILL_COMPLETED || type == Type.CUSTOM_ENCOUNTER_EVENT;
            var value = switch (type) {
                case HEALTH_PERCENT -> node.requiredNumber("value", 0, 100);
                case ELAPSED_TIME -> node.has("value") ? node.ticks("value", 0) / 20.0 : 0;
                case PLAYER_COUNT, ADD_DEFEATED -> node.requiredNumber("value", 1, 10_000);
                case SKILL_COMPLETED, CUSTOM_ENCOUNTER_EVENT -> node.number("times", 1, 1, 1_000);
            };
            if (type == Type.ELAPSED_TIME && value <= 0) {
                node.problem("value", "must be a duration such as 2m");
            }
            var name = named ? type == Type.SKILL_COMPLETED ? node.requiredId("name") : node.requiredText("name") : "";
            node.reportUnknown();
            return new Trigger(type, value, name);
        }

        public boolean test(Situation now) {
            return switch (type) {
                case HEALTH_PERCENT -> now.health() <= value;
                case ELAPSED_TIME -> now.seconds() >= value;
                case PLAYER_COUNT -> now.players() >= value;
                case ADD_DEFEATED -> now.defeated() >= value;
                case SKILL_COMPLETED, CUSTOM_ENCOUNTER_EVENT -> now.happened(name) >= value;
            };
        }
    }

    /** What triggers look at. */
    public interface Situation {
        /** In percent. */
        double health();

        double seconds();

        int players();

        /** Helpers of the boss that were defeated in this fight. */
        int defeated();

        /** How often a skill was completed or an event has happened. */
        int happened(String name);
    }

    public static Phase read(Node node, AiProfile base) {
        var id = node.requiredText("id");
        var change = node.child("modifiers");
        var damage = change.number("damage-multiplier", 1, 0, 20);
        var speed = change.number("speed-multiplier", 1, 0, 5);
        var defense = change.number("damage-taken-multiplier", 1, 0, 10);
        var cooldowns = change.number("cooldown-multiplier", 1, 0.1, 10);
        change.reportUnknown();
        var phase = new Phase(id, Trigger.read(node.child("trigger")), node.whole("priority", 0, -1_000, 1_000), node.flag("revisit", false),
                node.ticks("transition", 40), node.ids("skills"), node.flag("reset-cooldowns", false), damage, speed, defense, cooldowns,
                node.has("ai") ? AiProfile.read(node.child("ai"), base) : null, node.option("bar-color", BossBar.Color.class, null), node.text("state", id),
                Action.list(node, "actions"));
        node.reportUnknown();
        return phase;
    }
}
