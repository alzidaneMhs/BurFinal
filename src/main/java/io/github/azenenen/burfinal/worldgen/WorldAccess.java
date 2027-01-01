package io.github.azenenen.burfinal.worldgen;

import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.spawn.SafeSpot;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.persistence.PersistentDataType;

/** Brings players into the worlds of BurFinal and back to where they came from. */
public final class WorldAccess {

    private static final NamespacedKey BACK = new NamespacedKey(Node.NAMESPACE, "came_from");

    /** How many places are tried before giving up. */
    private static final int TRIES = 40;

    /** Blocks between two tries. */
    private static final int STEP = 96;

    private final Server server;
    private final Map<NamespacedKey, Location> arrivals = new HashMap<>();

    public WorldAccess(Server server) {
        this.server = server;
    }

    /** @return whether the player is there now */
    public CompletableFuture<Boolean> enter(Player player, World world) {
        return arrival(world).thenCompose(place -> {
            if (place.isEmpty() || !player.isOnline()) {
                return CompletableFuture.completedFuture(false);
            }
            remember(player);
            return player.teleportAsync(place.get(), PlayerTeleportEvent.TeleportCause.COMMAND);
        });
    }

    /** Notes where a player is, unless they are in a world of BurFinal already. */
    public void remember(Player player) {
        var from = player.getLocation();
        if (!WorldgenKeys.ours(from.getWorld().getKey())) {
            player.getPersistentDataContainer().set(BACK, PersistentDataType.STRING, from.getWorld().getKey() + ";" + from.getX() + ";" + from.getY() + ";" + from.getZ() + ";"
                    + from.getYaw());
        }
    }

    /** Brings a player to where they were before, or to the spawn of the server. */
    public CompletableFuture<Boolean> leave(Player player) {
        var spawn = server.getWorlds().getFirst().getSpawnLocation();
        var wanted = back(player.getPersistentDataContainer().get(BACK, PersistentDataType.STRING)).orElse(spawn);
        return wanted.getWorld().getChunkAtAsync(wanted).thenCompose(chunk -> {
            // Somebody may have built or dug there in the meantime.
            var place = SafeSpot.near(wanted, 0.6, 1.8, 6, 8, true, spot -> true).orElse(spawn);
            return player.teleportAsync(place, PlayerTeleportEvent.TeleportCause.COMMAND);
        });
    }

    private Optional<Location> back(String text) {
        if (text == null) {
            return Optional.empty();
        }
        var parts = text.split(";");
        try {
            var key = NamespacedKey.fromString(parts[0]);
            var world = key == null ? null : server.getWorld(key);
            return world == null ? Optional.empty()
                    : Optional.of(new Location(world, Double.parseDouble(parts[1]), Double.parseDouble(parts[2]), Double.parseDouble(parts[3]), Float.parseFloat(parts[4]), 0));
        } catch (NumberFormatException | ArrayIndexOutOfBoundsException exception) {
            return Optional.empty();
        }
    }

    /** A safe place near the middle of a world. It stays the same until the next start. */
    private CompletableFuture<Optional<Location>> arrival(World world) {
        var known = arrivals.get(world.getKey());
        if (known != null) {
            return known.getWorld().getChunkAtAsync(known).thenCompose(chunk -> SafeSpot.fits(known, 0.6, 1.8, true)
                    ? CompletableFuture.completedFuture(Optional.of(known)) : search(world, 0));
        }
        return search(world, 0);
    }

    private CompletableFuture<Optional<Location>> search(World world, int number) {
        if (number >= TRIES) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        // Places on a spiral around the middle, each one a bit further away.
        var angle = number * 2.4;
        var far = STEP * Math.sqrt(number);
        int x = (int) Math.round(Math.cos(angle) * far);
        int z = (int) Math.round(Math.sin(angle) * far);
        return world.getChunkAtAsync(x >> 4, z >> 4).thenCompose(chunk -> {
            // The middle of the chunk, so that everything around it is loaded.
            int middleX = (chunk.getX() << 4) + 8;
            int middleZ = (chunk.getZ() << 4) + 8;
            int y = world.getHighestBlockYAt(middleX, middleZ, HeightMap.MOTION_BLOCKING_NO_LEAVES) + 1;
            var found = y <= world.getMinHeight() + 1 ? Optional.<Location>empty()
                    : SafeSpot.near(new Location(world, middleX, y, middleZ), 0.6, 1.8, 6, 6, true, spot -> !spot.getBlock().isLiquid() && !spot.clone().subtract(0, 1, 0).getBlock().isLiquid());
            if (found.isPresent()) {
                arrivals.put(world.getKey(), found.get());
                return CompletableFuture.completedFuture(found);
            }
            return search(world, number + 1);
        });
    }
}
