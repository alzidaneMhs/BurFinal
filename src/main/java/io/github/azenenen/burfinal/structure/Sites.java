package io.github.azenenen.burfinal.structure;

import io.github.azenenen.burfinal.storage.Database;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Chunk;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.generator.structure.GeneratedStructure;
import org.slf4j.Logger;

/**
 * Knows the buildings near players. The world itself remembers where its structures are, so nothing has to be searched:
 * the server is asked once for every chunk that a player enters.
 */
public final class Sites implements Listener {

    /** A building is saved with everything that is known about it. */
    record Row(String id, String structure, String world, int x, int y, int z, int wide, int high, int deep, int rotation, boolean placed) {}

    /** So many chunks can be between the one in which a building begins and one that belongs to it: half of 112 blocks, and the ground around it. */
    private static final int WIDEST = 6;

    private final Grid grid;
    private final Map<String, Blueprint> blueprints;
    private final Database database;
    private final Logger logger;
    private final Map<String, Site> byId = new HashMap<>();
    private final Map<NamespacedKey, Map<Long, List<Site>>> byChunk = new HashMap<>();
    private final List<Site> placed = new ArrayList<>();

    public Sites(Grid grid, Map<String, Blueprint> blueprints, Database database, Logger logger) {
        this.grid = grid;
        this.blueprints = blueprints;
        this.database = database;
        this.logger = logger;
    }

    /** Reads all known buildings. The result belongs on the main thread. */
    public CompletableFuture<Runnable> load() {
        return database.submit(sql -> {
            var rows = sql.all("SELECT id, structure, world, x, y, z, wide, high, deep, rotation, placed FROM sites", row -> new Row(
                    row.getString(1), row.getString(2), row.getString(3), row.getInt(4), row.getInt(5), row.getInt(6), row.getInt(7),
                    row.getInt(8), row.getInt(9), row.getInt(10), row.getInt(11) != 0));
            var progress = new HashMap<String, Map<String, Long>>();
            sql.all("SELECT site, name, value FROM progress", row -> progress.computeIfAbsent(row.getString(1), site -> new HashMap<>())
                    .put(row.getString(2), row.getLong(3)));
            return () -> rows.forEach(row -> add(row, progress.getOrDefault(row.id(), Map.of())));
        });
    }

    private void add(Row row, Map<String, Long> progress) {
        var blueprint = blueprints.get(row.structure());
        var world = NamespacedKey.fromString(row.world());
        if (blueprint == null || world == null || blueprint.high() != row.high()) {
            logger.warn("{} is not used, because this version of BurFinal has another or no structure {}.", row.id(), row.structure());
            return;
        }
        var turn = row.rotation() < 0 ? null : Turn.values()[row.rotation()];
        var site = new Site(blueprint, world, row.x(), row.y(), row.z(), row.wide(), row.deep(), turn, row.placed());
        site.saved(true);
        site.progress().putAll(progress);
        var early = byId.putIfAbsent(site.id(), site);
        if (early != null) {
            // Somebody was there while the file was read. A fight may know that object already, so it stays.
            progress.forEach(early.progress()::putIfAbsent);
            early.saved(true);
            if (early.turn().isEmpty()) {
                early.turn(turn);
            }
            return;
        }
        if (site.placed()) {
            placed.add(site);
            byChunk.clear();
        }
    }

    public Map<String, Blueprint> blueprints() {
        return blueprints;
    }

