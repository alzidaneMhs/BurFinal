package io.github.azenenen.burfinal.structure;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.zip.CRC32;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

/** One building of a structure in a world. The ID follows from its place, so it is the same after every restart. */
public final class Site {

    private final String id;
    private final Blueprint blueprint;
    private final NamespacedKey world;
    private final int x;
    private final int y;
    private final int z;
    private final int wide;
    private final int deep;
    private final boolean placed;
    private final Map<String, Long> progress = new HashMap<>();
    private Turn turn;
    private boolean saved;

    /** @param sideways whether the building takes as much room along x as it is deep */
    Site(Blueprint blueprint, NamespacedKey world, int x, int y, int z, int wide, int deep, Turn turn, boolean placed) {
        this.id = id(blueprint.id(), world, x, y, z);
        this.blueprint = blueprint;
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        this.wide = wide;
        this.deep = deep;
        this.turn = turn;
        this.placed = placed;
    }

    static String id(String structure, NamespacedKey world, int x, int y, int z) {
        var sum = new CRC32();
        sum.update((world + "/" + x + "/" + y + "/" + z).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return structure.substring(structure.indexOf(':') + 1) + "-" + String.format("%08x", sum.getValue());
    }

    public String id() {
        return id;
    }

    public Blueprint blueprint() {
        return blueprint;
    }

    public NamespacedKey world() {
        return world;
    }

    public int x() {
        return x;
    }

    public int y() {
        return y;
    }

    public int z() {
        return z;
    }

    public int wide() {
        return wide;
    }

    public int deep() {
        return deep;
    }

    /** Placed by a command and not by the world generation. */
    public boolean placed() {
        return placed;
    }

    /** Unknown until enough of its blocks have been seen. */
    public Optional<Turn> turn() {
        return Optional.ofNullable(turn);
    }

    void turn(Turn turn) {
        this.turn = turn;
    }

    boolean saved() {
        return saved;
    }

    void saved(boolean saved) {
        this.saved = saved;
    }

    Map<String, Long> progress() {
        return progress;
    }

    /** Something the server remembers about this building, or 0. */
    public long progress(String name) {
        return progress.getOrDefault(name, 0L);
    }

    /** Whether a place is inside of the building or at most this many blocks away from it. */
    public boolean contains(Location location, double margin) {
        return location.getWorld() != null && location.getWorld().getKey().equals(world)
                && location.getX() >= x - margin && location.getX() < x + wide + margin
                && location.getY() >= y - margin && location.getY() < y + blueprint.high() + margin
                && location.getZ() >= z - margin && location.getZ() < z + deep + margin;
    }

    public boolean overlaps(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        return minX < x + wide && maxX >= x && minZ < z + deep && maxZ >= z && minY < y + blueprint.high() && maxY >= y;
    }

    /** The middle of the building, on the layer of its floor. */
    public Location center(World in) {
        return new Location(in, x + wide / 2.0, y + blueprint.ground() + 1, z + deep / 2.0);
    }

    /** Where a block of the blueprint is in the world. Only call this once the turn is known. */
    public Block block(World in, Blueprint.Spot spot) {
        return block(in, spot, turn);
    }

    Block block(World in, Blueprint.Spot spot, Turn turned) {
        return in.getBlockAt(x + turned.x(spot.x(), spot.z(), blueprint.wide(), blueprint.deep()), y + spot.y(),
                z + turned.z(spot.x(), spot.z(), blueprint.wide(), blueprint.deep()));
    }

    /** Only what kind of block it is. That is much faster if there are many of them. */
    Material type(World in, Blueprint.Spot spot) {
        return in.getType(x + turn.x(spot.x(), spot.z(), blueprint.wide(), blueprint.deep()), y + spot.y(), z + turn.z(spot.x(), spot.z(), blueprint.wide(), blueprint.deep()));
    }

    /** The blocks with this role. Empty as long as the turn is unknown. */
    public List<Block> markers(World in, String role) {
        return turn == null ? List.of() : blueprint.markers(role).stream().map(spot -> block(in, spot)).toList();
    }

    @Override
    public String toString() {
        return id;
    }
}
