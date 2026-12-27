package kamkeel.npcdbc.network.packets.get;

import io.netty.buffer.ByteBuf;
import kamkeel.npcdbc.controllers.CapsuleController;
import kamkeel.npcdbc.network.AbstractPacket;
import kamkeel.npcdbc.network.DBCPacketHandler;
import kamkeel.npcdbc.network.PacketChannel;
import kamkeel.npcdbc.network.packets.EnumPacketGet;
import net.minecraft.entity.player.EntityPlayer;

import java.io.IOException;
import java.util.HashMap;

public final class CapsuleInfo extends AbstractPacket {
    public static final String packetName = "NPC|CapInfo";

    private InfoType infoType;

    public CapsuleInfo() {
    }

    public CapsuleInfo(InfoType infoType) {
        this.infoType = infoType;
    }

    public enum InfoType {
        STRENGTH,
        COOLDOWN,
        EFFECT_TIME
    }

    @Override
    public Enum getType() {
        return EnumPacketGet.CapsuleInfo;
    }

    @Override
    public PacketChannel getChannel() {
        return DBCPacketHandler.GET_PACKETS;
    }

    @Override
    public void sendData(ByteBuf out) throws IOException {
        out.writeInt(this.infoType.ordinal());
        writeMap(out, getMap(this.infoType));
    }

    @Override
    public void receiveData(ByteBuf in, EntityPlayer player) throws IOException {
        InfoType type = InfoType.values()[in.readInt()];
        HashMap<Integer, HashMap<Integer, Integer>> map = readMap(in);

        if (type == InfoType.COOLDOWN)
            CapsuleController.Instance.capsuleCooldowns = map;
        else if (type == InfoType.STRENGTH)
            CapsuleController.Instance.capsuleStrength = map;
        else
            CapsuleController.Instance.capsuleEffectTimes = map;
    }

    private static HashMap<Integer, HashMap<Integer, Integer>> getMap(InfoType type) {
        if (type == InfoType.COOLDOWN)
            return CapsuleController.Instance.capsuleCooldowns;
        if (type == InfoType.STRENGTH)
            return CapsuleController.Instance.capsuleStrength;
        return CapsuleController.Instance.capsuleEffectTimes;
    }

    // Plain numbers on purpose: Java deserialization of network data can run code chosen by the sender
    private static void writeMap(ByteBuf out, HashMap<Integer, HashMap<Integer, Integer>> map) {
        out.writeInt(map.size());
        map.forEach((type, values) -> {
            out.writeInt(type);
            out.writeInt(values.size());
            values.forEach((id, value) -> {
                out.writeInt(id);
                out.writeInt(value);
            });
        });
    }

    private static HashMap<Integer, HashMap<Integer, Integer>> readMap(ByteBuf in) {
        HashMap<Integer, HashMap<Integer, Integer>> map = new HashMap<>();
        int types = in.readInt();
        for (int i = 0; i < types; i++) {
            HashMap<Integer, Integer> values = new HashMap<>();
            map.put(in.readInt(), values);
            int size = in.readInt();
            for (int j = 0; j < size; j++)
                values.put(in.readInt(), in.readInt());
        }
        return map;
    }
}
