package io.github.azenenen.burfinal.api;

import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;

/**
 * What a boss was like at one moment. It does not change afterwards.
 *
 * @param definition  the ID of its file, for example {@code burfinal:null_herald}
 * @param entity      its entity, or {@code null} while its chunk is not loaded
 * @param phaseNumber counts from 1
 */
public record BossSnapshot(UUID id, String definition, Component name, BossCategory category, BossState state, double health, double maxHealth, String phase,
                           int phaseNumber, int phases, UUID encounter, UUID entity, Location location) {

    /** A copy, so that nobody can change this snapshot. */
    @Override
    public Location location() {
        return location.clone();
    }
}
