package kamkeel.npcdbc.network.packets.get;

import io.netty.buffer.ByteBuf;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.player.PlayerMessages;
import kamkeel.npcdbc.network.DBCPacketHandler;
import kamkeel.npcdbc.network.LargeAbstractPacket;
import kamkeel.npcdbc.network.PacketChannel;
import kamkeel.npcdbc.network.packets.EnumPacketGet;
import net.minecraft.entity.player.EntityPlayer;

import java.io.IOException;

/** Server to client: what {@link PlayerMessages} wrote, for {@link Content#CLIENT_PLAYERS}. */
public final class PlayersPacket extends LargeAbstractPacket {
    private byte[] message;

    public PlayersPacket() {
    }

    public PlayersPacket(byte[] message) {
        this.message = message;
    }

    @Override
    public Enum getType() {
        return EnumPacketGet.Players;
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
        PlayerMessages.apply(bytes, Content.CLIENT_PLAYERS);
    }
}
