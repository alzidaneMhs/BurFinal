package io.github.azenenen.burfinal.phase;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.azenenen.burfinal.phase.Phase.Trigger;
import io.github.azenenen.burfinal.phase.Phase.Trigger.Type;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PhasesTest {

    /** A fight at one moment. */
    private static final class Now implements Phase.Situation {
        private double health = 100;
        private double seconds;
        private int players = 1;
        private int defeated;
        private final Map<String, Integer> events = new HashMap<>();

        @Override
        public double health() {
            return health;
        }

        @Override
        public double seconds() {
            return seconds;
        }

        @Override
        public int players() {
            return players;
        }

        @Override
        public int defeated() {
            return defeated;
        }

        @Override
        public int happened(String name) {
            return events.getOrDefault(name, 0);
        }
    }

    private final Now now = new Now();

    private static Phase phase(String id, Type type, double value, String name, int priority, boolean revisit) {
        return new Phase(id, new Trigger(type, value, name), priority, revisit, 0, List.of(), false, 1, 1, 1, 1, null, null, id, List.of());
    }

    private static Phase health(String id, double value) {
        return phase(id, Type.HEALTH_PERCENT, value, "", 0, false);
    }

    private String next(Phases phases) {
        return phases.next(now).map(Phase::id).orElse("-");
    }

    @Test
    void everyPhaseBeginsOnce() {
        var phases = new Phases(List.of(health("one", 100), health("two", 60), health("three", 25)));
        assertEquals("one", phases.current().id());
        assertEquals("-", next(phases));
        now.health = 60;
        assertEquals("two", next(phases));
        assertEquals("-", next(phases));
        // A boss that heals does not go back.
        now.health = 90;
        assertEquals("-", next(phases));
        now.health = 20;
        assertEquals("three", next(phases));
        assertEquals(3, phases.number());
        assertEquals("-", next(phases));
    }

    @Test
    void oneHitThroughSeveralLimitsLeadsToTheLast() {
        var phases = new Phases(List.of(health("one", 100), health("two", 60), health("three", 25)));
        now.health = 10;
        assertEquals("three", next(phases));
        assertEquals("-", next(phases), "the one that was passed does not come later");
    }

    @Test
    void theHigherPriorityWins() {
        var phases = new Phases(List.of(health("one", 100), health("two", 60), phase("rage", Type.ELAPSED_TIME, 300, "", 10, false)));
        now.health = 50;
        now.seconds = 300;
        assertEquals("rage", next(phases));
        assertEquals("two", next(phases), "and the other one follows");
        assertEquals("-", next(phases));
    }

    @Test
    void everyKindOfTrigger() {
        var phases = new Phases(List.of(health("one", 100), phase("crowd", Type.PLAYER_COUNT, 5, "", 0, false), phase("alone", Type.ADD_DEFEATED, 4, "", 0, false),
                phase("after", Type.SKILL_COMPLETED, 2, "burfinal:beam", 0, false), phase("event", Type.CUSTOM_ENCOUNTER_EVENT, 1, "bell", 0, false)));
        now.players = 5;
        assertEquals("crowd", next(phases));
        now.defeated = 4;
        assertEquals("alone", next(phases));
        now.events.put("burfinal:beam", 1);
        assertEquals("-", next(phases));
        now.events.put("burfinal:beam", 2);
        assertEquals("after", next(phases));
        now.events.put("bell", 1);
        assertEquals("event", next(phases));
    }

    /** Two phases whose conditions are both true must not take turns for ever. */
    @Test
    void phasesThatCanReturnDoNotFlicker() {
        var phases = new Phases(List.of(phase("calm", Type.PLAYER_COUNT, 1, "", 0, true), phase("crowd", Type.PLAYER_COUNT, 3, "", 5, true)));
        now.players = 3;
        assertEquals("crowd", next(phases));
        for (int i = 0; i < 5; i++) {
            assertEquals("-", next(phases));
        }
    }

    @Test
    void aBossThatComesBackGoesOnWhereItWas() {
        var phases = new Phases(List.of(health("one", 100), health("two", 60), health("three", 25)));
        phases.restore("two");
        now.health = 40;
        assertEquals("two", phases.current().id());
        assertEquals("-", next(phases));
        now.health = 25;
        assertEquals("three", next(phases));
    }
}
