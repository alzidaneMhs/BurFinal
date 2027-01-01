package io.github.azenenen.burfinal.ai;

import java.util.EnumSet;
import java.util.Set;

/** What a boss is doing. */
public enum AiState {
    IDLE, ACQUIRE_TARGET, CHASE, ATTACK, CASTING, REPOSITION, DEFEND, RECOVER, PHASE_TRANSITION, DEFEATED;

    /** Whether the AI can go to another state. From everywhere it can be interrupted by a new phase and by the end. */
    public boolean canBecome(AiState next) {
        if (this == DEFEATED) {
            return false;
        }
        if (next == this || next == DEFEATED || next == PHASE_TRANSITION || next == IDLE) {
            return true;
        }
        return switch (this) {
            // A skill that was interrupted has no time to recover.
            case CASTING -> next == RECOVER || next == ACQUIRE_TARGET;
            case PHASE_TRANSITION -> next == ACQUIRE_TARGET;
            case RECOVER -> EnumSet.of(ACQUIRE_TARGET, CHASE, REPOSITION).contains(next);
            default -> free().contains(next);
        };
    }

    private static Set<AiState> free() {
        return EnumSet.of(ACQUIRE_TARGET, CHASE, ATTACK, CASTING, REPOSITION, DEFEND, RECOVER);
    }
}
