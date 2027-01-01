package io.github.azenenen.burfinal.structure;

import io.github.azenenen.burfinal.loot.LootService;
import io.github.azenenen.burfinal.storage.Database;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Levelled;
import org.bukkit.block.data.type.Bed;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.slf4j.Logger;

/**
 * Keeps the buildings of the world usable. Minecraft decorates one chunk after another, so what grows in a chunk can reach into a building next to it that was there
 * first. Worlds from before version 0.12.0 also have buildings with mistakes of the plugin itself. So every building is compared with its plan when somebody comes
 * closer, and only the blocks that are wrong are replaced. All of this happens in small steps.
 */
public final class Restorer implements Listener {

    /** The stones that belong to a fight or to an inscription. All of them are the same kind of block. */
    private static final Set<String> STONES = Set.of("altar", "seal", "relic", "bell", "key");
    private static final Material STONE = Material.LODESTONE;

    /** Chunks around a player in which buildings are looked at: as far as Minecraft counts the time of a chunk. And how many of them in one tick. */
    private static final int REACH = 8;
    private static final int LOOKS = 4;

    /** Blocks between two looks at the clock. */
    private static final int STEP = 64;

    /** If players were near a chunk for longer than this many ticks, blocks that differ may be their work. */
    private static final long UNTOUCHED = 2_400;

    /** What the ground turns into below something solid. */
    private static final Set<Material> SOIL = EnumSet.of(Material.GRASS_BLOCK, Material.DIRT, Material.MYCELIUM, Material.PODZOL, Material.CRIMSON_NYLIUM, Material.WARPED_NYLIUM, Material.NETHERRACK);
    private static final Pattern AGE = Pattern.compile("^(DEAD_|(WAXED_)?(EXPOSED_|WEATHERED_|OXIDIZED_)?)");

    /** How much of a building is put back. */
    private enum Care {
        /** Everything that differs from the plan. */
        ALL,
        /** Only what cannot be the work of a player. */
        MISTAKES
    }

    private static final String FIGHT = "a fight is going on there";

    private record Spot(UUID world, long chunk) {}

    /** @param refused why nothing was changed, or {@code null} */
    public record Result(String refused, int blocks) {}

    private final Sites sites;
    private final Works works;
    private final Database database;
    private final Executor mainThread;
    private final Predicate<Site> busy;
    private final Logger logger;
    private final Set<Spot> seen = new HashSet<>();
    private final Deque<Spot> next = new ArrayDeque<>();
    private final Set<String> waiting = new LinkedHashSet<>();
    private final Set<String> done = new HashSet<>();
    private boolean working;
    private long tick;

    /** @param busy whether a fight is going on in a building */
    public Restorer(Sites sites, Works works, Database database, Executor mainThread, Predicate<Site> busy, Logger logger) {
        this.sites = sites;
        this.works = works;
        this.database = database;
        this.mainThread = mainThread;
        this.busy = busy;
        this.logger = logger;
    }

    /** Call this regularly for every player. */
    public void around(Player player) {
        var world = player.getWorld();
        int x = player.getLocation().getBlockX() >> 4;
        int z = player.getLocation().getBlockZ() >> 4;
        for (int far = 0; far <= REACH; far++) {
            for (int dx = -far; dx <= far; dx++) {
                for (int dz = -far; dz <= far; dz += Math.abs(dx) == far || far == 0 ? 1 : 2 * far) {
                    var spot = new Spot(world.getUID(), org.bukkit.Chunk.getChunkKey(x + dx, z + dz));
                    if (!seen.contains(spot) && world.isChunkLoaded(x + dx, z + dz)) {
                        seen.add(spot);
                        next.add(spot);
                    }
                }
            }
        }
    }

    public void tick(org.bukkit.Server server) {
        for (int left = LOOKS; left > 0 && !next.isEmpty(); left--) {
            var spot = next.poll();
            var world = server.getWorld(spot.world());
            int x = (int) spot.chunk();
            int z = (int) (spot.chunk() >> 32);
            if (world == null || !world.isChunkLoaded(x, z)) {
                seen.remove(spot);
            } else {
                var near = sites.near(world.getChunkAt(x, z));
                if (near.isEmpty()) {
                    // Not known yet. It is asked again as soon as the chunk in which the building begins is loaded.
                    seen.remove(spot);
                } else {
                    near.get().stream().filter(site -> !site.placed() && !done.contains(site.id())).forEach(site -> waiting.add(site.id()));
                }
            }
        }
        if (tick++ % 5 == 0 && !working) {
            // Only one building at a time, so that nobody notices.
            for (var id : List.copyOf(waiting)) {
                var site = sites.byId(id).orElse(null);
                var world = site == null ? null : server.getWorld(site.world());
                if (world == null) {
                    waiting.remove(id);
                } else if (loaded(site, world) && !busy.test(site)) {
                    waiting.remove(id);
                    check(site, world);
                    return;
                }
            }
        }
    }

