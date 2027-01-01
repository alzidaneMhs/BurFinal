package io.github.azenenen.burfinal.structure;

import io.github.azenenen.burfinal.storage.Database;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.TileState;
import org.bukkit.block.data.BlockData;
import org.slf4j.Logger;

/**
 * Builds a structure by command and takes it away again. What was there before is saved first. Only the structures of the plugin
 * can be built, so a command can never bring in a file or data from somewhere else.
 */
public final class StructurePlacer {

    /** What would happen, or why it cannot. */
    public record Plan(Blueprint blueprint, World world, int x, int y, int z, Turn turn, List<String> problems) {
        public int wide() {
            return turn.sideways() ? blueprint.deep() : blueprint.wide();
        }

        public int deep() {
            return turn.sideways() ? blueprint.wide() : blueprint.deep();
        }
    }

    /** Blocks between two looks at the clock. */
    private static final int STEP = 64;

    private final Sites sites;
    private final Works works;
    private final Database database;
    private final Executor mainThread;
    private final Logger logger;

    public StructurePlacer(Sites sites, Works works, Database database, Executor mainThread, Logger logger) {
        this.sites = sites;
        this.works = works;
        this.database = database;
        this.mainThread = mainThread;
        this.logger = logger;
    }

    /**
     * Checks a place without changing anything.
     *
     * @param ground the block on which somebody would stand in front of the building, in the middle of it
     */
    public Plan plan(Blueprint blueprint, Location ground, Turn turn) {
        var wide = turn.sideways() ? blueprint.deep() : blueprint.wide();
        var deep = turn.sideways() ? blueprint.wide() : blueprint.deep();
        var problems = new ArrayList<String>();
        var world = ground.getWorld();
        var plan = new Plan(blueprint, world, ground.getBlockX() - wide / 2, ground.getBlockY() - blueprint.ground(), ground.getBlockZ() - deep / 2, turn, problems);
        if (plan.y() < world.getMinHeight() || plan.y() + blueprint.high() > world.getMaxHeight()) {
            problems.add("it would reach from " + plan.y() + " to " + (plan.y() + blueprint.high() - 1) + ", but this world goes from " + world.getMinHeight() + " to "
                    + (world.getMaxHeight() - 1));
            return plan;
        }
        var border = world.getWorldBorder();
        if (!border.isInside(new Location(world, plan.x(), plan.y(), plan.z())) || !border.isInside(new Location(world, plan.x() + wide, plan.y(), plan.z() + deep))) {
            problems.add("it would be outside of the world border");
        }
        for (int x = plan.x() >> 4; x <= plan.x() + wide - 1 >> 4; x++) {
            for (int z = plan.z() >> 4; z <= plan.z() + deep - 1 >> 4; z++) {
                if (!world.isChunkLoaded(x, z)) {
                    problems.add("not all of its chunks are loaded. Stand closer to that place");
                    return plan;
                }
            }
        }
        var others = new java.util.TreeSet<String>();
        int storage = 0;
        for (int x = plan.x() >> 4; x <= plan.x() + wide - 1 >> 4; x++) {
            for (int z = plan.z() >> 4; z <= plan.z() + deep - 1 >> 4; z++) {
                var chunk = world.getChunkAt(x, z);
                for (var site : sites.in(chunk)) {
                    if (site.world().equals(world.getKey()) && site.overlaps(plan.x(), plan.y(), plan.z(), plan.x() + wide - 1, plan.y() + blueprint.high() - 1, plan.z() + deep - 1)) {
                        others.add(site.id());
                    }
                }
                for (var state : chunk.getTileEntities(block -> inside(plan, block.getX(), block.getY(), block.getZ()), false)) {
                    storage += state instanceof TileState ? 1 : 0;
                }
            }
        }
        if (!others.isEmpty()) {
            problems.add("it would overlap with " + String.join(", ", others));
        }
        if (storage > 0) {
            problems.add("there are " + storage + " chests or other blocks with contents, which would be destroyed");
        }
        return plan;
    }

    private static boolean inside(Plan plan, int x, int y, int z) {
        return x >= plan.x() && x < plan.x() + plan.wide() && y >= plan.y() && y < plan.y() + plan.blueprint().high() && z >= plan.z() && z < plan.z() + plan.deep();
    }

    /** Builds what was planned. The result comes after what was there before has been saved and all blocks are there. */
    public CompletableFuture<Site> build(Plan plan) {
        if (!plan.problems().isEmpty()) {
            return CompletableFuture.failedFuture(new IllegalArgumentException(plan.problems().getFirst()));
        }
        var id = Site.id(plan.blueprint().id(), plan.world().getKey(), plan.x(), plan.y(), plan.z());
        var before = new Before(plan);
        return works.add(plan.world(), plan.x(), plan.z(), plan.wide(), plan.deep(), before)
                .thenCompose(looked -> database.submit(sql -> {
                    sql.run("INSERT OR REPLACE INTO snapshots (site, blocks) VALUES (?, ?)", id, before.bytes());
                    return Template.read(plan.blueprint());
                })).thenComposeAsync(template -> {
                    // Something may have changed while it was saved.
                    var again = plan(plan.blueprint(), new Location(plan.world(), plan.x() + plan.wide() / 2, plan.y() + plan.blueprint().ground(), plan.z() + plan.deep() / 2), plan.turn());
                    if (!again.problems().isEmpty()) {
                        throw new IllegalArgumentException(again.problems().getFirst());
                    }
                    // Already known now: if the server stops in between, it can still be removed.
                    var site = sites.place(plan.blueprint(), plan.world().getKey(), plan.x(), plan.y(), plan.z(), plan.turn());
                    var blocks = template.blocks(plan.turn());
                    var next = new int[1];
                    return works.add(plan.world(), plan.x(), plan.z(), plan.wide(), plan.deep(), () -> {
                        for (int left = STEP; left > 0 && next[0] < template.size(); left--) {
                            template.put(next[0], site.block(plan.world(), template.spot(next[0])), blocks[template.state(next[0])]);
                            next[0]++;
                        }
                        return next[0] >= template.size();
                    }).thenApply(built -> site);
                }, mainThread);
    }

