package io.github.azenenen.burfinal.structure;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.slf4j.Logger;

/**
 * Searches for structures and biomes without stopping the server. {@code /locate} generates the beginning of every chunk in question while everybody waits. This
 * search calculates which chunk it has to be, for at most a few milliseconds in every tick, and only then lets the server prepare that single chunk in the
 * background.
 */
public final class Locator {

    /** Nanoseconds in every tick, for all searches together. */
    private static final long BUDGET = 2_000_000;

    /** How many chunks are looked at in the end although something else should be there. */
    private static final int DOUBTFUL = 12;

    /** Something that is done in small steps. */
    private interface Search {
        /** @return whether it is over */
        boolean next();

        /** Whether it has to wait for the server at the moment. */
        default boolean waits() {
            return false;
        }
    }

    /** Looks at the places of a square, one ring after another. */
    private static final class Rings {
        private int ring;
        private int index;
        private int x;
        private int z;

        void next(IntConsumer whenRingIsOver) {
            if (++index >= Math.max(1, ring * 8)) {
                whenRingIsOver.accept(ring);
                index = 0;
                ring++;
            }
            var side = ring * 2;
            if (ring == 0) {
                return;
            }
            var along = index % side;
            switch (index / side) {
                case 0 -> set(-ring + along, -ring);
                case 1 -> set(ring, -ring + along);
                case 2 -> set(ring - along, ring);
                default -> set(-ring, ring - along);
            }
        }

        private void set(int x, int z) {
            this.x = x;
            this.z = z;
        }
    }

    private record Candidate(Grid.Start start, double far) {
        static final Comparator<Candidate> NEAREST = Comparator.comparingDouble(Candidate::far);
    }

    private final class ForStructure implements Search {
        private final World world;
        private final Location from;
        private final String structure;
        private final Grid.Rule rule;
        private final double most;
        private final int y;
        private final Consumer<Optional<Location>> done;
        private final Rings cells = new Rings();
        private final List<Candidate> likely = new ArrayList<>();
        private final List<Candidate> doubtful = new ArrayList<>();
        private boolean all;
        private boolean asked;
        private int doubts;
        private Optional<Location> found = Optional.empty();

        private ForStructure(Location from, Blueprint blueprint, Grid.Rule rule, int radius, Consumer<Optional<Location>> done) {
            this.world = from.getWorld();
            this.from = from.clone();
            this.structure = blueprint.id();
            this.rule = rule;
            this.most = radius;
            // The biomes of caves begin below the ground. Above it, the height makes no difference.
            this.y = blueprint.place().equals("cave") ? world.getMinHeight() + 48 : world.getMaxHeight() - 1;
            this.done = done;
        }

        @Override
        public boolean waits() {
            return asked;
        }

        @Override
        public boolean next() {
            if (found.isPresent()) {
                done.accept(found);
                return true;
            }
            // Something in the next ring can be closer than something in a corner of this one, but not closer than this.
            var safe = all ? Double.MAX_VALUE : (cells.ring - 1.0) * rule.spacing() * 16;
            var next = likely.stream().min(Candidate.NEAREST).filter(candidate -> candidate.far() <= safe);
            if (next.isPresent()) {
                likely.remove(next.get());
                ask(next.get());
                return false;
            }
            if (all) {
                var doubt = doubts < DOUBTFUL ? doubtful.stream().min(Candidate.NEAREST) : Optional.<Candidate>empty();
                if (doubt.isEmpty()) {
                    done.accept(Optional.empty());
                    return true;
                }
                doubts++;
                doubtful.remove(doubt.get());
                ask(doubt.get());
                return false;
            }
            look(rule.start(world.getSeed(), Math.floorDiv(from.getBlockX() >> 4, rule.spacing()) + cells.x, Math.floorDiv(from.getBlockZ() >> 4, rule.spacing()) + cells.z));
            cells.next(ring -> all = ring * rule.spacing() * 16.0 > most);
            return false;
        }

        private void look(Grid.Start start) {
            var far = Math.hypot(start.x() * 16 + 8 - from.getX(), start.z() * 16 + 8 - from.getZ());
            if (far > most || !grid.begins(rule, world.getSeed(), start)) {
                return;
            }
            var fits = Grid.drawn(rule, world.getSeed(), start, world.getComputedBiome(start.x() * 16, y, start.z() * 16).getKey().asString());
            if (fits.contains(structure)) {
                (fits.getFirst().equals(structure) ? likely : doubtful).add(new Candidate(start, far));
            }
        }

        /** The server prepares the chunk in the background and then tells what begins there. */
        private void ask(Candidate candidate) {
            asked = true;
            world.getChunkAtAsync(candidate.start().x(), candidate.start().z()).whenComplete((chunk, failure) -> {
                asked = false;
                if (failure != null) {
                    logger.warn("The chunk {} {} of {} could not be looked at.", candidate.start().x(), candidate.start().z(), world.getKey(), failure);
                } else if (chunk != null) {
                    found = sites.in(chunk).stream().filter(site -> !site.placed() && site.blueprint().id().equals(structure)).findFirst().map(site -> site.center(world));
                }
            });
        }
    }

    private static final class ForBiome implements Search {
        private static final int STEP = 48;
        private final Location from;
        private final Biome biome;
        private final int radius;
        private final Consumer<Optional<Location>> done;
        private final Rings places = new Rings();
        private boolean over;

        private ForBiome(Location from, Biome biome, int radius, Consumer<Optional<Location>> done) {
            this.from = from.clone();
            this.biome = biome;
            this.radius = radius;
            this.done = done;
        }

        @Override
        public boolean next() {
            var world = from.getWorld();
            int x = from.getBlockX() + places.x * STEP;
            int z = from.getBlockZ() + places.z * STEP;
            for (int y = Math.min(world.getMaxHeight() - 1, world.getSeaLevel() + STEP); y > world.getMinHeight(); y -= STEP) {
                if (world.getComputedBiome(x, y, z).equals(biome)) {
                    done.accept(Optional.of(new Location(world, x, y, z)));
                    return true;
                }
            }
            places.next(ring -> over = ring * STEP >= radius);
            if (over) {
                done.accept(Optional.empty());
            }
            return over;
        }
    }

    private final Grid grid;
    private final Sites sites;
    private final Logger logger;
    private final Deque<Search> searches = new ArrayDeque<>();

    public Locator(Grid grid, Sites sites, Logger logger) {
        this.grid = grid;
        this.sites = sites;
        this.logger = logger;
    }

    /** Whether somebody is searching already. Only a few searches at the same time are useful. */
    public boolean busy() {
        return searches.size() >= 3;
    }

    /**
     * Finds the closest building that belongs to the world.
     *
     * @param radius in blocks
     * @param done   gets the middle of the building. Its chunk has just been prepared
     */
    public void structure(Location from, Blueprint blueprint, int radius, Consumer<Optional<Location>> done) {
        grid.rule(blueprint.set()).ifPresentOrElse(rule -> searches.add(new ForStructure(from, blueprint, rule, radius, done)), () -> done.accept(Optional.empty()));
    }

    public void biome(Location from, Biome biome, int radius, Consumer<Optional<Location>> done) {
        searches.add(new ForBiome(from, biome, radius, done));
    }

    public void tick() {
        var end = System.nanoTime() + BUDGET;
        int waiting = 0;
        while (waiting < searches.size() && System.nanoTime() < end) {
            var search = searches.poll();
            if (search.waits()) {
                waiting++;
                searches.add(search);
            } else if (!search.next()) {
                // Several searches take turns.
                searches.add(search);
            }
        }
    }

    public void stop() {
        searches.clear();
    }
}
