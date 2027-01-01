package io.github.azenenen.burfinal.api;

import java.util.EnumSet;
import java.util.Set;

/** The course of a fight. */
public enum EncounterState {
    /** Seals, guards or a countdown come before the boss. */
    PREPARING,
    ACTIVE,
    /** Nobody is there at the moment. The boss keeps its health and waits. */
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED,
    /** Everything that belongs to the fight is being removed. */
    CLEANING_UP;

    public boolean canBecome(EncounterState next) {
        return following().contains(next);
    }

    private Set<EncounterState> following() {
        return switch (this) {
            case PREPARING -> EnumSet.of(ACTIVE, PAUSED, FAILED, CANCELLED);
            case ACTIVE -> EnumSet.of(PAUSED, COMPLETED, FAILED, CANCELLED);
            case PAUSED -> EnumSet.of(PREPARING, ACTIVE, FAILED, CANCELLED);
            case COMPLETED, FAILED, CANCELLED -> EnumSet.of(CLEANING_UP);
            case CLEANING_UP -> EnumSet.noneOf(EncounterState.class);
        };
    }

    /** Whether the fight is still going on. */
    public boolean running() {
        return this == PREPARING || this == ACTIVE || this == PAUSED;
    }
}
