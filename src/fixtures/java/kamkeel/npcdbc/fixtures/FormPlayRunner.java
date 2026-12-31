package kamkeel.npcdbc.fixtures;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import kamkeel.npcdbc.config.ConfigDBCGeneral;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.form.PlayerForms;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Plays with record forms in a world, leaves it, opens it again and looks what is left. Works with and without
 * CustomNPC+.
 */
public class FormPlayRunner {
    private static final int GIVE_UP_AFTER = 20 * 60 * 4;

    private final List<String> report = Collections.synchronizedList(new ArrayList<String>());
    private final String world;
    private final GameClient client = new GameClient();
    private FormPlay play;
    private int menuTicks, clientTicks, serverTicks, next, steps;
    private boolean entered, finished;
    private volatile boolean leave, done;
    private int visit;

    FormPlayRunner(String world) {
        this.world = world;
        ConfigDBCGeneral.CONTENT_SYSTEM = "new";
        FixtureMod.started(world + "-formplay");
        Watchdog.watching(report, world + "-formplay", 180);
    }

    @SubscribeEvent
    public void serverTick(TickEvent.ServerTickEvent event) {
        MinecraftServer server = MinecraftServer.getServer();
        if (event.phase != TickEvent.Phase.END || !entered || leave || done || server == null
            || server.getConfigurationManager().playerEntityList.isEmpty())
            return;
        EntityPlayerMP player = (EntityPlayerMP) server.getConfigurationManager().playerEntityList.get(0);
        if (++serverTicks < next)
            return;
        if (play == null)
            play = new FormPlay(report, Loader.isModLoaded("customnpcs"));
        String name = "step " + ++steps;
        int errors = Watchdog.stepStarted(name);
        try {
            Integer wait = play.step(player);
            if (wait == null)
                done = true;
            else if (wait < 0)
                leave = true;
            else
                next = serverTicks + wait;
        } catch (Throwable t) {
            report.add("ERROR " + t + " at " + (t.getStackTrace().length > 0 ? t.getStackTrace()[0] : ""));
            t.printStackTrace();
            done = true;
        }
        Watchdog.stepDone(name, errors);
        FixtureMod.write(report, world + "-formplay");
    }

    @SubscribeEvent
    public void clientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || finished)
            return;
        Minecraft mc = Minecraft.getMinecraft();
        if (!entered) {
            if (GameClient.isInMenu() && ++menuTicks >= 60) {
                if (done) {
                    finished = true;
                    FixtureMod.finish(report, world + "-formplay");
                    Watchdog.progress("closing", Watchdog.STEP);
                    mc.shutdown();
                    return;
                }
                entered = true;
                visit++;
                serverTicks = next = 0;
                next = 100;
                mc.gameSettings.pauseOnLostFocus = false;
                client.open(world);
            }
            return;
        }
        if (!leave && !done)
            client.retryOpening(world, mc.thePlayer != null, report);
        if (play != null && play.askClient)
            play.client(mc.thePlayer);
        Runnable task = play == null ? null : play.keys.clientTask;
        if (task != null) {
            play.keys.clientTask = null;
            task.run();
        }
        if (++clientTicks > GIVE_UP_AFTER) {
            report.add("ERROR gave up, screen: " + mc.currentScreen);
            done = true;
        }
        if (leave || done) {
            entered = false;
            leave = false;
            menuTicks = 0;
            GameClient.leave();
        }
    }
}
