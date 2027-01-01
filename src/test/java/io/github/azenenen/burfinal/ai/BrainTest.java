package io.github.azenenen.burfinal.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.config.Node;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The decisions of a boss, without a world. */
class BrainTest {

    /** What is possible at the moment, and what the brain has done. */
    private static final class Body implements Brain.Body {
        private final Set<String> possible = new HashSet<>(Set.of("target"));
        private final List<String> done = new ArrayList<>();
        private double health = 100;

        private boolean can(String name) {
            if (possible.contains(name)) {
                done.add(name);
                return true;
            }
            return false;
        }

        @Override
        public boolean transitioning() {
            return possible.contains("transition");
        }

        @Override
        public boolean casting() {
            return possible.contains("casting");
        }

        @Override
        public boolean recovering() {
            return possible.contains("recovering");
        }

        @Override
        public boolean findTarget() {
            done.add("look");
            return possible.contains("target");
        }

        @Override
        public boolean strayed() {
            return possible.contains("strayed");
        }

        @Override
        public void goHome() {
            done.add("home");
        }

        @Override
        public void hold() {
            done.add("hold");
        }

        @Override
        public boolean useSkill() {
            return can("skill");
        }

        @Override
        public boolean defend() {
            return can("defend");
        }

        @Override
        public boolean reposition(double chance) {
            return can("reposition");
        }

        @Override
        public boolean melee() {
            return can("melee");
        }

        @Override
        public boolean chase() {
            return can("chase");
        }

        @Override
        public double health() {
            return health;
        }
    }

    private final Body body = new Body();
    private final List<String> steps = new ArrayList<>();
    private Brain brain;
    private long now;

    @BeforeEach
    void create() throws InvalidConfigurationException {
        var yaml = new YamlConfiguration();
        yaml.loadFromString("order: [SKILL, DEFEND, MELEE, CHASE]\ndecision-interval: 1t\ndefend-below: 30\n");
        var problems = new ArrayList<io.github.azenenen.burfinal.config.Problem>();
        brain = new Brain(body, AiProfile.read(new Node(yaml, "ai.yml", "", problems), null), steps::add);
    }

    private AiState think() {
        body.done.clear();
        brain.wake();
        brain.tick(now += 5, 0);
        return brain.state();
    }

    @Test
    void theOrderOfTheFileDecides() {
        body.possible.addAll(Set.of("skill", "melee", "chase"));
        assertEquals(AiState.CASTING, think());
        assertFalse(body.done.contains("melee"));
        body.possible.remove("skill");
        body.possible.add("recovering");
        assertEquals(AiState.RECOVER, think());
        body.possible.remove("recovering");
        assertEquals(AiState.ATTACK, think());
        body.possible.remove("melee");
        assertEquals(AiState.CHASE, think());
        body.possible.remove("chase");
        assertEquals(AiState.ACQUIRE_TARGET, think());
        assertTrue(body.done.contains("hold"));
    }

    @Test
    void nothingInterruptsASkillButANewPhase() {
        body.possible.addAll(Set.of("skill", "melee"));
        think();
        body.possible.remove("skill");
        body.possible.add("casting");
        assertEquals(AiState.CASTING, think());
        assertEquals(List.of(), body.done, "it does not even look for somebody else");
        body.possible.add("transition");
        assertEquals(AiState.PHASE_TRANSITION, think());
        body.possible.removeAll(Set.of("transition", "casting"));
        assertEquals(AiState.ATTACK, think());
    }

    @Test
    void withoutATargetItGoesHome() {
        body.possible.remove("target");
        assertEquals(AiState.IDLE, think());
        assertTrue(body.done.contains("home"));
        body.possible.addAll(Set.of("target", "strayed", "chase"));
        assertEquals(AiState.IDLE, think(), "too far away");
        body.possible.remove("strayed");
        assertEquals(AiState.CHASE, think());
    }

    @Test
    void itDefendsItselfOnlyWhenItIsWeak() {
        body.possible.addAll(Set.of("defend", "chase"));
        assertEquals(AiState.CHASE, think());
        body.health = 1;
        assertEquals(AiState.DEFEND, think());
    }

    @Test
    void afterItsDefeatNothingHappens() {
        body.possible.add("chase");
        brain.defeated();
        assertEquals(AiState.DEFEATED, think());
        assertEquals(List.of(), body.done);
    }

    /** Whatever happens, every single step is one that is allowed. */
    @Test
    void everyStepIsAllowed() {
        var random = new java.util.Random(7);
        var all = List.of("transition", "casting", "recovering", "strayed", "target", "skill", "defend", "reposition", "melee", "chase");
        for (int i = 0; i < 5_000; i++) {
            body.possible.clear();
            all.stream().filter(name -> random.nextInt(3) == 0 || name.equals("target")).forEach(body.possible::add);
            body.health = random.nextInt(100);
            think();
        }
        assertTrue(steps.size() > 1_000);
        for (var step : steps) {
            var ends = step.split(" -> ");
            assertTrue(AiState.valueOf(ends[0]).canBecome(AiState.valueOf(ends[1])), step);
        }
        for (var state : AiState.values()) {
            assertFalse(state != AiState.DEFEATED && AiState.DEFEATED.canBecome(state));
            assertTrue(state.canBecome(AiState.DEFEATED) || state == AiState.DEFEATED);
        }
    }
}
