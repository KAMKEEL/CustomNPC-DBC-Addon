package kamkeel.npcdbc.network.packets.get;

import io.netty.buffer.ByteBuf;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.record.RecordMessages;
import kamkeel.npcdbc.network.DBCPacketHandler;
import kamkeel.npcdbc.network.LargeAbstractPacket;
import kamkeel.npcdbc.network.PacketChannel;
import kamkeel.npcdbc.network.packets.EnumPacketGet;
import net.minecraft.entity.player.EntityPlayer;

import java.io.IOException;

/** Server to client: what {@link RecordMessages} wrote, for {@link Content#CLIENT}. */
public final class RecordsPacket extends LargeAbstractPacket {
    private byte[] message;

    public RecordsPacket() {
    }

    public RecordsPacket(byte[] message) {
        this.message = message;
    }

    @Override
    public Enum getType() {
        return EnumPacketGet.Records;
    }

    @Override
    public PacketChannel getChannel() {
        return DBCPacketHandler.GET_PACKETS;
    }

    @Override
    protected byte[] getData() {
        return message;
    }

    @Override
    protected void handleCompleteData(ByteBuf data, EntityPlayer player) throws IOException {
        byte[] bytes = new byte[data.readableBytes()];
        data.readBytes(bytes);
        RecordMessages.apply(bytes, Content.CLIENT);
    }
}