    public Optional<Site> byId(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    /** Every building that anybody has found, and those that are near a player. */
    public Collection<Site> known() {
        return List.copyOf(byId.values());
    }

    /** The buildings in or right next to a loaded chunk. */
    public List<Site> in(Chunk chunk) {
        var chunks = byChunk.computeIfAbsent(chunk.getWorld().getKey(), world -> new HashMap<>());
        var found = chunks.get(chunk.getChunkKey());
        if (found == null) {
            found = search(chunk);
            chunks.put(chunk.getChunkKey(), found);
        }
        return found;
    }

    /**
     * The same for chunks in which nobody is. Asking the server about them could make it load the chunk in which a building begins, while everybody waits.
     *
     * @return empty if that is not known yet
     */
    public Optional<List<Site>> near(Chunk chunk) {
        var chunks = byChunk.get(chunk.getWorld().getKey());
        var known = chunks == null ? null : chunks.get(chunk.getChunkKey());
        if (known != null) {
            return Optional.of(known);
        }
        for (var start : grid.near(chunk.getWorld(), chunk.getX(), chunk.getZ(), WIDEST)) {
            if (!chunk.getWorld().isChunkLoaded(start.x(), start.z())) {
                return Optional.empty();
            }
        }
        return Optional.of(in(chunk));
    }

    private List<Site> search(Chunk chunk) {
        var world = chunk.getWorld();
        var found = new ArrayList<Site>();
        try {
            var registry = RegistryAccess.registryAccess().getRegistry(RegistryKey.STRUCTURE);
            for (var structure : chunk.getStructures()) {
                var key = registry.getKey(structure.getStructure());
                var blueprint = key == null ? null : blueprints.get(key.asString());
                if (blueprint != null) {
                    found.add(generated(blueprint, world.getKey(), structure));
                }
            }
        } catch (RuntimeException exception) {
            logger.warn("The structures in chunk {} {} of {} could not be read.", chunk.getX(), chunk.getZ(), world.getKey(), exception);
        }
        int left = chunk.getX() << 4;
        int front = chunk.getZ() << 4;
        for (var site : placed) {
            if (site.world().equals(world.getKey()) && site.overlaps(left - 8, Integer.MIN_VALUE, front - 8, left + 23, Integer.MAX_VALUE, front + 23)) {
                found.add(site);
            }
        }
        return found.isEmpty() ? List.of() : List.copyOf(found);
    }

    /**
     * The box of the whole structure is larger than the building, because it includes the ground that was changed. So the pieces count. After those of the building
     * come the yards in front of its doors.
     */
    private Site generated(Blueprint blueprint, NamespacedKey world, GeneratedStructure structure) {
        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;
        for (var piece : structure.getPieces().stream().limit(blueprint.templates().size()).toList()) {
            var box = piece.getBoundingBox();
            minX = Math.min(minX, box.getMinX());
            minY = Math.min(minY, box.getMinY());
            minZ = Math.min(minZ, box.getMinZ());
            maxX = Math.max(maxX, box.getMaxX());
            maxZ = Math.max(maxZ, box.getMaxZ());
        }
        // Only which side is the longer one counts. Comparing sizes would fail for buildings that are 46 by 45 blocks large.
        var sideways = blueprint.wide() != blueprint.deep() && maxX - minX > maxZ - minZ != blueprint.wide() > blueprint.deep();
        var site = new Site(blueprint, world, (int) Math.floor(minX), (int) Math.floor(minY), (int) Math.floor(minZ),
                sideways ? blueprint.deep() : blueprint.wide(), sideways ? blueprint.wide() : blueprint.deep(), null, false);
        var known = byId.putIfAbsent(site.id(), site);
        return known == null ? site : known;
    }

    /** Finds out how a building was turned, as far as its blocks are loaded. */
    public Optional<Turn> turn(Site site, World world) {
        if (site.turn().isEmpty()) {
            detect(site, world, (x, z) -> world.isChunkLoaded(x, z)).ifPresent(turn -> {
                site.turn(turn);
                if (site.saved()) {
                    save(site);
                }
            });
        }
        return site.turn();
    }

    /** Whether the chunk with these coordinates can be looked at. */
    interface Loaded {
        boolean test(int x, int z);
    }

    static Optional<Turn> detect(Site site, World world, Loaded loaded) {
        var blueprint = site.blueprint();
        var possible = EnumSet.allOf(Turn.class);
        if (blueprint.wide() != blueprint.deep()) {
            possible.removeIf(turn -> turn.sideways() != (site.wide() == blueprint.deep()));
        }
        Turn best = null;
        double most = 0;
        double second = 0;
        for (var turn : possible) {
            int seen = 0;
            int right = 0;
            for (var print : blueprint.prints()) {
                var block = site.block(world, print.spot(), turn);
                if (loaded.test(block.getX() >> 4, block.getZ() >> 4)) {
                    seen++;
                    right += block.getType() == print.block() ? 1 : 0;
                }
            }
            var share = seen < 6 ? 0 : (double) right / seen;
            if (share > most) {
                second = most;
                most = share;
                best = turn;
            } else {
                second = Math.max(second, share);
            }
        }
        // Players may have taken some of the blocks already.
        return most >= 0.5 && most - second >= 0.25 ? Optional.of(best) : Optional.empty();
    }

    /** Makes the server remember a building. */
    public void save(Site site) {
        site.saved(true);
        var rotation = site.turn().map(Turn::ordinal).orElse(-1);
        var high = site.blueprint().high();
        watch(database.submit(sql -> sql.run("""
                INSERT INTO sites (id, structure, world, x, y, z, wide, high, deep, rotation, placed, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT (id) DO UPDATE SET rotation = excluded.rotation""",
                site.id(), site.blueprint().id(), site.world().asString(), site.x(), site.y(), site.z(), site.wide(), high, site.deep(), rotation,
                site.placed() ? 1 : 0, System.currentTimeMillis())), site);
    }

    /** Remembers something about a building. The value 0 forgets it. */
    public void progress(Site site, String name, long value) {
        if (!site.saved()) {
            save(site);
        }
        if (value == 0) {
            site.progress().remove(name);
            watch(database.submit(sql -> sql.run("DELETE FROM progress WHERE site = ? AND name = ?", site.id(), name)), site);
        } else {
            site.progress().put(name, value);
            watch(database.submit(sql -> sql.run("INSERT INTO progress (site, name, value) VALUES (?, ?, ?) "
                    + "ON CONFLICT (site, name) DO UPDATE SET value = excluded.value", site.id(), name, value)), site);
        }
    }

    /** Forgets everything about a building whose name begins with this. */
    public void forget(Site site, String prefix) {
        for (var name : List.copyOf(site.progress().keySet())) {
            if (name.startsWith(prefix)) {
                progress(site, name, 0);
            }
        }
    }

    private void watch(CompletableFuture<?> work, Site site) {
        work.exceptionally(failure -> {
            logger.error("{} could not be saved.", site.id(), failure);
            return null;
        });
    }

    /** Adds a building that a command has placed. */
    Site place(Blueprint blueprint, NamespacedKey world, int x, int y, int z, Turn turn) {
        var site = new Site(blueprint, world, x, y, z, turn.sideways() ? blueprint.deep() : blueprint.wide(),
                turn.sideways() ? blueprint.wide() : blueprint.deep(), turn, true);
        byId.put(site.id(), site);
        placed.add(site);
        byChunk.remove(world);
        save(site);
        return site;
    }

    /** Forgets a building that was placed by a command. */
    void remove(Site site) {
        byId.remove(site.id());
        placed.remove(site);
        byChunk.remove(site.world());
        watch(database.submit(sql -> {
            for (var table : List.of("progress", "loot", "snapshots")) {
                sql.run("DELETE FROM " + table + " WHERE site = ?", site.id());
            }
            sql.run("DELETE FROM loot_periods WHERE scope = ?", site.id());
            return sql.run("DELETE FROM sites WHERE id = ?", site.id());
        }), site);
    }

    @EventHandler
    public void onChunkUnload(ChunkUnloadEvent event) {
        var chunks = byChunk.get(event.getWorld().getKey());
        if (chunks != null) {
            var sites = chunks.remove(event.getChunk().getChunkKey());
            if (sites != null) {
                // Buildings that nobody has entered are found again when somebody comes back.
                sites.stream().filter(site -> !site.saved()).forEach(site -> byId.remove(site.id()));
            }
        }
    }

    @EventHandler
    public void onWorldUnload(WorldUnloadEvent event) {
        byChunk.remove(event.getWorld().getKey());
    }

    /** For tests and commands: how many chunks are remembered at the moment. */
    public int chunks() {
        return byChunk.values().stream().mapToInt(Map::size).sum();
    }
}
