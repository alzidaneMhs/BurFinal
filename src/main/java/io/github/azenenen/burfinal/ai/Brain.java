package io.github.azenenen.burfinal.ai;

import io.github.azenenen.burfinal.ai.AiProfile.Step;
import java.util.ArrayList;
import java.util.function.Consumer;

/**
 * Decides what a boss does. It thinks every few ticks, and at once after something important. The tree is built from the profile:
 * things that cannot be interrupted come first, then the steps in the order of the file.
 */
public final class Brain {

    /** What the brain can ask and do. Everything that returns a value tells whether it was possible. */
    public interface Body {
        boolean transitioning();

        boolean casting();

        boolean recovering();

        /** Looks for a target again. */
        boolean findTarget();

        boolean strayed();

        void goHome();

        void hold();

        boolean useSkill();

        boolean defend();

        boolean reposition(double chance);

        boolean melee();

        boolean chase();

        double health();
    }

    private final Body body;
    private final Consumer<String> trace;
    private AiProfile profile;
    private Behavior<Brain> tree;
    private AiState state = AiState.IDLE;
    private boolean awake;
    private long lastLook = Long.MIN_VALUE / 2;
    private long now;
    private boolean target;

    /** @param trace is told about every change, for debugging */
    public Brain(Body body, AiProfile profile, Consumer<String> trace) {
        this.body = body;
        this.trace = trace;
        profile(profile);
    }

    public void profile(AiProfile next) {
        profile = next;
        var steps = new ArrayList<Behavior<Brain>>();
        steps.add(Behavior.all(Behavior.when(brain -> brain.body.transitioning()), become(AiState.PHASE_TRANSITION)));
        steps.add(Behavior.all(Behavior.when(brain -> brain.body.casting()), become(AiState.CASTING)));
        steps.add(Behavior.all(Behavior.when(brain -> brain.body.recovering()), become(AiState.RECOVER), Behavior.act(brain -> brain.body.hold())));
        steps.add(Behavior.all(Behavior.when(brain -> brain.body.strayed()), become(AiState.IDLE), Behavior.act(brain -> brain.body.goHome())));
        steps.add(Behavior.all(Behavior.when(brain -> !brain.look()), become(AiState.IDLE), Behavior.act(brain -> brain.body.goHome())));
        for (var step : next.order()) {
            steps.add(step(step));
        }
        steps.add(Behavior.all(become(AiState.ACQUIRE_TARGET), Behavior.act(brain -> brain.body.hold())));
        tree = Behavior.first(steps);
    }

    private static Behavior<Brain> step(Step step) {
        return switch (step) {
            case SKILL -> Behavior.all(Behavior.when(brain -> brain.body.useSkill()), become(AiState.CASTING));
            case DEFEND -> Behavior.all(Behavior.when(brain -> brain.body.health() < brain.profile.defendBelow() && brain.body.defend()), become(AiState.DEFEND));
            case REPOSITION -> Behavior.all(Behavior.when(brain -> brain.body.reposition(brain.profile.reposition())), become(AiState.REPOSITION));
            case MELEE -> Behavior.all(Behavior.when(brain -> brain.body.melee()), become(AiState.ATTACK));
            case CHASE -> Behavior.all(Behavior.when(brain -> brain.body.chase()), become(AiState.CHASE));
        };
    }

    private static Behavior<Brain> become(AiState next) {
        return Behavior.act(brain -> brain.enter(next));
    }

    private void enter(AiState next) {
        if (next != state && state != AiState.DEFEATED) {
            // Between two unrelated things lies a moment in which it looks for its target.
            if (!state.canBecome(next)) {
                trace.accept(state + " -> ACQUIRE_TARGET");
                state = AiState.ACQUIRE_TARGET;
            }
            trace.accept(state + " -> " + next);
            state = next;
        }
    }

    private boolean look() {
        if (now - lastLook >= profile.refresh() || awake || !target) {
            lastLook = now;
            target = body.findTarget();
        }
        return target;
    }

    /** Something has happened that cannot wait for the next decision. */
    public void wake() {
        awake = true;
    }

    /** @param offset spreads the decisions of several bosses over different ticks */
    public void tick(long now, int offset) {
        this.now = now;
        if (state != AiState.DEFEATED && (awake || (now + offset) % profile.decide() == 0)) {
            tree.run(this);
            awake = false;
        }
    }

    public void defeated() {
        enter(AiState.DEFEATED);
    }

    public AiState state() {
        return state;
    }

    public AiProfile profile() {
        return profile;
    }
}
