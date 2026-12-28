package kamkeel.npcdbc.fixtures;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import kamkeel.npcdbc.constants.enums.EnumNBTType;
import kamkeel.npcdbc.network.AbstractPacket;
import kamkeel.npcdbc.network.DBCPacketHandler;
import kamkeel.npcdbc.network.packets.get.CapsuleInfo;
import kamkeel.npcdbc.network.packets.get.DBCInfoSyncPacket;
import kamkeel.npcdbc.network.packets.player.DBCSetValPacket;
import kamkeel.npcs.util.ByteBufUtils;

import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Packets a modified client could send. The server must drop them, or in the case of the rage value, limit it.
 */
public class ForgedPackets {
    static final int CLAIMED_SIZE = 800_000_000;
    static final String FORBIDDEN_TAG = "npcdbcForged";
    private static final AbstractPacket[] SENT = {new CapsuleInfo(), new DBCInfoSyncPacket()};

    private final Set<Long> received = ConcurrentHashMap.newKeySet();

    void listen() {
        for (AbstractPacket packet : SENT)
            DBCPacketHandler.Instance.getEventChannel(packet).register(this);
    }

    @SubscribeEvent
    public void received(FMLNetworkEvent.ServerCustomPacketEvent event) {
        if (event.packet.payload().capacity() >= 8)
            received.add(event.packet.payload().getLong(0));
    }

    boolean allArrived() {
        return Arrays.stream(SENT).allMatch(packet -> received.contains(start(packet).readLong()));
    }

    public static void send(String player) {
        ByteBuf capsules = start(new CapsuleInfo());
        capsules.writeInt(CapsuleInfo.InfoType.COOLDOWN.ordinal());
        capsules.writeInt(0);
        send(new CapsuleInfo(), capsules);

        ByteBuf sync = start(new DBCInfoSyncPacket());
        sync.writeLong(1);
        sync.writeLong(1);
        sync.writeInt(CLAIMED_SIZE);
        sync.writeInt(0);
        sync.writeInt(CLAIMED_SIZE / 10000);
        sync.writeBytes(new byte[10000]);
        send(new DBCInfoSyncPacket(), sync);

        ByteBuf value = startValue(player, EnumNBTType.STRING, FORBIDDEN_TAG);
        ByteBufUtils.writeUTF8String(value, "forged");
        send(new DBCSetValPacket(), value);

        ByteBuf rage = startValue("SomeoneElse", EnumNBTType.INT, "jrmcSaiRg");
        rage.writeInt(250);
        send(new DBCSetValPacket(), rage);
    }

    private static ByteBuf startValue(String player, EnumNBTType type, String tag) {
        ByteBuf data = start(new DBCSetValPacket());
        ByteBufUtils.writeUTF8String(data, player);
        data.writeInt(type.ordinal());
        ByteBufUtils.writeUTF8String(data, tag);
        return data;
    }

    private static ByteBuf start(AbstractPacket packet) {
        ByteBuf data = Unpooled.buffer();
        data.writeInt(packet.getChannel().getChannelType().ordinal());
        data.writeInt(packet.getType().ordinal());
        return data;
    }

    private static void send(AbstractPacket packet, ByteBuf data) {
        DBCPacketHandler.Instance.getEventChannel(packet).sendToServer(new FMLProxyPacket(data, packet.getChannel().getChannelName()));
    }
}
