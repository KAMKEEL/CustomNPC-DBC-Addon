package kamkeel.npcdbc.client;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import cpw.mods.fml.relauncher.Side;
import kamkeel.npcdbc.client.sound.SoundHandler;
import kamkeel.npcdbc.network.LargeAbstractPacket;

/**
 * The client events that don't need CustomNPC+. With it, {@code ClientEventHandler} is registered instead.
 * Don't override an event method there: Forge drops one that doesn't repeat the annotation, and only prints an error.
 */
public class DBCClientEvents {
    private int soundTicks;

    @SubscribeEvent
    public void logoutEvent(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        disconnected();
    }

    @SubscribeEvent
    public void handleSounds(TickEvent.ClientTickEvent event) {
        if (event.side == Side.CLIENT && event.phase == TickEvent.Phase.END)
            tickEnded();
    }

    protected void disconnected() {
        LargeAbstractPacket.clearReceived();
    }

    protected void tickEnded() {
        if (soundTicks++ % 5 == 0)
            SoundHandler.verifySounds();
    }
}
