package kamkeel.npcdbc.core.record;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What the server tells a {@link RecordReceiver}, as bytes. */
public final class RecordMessages {
    private static final int ALL = 0, CHANGED = 1, REMOVED = 2;
    private static final int MAP = 0, LIST = 1, TEXT = 2, WHOLE = 3, DECIMAL = 4, TRUE = 5, FALSE = 6;
    /** Far above any real record, low enough for the stack. */
    private static final int MAX_DEPTH = 200;

    private RecordMessages() {
    }

    public static byte[] all(Collection<ContentRecord> records) {
        List<Object> trees = new ArrayList<>();
        records.forEach(record -> trees.add(RecordCodec.write(record)));
        return message(ALL, trees);
    }

    public static byte[] changed(ContentRecord record) {
        return message(CHANGED, RecordCodec.write(record));
    }

    public static byte[] removed(RecordId id) {
        return message(REMOVED, id.toString());
    }

    /** @throws IOException if the message can't be read; the receiver is then untouched */
    public static void apply(byte[] message, RecordReceiver to) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(message));
        int type = in.readUnsignedByte();
        Object tree = read(in, 0);
        try {
            if (type == ALL && tree instanceof List) {
                List<ContentRecord> records = new ArrayList<>();
                for (Object record : (List<?>) tree)
                    records.add(RecordCodec.read(record));
                to.all(records);
            } else if (type == CHANGED) {
                to.changed(RecordCodec.read(tree));
            } else {
                RecordId id = type == REMOVED && tree instanceof String ? RecordId.parse((String) tree) : null;
                if (id == null)
                    throw new IOException("Unknown record message " + type);
                to.removed(id);
            }
        } catch (IllegalArgumentException e) {
            throw new IOException("Bad record message", e);
        }
    }

    private static byte[] message(int type, Object tree) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeByte(type);
            write(out, tree);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return bytes.toByteArray();
    }

    private static void write(DataOutputStream out, Object tree) throws IOException {
        if (tree instanceof Map) {
            Map<?, ?> map = (Map<?, ?>) tree;
            out.writeByte(MAP);
            out.writeInt(map.size());
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                writeText(out, (String) entry.getKey());
                write(out, entry.getValue());
            }
        } else if (tree instanceof List) {
            out.writeByte(LIST);
            out.writeInt(((List<?>) tree).size());
            for (Object element : (List<?>) tree)
                write(out, element);
        } else if (tree instanceof String) {
            out.writeByte(TEXT);
            writeText(out, (String) tree);
        } else if (tree instanceof Boolean) {
            out.writeByte((Boolean) tree ? TRUE : FALSE);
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

    private static Object read(DataInputStream in, int depth) throws IOException {
        if (depth > MAX_DEPTH)
            throw new IOException("Too deeply nested");
        int tag = in.readUnsignedByte();
        switch (tag) {
            case MAP: {
                Map<String, Object> map = new LinkedHashMap<>();
                for (int left = in.readInt(); left > 0; left--)
                    map.put(readText(in), read(in, depth + 1));
                return map;
            }
            case LIST: {
                List<Object> list = new ArrayList<>();
                for (int left = in.readInt(); left > 0; left--)
                    list.add(read(in, depth + 1));
                return list;
            }
            case TEXT:
                return readText(in);
            case WHOLE:
                return in.readLong();
            case DECIMAL:
                return in.readDouble();
            case TRUE:
                return true;
            case FALSE:
                return false;
            default:
                throw new IOException("Unknown tag " + tag);
        }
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
