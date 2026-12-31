package kamkeel.npcdbc.migration;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * Reads a gzipped NBT file into the same trees as {@link NbtText}. Minecraft's reader is not used: on a cut off file
 * it throws a crash report instead of an {@code IOException}.
 */
final class NbtBinary {
    private static final int MAX_DEPTH = 200;

    private NbtBinary() {
    }

    static Map<String, Object> read(byte[] file) throws IOException {
        // All of it first, so that a cut off file fails here.
        ByteArrayOutputStream unzipped = new ByteArrayOutputStream();
        try (InputStream in = new GZIPInputStream(new ByteArrayInputStream(file))) {
            byte[] buffer = new byte[8192];
            for (int read = in.read(buffer); read != -1; read = in.read(buffer))
                unzipped.write(buffer, 0, read);
        }
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(unzipped.toByteArray()));
        if (in.readByte() != 10)
            throw new IOException("Not a compound");
        in.readUTF();
        return compound(in, 0);
    }

    private static Map<String, Object> compound(DataInputStream in, int depth) throws IOException {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int type = in.readByte(); type != 0; type = in.readByte()) {
            String name = in.readUTF();
            map.put(name, value(in, type, depth + 1));
        }
        return map;
    }

    private static Object value(DataInputStream in, int type, int depth) throws IOException {
        if (depth > MAX_DEPTH)
            throw new IOException("Nested too deep");
        switch (type) {
            case 1:
                return in.readByte();
            case 2:
                return in.readShort();
            case 3:
                return in.readInt();
            case 4:
                return in.readLong();
            case 5:
                return in.readFloat();
            case 6:
                return in.readDouble();
            case 7:
            case 11: {
                int length = length(in);
                List<Object> list = new ArrayList<>();
                for (int i = 0; i < length; i++)
                    list.add(type == 7 ? (Object) in.readByte() : (Object) in.readInt());
                return list;
            }
            case 8:
                return in.readUTF();
            case 9: {
                int of = in.readByte();
                int length = length(in);
                List<Object> list = new ArrayList<>();
                for (int i = 0; i < length; i++)
                    list.add(value(in, of, depth + 1));
                return list;
            }
            case 10:
                return compound(in, depth);
            default:
                throw new IOException("Unknown tag type " + type);
        }
    }

    private static int length(DataInputStream in) throws IOException {
        int length = in.readInt();
        // Every entry takes at least one byte.
        if (length > in.available())
            throw new IOException("A list is longer than the file");
        return length;
    }
}
