package kamkeel.npcdbc.network;

import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.entity.player.EntityPlayer;
import noppes.npcs.LogWriter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A message split into pieces, for the server to send to clients. Receiving one on the server
 * would need an assembler per player with a much lower limit.
 */
public abstract class LargeAbstractPacket extends AbstractPacket {
    private static final int CHUNK_SIZE = 10000;
    private static final int MAX_SIZE = 64 * 1024 * 1024;
    private static final MessageAssembler RECEIVED = new MessageAssembler(CHUNK_SIZE, MAX_SIZE);

    /**
     * Drops unfinished messages, whose remaining pieces will never come after a disconnect.
     */
    public static void clearReceived() {
        RECEIVED.clear();
    }

    /**
     * Create multiple FMLProxyPacket objects, each containing up to CHUNK_SIZE bytes.
     */
    @Override
    public List<FMLProxyPacket> generatePackets() {
        List<FMLProxyPacket> packets = new ArrayList<>();
        PacketChannel packetChannel = getChannel();

        byte[] fullData;
        try {
            fullData = getData();
        } catch (IOException e) {
            e.printStackTrace();
            return packets;
        }

        int totalSize = fullData.length;
        if (totalSize > MAX_SIZE) {
            LogWriter.error(getClass().getSimpleName() + " is too large to send: " + totalSize + " bytes, limit " + MAX_SIZE);
            return packets;
        }
        UUID packetId = UUID.randomUUID();

        // Break data into CHUNK_SIZE chunks
        for (int offset = 0; offset < totalSize; offset += CHUNK_SIZE) {
            int chunkSize = Math.min(CHUNK_SIZE, totalSize - offset);
            ByteBuf chunkBuf = Unpooled.buffer();

            chunkBuf.writeInt(packetChannel.getChannelType().ordinal());
            chunkBuf.writeInt(getType().ordinal());

            chunkBuf.writeLong(packetId.getMostSignificantBits());
            chunkBuf.writeLong(packetId.getLeastSignificantBits());
            chunkBuf.writeInt(totalSize);
            chunkBuf.writeInt(offset);
            chunkBuf.writeInt((totalSize + CHUNK_SIZE - 1) / CHUNK_SIZE);

            chunkBuf.writeBytes(fullData, offset, chunkSize);

            FMLProxyPacket proxyPacket = new FMLProxyPacket(chunkBuf, packetChannel.getChannelName());
            packets.add(proxyPacket);
        }
        return packets;
    }

    @Override
    public void receiveData(ByteBuf in, EntityPlayer player) throws IOException {
        UUID packetId = new UUID(in.readLong(), in.readLong());
        int totalSize = in.readInt();
        int offset = in.readInt();
        in.readInt(); // Number of pieces, unused
        byte[] piece = new byte[in.readableBytes()];
        in.readBytes(piece);

        byte[] message = RECEIVED.add(packetId, totalSize, offset, piece);
        if (message != null)
            handleCompleteData(Unpooled.wrappedBuffer(message), player);
    }

    protected abstract byte[] getData() throws IOException;

    protected abstract void handleCompleteData(ByteBuf data, EntityPlayer player) throws IOException;

    @Override
    public final FMLProxyPacket generatePacket() {
        return null;
    }

    @Override
    public void sendData(ByteBuf out) throws IOException {
    }
}
