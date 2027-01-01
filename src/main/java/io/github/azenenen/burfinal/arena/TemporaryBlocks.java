package io.github.azenenen.burfinal.arena;

import io.github.azenenen.burfinal.storage.Database;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.block.data.BlockData;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.slf4j.Logger;

/**
 * Blocks that are only changed for a while. What was there before is saved in the database first, so it also comes back after a
 * crash. A block that somebody has changed in the meantime is left alone.
 */
public final class TemporaryBlocks implements Listener {

    private record Place(NamespacedKey world, int x, int y, int z) {
        static Place of(Block block) {
            return new Place(block.getWorld().getKey(), block.getX(), block.getY(), block.getZ());
        }
    }

    private record Waiting(NamespacedKey world, long chunk) {}

    private static final class Change {
        private final String owner;
        private final BlockData before;
        private final BlockData now;
        private long until;
        /** Its time is over, but its chunk was not loaded. */
        private boolean late;

        private Change(String owner, BlockData before, BlockData now, long until) {
            this.owner = owner;
            this.before = before;
            this.now = now;
            this.until = until;
        }
    }

    private final Database database;
    private final Logger logger;
    private final Map<Place, Change> changes = new HashMap<>();
    /** Chunks in which something has to be put back that was not loaded when its time was over. */
    private final Set<Waiting> waiting = new HashSet<>();
    private long tick;

    public TemporaryBlocks(Database database, Logger logger) {
        this.database = database;
        this.logger = logger;
    }

    private record Row(String world, int x, int y, int z, String owner, String before, String now) {}

    /** Reads what a crash has left behind and puts it back. Waits for the database, so only call it while the server starts. */
    public void restoreLeftovers() {
        List<Row> rows;
        try {
            rows = database.submit(sql -> sql.all("SELECT world, x, y, z, owner, original, placed FROM blocks", row -> new Row(row.getString(1), row.getInt(2),
                    row.getInt(3), row.getInt(4), row.getString(5), row.getString(6), row.getString(7)))).join();
        } catch (RuntimeException exception) {
            logger.error("Blocks that were changed for a while could not be read, so they may not be put back.", exception);
            return;
        }
        for (var row : rows) {
            var world = NamespacedKey.fromString(row.world());
            if (world != null) {
                changes.put(new Place(world, row.x(), row.y(), row.z()), new Change(row.owner(), Bukkit.createBlockData(row.before()), Bukkit.createBlockData(row.now()), 0));
            }
        }
        if (!rows.isEmpty()) {
            logger.info("{} blocks from before the restart are put back as soon as their chunks are loaded.", rows.size());
            restore(change -> true);
        }
    }

    /**
     * Changes blocks.
     *
     * @param owner who has changed them, for {@link #restore(String)}
     * @param ticks how long, or 0 until they are restored
     * @return how many were changed. Containers and blocks that are changed already are left out
     */
    public int change(String owner, Collection<Block> blocks, BlockData to, int ticks) {
        var rows = new ArrayList<Row>();
        for (var block : blocks) {
            var place = Place.of(block);
            var known = changes.get(place);
            if (known != null && known.owner.equals(owner) && known.now.equals(to)) {
                known.until = ticks == 0 ? Long.MAX_VALUE : Math.max(known.until, tick + ticks);
                known.late = false;
                continue;
            }
            if (known != null || block.getState(false) instanceof TileState) {
                continue;
            }
            var before = block.getBlockData();
            changes.put(place, new Change(owner, before, to, ticks == 0 ? Long.MAX_VALUE : tick + ticks));
            rows.add(new Row(place.world().asString(), place.x(), place.y(), place.z(), owner, before.getAsString(), to.getAsString()));
            block.setBlockData(to, false);
        }
        if (!rows.isEmpty()) {
            watch(database.submit(sql -> {
                for (var row : rows) {
                    sql.run("INSERT OR REPLACE INTO blocks (world, x, y, z, owner, original, placed) VALUES (?, ?, ?, ?, ?, ?, ?)", row.world(), row.x(), row.y(), row.z(),
                            row.owner(), row.before(), row.now());
                }
                return null;
            }));
        }
        return rows.size();
    }

    /** Puts everything back that somebody has changed, as far as it is loaded. The rest follows when its chunk is loaded. */
    public void restore(String owner) {
        restore(change -> change.owner.equals(owner));
    }

    public boolean has(String owner) {
        return changes.values().stream().anyMatch(change -> change.owner.equals(owner));
    }

    private void restore(Predicate<Change> chosen) {
        var done = new ArrayList<Place>();
        for (var entry : changes.entrySet().stream().filter(entry -> chosen.test(entry.getValue())).toList()) {
            var place = entry.getKey();
            var change = entry.getValue();
            change.late = true;
            var world = Bukkit.getWorld(place.world());
            if (world == null || !world.isChunkLoaded(place.x() >> 4, place.z() >> 4)) {
                waiting.add(new Waiting(place.world(), Chunk.getChunkKey(place.x() >> 4, place.z() >> 4)));
                continue;
            }
            var block = world.getBlockAt(place.x(), place.y(), place.z());
            if (block.getBlockData().equals(change.now)) {
                block.setBlockData(change.before, false);
            }
            changes.remove(place);
            done.add(place);
        }
        if (!done.isEmpty()) {
            watch(database.submit(sql -> {
                for (var place : done) {
                    sql.run("DELETE FROM blocks WHERE world = ? AND x = ? AND y = ? AND z = ?", place.world().asString(), place.x(), place.y(), place.z());
                }
                return null;
            }));
        }
    }

    private void watch(java.util.concurrent.CompletableFuture<?> work) {
        work.exceptionally(failure -> {
            logger.error("Blocks that are changed for a while could not be saved.", failure);
            return null;
        });
    }

    /** Puts back what is over. */
    public void tick() {
        tick++;
        if (tick % 5 == 0 && !changes.isEmpty()) {
            restore(change -> !change.late && change.until <= tick);
        }
    }

    public int size() {
        return changes.size();
    }

    @EventHandler
    public void onLoad(ChunkLoadEvent event) {
        if (!waiting.isEmpty() && waiting.remove(new Waiting(event.getWorld().getKey(), event.getChunk().getChunkKey()))) {
            restore(change -> change.late);
        }
    }

    /** They would be a source of free blocks. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        var change = changes.get(Place.of(event.getBlock()));
        if (change != null && event.getBlock().getBlockData().equals(change.now)) {
            event.setDropItems(false);
            event.setExpToDrop(0);
        }
    }

    /** Puts everything back at once, because the plugin is turned off. */
    public void restoreAll() {
        restore(change -> true);
    }
}
