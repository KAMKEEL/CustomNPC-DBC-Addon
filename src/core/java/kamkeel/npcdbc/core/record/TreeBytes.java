package kamkeel.npcdbc.core.record;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A tree of maps, lists, text, numbers and booleans, as bytes. */
public final class TreeBytes {
    private static final int MAP = 0, LIST = 1, TEXT = 2, WHOLE = 3, DECIMAL = 4, TRUE = 5, FALSE = 6;
    /** Far above any real record, low enough for the stack. */
    private static final int MAX_DEPTH = 200;

    private TreeBytes() {
    }

    public static byte[] bytes(Object tree) {
        var bytes = new ByteArrayOutputStream();
        try (var out = new DataOutputStream(bytes)) {
            write(out, tree);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return bytes.toByteArray();
    }

    private static void write(DataOutputStream out, Object tree) throws IOException {
        if (tree instanceof Map<?, ?> map) {
            out.writeByte(MAP);
            out.writeInt(map.size());
            for (var entry : map.entrySet()) {
                writeText(out, (String) entry.getKey());
                write(out, entry.getValue());
            }
        } else if (tree instanceof List<?> list) {
            out.writeByte(LIST);
            out.writeInt(list.size());
            for (Object element : list)
                write(out, element);
        } else if (tree instanceof String text) {
            out.writeByte(TEXT);
            writeText(out, text);
        } else if (tree instanceof Boolean flag) {
            out.writeByte(flag ? TRUE : FALSE);
        } else if (tree instanceof Double || tree instanceof Float) {
            out.writeByte(DECIMAL);
            out.writeDouble(((Number) tree).doubleValue());
        } else {
            out.writeByte(WHOLE);
            out.writeLong(((Number) tree).longValue());
        }
    }

    /** Not writeUTF, which stops at 65535 bytes. */
    private static void writeText(DataOutputStream out, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        out.writeInt(bytes.length);
        out.write(bytes);
    }

    public static Object read(DataInputStream in) throws IOException {
        return read(in, 0);
    }

    private static Object read(DataInputStream in, int depth) throws IOException {
        if (depth > MAX_DEPTH)
            throw new IOException("Too deeply nested");
        int tag = in.readUnsignedByte();
        return switch (tag) {
            case MAP -> {
                Map<String, Object> map = new LinkedHashMap<>();
                for (int left = in.readInt(); left > 0; left--)
                    map.put(readText(in), read(in, depth + 1));
                yield map;
            }
            case LIST -> {
                List<Object> list = new ArrayList<>();
                for (int left = in.readInt(); left > 0; left--)
                    list.add(read(in, depth + 1));
                yield list;
            }
            case TEXT -> readText(in);
            case WHOLE -> in.readLong();
            case DECIMAL -> in.readDouble();
            case TRUE -> true;
            case FALSE -> false;
            default -> throw new IOException("Unknown tag " + tag);
        };
    }

    private static String readText(DataInputStream in) throws IOException {
        int length = in.readInt();
        // Checked before reserving memory for it.
        if (length < 0 || length > in.available())
            throw new IOException("Text of " + length + " bytes does not fit");
        byte[] bytes = new byte[length];
        in.readFully(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