    // --- What was there before ---

    /** Reads every block of the place, one small part after another. */
    private static final class Before implements Works.Steps {
        private final Plan plan;
        private final Map<BlockData, Integer> known = new LinkedHashMap<>();
        private final int[] blocks;
        private int next;

        private Before(Plan plan) {
            this.plan = plan;
            this.blocks = new int[plan.wide() * plan.blueprint().high() * plan.deep()];
        }

        @Override
        public boolean next() {
            int wide = plan.wide();
            int layer = wide * plan.deep();
            for (int left = STEP; left > 0 && next < blocks.length; left--, next++) {
                var data = plan.world().getBlockData(plan.x() + next % wide, plan.y() + next / layer, plan.z() + next % layer / wide);
                var number = known.get(data);
                if (number == null) {
                    number = known.size();
                    known.put(data, number);
                }
                blocks[next] = number;
            }
            return next >= blocks.length;
        }

        private byte[] bytes() {
            try {
                return write(known.keySet().stream().map(BlockData::getAsString).toList(), blocks);
            } catch (IOException exception) {
                throw new UncheckedIOException(exception);
            }
        }
    }

    static byte[] write(List<String> palette, int[] blocks) throws IOException {
        var bytes = new ByteArrayOutputStream();
        try (var out = new DataOutputStream(new GZIPOutputStream(bytes))) {
            out.writeInt(palette.size());
            for (var state : palette) {
                out.writeUTF(state);
            }
            out.writeInt(blocks.length);
            for (var block : blocks) {
                out.writeInt(block);
            }
        }
        return bytes.toByteArray();
    }

    record Snapshot(List<String> palette, int[] blocks) {}

    static Snapshot read(byte[] bytes) throws IOException {
        try (var in = new DataInputStream(new GZIPInputStream(new ByteArrayInputStream(bytes)))) {
            var palette = new ArrayList<String>();
            for (int left = in.readInt(); left > 0; left--) {
                palette.add(in.readUTF());
            }
            var blocks = new int[in.readInt()];
            for (int i = 0; i < blocks.length; i++) {
                blocks[i] = in.readInt();
            }
            return new Snapshot(palette, blocks);
        }
    }

    /**
     * Takes away a building that a command has placed, and brings back what was there before.
     *
     * @return why it was not possible, or nothing
     */
    public CompletableFuture<Optional<String>> remove(Site site) {
        if (!site.placed()) {
            return CompletableFuture.completedFuture(Optional.of("it belongs to the world. Only structures that were placed by a command can be removed"));
        }
        return database.submit(sql -> {
            var bytes = sql.one("SELECT blocks FROM snapshots WHERE site = ?", row -> row.getBytes(1), site.id()).orElse(null);
            try {
                return Optional.ofNullable(bytes == null ? null : read(bytes));
            } catch (IOException exception) {
                throw new UncheckedIOException(exception);
            }
        }).handleAsync((snapshot, failure) -> {
            if (failure != null) {
                logger.error("The snapshot of {} is damaged.", site.id(), failure);
                return refused("what was there before cannot be read, see the console");
            }
            var world = Bukkit.getWorld(site.world());
            if (world == null) {
                return refused("its world is not loaded");
            }
            for (int x = site.x() >> 4; x <= site.x() + site.wide() - 1 >> 4; x++) {
                for (int z = site.z() >> 4; z <= site.z() + site.deep() - 1 >> 4; z++) {
                    if (!world.isChunkLoaded(x, z)) {
                        return refused("not all of its chunks are loaded. Go there first");
                    }
                }
            }
            if (snapshot.isEmpty()) {
                return refused("what was there before is not known any more");
            }
            if (snapshot.get().blocks().length != site.wide() * site.blueprint().high() * site.deep()) {
                return refused("what was there before has another size");
            }
            return works.add(world, site.x(), site.z(), site.wide(), site.deep(), restore(site, world, snapshot.get())).thenApply(done -> Optional.<String>empty());
        }, mainThread).thenCompose(work -> work);
    }

    private static CompletableFuture<Optional<String>> refused(String why) {
        return CompletableFuture.completedFuture(Optional.of(why));
    }

    private Works.Steps restore(Site site, World world, Snapshot snapshot) {
        var palette = snapshot.palette().stream().map(Bukkit::createBlockData).toList();
        var blocks = snapshot.blocks();
        int wide = site.wide();
        int layer = wide * site.deep();
        var next = new int[1];
        return () -> {
            for (int left = STEP; left > 0 && next[0] < blocks.length; left--, next[0]++) {
                int number = next[0];
                var block = world.getBlockAt(site.x() + number % wide, site.y() + number / layer, site.z() + number % layer / wide);
                var data = palette.get(blocks[number]);
                if (!block.getBlockData().equals(data)) {
                    // Without this, a chest would drop what is in it.
                    if (block.getState(false) instanceof org.bukkit.block.Container container) {
                        container.getInventory().clear();
                    }
                    block.setBlockData(data, false);
                }
            }
            if (next[0] < blocks.length) {
                return false;
            }
            sites.remove(site);
            return true;
        };
    }
}
