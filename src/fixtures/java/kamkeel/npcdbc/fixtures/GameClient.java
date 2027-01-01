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

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/** Enters and leaves worlds and servers. */
final class GameClient {
    private static final int RETRY_CONNECT = 20 * 15, JOIN_TIMEOUT = 20 * 30, ATTEMPTS = 3;

    private int connectingTicks, connections, waitingTicks, openings;
    private boolean joined, reopening, waitingForServer;

    static void prepare() {
        // Tests run beside the developer's work. Not muted, so sounds still play.
        Minecraft.getMinecraft().gameSettings.setSoundLevel(SoundCategory.MASTER, 0.05F);
        Watchdog.screen = () -> String.valueOf(Minecraft.getMinecraft().currentScreen);
    }

    /** The main menu is open and the last single-player world has stopped. */
    static boolean isInMenu() {
        MinecraftServer server = MinecraftServer.getServer();
        return Minecraft.getMinecraft().currentScreen instanceof GuiMainMenu && (server == null || server.isServerStopped());
    }

    static void openWorld(String world) {
        Minecraft.getMinecraft().launchIntegratedServer(world, world, new WorldSettings(1212121L, WorldSettings.GameType.CREATIVE, false, false, WorldType.FLAT).enableCommands());
    }

    /** Opens a world that {@link #retryOpening} then looks after. */
    void open(String world) {
        waitingTicks = openings = 0;
        joined = reopening = false;
        Watchdog.progress("opening " + world, Watchdog.OPEN);
        openWorld(world);
    }

    /**
     * Call every tick: a world sometimes drops the connection of its own player while opening, and is then opened again.
     */
    void retryOpening(String world, boolean playerIsIn, List<String> report) {
        if (joined)
            return;
        if (playerIsIn && !Watchdog.FAKE.equals("join")) {
            joined = true;
            Watchdog.progress("joined " + world, Watchdog.STEP);
        } else if (reopening) {
            if (isInMenu()) {
                reopening = false;
                Watchdog.progress("opening " + world + " again", Watchdog.OPEN);
                openWorld(world);
            }
        } else {
            // A world can take long to load. While the game ticks, the limit here is the one that counts.
            Watchdog.alive(Watchdog.OPEN);
            if (++waitingTicks < JOIN_TIMEOUT)
                return;
            waitingTicks = 0;
            if (++openings >= ATTEMPTS)
                Watchdog.end("the player never joined, " + ATTEMPTS + " times");
            report.add("      never joined, opening the world again");
            Watchdog.progress("leaving " + world, Watchdog.STEP);
            reopening = true;
            leave();
        }
    }

    static void leave() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld != null)
            mc.theWorld.sendQuittingDisconnectingPacket();
        mc.loadWorld(null);
        mc.displayGuiScreen(new GuiMainMenu());
    }

    /** Where the server in run/server reports. The second client of a run doesn't start in run/. */
    static Path serverReports() {
        String shared = System.getProperty("npcdbc.fixtures.shared");
        return shared != null ? Paths.get(shared) : new File(Minecraft.getMinecraft().mcDataDir, "server/fixture-reports").toPath();
    }

    /** Whether the server in run/server has started. Until then, joining it would be refused. */
    boolean serverIsReady() {
        File server = serverReports().toFile();
        if (new File(server, "ready.txt").exists())
            return true;
        // Written by the test scripts
        if (new File(server, "ended").exists())
            Watchdog.end("the server ended before it was ready");
        if (!waitingForServer)
            Watchdog.progress("waiting for the server", Watchdog.LAUNCH);
        waitingForServer = true;
        return false;
    }

    void connect(String port) {
        connectingTicks = 0;
        Watchdog.progress("connecting to " + port, Watchdog.CONNECT);
        FMLClientHandler.instance().setupServerList();
        FMLClientHandler.instance().connectToServer(new GuiMainMenu(), new ServerData("fixture", "localhost:" + port));
    }

    /** Call every tick: a server sometimes never answers the login. */
    void retryConnecting(String port, List<String> report) {
        Minecraft mc = Minecraft.getMinecraft();
        connectingTicks = mc.currentScreen instanceof GuiConnecting ? connectingTicks + 1 : 0;
        if (mc.thePlayer != null)
            connections = 0;
        if (connectingTicks == RETRY_CONNECT) {
            if (++connections >= ATTEMPTS)
                Watchdog.end("no answer to the login, " + ATTEMPTS + " times");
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
