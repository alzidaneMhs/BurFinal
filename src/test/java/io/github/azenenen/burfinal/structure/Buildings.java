package io.github.azenenen.burfinal.structure;

import io.github.azenenen.burfinal.sim.Arena;
import io.github.azenenen.burfinal.sim.Nbt;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.TileState;
import org.bukkit.generator.structure.GeneratedStructure;
import org.bukkit.generator.structure.Structure;
import org.bukkit.generator.structure.StructurePiece;
import org.bukkit.generator.structure.StructureType;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.BoundingBox;

/** Puts the real templates of the plugin into the simulated world, in the way the world generation does it. */
public final class Buildings {

    private Buildings() {}

    /** Every block of a building before it is turned, by x, y and z. */
    static Material[][][] blocks(Blueprint blueprint) {
        var all = new Material[blueprint.wide()][blueprint.high()][blueprint.deep()];
        int up = 0;
        for (var name : blueprint.templates()) {
            var path = "/burfinal_worldgen/data/burfinal/structure/" + name.substring(name.indexOf(':') + 1) + ".nbt";
            try (var stream = Buildings.class.getResourceAsStream(path)) {
                var template = (Map<?, ?>) Nbt.read(stream);
                var palette = ((List<?>) template.get("palette")).stream().map(state -> Material.matchMaterial((String) ((Map<?, ?>) state).get("Name"))).toList();
                for (var one : (List<?>) template.get("blocks")) {
                    var at = (List<?>) ((Map<?, ?>) one).get("pos");
                    all[(int) at.get(0)][(int) at.get(1) + up][(int) at.get(2)] = palette.get((int) ((Map<?, ?>) one).get("state"));
                }
                up += (int) ((List<?>) template.get("size")).get(1);
            } catch (IOException exception) {
                throw new IllegalStateException(path, exception);
            }
        }
        for (var joint : blueprint.joints()) {
            var state = joint.block();
            all[joint.spot().x()][joint.spot().y()][joint.spot().z()] = Material.matchMaterial(state.contains("[") ? state.substring(0, state.indexOf('[')) : state);
        }
        return all;
    }

    /** A building of the world generation around the middle of a world. */
    public static void generate(Arena world, Blueprint blueprint, Turn turn) {
        var blocks = blocks(blueprint);
        var wide = turn.sideways() ? blueprint.deep() : blueprint.wide();
        var deep = turn.sideways() ? blueprint.wide() : blueprint.deep();
        int left = -wide / 2;
        int front = -deep / 2;
        int bottom = Arena.FLOOR - 1 - blueprint.ground();
        var turned = new Material[wide][blueprint.high()][deep];
        for (int x = 0; x < blueprint.wide(); x++) {
            for (int y = 0; y < blueprint.high(); y++) {
                for (int z = 0; z < blueprint.deep(); z++) {
                    turned[turn.x(x, z, blueprint.wide(), blueprint.deep())][y][turn.z(x, z, blueprint.wide(), blueprint.deep())] = blocks[x][y][z];
                }
            }
        }
        world.paint((x, y, z) -> x < left || x >= left + wide || y < bottom || y >= bottom + blueprint.high() || z < front || z >= front + deep ? null
                : turned[x - left][y - bottom][z - front]);
        for (var chest : blueprint.chests()) {
            var state = world.getBlockAt(left + turn.x(chest.spot().x(), chest.spot().z(), blueprint.wide(), blueprint.deep()), bottom + chest.spot().y(),
                    front + turn.z(chest.spot().x(), chest.spot().z(), blueprint.wide(), blueprint.deep())).getState();
            if (state instanceof TileState tile) {
                tile.getPersistentDataContainer().set(new NamespacedKey("burfinal", "loot"), PersistentDataType.STRING, chest.profile());
                tile.update();
            }
        }
        var box = new BoundingBox(left, bottom, front, left + wide, bottom + blueprint.high(), front + deep);
        world.structure(new Generated(NamespacedKey.fromString(blueprint.id()), box, blueprint.templates().size() > 1 ? blueprint.ground() : 0));
    }

    private static final class Kind extends Structure {
        private final NamespacedKey key;

        Kind(NamespacedKey key) {
            this.key = key;
        }

        @Override
        public StructureType getStructureType() {
            return StructureType.JIGSAW;
        }

        @Override
        @SuppressWarnings("removal")
        public NamespacedKey getKey() {
            return key;
        }
    }

    /** @param deep the height of the part below the ground, if that is a piece of its own */
    private record Generated(NamespacedKey key, BoundingBox box, int deep) implements GeneratedStructure {
        @Override
        public BoundingBox getBoundingBox() {
            // As on a real server, this one is larger than the building.
            return box.clone().expand(12);
        }

        @Override
        public Structure getStructure() {
            return new Kind(key);
        }

        @Override
        public List<StructurePiece> getPieces() {
            // The last block does not count, as on a real server. In front of the door there is a yard.
            StructurePiece yard = () -> new BoundingBox(box.getMaxX(), box.getMinY() + deep, box.getMinZ(), box.getMaxX() + 13, box.getMinY() + deep + 13, box.getMinZ() + 14);
            if (deep == 0) {
                return List.of(() -> new BoundingBox(box.getMinX(), box.getMinY(), box.getMinZ(), box.getMaxX() - 1, box.getMaxY() - 1, box.getMaxZ() - 1), yard);
            }
            return List.of(() -> new BoundingBox(box.getMinX(), box.getMinY(), box.getMinZ(), box.getMaxX() - 1, box.getMinY() + deep - 1, box.getMaxZ() - 1),
                    () -> new BoundingBox(box.getMinX(), box.getMinY() + deep, box.getMinZ(), box.getMaxX() - 1, box.getMaxY() - 1, box.getMaxZ() - 1), yard);
        }

        @Override
        public PersistentDataContainer getPersistentDataContainer() {
            throw new UnsupportedOperationException();
        }
    }

    /** The place in the middle of a block. */
    public static Location at(org.bukkit.block.Block block) {
        return block.getLocation().add(0.5, 1, 0.5);
    }
}