    private static boolean loaded(Site site, World world) {
        for (int x = site.x() >> 4; x <= site.x() + site.wide() - 1 >> 4; x++) {
            for (int z = site.z() >> 4; z <= site.z() + site.deep() - 1 >> 4; z++) {
                if (!world.isChunkLoaded(x, z)) {
                    return false;
                }
            }
        }
        return true;
    }

    private void check(Site site, World world) {
        done.add(site.id());
        if (!stands(site, world)) {
            return;
        }
        var lost = lost(site, world);
        var care = lost.isPresent() || untouched(site, world) ? Care.ALL : Care.MISTAKES;
        working = true;
        compare(site, world, care).whenComplete((result, failure) -> {
            working = false;
            var where = site.blueprint().id() + " at " + site.x() + " " + site.y() + " " + site.z() + " in " + site.world();
            var problem = lost.map(what -> what + ", ").orElse("");
            if (failure != null) {
                logger.error("{} could not be compared with its plan.", where, failure);
            } else if (FIGHT.equals(result.refused())) {
                // It has begun in the meantime, and changes blocks itself.
                done.remove(site.id());
                waiting.add(site.id());
            } else if (result.refused() != null) {
                logger.warn("{} is damaged ({}{} blocks), but was left alone: {}.", where, problem, result.blocks(), result.refused());
            } else if (result.blocks() > 0) {
                logger.info("{} was damaged ({}{} blocks) and is whole again.", where, problem, result.blocks());
            }
        });
    }

    /** Whether most of it is still there. Where somebody has torn a building down, it must not come back. */
    private boolean stands(Site site, World world) {
        var turn = Sites.detect(site, world, world::isChunkLoaded);
        if (turn.isEmpty() || !turn.equals(sites.turn(site, world))) {
            return false;
        }
        // The foundation is often left in the ground. It is not a building by itself.
        var walls = site.blueprint().prints().stream().filter(print -> print.spot().y() > site.blueprint().ground()).toList();
        return walls.size() < 6 || walls.stream().filter(print -> site.block(world, print.spot()).getType() == print.block()).count() * 2 >= walls.size();
    }

    private static boolean untouched(Site site, World world) {
        for (int x = site.x() >> 4; x <= site.x() + site.wide() - 1 >> 4; x++) {
            for (int z = site.z() >> 4; z <= site.z() + site.deep() - 1 >> 4; z++) {
                if (world.getChunkAt(x, z).getInhabitedTime() > UNTOUCHED) {
                    return false;
                }
            }
        }
        return true;
    }

    /** What is missing that a building cannot do without. */
    static Optional<String> lost(Site site, World world) {
        return STONES.stream().sorted().filter(role -> site.markers(world, role).stream().anyMatch(block -> block.getType() != STONE)).findFirst().map(role -> "no " + role);
    }

    /**
     * Makes a building as it was on the first day.
     *
     * @return completed on the main thread
     */
    public CompletableFuture<Result> repair(Site site, World world) {
        if (!loaded(site, world)) {
            return CompletableFuture.completedFuture(new Result("not all of its chunks are loaded", 0));
        }
        if (busy.test(site)) {
            return CompletableFuture.completedFuture(new Result(FIGHT, 0));
        }
        if (!stands(site, world)) {
            return CompletableFuture.completedFuture(new Result("too much of it is gone", 0));
        }
        return compare(site, world, Care.ALL);
    }

    private CompletableFuture<Result> compare(Site site, World world, Care care) {
        return database.submit(sql -> Template.read(site.blueprint())).thenComposeAsync(template -> {
            var turn = site.turn().orElseThrow();
            var blocks = template.blocks(turn);
            var wrong = new ArrayList<Integer>();
            var at = new int[1];
            return works.add(world, site.x(), site.z(), site.wide(), site.deep(), () -> {
                for (int left = STEP; left > 0 && at[0] < template.size(); left--, at[0]++) {
                    var spot = template.spot(at[0]);
                    var type = site.type(world, spot);
                    var plan = blocks[template.state(at[0])];
                    var bed = Tag.BEDS.isTagged(type);
                    // Most blocks are as they should be, or somebody has changed them.
                    if (bed || care == Care.ALL && type != plan.getMaterial()) {
                        var block = site.block(world, spot);
                        if (care == Care.ALL ? differs(plan, block, template.roofed(at[0])) : halved(block)) {
                            wrong.add(at[0]);
                        }
                    }
                }
                return at[0] >= template.size();
            }).thenCompose(compared -> {
                var refused = wrong.isEmpty() ? Optional.<String>empty() : busy.test(site) ? Optional.of(FIGHT) : care == Care.ALL ? kept(site, world) : Optional.<String>empty();
                if (wrong.isEmpty() || refused.isPresent()) {
                    return CompletableFuture.completedFuture(new Result(refused.orElse(null), wrong.size()));
                }
                at[0] = 0;
                return works.add(world, site.x(), site.z(), site.wide(), site.deep(), () -> {
                    for (int left = STEP; left > 0 && at[0] < wrong.size(); left--, at[0]++) {
                        int number = wrong.get(at[0]);
                        template.put(number, site.block(world, template.spot(number)), blocks[template.state(number)]);
                    }
                    return at[0] >= wrong.size();
                }).thenApply(changed -> new Result(null, wrong.size()));
            });
        }, mainThread);
    }

