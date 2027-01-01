package io.github.azenenen.burfinal.structure;

import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.loot.LootService;
import io.github.azenenen.burfinal.worldgen.EmbeddedPack;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.block.TileState;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.EntityType;
import org.bukkit.persistence.PersistentDataType;

/**
 * All blocks of a building before it is turned, from the lowest layer to the highest. Minecraft can place a template by itself, but only the whole building in one
 * tick. Reading it does not need the server, so another thread can do that.
 */
final class Template {

    /** A spot in one number. No building is larger than 255 blocks. */
    private static final int BITS = 8;

    /** The loot of the chests, by their spot. */
    private final Map<Integer, String> chests = new HashMap<>();
    private final List<String> palette;
    private final int[] spots;
    private final short[] states;
    /** What spawners know, by the number of the block. */
    private final Map<Integer, Map<?, ?>> spawners;
    /** How high the building is in every column, for {@link #roofed}. */
    private final short[] tops = new short[1 << 2 * BITS];

    private Template(Blueprint blueprint, List<String> palette, int[] spots, short[] states, Map<Integer, Map<?, ?>> spawners) {
        blueprint.chests().forEach(chest -> chests.put(spot(chest.spot().x(), chest.spot().y(), chest.spot().z()), chest.profile()));
        this.palette = palette;
        this.spots = spots;
        this.states = states;
        this.spawners = spawners;
        var air = new boolean[palette.size()];
        for (int i = 0; i < air.length; i++) {
            air[i] = palette.get(i).endsWith("air");
        }
        for (int i = 0; i < spots.length; i++) {
            if (!air[states[i]]) {
                int column = column(spots[i]);
                tops[column] = (short) Math.max(tops[column], spots[i] >> BITS & 0xff);
            }
        }
    }

    private static int column(int spot) {
        return spot & 0xff | spot >> 2 * BITS << BITS;
    }

    /** May be called from any thread. */
    static Template read(Blueprint blueprint) {
        var numbers = new LinkedHashMap<String, Short>();
        var joints = new HashMap<Integer, String>();
        blueprint.joints().forEach(joint -> joints.put(spot(joint.spot().x(), joint.spot().y(), joint.spot().z()), joint.block()));
        var spawners = new HashMap<Integer, Map<?, ?>>();
        var spots = new int[0];
        var states = new short[0];
        int up = 0;
        for (var name : blueprint.templates()) {
            var path = EmbeddedPack.FOLDER + "/data/" + Node.NAMESPACE + "/structure/" + name.substring(name.indexOf(':') + 1) + ".nbt";
            try (var stream = Template.class.getResourceAsStream(path)) {
                if (stream == null) {
                    throw new IllegalStateException(path + " is missing in the plugin");
                }
                var file = file(new DataInputStream(new BufferedInputStream(new GZIPInputStream(stream), 1 << 16)));
                var own = new short[file.palette().size()];
                for (int i = 0; i < own.length; i++) {
                    own[i] = number(numbers, state((Map<?, ?>) file.palette().get(i)));
                }
                int before = spots.length;
                spots = java.util.Arrays.copyOf(spots, before + file.blocks().length);
                states = java.util.Arrays.copyOf(states, spots.length);
                for (int i = 0; i < file.blocks().length; i++) {
                    var block = file.blocks()[i];
                    int spot = spot(block[1], block[2] + up, block[3]);
                    // Helper blocks are only there for the world generation.
                    var joint = joints.get(spot);
                    spots[before + i] = spot;
                    states[before + i] = joint == null ? own[block[0]] : number(numbers, joint.contains(":") ? joint : "minecraft:" + joint);
                    if (file.data().get(i) instanceof Map<?, ?> data && "minecraft:mob_spawner".equals(data.get("id"))) {
                        spawners.put(before + i, data);
                    }
                }
                up += (int) file.size().get(1);
            } catch (IOException exception) {
                throw new IllegalStateException(path + " cannot be read", exception);
            }
        }
        return new Template(blueprint, List.copyOf(numbers.keySet()), spots, states, spawners);
    }

    private static short number(Map<String, Short> numbers, String state) {
        var known = numbers.get(state);
        if (known == null) {
            known = (short) numbers.size();
            numbers.put(state, known);
        }
        return known;
    }

    private static int spot(int x, int y, int z) {
        return x | y << BITS | z << 2 * BITS;
    }

    private static String state(Map<?, ?> state) {
        var text = new StringBuilder((String) state.get("Name"));
        if (state.get("Properties") instanceof Map<?, ?> properties) {
            var parts = new ArrayList<String>();
            properties.forEach((key, value) -> parts.add(key + "=" + value));
            text.append('[').append(String.join(",", parts)).append(']');
        }
        return text.toString();
    }

    int size() {
        return spots.length;
    }

    Blueprint.Spot spot(int number) {
        int spot = spots[number];
        return new Blueprint.Spot(spot & 0xff, spot >> BITS & 0xff, spot >> 2 * BITS & 0xff);
    }

    /** Whether something of the building is above a block. If not, it is under the open sky, where trees may grow. */
    boolean roofed(int number) {
        return tops[column(spots[number])] > (spots[number] >> BITS & 0xff);
    }

