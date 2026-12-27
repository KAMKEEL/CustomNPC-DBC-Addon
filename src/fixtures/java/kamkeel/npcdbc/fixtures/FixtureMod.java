package kamkeel.npcdbc.fixtures;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import kamkeel.npcdbc.fixtures.crystal.ScreenTrial;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import noppes.npcs.config.ConfigMain;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/**
 * Opens each listed world, runs the steps of its mode on the server thread, saves, and closes the game at the end.
 */
@Mod(modid = "npcdbcfixtures", name = "NPCDBC Fixtures", version = "1", dependencies = "required-after:npcdbc")
public class FixtureMod {
    private static final int STEP_DELAY = 20;
    private static final int JOIN_TIMEOUT = 20 * 45;

    private final Deque<String> queue = new ArrayDeque<>();
    private String mode, world;
    private List<String> report;
    private List<FixtureSteps.Step> steps;
    private int stepIndex, serverTicks, clientTicks, menuTicks;
    private boolean running;
    private volatile boolean done;
    private volatile ScreenTrial screenTrial;

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        // mode:world,mode:world
        for (String entry : System.getProperty("npcdbc.fixtures", "").split(","))
            if (!entry.isEmpty())
                queue.add(entry);
        if (!queue.isEmpty())
            FMLCommonHandler.instance().bus().register(this);
        ScreenTrial.registerServer();
    }

    @SubscribeEvent
    public void clientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END)
            return;
        Minecraft mc = Minecraft.getMinecraft();
        if (running) {
            if (++clientTicks > JOIN_TIMEOUT && serverTicks == 0 && !done) {
                report.add("ERROR the player never joined");
                finish();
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
            screenTrial = new ScreenTrial(report);
            return;
        }
        if (stepIndex == steps.size()) {
            finish();
            return;
        }
        FixtureSteps.Step step = steps.get(stepIndex++);
        try {
            step.action.run();
            report.add("OK    " + step.name);
        } catch (Throwable t) {
            report.add("ERROR " + step.name + ": " + t);
            for (StackTraceElement element : t.getStackTrace())
                if (element.getClassName().startsWith("kamkeel") || element.getClassName().startsWith("noppes"))
                    report.add("        at " + element);
        }
    }

    private void finish() {
        try {
            File file = new File(Minecraft.getMinecraft().mcDataDir, "fixture-reports/" + world + "-" + mode + ".txt");
            file.getParentFile().mkdirs();
            Files.write(file.toPath(), report, StandardCharsets.UTF_8);
        } catch (Exception e) {
            e.printStackTrace();
        }
        done = true;
    }
}