    /** Whether somebody has put something into a chest or a similar block in a building. Loot does not count. */
    private static Optional<String> kept(Site site, World world) {
        for (int x = site.x() >> 4; x <= site.x() + site.wide() - 1 >> 4; x++) {
            for (int z = site.z() >> 4; z <= site.z() + site.deep() - 1 >> 4; z++) {
                for (var state : world.getChunkAt(x, z).getTileEntities(block -> site.contains(block.getLocation(), 0), false)) {
                    if (state instanceof Container container && !container.getInventory().isEmpty() && LootService.profileOf(state.getBlock()).isEmpty()) {
                        return Optional.of("somebody keeps something in it at " + state.getX() + " " + state.getY() + " " + state.getZ());
                    }
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Whether a block is not as planned. What time does to a building is no mistake: snow falls, plants spread, copper turns green, coral dies and fire goes out.
     *
     * @param roofed whether it is inside. Outside, trees may grow
     */
    static boolean differs(BlockData wanted, Block block, boolean roofed) {
        var plan = wanted.getMaterial();
        var type = block.getType();
        if (type == plan) {
            return wanted instanceof Bed bed && block.getBlockData() instanceof Bed now && (bed.getPart() != now.getPart() || bed.getFacing() != now.getFacing());
        }
        if (plan.isAir()) {
            if (type == Material.WATER || type == Material.LAVA) {
                // Plain air means that only the ground must not be there. Rooms have the air of caves.
                return plan != Material.AIR && block.getBlockData() instanceof Levelled liquid && liquid.getLevel() == 0;
            }
            return type.isSolid() && type != Material.SNOW && !type.name().endsWith("_CARPET") && (roofed || !Tag.LEAVES.isTagged(type) && !Tag.LOGS.isTagged(type));
        }
        if (plan == Material.WATER || plan == Material.LAVA) {
            return type.isSolid() && type != Material.ICE && type != Material.OBSIDIAN;
        }
        if (type.isAir() && (plan == Material.FIRE || plan == Material.SOUL_FIRE || plan == Material.SNOW) || SOIL.contains(plan) && SOIL.contains(type)) {
            return false;
        }
        return !young(plan).equals(young(type));
    }

    private static String young(Material type) {
        return AGE.matcher(type.name()).replaceFirst("").replace("COPPER_BLOCK", "COPPER");
    }

    /** Whether it is half a bed. Players cannot make one: if they break a half, the other one breaks as well. */
    static boolean halved(Block block) {
        if (!Tag.BEDS.isTagged(block.getType()) || !(block.getBlockData() instanceof Bed bed)) {
            return false;
        }
        var other = block.getRelative(bed.getPart() == Bed.Part.FOOT ? bed.getFacing() : bed.getFacing().getOppositeFace());
        return other.getType() != block.getType();
    }

    @EventHandler
    public void onChunkUnload(ChunkUnloadEvent event) {
        seen.remove(new Spot(event.getWorld().getUID(), event.getChunk().getChunkKey()));
    }

    // --- Nobody takes the stones away ---

    private boolean stone(Block block) {
        return block.getType() == STONE && sites.in(block.getChunk()).stream().filter(site -> site.contains(block.getLocation(), 0) && sites.turn(site, block.getWorld()).isPresent())
                .anyMatch(site -> STONES.stream().anyMatch(role -> site.markers(block.getWorld(), role).contains(block)));
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        var player = event.getPlayer();
        if ((player.getGameMode() != GameMode.CREATIVE || !player.hasPermission("burfinal.admin.build")) && stone(event.getBlock())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(this::stone);
    }

    @EventHandler(ignoreCancelled = true)
    public void onExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(this::stone);
    }

    @EventHandler(ignoreCancelled = true)
    public void onChange(EntityChangeBlockEvent event) {
        if (stone(event.getBlock())) {
            event.setCancelled(true);
        }
    }
}
