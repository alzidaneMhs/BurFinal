package io.github.azenenen.burfinal.sim;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.bukkit.Chunk;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.TileState;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.generator.structure.GeneratedStructure;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.attribute.AttributeInstanceMock;
import org.mockbukkit.mockbukkit.block.BlockMock;
import org.mockbukkit.mockbukkit.entity.EntityMock;
import org.mockbukkit.mockbukkit.entity.ItemMock;
import org.mockbukkit.mockbukkit.entity.LivingEntityMock;
import org.mockbukkit.mockbukkit.world.ChunkCoordinate;
import org.mockbukkit.mockbukkit.world.ChunkMock;
import org.mockbukkit.mockbukkit.world.Coordinate;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** A flat world that can create every creature. */
public class Arena extends WorldMock {

    /** The first free block above the ground. */
    public static final int FLOOR = 5;

    /** What was built into the ground before anybody came. */
    public interface Paint {
        /** @return nothing if this place is not part of it */
        Material at(int x, int y, int z);
    }

    private final NamespacedKey key;
    private Paint paint = (x, y, z) -> null;
    private final Map<Coordinate, BlockMock> cubes = new HashMap<>();

    public Arena(String name) {
        super(Material.GRASS_BLOCK, -64, 320, FLOOR - 1);
        key = name.contains(":") ? NamespacedKey.fromString(name) : new NamespacedKey("test", name);
    }

    @Override
    public String getName() {
        return key.getKey();
    }

    @Override
    public NamespacedKey getKey() {
        return key;
    }

    public void paint(Paint paint) {
        this.paint = paint;
    }

    /** Tells the chunks of a generated structure about it. */
    public void structure(GeneratedStructure structure) {
        var box = structure.getBoundingBox();
        for (int x = (int) Math.floor(box.getMinX()) >> 4; x <= (int) Math.floor(box.getMaxX()) >> 4; x++) {
            for (int z = (int) Math.floor(box.getMinZ()) >> 4; z <= (int) Math.floor(box.getMaxZ()) >> 4; z++) {
                structures.computeIfAbsent(key(x, z), all -> new ArrayList<>()).add(structure);
            }
        }
    }

    private Material type(int x, int y, int z) {
        var painted = paint.at(x, y, z);
        return painted != null ? painted : y == getMinHeight() ? Material.BEDROCK : y < FLOOR ? Material.GRASS_BLOCK : Material.AIR;
    }

    /** Without this, every block that is only looked at would need memory. */
    @Override
    public Material getType(int x, int y, int z) {
        var known = cubes.get(new Coordinate(x, y, z));
        return known == null ? type(x, y, z) : known.getType();
    }

    @Override
    public BlockMock createBlock(Coordinate at) {
        var type = type(at.x, at.y, at.z);
        return cubes.computeIfAbsent(at, place -> Lenient.create(Cube.class, new Class<?>[] {Material.class, Location.class}, type, new Location(this, at.x, at.y, at.z)));
    }

    @SuppressWarnings("unchecked")
    private <T extends Entity> T create(Location at, Class<T> type) {
        try {
            var mock = (Class<? extends EntityMock>) Class.forName("org.mockbukkit.mockbukkit.entity." + (type.getSimpleName().equals("ItemDisplay") ? "ItemDisplay" : type.getSimpleName()) + "Mock");
            var entity = Lenient.create(mock, new Class<?>[] {ServerMock.class, UUID.class}, MockBukkit.getMock(), UUID.randomUUID());
            entity.setLocation(at.clone());
            if (entity instanceof LivingEntityMock living) {
                attributes(living);
            }
            return (T) entity;
        } catch (ClassNotFoundException exception) {
            throw new IllegalArgumentException("There is no simulation of " + type, exception);
        }
    }

