package kamkeel.npcdbc.client;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.InputEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import cpw.mods.fml.relauncher.Side;
import kamkeel.npcdbc.ContentSystem;
import kamkeel.npcdbc.client.gui.hud.RecordFormWheel;
import kamkeel.npcdbc.client.sound.FormSounds;
import kamkeel.npcdbc.client.sound.SoundHandler;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.network.LargeAbstractPacket;
import kamkeel.npcdbc.network.packets.player.FormHeatPacket;
import net.minecraft.client.Minecraft;

import java.util.Collections;

/** The client events that don't need CustomNPC+. With it, {@code ClientEventHandler} is registered instead. */
public class DBCClientEvents {
    private int soundTicks;

    @SubscribeEvent
    public void connectEvent(FMLNetworkEvent.ClientConnectedToServerEvent event) {
        // The records of the last server go before the next one sends its own.
        Content.CLIENT.all(Collections.emptyList());
        Content.CLIENT_PLAYERS.clear();
        FormKeys.reset();
        FormHeatPacket.clear();
        connected();
    }

    @SubscribeEvent
    public void logoutEvent(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        FormHeatPacket.clear();
        disconnected();
    }

    @SubscribeEvent
    public void handleSounds(TickEvent.ClientTickEvent event) {
        if (event.side == Side.CLIENT && event.phase == TickEvent.Phase.END)
            tickEnded();
    }

    protected void connected() {
    }

    @SubscribeEvent
    public void formWheelKey(InputEvent.KeyInputEvent event) {
        openFormWheel();
    }

    @SubscribeEvent
    public void formWheelButton(InputEvent.MouseInputEvent event) {
        openFormWheel();
    }

    /** The old wheel is {@code ClientEventHandler}'s. */
    private void openFormWheel() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen == null && mc.thePlayer != null && ContentSystem.usesRecords()
            && KeyHandler.FormWheelKey.isPressed())
            mc.displayGuiScreen(new RecordFormWheel());
    }

    @SubscribeEvent
    public void formKeys(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.START)
            FormKeys.tick();
    }

    protected void disconnected() {
        LargeAbstractPacket.clearReceived();
        Hooks.SERVER_VALUES.get().disconnected();
    }

    protected void tickEnded() {
        if (soundTicks++ % 5 == 0)
            SoundHandler.verifySounds();
        FormSounds.tick();
    }
}
