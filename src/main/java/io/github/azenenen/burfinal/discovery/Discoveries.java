package io.github.azenenen.burfinal.discovery;

import io.github.azenenen.burfinal.storage.Database;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import org.bukkit.entity.Player;
import org.slf4j.Logger;

/** Remembers what every player has already found. Only those of players on the server are in memory. */
public final class Discoveries {

    /** {@code FIGHT}: encounters that a player has helped to win. {@code STORY}: inscriptions they have read. {@code GUIDE}: what was explained to them. */
    public enum Kind { STRUCTURE, BIOME, FIGHT, STORY, GUIDE }

    private final Database database;
    private final Executor mainThread;
    private final Logger logger;
    private final Map<UUID, Map<String, Long>> found = new HashMap<>();
    private final Set<UUID> here = new HashSet<>();

    public Discoveries(Database database, Executor mainThread, Logger logger) {
        this.database = database;
        this.mainThread = mainThread;
        this.logger = logger;
    }

    /** Call this when a player joins. Until it is done, nothing counts as found or new. */
    public CompletableFuture<Void> load(UUID player) {
        here.add(player);
        return database.submit(sql -> {
            var all = new HashMap<String, Long>();
            sql.all("SELECT kind, name, at FROM discoveries WHERE player = ?", row -> all.put(row.getString(1) + "/" + row.getString(2), row.getLong(3)),
                    player.toString());
            // Victories are stored with the fights already.
            sql.all("SELECT encounters.definition, encounters.ended_at FROM contributions JOIN encounters ON encounters.id = contributions.encounter "
                    + "WHERE contributions.player = ? AND encounters.state = 'COMPLETED'", row -> all.put(Kind.FIGHT + "/" + row.getString(1), row.getLong(2)), player.toString());
            return all;
        }).thenAcceptAsync(all -> {
            // They may have left again while it was read.
            if (here.contains(player)) {
                found.put(player, all);
            }
        }, mainThread).exceptionally(failure -> {
            logger.error("The discoveries of {} could not be read. They will find nothing new until they join again.", player, failure);
            return null;
        });
    }

    public void unload(UUID player) {
        here.remove(player);
        found.remove(player);
    }

    public boolean loaded(UUID player) {
        return found.containsKey(player);
    }

    public boolean has(UUID player, Kind kind, String name) {
        return found.getOrDefault(player, Map.of()).containsKey(kind + "/" + name);
    }

    /** How many different things of a kind a player has found. */
    public int count(UUID player, Kind kind) {
        return (int) found.getOrDefault(player, Map.of()).keySet().stream().filter(name -> name.startsWith(kind + "/")).count();
    }

    public List<String> names(UUID player, Kind kind) {
        return found.getOrDefault(player, Map.of()).keySet().stream().filter(name -> name.startsWith(kind + "/"))
                .map(name -> name.substring(kind.name().length() + 1)).sorted().toList();
    }

    /** Notes a victory. It is stored together with the fight, so there is nothing to write. */
    public void won(UUID player, String encounter) {
        var all = found.get(player);
        if (all != null) {
            all.put(Kind.FIGHT + "/" + encounter, System.currentTimeMillis());
        }
    }

    /** What a visit means. */
    public enum Visit { FIRST, AGAIN, KNOWN }

    /**
     * Notes that a player is somewhere.
     *
     * @param repeatAfter milliseconds after which it counts as found again, or 0 for never
     */
    public Visit visit(Player player, Kind kind, String name, long repeatAfter) {
        var all = found.get(player.getUniqueId());
        if (all == null) {
            return Visit.KNOWN;
        }
        var now = System.currentTimeMillis();
        var last = all.get(kind + "/" + name);
        if (last != null && (repeatAfter == 0 || now - last < repeatAfter)) {
            return Visit.KNOWN;
        }
        all.put(kind + "/" + name, now);
        database.submit(sql -> sql.run("INSERT INTO discoveries (player, kind, name, at) VALUES (?, ?, ?, ?) "
                + "ON CONFLICT (player, kind, name) DO UPDATE SET at = excluded.at", player.getUniqueId().toString(), kind.name(), name, now))
                .exceptionally(failure -> {
                    logger.error("The discovery {} of {} could not be saved.", name, player.getName(), failure);
                    return null;
                });
        return last == null ? Visit.FIRST : Visit.AGAIN;
    }
}
