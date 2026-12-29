package kamkeel.npcdbc.fixtures;

import JinRyuu.JRMCore.JRMCoreGuiScreen;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import kamkeel.npcdbc.client.KeyHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraftforge.client.event.ClientChatReceivedEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Plays 10 seconds in a world, or on a server if given a port, and opens DBC's stat screen. */
public class StartRunner {
    private static final int GIVE_UP_AFTER = 20 * 60 * 3;

    private final List<String> report = Collections.synchronizedList(new ArrayList<String>());
    private final StartChecks checks = new StartChecks(report);
    private final GameClient client = new GameClient();
    private final String target;
    private final boolean server;
    private int menuTicks, ticks, playedTicks, refusals;
    private boolean entered, left, finished;
    private volatile boolean checked;

    StartRunner(String target) {
        this.target = target;
        server = target.matches("\\d+");
        FixtureMod.started(target + "-start");
    }

    @SubscribeEvent
    public void chat(ClientChatReceivedEvent event) {
        if (event.message instanceof ChatComponentTranslation && ((ChatComponentTranslation) event.message).getKey().equals("npcdbc.itemNeedsCustomNpcs"))
            refusals++;
    }

    @SubscribeEvent
    public void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && playedTicks >= 60 && !checked) {
            checks.player(MinecraftServer.getServer());
            checked = true;
        }
    }

    @SubscribeEvent
    public void clientTick(TickEvent.ClientTickEvent event) {
        // The game ticks on for a moment after shutdown().
        if (event.phase != TickEvent.Phase.END || finished)
            return;
        Minecraft mc = Minecraft.getMinecraft();
        if (!entered) {
            if (GameClient.isInMenu() && ++menuTicks >= 60)
                enter(mc);
            return;
        }
        if (left) {
            if (GameClient.isInMenu())
                finish(mc);
            return;
        }
        if (server)
            client.retryConnecting(target, report);
        if (++ticks > GIVE_UP_AFTER) {
            report.add("ERROR gave up, screen: " + mc.currentScreen);
            finish(mc);
            return;
        }
        if (mc.thePlayer == null)
            return;
        playedTicks++;
        if (playedTicks == 200)
            mc.displayGuiScreen(new JRMCoreGuiScreen(0));
        if (playedTicks == 240) {
            // With CustomNPC+ ours replaces DBC's.
            String expected = StartChecks.hasCustomNpcs() ? "kamkeel.npcdbc." : "JinRyuu.";
            String screen = String.valueOf(mc.currentScreen).replaceAll("@.*", "");
            checks.check("stat screen stays open: " + screen, screen.startsWith(expected));
            mc.displayGuiScreen(null);
        }
        if (playedTicks == 260) {
            if (!server)
                checks.check("items were checked", checked);
            if (!StartChecks.hasCustomNpcs())
                checks.check("one chat line per use, got " + refusals, server ? refusals > 0 : refusals == checks.uses);
            boolean formWheel = Arrays.stream(mc.gameSettings.keyBindings).anyMatch(key -> key == KeyHandler.FormWheelKey);
            checks.check("form wheel key is in the controls: " + formWheel, formWheel == StartChecks.hasCustomNpcs());
            left = true;
            GameClient.leave();
        }
    }

    private void enter(Minecraft mc) {
        entered = true;
        mc.gameSettings.pauseOnLostFocus = false;
        if (server)
            client.connect(target);
        else
            GameClient.openWorld(target);
    }

    private void finish(Minecraft mc) {
        finished = true;
        checks.loadedClasses();
        FixtureMod.finish(report, target + "-start");
        mc.shutdown();
    }
}
