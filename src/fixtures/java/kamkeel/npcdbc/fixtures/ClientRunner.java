package kamkeel.npcdbc.fixtures;

import cpw.mods.fml.client.FMLClientHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;
import kamkeel.npcdbc.fixtures.crystal.ScreenTrial;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.multiplayer.GuiConnecting;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.NetworkSystem;
import net.minecraft.util.ChatComponentText;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import noppes.npcs.config.ConfigMain;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/**
 * Opens each listed world, runs the steps of its mode on the server thread, saves, and closes the game at the end.
 */
public class ClientRunner {
    private static final int STEP_DELAY = 20;
    private static final int JOIN_TIMEOUT = 20 * 60;
    private static final int RETRY_CONNECT = 20 * 15;

    private final Deque<String> queue = new ArrayDeque<>();
    private String mode, world;
    private List<String> report;
    private List<FixtureSteps.Step> steps;
    private int written, connectingTicks, stepIndex, serverTicks, clientTicks, menuTicks;
    private boolean running;
    private volatile boolean done;
    private volatile ScreenTrial screenTrial;

    ClientRunner(List<String> entries) {
        queue.addAll(entries);
    }

    @SubscribeEvent
    public void clientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END)
            return;
        Minecraft mc = Minecraft.getMinecraft();
        if (running) {
            if (++clientTicks > JOIN_TIMEOUT && serverTicks == 0 && !done) {
                report.add("ERROR the player never joined, screen: " + mc.currentScreen + ", connections of the server: " + serverConnections());
                finish();
            }
            connectingTicks = mc.currentScreen instanceof GuiConnecting ? connectingTicks + 1 : 0;
            if (connectingTicks == RETRY_CONNECT) {
                report.add("      no answer to the login, connecting again");
                closeConnection((GuiConnecting) mc.currentScreen);
                connect();
            }
            if (mode.equals("join") && mc.thePlayer != null && screenTrial == null && ++serverTicks > 60)
                screenTrial = new ScreenTrial(report, this::connect);
            if (mode.equals("join") && !done && screenTrial != null && screenTrial.isDone())
                finish();
            if (report.size() != written) {
                written = report.size();
                FixtureMod.write(report, world + "-" + mode);
            }
            if (done) {
                running = false;
                menuTicks = 0;
                if (mc.theWorld != null)
                    mc.theWorld.sendQuittingDisconnectingPacket();
                mc.loadWorld(null);
                mc.displayGuiScreen(new GuiMainMenu());
            }
            return;
        }
        if (!(mc.currentScreen instanceof GuiMainMenu) || ++menuTicks < 60)
            return;
        MinecraftServer server = MinecraftServer.getServer();
        if (server != null && !server.isServerStopped())
            return;
        if (queue.isEmpty()) {
            mc.shutdown();
            return;
        }
        String[] entry = queue.poll().split(":");
        mode = entry[0];
        world = entry[1];
        report = Collections.synchronizedList(new ArrayList<String>());
        steps = null;
        screenTrial = null;
        stepIndex = serverTicks = clientTicks = 0;
        done = false;
        running = true;
        mc.gameSettings.pauseOnLostFocus = false;
        if (mode.equals("join")) {
            connect();
            return;
        }
        ConfigMain.DatFormat = mode.equals("datreload");
        mc.launchIntegratedServer(world, world, new WorldSettings(1212121L, WorldSettings.GameType.CREATIVE, false, false, WorldType.FLAT).enableCommands());
    }

    @SubscribeEvent
    public void serverTick(TickEvent.ServerTickEvent event) {
        MinecraftServer server = MinecraftServer.getServer();
        if (event.phase != TickEvent.Phase.END || !running || done || server == null || server.getConfigurationManager().playerEntityList.isEmpty())
            return;
        if (screenTrial != null && !screenTrial.isDone())
            return;
        if (++serverTicks < 60 + stepIndex * STEP_DELAY)
            return;

        EntityPlayerMP player = (EntityPlayerMP) server.getConfigurationManager().playerEntityList.get(0);
        if (steps == null)
            steps = new FixtureSteps(player, report).forMode(mode);
        if (mode.equals("screen") && screenTrial == null) {
            screenTrial = new ScreenTrial(report, null);
            return;
        }
        if (stepIndex == steps.size()) {
            finish();
            return;
        }
        steps.get(stepIndex++).run(report);
    }

    /**
     * Replacing the screen leaves its connection open, and the server could still log the player in through it.
     */
    private static void closeConnection(GuiConnecting screen) {
        NetworkManager connection = ReflectionHelper.getPrivateValue(GuiConnecting.class, screen, "networkManager", "field_146371_g");
        if (connection != null)
            connection.closeChannel(new ChatComponentText("Connecting again"));
    }

    private void connect() {
        connectingTicks = 0;
        FMLClientHandler.instance().setupServerList();
        FMLClientHandler.instance().connectToServer(new GuiMainMenu(), new ServerData("fixture", "localhost:" + world));
    }

    private void finish() {
        FixtureMod.finish(report, world + "-" + mode);
        done = true;
    }

    /**
     * 0 while the client is still connected: the server's tick removed the connection before Netty made it active.
     */
    private static int serverConnections() {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null)
            return -1;
        List<?> connections = ReflectionHelper.getPrivateValue(NetworkSystem.class, server.func_147137_ag(), "networkManagers", "field_151272_f");
        return connections.size();
    }
}
