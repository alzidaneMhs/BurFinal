package io.github.azenenen.burfinal.encounter;

import io.github.azenenen.burfinal.config.Node;
import java.util.List;
import net.kyori.adventure.text.Component;

/**
 * A file in {@code encounters/}: how a fight begins, and what its rules are.
 *
 * @param structure the structure it belongs to, or {@code null}
 * @param entry     the role of the places whose surroundings start it, or empty for the whole structure
 * @param delay     ticks between the last stage and the boss
 * @param spawn     the role of the place where the boss appears
 * @param wards     crystals that protect the boss, or {@code null}
 */
public record EncounterDefinition(String id, String structure, String boss, Trigger trigger, String entry, double entryRadius, List<Stage> stages, int delay, String spawn,
                                  Wards wards, String arena, Rules rules, Texts texts) {

    /** @param hits how often each crystal has to be hit */
    public record Wards(String marker, int hits) {}

    /** What starts it. */
    public enum Trigger {
        DUNGEON_ENTRY, STRUCTURE_DISCOVERY, STRUCTURE_INTERACTION, ROOM_CLEAR, BOSS_SUMMON, WORLD_EVENT, WORLD_REGION, SCRIPTED;

        /** Whether touching a block of the first stage starts it. */
        public boolean touched() {
            return this == STRUCTURE_INTERACTION || this == BOSS_SUMMON;
        }

        /** Whether coming close is enough. */
        public boolean entered() {
            return this == DUNGEON_ENTRY || this == ROOM_CLEAR || this == STRUCTURE_DISCOVERY;
        }
    }

    public enum OnEmpty { PAUSE, DESPAWN, RESET, CONTINUE }

    public enum Difficulty {
        EASY(0.7, 0.75), NORMAL(1, 1), HARD(1.5, 1.25), NIGHTMARE(2.2, 1.5);

        private final double health;
        private final double damage;

        Difficulty(double health, double damage) {
            this.health = health;
            this.damage = damage;
        }

        public double health() {
            return health;
        }

        public double damage() {
            return damage;
        }
    }

    /**
     * @param emptyAfter ticks without anybody before something happens
     * @param pauseLimit ticks that a paused fight waits
     * @param timeLimit  ticks for the whole fight, or 0
     * @param cooldown   milliseconds after a victory in which the same place cannot be used again
     * @param grace      ticks in which somebody who has left the server still belongs to the fight
     * @param lateJoin   health of the boss in percent above which others can still join
     * @param locksLoot  whether the chests of the structure stay closed until the boss is defeated
     */
    public record Rules(int leastPlayers, boolean party, OnEmpty onEmpty, int emptyAfter, int pauseLimit, int timeLimit, long cooldown, long failureCooldown,
                        int grace, double lateJoin, Difficulty difficulty, boolean locksLoot) {}

    public record Texts(Component warning, Component begins, Component won, Component lost) {}

    public static EncounterDefinition read(Node node) {
        var stages = node.children("stages").stream().map(Stage::read).toList();
        var entry = node.child("entry");
        var trigger = node.requiredOption("trigger", Trigger.class);
        var definition = new EncounterDefinition(node.requiredId("id"), node.id("structure"), node.requiredId("boss"), trigger, entry.text("marker", ""),
                entry.number("radius", 8, 1, 64), stages, node.ticks("delay", 60), node.text("spawn-point", "boss"), wards(node), node.id("arena"), rules(node.child("rules")),
                texts(node.child("messages")));
        entry.reportUnknown();
        node.reportUnknown();
        if (trigger.touched() && (stages.isEmpty() || stages.getFirst().type() != Stage.Type.TOUCH && stages.getFirst().type() != Stage.Type.SEQUENCE)) {
            node.problem("stages", "must begin with TOUCH or SEQUENCE, because the trigger is " + trigger);
        }
        if (definition.structure() == null && (trigger.touched() || trigger.entered())) {
            node.problem("structure", "is missing, but the trigger " + trigger + " needs one");
        }
        return definition;
    }

    private static Wards wards(Node node) {
        if (!node.has("wards")) {
            return null;
        }
        var child = node.child("wards");
        var wards = new Wards(child.text("marker", "pylon"), child.whole("hits", 4, 1, 100));
        child.reportUnknown();
        return wards;
    }

    private static Rules rules(Node node) {
        var rules = new Rules(node.whole("least-players", 1, 1, 100), node.flag("party-required", false), node.option("on-empty", OnEmpty.class, OnEmpty.PAUSE),
                node.ticks("empty-after", 300), node.ticks("pause-limit", 6_000), node.ticks("time-limit", 0), node.millis("cooldown", 2 * 3_600_000L),
                node.millis("failure-cooldown", 60_000), node.ticks("reconnect-grace", 1_800), node.number("late-join-above", 25, 0, 100),
                node.option("difficulty", Difficulty.class, Difficulty.NORMAL), node.flag("locks-loot", false));
        node.reportUnknown();
        return rules;
    }

    private static Texts texts(Node node) {
        var texts = new Texts(node.message("warning", ""), node.message("begins", ""), node.message("won", ""), node.message("lost", ""));
        node.reportUnknown();
        return texts;
    }

    /** A fight that only consists of a boss, for commands, schedules and biomes. */
    public static EncounterDefinition simple(String boss, Trigger trigger, String arena) {
        return new EncounterDefinition(boss, null, boss, trigger, "", 0, List.of(), 0, "boss", null, arena, new Rules(1, false, OnEmpty.DESPAWN, 1_200, 6_000, 0, 0, 0, 1_800, 0,
                Difficulty.NORMAL, false), new Texts(Component.empty(), Component.empty(), Component.empty(), Component.empty()));
    }
}
