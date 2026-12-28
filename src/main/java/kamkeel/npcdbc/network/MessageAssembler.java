package kamkeel.npcdbc.network;

import io.netty.buffer.ByteBuf;

import java.io.IOException;
import java.util.BitSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Joins the pieces of large messages from one connection. Nothing the sender claims is trusted.
 */
public class MessageAssembler {
    private final int pieceSize;
    private final int maxUnfinished;
    private final Map<UUID, Message> messages = new HashMap<>();
    private int unfinished;

    /**
     * @param maxUnfinished most bytes all unfinished messages may take together, so also the largest message
     */
    public MessageAssembler(int pieceSize, int maxUnfinished) {
        this.pieceSize = pieceSize;
        this.maxUnfinished = maxUnfinished;
    }

    /**
     * @param in starts with the piece; Forge pads packets, so anything after it is ignored
     * @return the whole message if this was its last piece, otherwise null
     */
    public synchronized byte[] add(UUID id, int totalSize, int offset, ByteBuf in) throws IOException {
        if (totalSize <= 0 || offset < 0 || offset >= totalSize || offset % pieceSize != 0)
            throw new IOException("Invalid piece: offset " + offset + " of " + totalSize);
        int length = Math.min(pieceSize, totalSize - offset);
        if (in.readableBytes() < length)
            throw new IOException("Incomplete piece: " + in.readableBytes() + " bytes at " + offset + " of " + totalSize);

        Message message = messages.get(id);
        if (message == null) {
            if (totalSize > maxUnfinished - unfinished)
                throw new IOException("Message too large: " + totalSize + " bytes, " + unfinished + " already waiting, limit " + maxUnfinished);
            message = new Message(totalSize);
            messages.put(id, message);
            unfinished += totalSize;
        } else if (message.data.length != totalSize)
            throw new IOException("Message size changed from " + message.data.length + " to " + totalSize);

        int index = offset / pieceSize;
        if (message.received.get(index))
            return null;
        in.readBytes(message.data, offset, length);
        message.received.set(index);

        if (message.received.cardinality() < (totalSize - 1) / pieceSize + 1)
            return null;
        messages.remove(id);
        unfinished -= totalSize;
        return message.data;
    }

    public synchronized void clear() {
        messages.clear();
        unfinished = 0;
    }

    private static class Message {
        final byte[] data;
        final BitSet received = new BitSet();

        Message(int size) {
            data = new byte[size];
        }
    }
}
