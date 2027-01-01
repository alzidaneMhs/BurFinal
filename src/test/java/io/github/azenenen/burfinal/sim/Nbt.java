package io.github.azenenen.burfinal.sim;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.zip.GZIPInputStream;

/** Reads the format of the templates into maps, lists, numbers and texts. */
public final class Nbt {

    private Nbt() {}

    public static Object read(InputStream compressed) throws IOException {
        try (var in = new DataInputStream(new java.io.BufferedInputStream(new GZIPInputStream(compressed)))) {
            var type = in.readByte();
            in.readUTF();
            return value(in, type);
        }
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
                var list = new ArrayList<Object>();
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
            default -> throw new IOException("type " + type);
        };
    }
}
