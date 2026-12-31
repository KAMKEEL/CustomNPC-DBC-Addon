package kamkeel.npcdbc.client.render;

import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.player.PlayerRecords;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;

/** What this client was told a player owns and selected. */
public final class ClientRecords {
    private ClientRecords() {
    }

    public static PlayerRecords of(EntityPlayer player) {
        return player == Minecraft.getMinecraft().thePlayer
            ? Content.CLIENT_PLAYERS.own() : Content.CLIENT_PLAYERS.get(player.getUniqueID());
    }
}
