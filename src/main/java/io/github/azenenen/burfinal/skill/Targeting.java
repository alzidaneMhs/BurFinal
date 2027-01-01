package io.github.azenenen.burfinal.skill;

/** Whom or what a skill is aimed at when the boss begins it. */
public enum Targeting {
    /** The boss itself. */
    SELF,
    CURRENT_TARGET,
    NEAREST_PLAYER,
    FARTHEST_PLAYER,
    HIGHEST_THREAT,
    LOWEST_HEALTH_PLAYER,
    RANDOM_VALID_PLAYER,
    /** Everybody in an area around the boss. */
    AREA_AROUND_BOSS,
    /** Everybody in an area where the target is at the beginning. */
    AREA_AT_TARGET,
    /** Everybody in an area at a place of the arena. */
    FIXED_LOCATION,
    /** Everybody who takes part in the fight. */
    ENCOUNTER_PARTICIPANTS;

    /** Whether it hits whoever is in an area later, and not somebody who was chosen at the beginning. */
    public boolean area() {
        return this == AREA_AROUND_BOSS || this == AREA_AT_TARGET || this == FIXED_LOCATION;
    }

    /** Whether it needs a player to aim at. */
    public boolean needsPlayer() {
        return this != SELF && this != AREA_AROUND_BOSS && this != FIXED_LOCATION && this != ENCOUNTER_PARTICIPANTS;
    }
}
