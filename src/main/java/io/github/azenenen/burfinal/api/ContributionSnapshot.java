package io.github.azenenen.burfinal.api;

/**
 * What a player has done in a fight.
 *
 * @param share    the part of the whole, from 0 to 1
 * @param eligible whether it is enough for a reward
 */
public record ContributionSnapshot(double damage, double tanked, double objectives, int seconds, double share, boolean eligible) {}
