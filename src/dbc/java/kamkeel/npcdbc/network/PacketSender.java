package kamkeel.npcdbc.network;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;

/** What carries our packets. Another network library goes behind this. */
public interface PacketSender {
    void sendToServer(AbstractPacket packet);

    void sendToPlayer(AbstractPacket packet, EntityPlayerMP player);

    void sendToAll(AbstractPacket packet);

    void sendToDimension(AbstractPacket packet, int dimensionId);

    void sendTracking(AbstractPacket packet, Entity entity);
}
