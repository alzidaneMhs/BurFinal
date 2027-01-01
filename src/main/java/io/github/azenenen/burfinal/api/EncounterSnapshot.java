package io.github.azenenen.burfinal.api;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.NamespacedKey;

/**
 * What a fight was like at one moment. It does not change afterwards.
 *
 * @param definition   the ID of its file, or of the boss if it was started without one
 * @param site         the building in which it takes place, or {@code null}
 * @param participants everybody who has taken part, with what they have done
 */
public record EncounterSnapshot(UUID id, String definition, EncounterState state, NamespacedKey world, String site, Instant started, List<BossSnapshot> bosses,
                                Map<UUID, ContributionSnapshot> participants) {

    public EncounterSnapshot {
        bosses = List.copyOf(bosses);
        participants = Map.copyOf(participants);
    }
}
