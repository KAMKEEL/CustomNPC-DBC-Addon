package kamkeel.npcdbc.network.packets.player;

import io.netty.buffer.ByteBuf;
import kamkeel.npcdbc.constants.enums.EnumNBTType;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.network.AbstractPacket;
import kamkeel.npcdbc.network.DBCPacketHandler;
import kamkeel.npcdbc.network.PacketChannel;
import kamkeel.npcdbc.network.packets.EnumPacketPlayer;
import kamkeel.npcs.util.ByteBufUtils;
import net.minecraft.entity.player.EntityPlayer;
import noppes.npcs.LogWriter;

import java.io.IOException;

public final class DBCSetValPacket extends AbstractPacket {
    public static final String packetName = "NPC|SetValue";
    private EnumNBTType type;
    private EntityPlayer player;
    private String tag;
    private Object value;

    public DBCSetValPacket(EntityPlayer player, EnumNBTType type, String tag, Object value) {
        this.player = player;
        this.type = type;
        this.tag = tag;
        this.value = value;
    }

    public DBCSetValPacket() {
    }

    @Override
    public Enum getType() {
        return EnumPacketPlayer.SetVal;
    }

    @Override
    public PacketChannel getChannel() {
        return DBCPacketHandler.PLAYER_PACKETS;
    }

    @Override
    public void sendData(ByteBuf out) throws IOException {
        ByteBufUtils.writeUTF8String(out, this.player.getCommandSenderName());
        out.writeInt(this.type.ordinal());
        ByteBufUtils.writeUTF8String(out, this.tag);
        DBCData dbcData = DBCData.get(this.player);
        switch (this.type) {
            case STRING:
                ByteBufUtils.writeUTF8String(out, (String) value);
                dbcData.getRawCompound().setString(tag, (String) value);
                break;
            case BYTE:
                out.writeByte((byte) value);
                dbcData.getRawCompound().setByte(tag, (byte) value);
                break;
            case INT:
                out.writeInt((int) value);
                dbcData.getRawCompound().setInteger(tag, (int) value);
                break;
            case FLOAT:
                out.writeFloat((float) value);
                dbcData.getRawCompound().setFloat(tag, (float) value);
                break;
            case DOUBLE:
                out.writeDouble((double) value);
                dbcData.getRawCompound().setDouble(tag, (double) value);
                break;
            case BOOLEAN:
                out.writeBoolean((boolean) value);
                dbcData.getRawCompound().setBoolean(tag, (boolean) value);
                break;
        }
    }

    /**
     * Changes only the player who sent it, and only the values a client decides itself.
     */
    @Override
    public void receiveData(ByteBuf in, EntityPlayer player) throws IOException {
        ByteBufUtils.readUTF8String(in); // Player name, not trusted
        int type = in.readInt();
        String tag = ByteBufUtils.readUTF8String(in);
        DBCData dbcData = DBCData.get(player);

        if (type == EnumNBTType.BOOLEAN.ordinal() && ("DBCisFlying".equals(tag) || "DBCIsFnPressed".equals(tag))) {
            dbcData.getRawCompound().setBoolean(tag, in.readBoolean());
            dbcData.syncFieldFromNBT(tag);
        } else if (type == EnumNBTType.INT.ordinal() && "jrmcSaiRg".equals(tag)) {
            dbcData.getRawCompound().setInteger(tag, Math.max(0, Math.min(in.readInt(), 100)));
        } else {
            LogWriter.error(player.getCommandSenderName() + " tried to set a value clients may not set");
        }
    }
}
