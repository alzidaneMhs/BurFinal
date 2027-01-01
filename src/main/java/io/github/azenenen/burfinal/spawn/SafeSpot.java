package io.github.azenenen.burfinal.spawn;

import java.util.Optional;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

/** Finds places where something can appear without being inside of a wall, in lava or above nothing. */
public final class SafeSpot {

    private SafeSpot() {}

    /** Whether there is ground below and enough room above. Only looks at loaded chunks. */
    public static boolean fits(Location feet, double width, double height, boolean needsGround) {
        var world = feet.getWorld();
        if (feet.getY() <= world.getMinHeight() || feet.getY() + height >= world.getMaxHeight() || !world.getWorldBorder().isInside(feet)) {
            return false;
        }
        var half = Math.max(0, width / 2 - 0.05);
        int fromX = (int) Math.floor(feet.getX() - half);
        int toX = (int) Math.floor(feet.getX() + half);
        int fromZ = (int) Math.floor(feet.getZ() - half);
        int toZ = (int) Math.floor(feet.getZ() + half);
        int bottom = feet.getBlockY();
        int solid = 0;
        for (int x = fromX; x <= toX; x++) {
            for (int z = fromZ; z <= toZ; z++) {
                if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                    return false;
                }
                for (int y = bottom; y < feet.getY() + height; y++) {
                    if (blocks(world.getBlockAt(x, y, z), needsGround)) {
                        return false;
                    }
                }
                var below = world.getBlockAt(x, bottom - 1, z);
                if (dangerous(below.getType())) {
                    return false;
                }
                solid += below.isCollidable() ? 1 : 0;
            }
        }
        // Half of the feet on the ground is enough, because floors have holes and edges.
        return !needsGround || solid * 2 >= (toX - fromX + 1) * (toZ - fromZ + 1);
    }

    private static boolean blocks(Block block, boolean dry) {
        var type = block.getType();
        // Carpets and flowers are no obstacle.
        return block.isCollidable() && !block.isPassable() && block.getBoundingBox().getHeight() > 0.2 || dangerous(type) || dry && type == Material.WATER && block.getRelative(0, 1, 0).getType() == Material.WATER;
    }

    static boolean dangerous(Material type) {
        return switch (type) {
            case LAVA, FIRE, SOUL_FIRE, MAGMA_BLOCK, CACTUS, CAMPFIRE, SOUL_CAMPFIRE, SWEET_BERRY_BUSH, WITHER_ROSE, POWDER_SNOW, END_PORTAL, NETHER_PORTAL, END_GATEWAY -> true;
            default -> false;
        };
    }

    /**
     * The nearest place that fits, first at the same height, then further up and down.
     *
     * @param allowed is asked last, for example whether a region allows it
     */
    public static Optional<Location> near(Location wanted, double width, double height, int radius, int vertical, boolean needsGround, Predicate<Location> allowed) {
        for (int ring = 0; ring <= radius; ring++) {
            for (int step = 0; step <= vertical * 2; step++) {
                int up = (step + 1) / 2 * (step % 2 == 0 ? 1 : -1);
                for (int x = -ring; x <= ring; x++) {
                    for (int z = -ring; z <= ring; z++) {
                        if (Math.max(Math.abs(x), Math.abs(z)) != ring) {
                            continue;
                        }
                        var place = new Location(wanted.getWorld(), wanted.getBlockX() + x + 0.5, wanted.getBlockY() + up, wanted.getBlockZ() + z + 0.5, wanted.getYaw(), 0);
                        if (fits(place, width, height, needsGround) && allowed.test(place)) {
                            return Optional.of(place);
                        }
                    }
                }
            }
        }
        return Optional.empty();
    }

    /** The ground below a place, at most this far away. */
    public static Location ground(Location from, int most) {
        World world = from.getWorld();
        var place = from.clone();
        for (int down = 0; down <= most && place.getBlockY() - 1 > world.getMinHeight(); down++) {
            if (world.getBlockAt(place.getBlockX(), place.getBlockY() - 1, place.getBlockZ()).isCollidable()) {
                place.setY(place.getBlockY() + (down == 0 ? from.getY() - from.getBlockY() : 0));
                return place;
            }
            place.setY(place.getY() - 1);
        }
        return from.clone();
    }
}
