package io.github.azenenen.burfinal.api;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

/**
 * The door to BurFinal for other plugins. Get it with
 * {@code Bukkit.getServicesManager().load(BurFinalApi.class)}.
 *
 * <p>All methods have to be called on the main thread, and all events are called there. IDs are written with their namespace,
 * for example {@code burfinal:null_herald}. What is returned are snapshots; they stay as they were.
 *
 * <p>Within one major version nothing is removed or changed in a way that breaks plugins that were built against it.
 */
public interface BurFinalApi {

    /** The version of this interface. */
    String API_VERSION = "1.0.0";

    /** The version that the server really has. */
    default String version() {
        return API_VERSION;
    }

    /** All bosses that can be used, also those that are not there at the moment. */
    Collection<BossInfo> bosses();

    Optional<BossInfo> boss(String id);

    /** The IDs of all fights that have a file. */
    Collection<String> encounters();

    Collection<StructureInfo> structures();

    Optional<StructureInfo> structure(String id);

    /** The structure at a place, if there is one that the server knows about. */
    Optional<StructureInfo> structureAt(Location location);

    /** Every boss that is alive. */
    Collection<BossSnapshot> activeBosses();

    Optional<BossSnapshot> activeBoss(UUID id);

    /** The boss whose entity this is. */
    Optional<BossSnapshot> bossOf(Entity entity);

    /** Every fight that is going on. */
    Collection<EncounterSnapshot> activeEncounters();

    Optional<EncounterSnapshot> activeEncounter(UUID id);

    /** The fight that a player takes part in. */
    Optional<EncounterSnapshot> encounterOf(Player player);

    /** Whether a player has already found a structure. Only known for players on the server. */
    boolean hasDiscovered(Player player, String structure);

    /**
     * Lets a boss appear. The same limits and checks apply as for the command.
     *
     * @throws IllegalArgumentException if there is no such boss
     * @throws ApiException             if it cannot appear there, with the reason as its message
     */
    EncounterSnapshot spawnBoss(String boss, Location location) throws ApiException;

    /**
     * Ends a fight without a winner or rewards.
     *
     * @return whether there was such a fight
     */
    boolean cancelEncounter(UUID id);

    /**
     * Tells a fight that something has happened. Phases with the trigger {@code CUSTOM_ENCOUNTER_EVENT} can wait for it.
     *
     * @param name letters, digits, hyphens, underscores and dots, at most 64 of them
     * @return whether there was such a fight
     * @throws IllegalArgumentException if the name is not valid
     */
    boolean triggerEvent(UUID encounter, String name);
}