    /** MockBukkit does not know the newer attributes. */
    @SuppressWarnings("unchecked")
    public static void attributes(LivingEntityMock living) {
        try {
            for (var field : LivingEntityMock.class.getDeclaredFields()) {
                if (Map.class.isAssignableFrom(field.getType()) && field.getGenericType().getTypeName().contains("AttributeInstance")) {
                    field.setAccessible(true);
                    var known = (Map<Attribute, Object>) field.get(living);
                    for (var attribute : Registry.ATTRIBUTE) {
                        known.putIfAbsent(attribute, new AttributeInstanceMock(attribute, attribute == Attribute.SCALE ? 1 : attribute == Attribute.STEP_HEIGHT ? 0.6 : 0));
                    }
                }
            }
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException(exception);
        }
    }

    // --- Chunks ---

    /** What the generator has built, for tests about structures. */
    public final Map<Long, List<GeneratedStructure>> structures = new HashMap<>();
    /** So many chunks from the middle are loaded. */
    public int loaded = 16;
    /** For how many ticks players were near, in every chunk. */
    public long inhabited;
    /** Decides which places and structures there are. */
    public long seed;
    /** What the whole world consists of, if a test needs to know that. */
    public NamespacedKey biome;
    /** Chunks that a plugin keeps loaded. */
    public final Set<Long> kept = new HashSet<>();
    private final List<Runnable> prepared = new ArrayList<>();
    private final Map<Long, ChunkMock> chunks = new HashMap<>();

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xffffffffL;
    }

    private final class Loaded extends ChunkMock {
        Loaded(int x, int z) {
            super(Arena.this, x, z);
        }

        @Override
        public boolean isLoaded() {
            return isChunkLoaded(getX(), getZ());
        }

        @Override
        public Collection<BlockState> getTileEntities(Predicate<? super Block> filter, boolean snapshot) {
            return cubes.values().stream().filter(block -> block.getX() >> 4 == getX() && block.getZ() >> 4 == getZ() && filter.test(block)).map(BlockMock::getState)
                    .filter(TileState.class::isInstance).toList();
        }

        @Override
        public long getInhabitedTime() {
            return inhabited;
        }

        @Override
        public Collection<GeneratedStructure> getStructures() {
            return structures.getOrDefault(key(getX(), getZ()), List.of());
        }
    }

    @Override
    public long getSeed() {
        return seed;
    }

    @Override
    public Biome getComputedBiome(int x, int y, int z) {
        return biome == null ? super.getComputedBiome(x, y, z)
                : (Biome) Proxy.newProxyInstance(Biome.class.getClassLoader(), new Class<?>[] {Biome.class}, (self, method, values) -> method.getName().equals("getKey") ? biome : null);
    }

    @Override
    public boolean addPluginChunkTicket(int x, int z, Plugin plugin) {
        return kept.add(key(x, z));
    }

    @Override
    public boolean removePluginChunkTicket(int x, int z, Plugin plugin) {
        return kept.remove(key(x, z));
    }

    /** As on a real server, the chunk is not there at once. */
    @Override
    public CompletableFuture<Chunk> getChunkAtAsync(int x, int z, boolean generate, boolean urgent) {
        var chunk = new CompletableFuture<Chunk>();
        prepared.add(() -> chunk.complete(getChunkAt(x, z)));
        return chunk;
    }

    @Override
    public ChunkMock getChunkAt(int x, int z) {
        return chunks.computeIfAbsent(key(x, z), key -> new Loaded(x, z));
    }

    @Override
    public ChunkMock getChunkAt(int x, int z, boolean generate) {
        return getChunkAt(x, z);
    }

    @Override
    public ChunkMock getChunkAt(ChunkCoordinate at) {
        return getChunkAt(at.getX(), at.getZ());
    }

    @Override
    public boolean isChunkLoaded(int x, int z) {
        return Math.abs(x) <= loaded && Math.abs(z) <= loaded;
    }

    @Override
    public <T extends LivingEntity> T spawn(Location at, Class<T> type, CreatureSpawnEvent.SpawnReason reason, boolean random, Consumer<? super T> prepare) {
        var entity = create(at, type);
        if (prepare != null) {
            prepare.accept(entity);
        }
        MockBukkit.getMock().registerEntity((EntityMock) entity);
        if (!new CreatureSpawnEvent(entity, reason).callEvent()) {
            entity.remove();
        }
        return entity;
    }

    @Override
    public <T extends Entity> T spawn(Location at, Class<T> type, Consumer<? super T> prepare, CreatureSpawnEvent.SpawnReason reason) {
        var entity = create(at, type);
        if (prepare != null) {
            prepare.accept(entity);
        }
        MockBukkit.getMock().registerEntity((EntityMock) entity);
        return entity;
    }

    @Override
    public <T extends Entity> T spawn(Location at, Class<T> type) {
        return spawn(at, type, null, CreatureSpawnEvent.SpawnReason.CUSTOM);
    }

    @Override
    public <T extends Entity> T spawn(Location at, Class<T> type, boolean random, Consumer<? super T> prepare) {
        return spawn(at, type, prepare, CreatureSpawnEvent.SpawnReason.CUSTOM);
    }

    @Override
    public Item dropItem(Location at, ItemStack stack, Consumer<? super Item> prepare) {
        var item = Lenient.create(ItemMock.class, new Class<?>[] {ServerMock.class, UUID.class, ItemStack.class}, MockBukkit.getMock(), UUID.randomUUID(), stack);
        item.setLocation(at.clone());
        if (prepare != null) {
            prepare.accept(item);
        }
        MockBukkit.getMock().registerEntity(item);
        return item;
    }

    @Override
    public <T extends Entity> Collection<T> getNearbyEntitiesByType(Class<? extends T> type, Location at, double x, double y, double z, Predicate<? super T> filter) {
        return getEntities().stream().filter(type::isInstance).map(entity -> (T) type.cast(entity)).filter(entity -> {
            var away = entity.getLocation().subtract(at);
            return Math.abs(away.getX()) <= x && Math.abs(away.getY()) <= y && Math.abs(away.getZ()) <= z && (filter == null || filter.test(entity));
        }).toList();
    }

    /** There is only the ground to hit. */
    @Override
    public RayTraceResult rayTraceBlocks(Location start, Vector direction, double most, FluidCollisionMode mode, boolean ignorePassable) {
        if (direction.getY() >= 0 || start.getY() < FLOOR) {
            return null;
        }
        var length = (start.getY() - FLOOR) / -direction.clone().normalize().getY();
        if (length > most) {
            return null;
        }
        var hit = start.toVector().add(direction.clone().normalize().multiply(length));
        return new RayTraceResult(hit, getBlockAt(hit.getBlockX(), FLOOR - 1, hit.getBlockZ()), org.bukkit.block.BlockFace.UP);
    }

    @Override
    public RayTraceResult rayTraceBlocks(Location start, Vector direction, double most, FluidCollisionMode mode) {
        return rayTraceBlocks(start, direction, most, mode, false);
    }

    @Override
    public RayTraceResult rayTraceBlocks(Location start, Vector direction, double most) {
        return rayTraceBlocks(start, direction, most, FluidCollisionMode.NEVER, false);
    }

    private int floor(Location at) {
        for (int y = at.getBlockY(); y > getMinHeight(); y--) {
            if (getBlockAt(at.getBlockX(), y - 1, at.getBlockZ()).isCollidable()) {
                return y;
            }
        }
        return FLOOR;
    }

    /** One tick of something like physics. */
    public void move() {
        List.copyOf(prepared).forEach(Runnable::run);
        prepared.clear();
        for (var entity : List.copyOf(getEntities())) {
            var velocity = entity.getVelocity();
            var to = entity.getLocation().add(velocity);
            var floor = floor(entity.getLocation());
            if (velocity.lengthSquared() > 1e-6 || entity.getLocation().getY() > floor) {
                var falls = entity.hasGravity() && to.getY() > floor;
                to.setY(Math.max(floor, to.getY()));
                ((EntityMock) entity).setLocation(to);
                entity.setVelocity(new Vector(velocity.getX() * 0.7, falls ? velocity.getY() - 0.08 : 0, velocity.getZ() * 0.7));
            }
        }
    }
}
