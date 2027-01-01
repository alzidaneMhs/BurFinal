package io.github.azenenen.burfinal.structure;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;

/**
 * Work on so many blocks that it would stop the server for a moment. It is spread over as many ticks as it needs, one after another. The chunks stay loaded
 * until it is done.
 */
public final class Works {

    /** Nanoseconds in every tick. A tick may take 50 milliseconds altogether. */
    private static final long BUDGET = 3_000_000;

    /** Does a small part of the work. */
    public interface Steps {
        /** @return whether everything is done */
        boolean next();
    }

    private record Area(World world, int fromX, int fromZ, int toX, int toZ) {
        /** @return those that were added, because somebody else may keep others loaded */
        List<int[]> keep(Plugin plugin) {
            var kept = new ArrayList<int[]>();
            for (int x = fromX; x <= toX; x++) {
                for (int z = fromZ; z <= toZ; z++) {
                    if (world.addPluginChunkTicket(x, z, plugin)) {
                        kept.add(new int[] {x, z});
                    }
                }
            }
            return kept;
        }
    }

    private record Work(Area area, List<int[]> kept, Steps steps, CompletableFuture<Void> done) {}

    private final Plugin plugin;
    private final Deque<Work> works = new ArrayDeque<>();

    public Works(Plugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Does something with an area whose chunks are loaded.
     *
     * @return completed on the main thread
     */
    CompletableFuture<Void> add(World world, int x, int z, int wide, int deep, Steps steps) {
        var area = new Area(world, x >> 4, z >> 4, x + wide - 1 >> 4, z + deep - 1 >> 4);
        var work = new Work(area, area.keep(plugin), steps, new CompletableFuture<>());
        works.add(work);
        return work.done();
    }

    public boolean busy() {
        return !works.isEmpty();
    }

    public void tick() {
        if (!works.isEmpty()) {
            work(System.nanoTime() + BUDGET);
        }
    }

    private void work(long end) {
        while (!works.isEmpty() && System.nanoTime() - end < 0) {
            var work = works.peek();
            boolean over;
            try {
                over = work.steps().next();
            } catch (RuntimeException exception) {
                close(work);
                work.done().completeExceptionally(exception);
                continue;
            }
            if (over) {
                close(work);
                work.done().complete(null);
            }
        }
    }

    private void close(Work work) {
        works.remove(work);
        work.kept().forEach(chunk -> work.area().world().removePluginChunkTicket(chunk[0], chunk[1], plugin));
    }

    /** Does everything that is left at once, because the server stops. Nothing may stay half finished. */
    public void finish() {
        work(System.nanoTime() + 20_000_000_000L);
    }
}
