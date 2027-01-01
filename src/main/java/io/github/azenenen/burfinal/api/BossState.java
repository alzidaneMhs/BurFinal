package io.github.azenenen.burfinal.api;

import java.util.EnumSet;
import java.util.Set;

/** The life of a boss. */
public enum BossState {
    /** It exists in memory only. */
    CREATED,
    /** Its entity is being created. */
    SPAWNING,
    /** It waits for players. */
    ACTIVE,
    /** It fights. */
    ENGAGED,
    /** It changes its phase and cannot be hurt. */
    PHASE_TRANSITION,
    /** Players have won. */
    DEFEATED,
    /** It leaves without having been defeated. */
    DESPAWNING,
    /** Nothing of it is left. */
    REMOVED;

    /** Whether a boss can go from this state to another one. */
    public boolean canBecome(BossState next) {
        return following().contains(next);
    }

    private Set<BossState> following() {
        return switch (this) {
            case CREATED -> EnumSet.of(SPAWNING, REMOVED);
            case SPAWNING -> EnumSet.of(ACTIVE, DESPAWNING, REMOVED);
            case ACTIVE -> EnumSet.of(ENGAGED, PHASE_TRANSITION, DEFEATED, DESPAWNING);
            case ENGAGED -> EnumSet.of(ACTIVE, PHASE_TRANSITION, DEFEATED, DESPAWNING);
            case PHASE_TRANSITION -> EnumSet.of(ACTIVE, ENGAGED, DEFEATED, DESPAWNING);
            case DEFEATED, DESPAWNING -> EnumSet.of(REMOVED);
            case REMOVED -> EnumSet.noneOf(BossState.class);
        };
    }

    /** Whether it can fight or wait for a fight. */
    public boolean alive() {
        return this == ACTIVE || this == ENGAGED || this == PHASE_TRANSITION;
    }
}
