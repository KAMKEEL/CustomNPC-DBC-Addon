package kamkeel.npcdbc.fixtures;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import kamkeel.npcdbc.fixtures.crystal.ScreenTrial;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import noppes.npcs.config.ConfigMain;

import java.io.File;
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
    private static final int MENU_DELAY = 20;

    private final Deque<String> queue = new ArrayDeque<>();
    private final GameClient client = new GameClient();
    private String mode, world;
    private List<String> report;
    private List<FixtureSteps.Step> steps;
    private int written, stepIndex, serverTicks, menuTicks;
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
            if (mode.equals("join"))
                client.retryConnecting(world, report);
            else if (!done)
                client.retryOpening(world, serverTicks > 0, report);
            if (mode.equals("join") && mc.thePlayer != null && screenTrial == null && ++serverTicks > 60) {
                Watchdog.progress("joined " + world, Watchdog.STEP);
                screenTrial = new ScreenTrial(report, this::connect);
            }
            if (mode.equals("join") && !done && screenTrial != null && screenTrial.isDone())
                finish();
            if (report.size() != written) {
                written = report.size();
                FixtureMod.write(report, world + "-" + mode);
            }
            if (done) {
                running = false;
                menuTicks = 0;
                GameClient.leave();
            }
            return;
        }
        if (!GameClient.isInMenu() || ++menuTicks < MENU_DELAY)
            return;
        if (queue.isEmpty()) {
            Watchdog.progress("closing", Watchdog.STEP);
            mc.shutdown();
            return;
        }
        if (queue.peek().startsWith("join:") && !client.serverIsReady())
            return;
        String[] entry = queue.poll().split(":");
        mode = entry[0];
        world = entry[1];
        report = Collections.synchronizedList(new ArrayList<String>());
        Watchdog.watching(report, world + "-" + mode, mode.equals("formnumbers") || mode.equals("looks") ? 600 : Watchdog.STEP);
        steps = null;
        screenTrial = null;
        stepIndex = serverTicks = 0;
        done = false;
        running = true;
        mc.gameSettings.pauseOnLostFocus = false;
        if (mode.equals("join")) {
            connect();
            return;
        }
        ConfigMain.DatFormat = mode.equals("datreload");
        ConvertSteps.prepare(new File(mc.mcDataDir, "saves/" + world), mode, report);
        client.open(world);
    }

    @SubscribeEvent
    public void serverTick(TickEvent.ServerTickEvent event) {
        MinecraftServer server = MinecraftServer.getServer();
        if (event.phase != TickEvent.Phase.END || !running || done || server == null || server.getConfigurationManager().playerEntityList.isEmpty()
            || Watchdog.FAKE.equals("join"))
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

    private void connect() {
        client.connect(world);
    }

    private void finish() {
        FixtureMod.finish(report, world + "-" + mode);
        done = true;
    }

}
