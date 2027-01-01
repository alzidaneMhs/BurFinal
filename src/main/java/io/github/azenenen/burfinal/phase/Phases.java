package io.github.azenenen.burfinal.phase;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Finds out which phase a boss should be in. */
public final class Phases {

    private final List<Phase> all;
    private final Set<String> visited = new HashSet<>();
    private Phase current;

    /** The first phase in the list is the one a boss begins with. */
    public Phases(List<Phase> all) {
        this.all = List.copyOf(all);
        this.current = this.all.getFirst();
        visited.add(current.id());
    }

    public Phase current() {
        return current;
    }

    public int number() {
        return all.indexOf(current) + 1;
    }

    public int count() {
        return all.size();
    }

    /** The phase that has to begin now, if any. It then counts as begun, so nobody gets it a second time. */
    public Optional<Phase> next(Phase.Situation situation) {
        Phase best = null;
        for (var phase : all) {
            if (phase == current || visited.contains(phase.id()) && !phase.revisit() || !phase.trigger().test(situation)) {
                continue;
            }
            // Something that lies behind a phase with a lower limit must not come back when both limits are met.
            if (phase.revisit() && visited.contains(phase.id()) && phase.priority() <= current.priority()) {
                continue;
            }
            if (best == null || phase.priority() > best.priority()) {
                best = phase;
            }
        }
        if (best == null) {
            return Optional.empty();
        }
        if (best.trigger().type() == Phase.Trigger.Type.HEALTH_PERCENT) {
            best = deepest(best, situation);
        }
        enter(best);
        return Optional.of(best);
    }

    /** One strong hit can pass several limits. Then only the last of these phases begins. */
    private Phase deepest(Phase best, Phase.Situation situation) {
        for (var phase : all) {
            if (phase.trigger().type() == Phase.Trigger.Type.HEALTH_PERCENT && phase.priority() == best.priority() && !visited.contains(phase.id())
                    && phase.trigger().test(situation) && phase.trigger().value() < best.trigger().value()) {
                visited.add(best.id());
                best = phase;
            }
        }
        return best;
    }

    private void enter(Phase phase) {
        current = phase;
        visited.add(phase.id());
    }

    /** Puts a boss that comes back into the phase it was in. */
    public void restore(String id) {
        for (var phase : all) {
            visited.add(phase.id());
            if (phase.id().equals(id)) {
                current = phase;
                return;
            }
        }
    }
}
