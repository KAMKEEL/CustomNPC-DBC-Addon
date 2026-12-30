package kamkeel.npcdbc.network;

import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.player.PlayerSharing;
import kamkeel.npcdbc.core.player.PlayerStore;
import kamkeel.npcdbc.network.packets.get.PlayersPacket;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Keeps the clients' copies of what players have up to date. */
public final class PlayerSync implements PlayerSharing.Outbox {
    private static PlayerStore listened;
    private static PlayerSharing sharing;

    private PlayerSync() {
    }

    /** On the server thread, after the records were sent. */
    public static void join(EntityPlayerMP player) {
        PlayerStore players = Content.players();
        if (players == null)
            return;
        if (players != listened) {
            sharing = new PlayerSharing(players, () -> online().keySet(), new PlayerSync());
            listened = players;
        }
        sharing.join(player.getUniqueID());
    }

    private static Map<UUID, EntityPlayerMP> online() {
        Map<UUID, EntityPlayerMP> online = new LinkedHashMap<>();
        for (Object player : (List<?>) MinecraftServer.getServer().getConfigurationManager().playerEntityList)
            online.put(((EntityPlayerMP) player).getUniqueID(), (EntityPlayerMP) player);
        return online;
    }

    @Override
    public void toAll(byte[] message) {
        DBCNetwork.sendToAll(new PlayersPacket(message));
    }

    @Override
    public void to(UUID player, byte[] message) {
        EntityPlayerMP target = online().get(player);
        if (target != null)
            DBCNetwork.sendToPlayer(new PlayersPacket(message), target);
    }
}
