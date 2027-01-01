package io.github.azenenen.burfinal.sim;

import java.io.InputStream;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.block.TileState;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.structure.StructureRotation;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.structure.Structure;
import org.bukkit.structure.StructureManager;
import org.bukkit.util.BlockVector;

/** Reads structure templates and builds them around their first block, with the same calculation as Minecraft. */
final class Templates {

    private Templates() {}

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        return (T) Proxy.newProxyInstance(Templates.class.getClassLoader(), new Class<?>[] {type}, handler);
    }

    static StructureManager manager() {
        return proxy(StructureManager.class, (self, method, values) -> {
            if (method.getName().equals("loadStructure") && values[0] instanceof InputStream stream) {
                return structure((Map<?, ?>) Nbt.read(stream));
            }
            throw new UnsupportedOperationException(method.toString());
        });
    }

    private static Structure structure(Map<?, ?> template) {
        var size = (List<?>) template.get("size");
        return proxy(Structure.class, (self, method, values) -> switch (method.getName()) {
            case "getSize" -> new BlockVector((int) size.get(0), (int) size.get(1), (int) size.get(2));
            case "place" -> {
                place(template, (Location) values[0], (StructureRotation) values[2]);
                yield null;
            }
            default -> throw new UnsupportedOperationException(method.toString());
        });
    }

    private static String state(Map<?, ?> state) {
        var properties = (Map<?, ?>) state.get("Properties");
        return state.get("Name") + (properties == null ? "" : properties.entrySet().stream().map(entry -> entry.getKey() + "=" + entry.getValue()).sorted()
                .collect(Collectors.joining(",", "[", "]")));
    }

    private static BlockData data(Map<?, ?> state) {
        try {
            return Bukkit.createBlockData(state(state));
        } catch (IllegalArgumentException exception) {
            // MockBukkit does not know the properties of every block.
            return Bukkit.createBlockData((String) state.get("Name"));
        }
    }

    private static void place(Map<?, ?> template, Location first, StructureRotation rotation) {
        var palette = ((List<?>) template.get("palette")).stream().map(state -> data((Map<?, ?>) state)).toList();
        for (var each : (List<?>) template.get("blocks")) {
            var one = (Map<?, ?>) each;
            var at = (List<?>) one.get("pos");
            int x = (int) at.get(0);
            int z = (int) at.get(2);
            var block = first.getWorld().getBlockAt(first.getBlockX() + switch (rotation) {
                case NONE -> x;
                case CLOCKWISE_90 -> -z;
                case CLOCKWISE_180 -> -x;
                case COUNTERCLOCKWISE_90 -> z;
            }, first.getBlockY() + (int) at.get(1), first.getBlockZ() + switch (rotation) {
                case NONE -> z;
                case CLOCKWISE_90 -> x;
                case CLOCKWISE_180 -> -z;
                case COUNTERCLOCKWISE_90 -> -x;
            });
            block.setBlockData(palette.get((int) one.get("state")).clone(), false);
            if (one.get("nbt") instanceof Map<?, ?> nbt && nbt.get("PublicBukkitValues") instanceof Map<?, ?> values && block.getState() instanceof TileState tile) {
                values.forEach((key, value) -> tile.getPersistentDataContainer().set(NamespacedKey.fromString((String) key), PersistentDataType.STRING, (String) value));
                tile.update(true, false);
            }
        }
    }
}
