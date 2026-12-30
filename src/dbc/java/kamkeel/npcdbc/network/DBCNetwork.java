package kamkeel.npcdbc.network;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;

public final class DBCNetwork {
    private static PacketSender sender;

    private DBCNetwork() {
    }

    public static void setSender(PacketSender sender) {
        DBCNetwork.sender = sender;
    }

    public static void sendToServer(AbstractPacket packet) {
        sender.sendToServer(packet);
    }

    public static void sendToPlayer(AbstractPacket packet, EntityPlayerMP player) {
        sender.sendToPlayer(packet, player);
    }

    public static void sendToAll(AbstractPacket packet) {
        sender.sendToAll(packet);
    }

    public static void sendToDimension(AbstractPacket packet, int dimensionId) {
        sender.sendToDimension(packet, dimensionId);
    }

    /** To every player near the entity. */
    public static void sendTracking(AbstractPacket packet, Entity entity) {
        sender.sendTracking(packet, entity);
    }
}