    /** What the server needs to know about every kind of block, turned with the building. */
    BlockData[] blocks(Turn turn) {
        var blocks = new BlockData[palette.size()];
        for (int i = 0; i < blocks.length; i++) {
            var state = palette.get(i);
            BlockData data;
            try {
                data = Bukkit.createBlockData(state);
            } catch (IllegalArgumentException exception) {
                // A property that this server does not know. The block itself is more important.
                data = Bukkit.createBlockData(state.substring(0, state.indexOf('[') < 0 ? state.length() : state.indexOf('[')));
            }
            if (turn != Turn.NONE && state.contains("[")) {
                data.rotate(turn.rotation());
            }
            blocks[i] = data;
        }
        return blocks;
    }

    int state(int number) {
        return states[number];
    }

    /** Puts a block where it belongs, with everything that it has to know. */
    void put(int number, Block block, BlockData data) {
        if (data.getMaterial() == Material.AIR && block.getType() == Material.WATER) {
            // The entrance of a building in the sea. Only the ground must not be there.
            return;
        }
        block.setBlockData(data, false);
        var spawner = spawners.get(number);
        if (spawner != null) {
            if (block.getState() instanceof CreatureSpawner state) {
                spawner(state, spawner);
            }
            return;
        }
        var profile = chests.get(spots[number]);
        if (profile != null && block.getState() instanceof TileState state) {
            state.getPersistentDataContainer().set(LootService.PROFILE, PersistentDataType.STRING, profile);
            state.update(true, false);
        }
    }

    private static void spawner(CreatureSpawner state, Map<?, ?> data) {
        if (data.get("SpawnData") instanceof Map<?, ?> spawn && spawn.get("entity") instanceof Map<?, ?> entity && NamespacedKey.fromString(String.valueOf(entity.get("id"))) instanceof NamespacedKey key) {
            var type = org.bukkit.Registry.ENTITY_TYPE.get(key);
            state.setSpawnedType(type == null ? EntityType.ZOMBIE : type);
        }
        state.setMaxSpawnDelay(number(data, "MaxSpawnDelay", 800));
        state.setMinSpawnDelay(number(data, "MinSpawnDelay", 240));
        state.setDelay(number(data, "Delay", 20));
        state.setSpawnCount(number(data, "SpawnCount", 2));
        state.setMaxNearbyEntities(number(data, "MaxNearbyEntities", 4));
        state.setRequiredPlayerRange(number(data, "RequiredPlayerRange", 14));
        state.setSpawnRange(number(data, "SpawnRange", 4));
        state.update(true, false);
    }

    private static int number(Map<?, ?> data, String name, int normal) {
        return data.get(name) instanceof Number number ? number.intValue() : normal;
    }

    // --- The format of the files ---

    /** @param blocks the number in the palette, x, y and z. Most blocks have no data, so it is kept apart */
    private record Content(List<?> size, List<?> palette, int[][] blocks, Map<Integer, Object> data) {}

    private static Content file(DataInputStream in) throws IOException {
        try (in) {
            in.readByte();
            in.readUTF();
            List<?> size = List.of();
            List<?> palette = List.of();
            var blocks = new int[0][];
            var data = new HashMap<Integer, Object>();
            for (var type = in.readByte(); type != 0; type = in.readByte()) {
                switch (in.readUTF()) {
                    case "size" -> size = (List<?>) value(in, type);
                    case "palette" -> palette = (List<?>) value(in, type);
                    case "blocks" -> {
                        in.readByte();
                        blocks = new int[in.readInt()][];
                        for (int i = 0; i < blocks.length; i++) {
                            blocks[i] = block(in, i, data);
                        }
                    }
                    default -> value(in, type);
                }
            }
            return new Content(size, palette, blocks, data);
        }
    }

    private static int[] block(DataInputStream in, int number, Map<Integer, Object> data) throws IOException {
        var block = new int[4];
        for (var type = in.readByte(); type != 0; type = in.readByte()) {
            switch (in.readUTF()) {
                case "state" -> block[0] = in.readInt();
                case "pos" -> {
                    in.readByte();
                    in.readInt();
                    for (int axis = 1; axis <= 3; axis++) {
                        block[axis] = in.readInt();
                    }
                }
                case "nbt" -> data.put(number, value(in, type));
                default -> value(in, type);
            }
        }
        return block;
    }

    private static Object value(DataInputStream in, byte type) throws IOException {
        return switch (type) {
            case 1 -> in.readByte();
            case 2 -> in.readShort();
            case 3 -> in.readInt();
            case 4 -> in.readLong();
            case 5 -> in.readFloat();
            case 6 -> in.readDouble();
            case 7 -> in.readNBytes(in.readInt());
            case 8 -> in.readUTF();
            case 9 -> {
                var of = in.readByte();
                var list = new ArrayList<>();
                for (int left = in.readInt(); left > 0; left--) {
                    list.add(value(in, of));
                }
                yield list;
            }
            case 10 -> {
                var map = new LinkedHashMap<String, Object>();
                for (var of = in.readByte(); of != 0; of = in.readByte()) {
                    var name = in.readUTF();
                    map.put(name, value(in, of));
                }
                yield map;
            }
            case 11 -> {
                var numbers = new int[in.readInt()];
                for (int i = 0; i < numbers.length; i++) {
                    numbers[i] = in.readInt();
                }
                yield numbers;
            }
            case 12 -> {
                var numbers = new long[in.readInt()];
                for (int i = 0; i < numbers.length; i++) {
                    numbers[i] = in.readLong();
                }
                yield numbers;
            }
            default -> throw new IOException("unknown type " + type);
        };
    }
}
