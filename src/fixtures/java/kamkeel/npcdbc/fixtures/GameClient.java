package kamkeel.npcdbc.fixtures;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import cpw.mods.fml.client.FMLClientHandler;
import cpw.mods.fml.relauncher.ReflectionHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.multiplayer.GuiConnecting;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.NetworkManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;

import java.util.List;

/** Enters and leaves worlds and servers. */
final class GameClient {
    private static final int RETRY_CONNECT = 20 * 15;

    private int connectingTicks;

    /** Tests run beside the developer's work. Not muted, so sounds still play. */
    static void turnDownVolume() {
        Minecraft.getMinecraft().gameSettings.setSoundLevel(SoundCategory.MASTER, 0.05F);
    }

    /** The main menu is open and the last single-player world has stopped. */
    static boolean isInMenu() {
        MinecraftServer server = MinecraftServer.getServer();
        return Minecraft.getMinecraft().currentScreen instanceof GuiMainMenu && (server == null || server.isServerStopped());
    }

    static void openWorld(String world) {
        Minecraft.getMinecraft().launchIntegratedServer(world, world, new WorldSettings(1212121L, WorldSettings.GameType.CREATIVE, false, false, WorldType.FLAT).enableCommands());
    }

    static void leave() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld != null)
            mc.theWorld.sendQuittingDisconnectingPacket();
        mc.loadWorld(null);
        mc.displayGuiScreen(new GuiMainMenu());
    }

    void connect(String port) {
        connectingTicks = 0;
        FMLClientHandler.instance().setupServerList();
        FMLClientHandler.instance().connectToServer(new GuiMainMenu(), new ServerData("fixture", "localhost:" + port));
    }

    /** Call every tick: a server sometimes never answers the login. */
    void retryConnecting(String port, List<String> report) {
        Minecraft mc = Minecraft.getMinecraft();
        connectingTicks = mc.currentScreen instanceof GuiConnecting ? connectingTicks + 1 : 0;
        if (connectingTicks == RETRY_CONNECT) {
            report.add("      no answer to the login, connecting again");
            closeConnection((GuiConnecting) mc.currentScreen);
            connect(port);
        }
    }

    /** Replacing the screen leaves its connection open, and the server could still log the player in through it. */
    private static void closeConnection(GuiConnecting screen) {
        NetworkManager connection = ReflectionHelper.getPrivateValue(GuiConnecting.class, screen, "networkManager", "field_146371_g");
        if (connection != null)
            connection.closeChannel(new ChatComponentText("Connecting again"));
    }

    /**
     * Runs this with the client's thread stopped. In single-player it shares DBC's settings, which its HUD changes
     * for a moment each time it works out an attribute.
     */
    static void whileClientWaits(Runnable action) {
        CountDownLatch waiting = new CountDownLatch(1), done = new CountDownLatch(1);
        Minecraft.getMinecraft().func_152344_a(() -> {
            waiting.countDown();
            await(done);
        });
        await(waiting);
        try {
            action.run();
        } finally {
            done.countDown();
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(10, TimeUnit.MINUTES))
                throw new IllegalStateException("the other thread never came");
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }
}
