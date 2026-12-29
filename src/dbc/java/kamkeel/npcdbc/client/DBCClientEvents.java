package kamkeel.npcdbc.client;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import cpw.mods.fml.relauncher.Side;
import kamkeel.npcdbc.client.sound.SoundHandler;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.network.LargeAbstractPacket;

/** The client events that don't need CustomNPC+. With it, {@code ClientEventHandler} is registered instead. */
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
        Hooks.SERVER_VALUES.get().disconnected();
    }

    protected void tickEnded() {
        if (soundTicks++ % 5 == 0)
            SoundHandler.verifySounds();
    }
}
