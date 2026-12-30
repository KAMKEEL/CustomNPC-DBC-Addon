package kamkeel.npcdbc.core.record;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** What the server tells a {@link RecordReceiver}, as bytes. */
public final class RecordMessages {
    private static final int ALL = 0, CHANGED = 1, REMOVED = 2;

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
        Object tree = TreeBytes.read(in);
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

    /** The type, then the tree. */
    private static byte[] message(int type, Object tree) {
        byte[] body = TreeBytes.bytes(tree);
        byte[] message = new byte[body.length + 1];
        message[0] = (byte) type;
        System.arraycopy(body, 0, message, 1, body.length);
        return message;
    }
}
