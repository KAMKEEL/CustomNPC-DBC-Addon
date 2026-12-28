package kamkeel.npcdbc.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.Test;

import java.io.IOException;
import java.util.UUID;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

public class MessageAssemblerTest {
    private final MessageAssembler assembler = new MessageAssembler(10, 100);
    private final UUID id = UUID.randomUUID();
    private final byte[] message = message(25);

    @Test
    public void joinsPiecesInAnyOrder() throws IOException {
        assertNull(add(id, message, 20));
        assertNull(add(id, message, 0));
        assertArrayEquals(message, add(id, message, 10));
    }

    @Test
    public void joinsMessageOfOnePiece() throws IOException {
        assertArrayEquals(message(10), add(id, message(10), 0));
    }

    @Test
    public void keepsMessagesApart() throws IOException {
        byte[] other = message(12);
        UUID otherId = UUID.randomUUID();
        assertNull(add(id, message, 0));
        assertNull(add(otherId, other, 0));
        assertArrayEquals(other, add(otherId, other, 10));
        assertNull(add(id, message, 10));
        assertArrayEquals(message, add(id, message, 20));
    }

    @Test
    public void ignoresPaddingAfterPiece() throws IOException {
        // FMLProxyPacket sends the whole backing array of a buffer that grows in powers of two
        assertNull(assembler.add(id, 25, 0, padded(0, 10)));
        assertNull(assembler.add(id, 25, 10, padded(10, 10)));
        assertArrayEquals(message, assembler.add(id, 25, 20, padded(20, 5)));
    }

    private ByteBuf padded(int offset, int length) {
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeBytes(message, offset, length);
        return Unpooled.wrappedBuffer(buffer.array());
    }

    @Test
    public void repeatedPieceDoesNotCompleteMessage() throws IOException {
        assertNull(add(id, message, 0));
        assertNull(add(id, message, 0));
        assertNull(add(id, message, 0));
        assertNull(add(id, message, 10));
        assertArrayEquals(message, add(id, message, 20));
    }

    @Test
    public void rejectsMessagesOverTheLimit() throws IOException {
        assertThrows(IOException.class, () -> assembler.add(id, Integer.MAX_VALUE, 0, bytes(10)));
        assembler.add(id, 60, 0, bytes(10));
        assertThrows(IOException.class, () -> assembler.add(UUID.randomUUID(), 41, 0, bytes(10)));
        assertNull(assembler.add(UUID.randomUUID(), 40, 0, bytes(10)));
    }

    @Test
    public void finishedAndClearedMessagesFreeTheirSpace() throws IOException {
        for (int i = 0; i < 50; i++)
            assertArrayEquals(message(10), add(UUID.randomUUID(), message(10), 0));
        assembler.add(id, 100, 0, bytes(10));
        assembler.clear();
        assertNull(assembler.add(id, 100, 0, bytes(10)));
    }

    @Test
    public void rejectsWrongPieces() throws IOException {
        assertThrows(IOException.class, () -> assembler.add(id, 0, 0, bytes(0)));
        assertThrows(IOException.class, () -> assembler.add(id, -5, 0, bytes(10)));
        assertThrows(IOException.class, () -> assembler.add(id, 25, -10, bytes(10)));
        assertThrows(IOException.class, () -> assembler.add(id, 25, 30, bytes(10)));
        assertThrows(IOException.class, () -> assembler.add(id, 25, 5, bytes(10)));
        assertThrows(IOException.class, () -> assembler.add(id, 25, 20, bytes(4)));
        add(id, message, 0);
        assertThrows(IOException.class, () -> assembler.add(id, 35, 10, bytes(10)));
    }

    private byte[] add(UUID id, byte[] message, int offset) throws IOException {
        return assembler.add(id, message.length, offset, Unpooled.wrappedBuffer(message, offset, Math.min(10, message.length - offset)));
    }

    private static ByteBuf bytes(int size) {
        return Unpooled.wrappedBuffer(new byte[size]);
    }

    private static byte[] message(int size) {
        byte[] message = new byte[size];
        for (int i = 0; i < size; i++)
            message[i] = (byte) (i + 1);
        return message;
    }
}
