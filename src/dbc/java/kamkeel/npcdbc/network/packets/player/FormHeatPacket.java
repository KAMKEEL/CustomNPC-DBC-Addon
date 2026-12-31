package kamkeel.npcdbc.network.packets.player;

import io.netty.buffer.ByteBuf;
import kamkeel.npcdbc.network.AbstractPacket;
import kamkeel.npcdbc.network.DBCPacketHandler;
import kamkeel.npcdbc.network.PacketChannel;
import kamkeel.npcdbc.network.packets.EnumPacketPlayer;
import net.minecraft.entity.player.EntityPlayer;

import java.io.IOException;

/** What the heat bar shows while record forms are the content, whose heat only the server knows. */
public final class FormHeatPacket extends AbstractPacket {
    /** The bar shows DBC's own heat. */
    public static final float NONE = -1;
    private static float shown = NONE;

    private float percentage;

    public FormHeatPacket(float percentage) {
        this.percentage = percentage;
    }

    public FormHeatPacket() {
    }

    /** On the client, in percent, or {@link #NONE}. */
    public static float shown() {
        return shown;
    }

    public static void clear() {
        shown = NONE;
    }

    @Override
    public Enum getType() {
        return EnumPacketPlayer.FormHeat;
    }

    @Override
    public PacketChannel getChannel() {
        return DBCPacketHandler.PLAYER_PACKETS;
    }

    @Override
    public void sendData(ByteBuf out) throws IOException {
        out.writeFloat(percentage);
    }

    @Override
    public void receiveData(ByteBuf in, EntityPlayer player) throws IOException {
        shown = in.readFloat();
    }
}
