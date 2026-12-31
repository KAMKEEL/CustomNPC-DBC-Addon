package kamkeel.npcdbc.fixtures;

import JinRyuu.JRMCore.JRMCoreGuiScreen;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;
import io.netty.buffer.Unpooled;
import kamkeel.npcdbc.client.render.DrawnForm;
import kamkeel.npcdbc.ContentSystem;
import kamkeel.npcdbc.client.KeyHandler;
import kamkeel.npcdbc.client.render.PlayerAuras;
import kamkeel.npcdbc.client.render.PlayerOutlines;
import kamkeel.npcdbc.client.render.PlayerOverlays;
import kamkeel.npcdbc.client.sound.ClientSound;
import kamkeel.npcdbc.client.sound.SoundHandler;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.outline.RecordOutline;
import kamkeel.npcdbc.data.SoundSource;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.network.LargeAbstractPacket;
import kamkeel.npcdbc.network.MessageAssembler;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ScreenShotHelper;
import net.minecraftforge.client.event.ClientChatReceivedEvent;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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
    private SoundSource sound;
    private volatile boolean checked;

    StartRunner(String target) {
        this.target = target;
        server = target.matches("\\d+");
        FixtureMod.started(target + "-start");
        Watchdog.watching(report, target + "-start", Watchdog.STEP);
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
            if (GameClient.isInMenu() && ++menuTicks >= 60 && (!server || client.serverIsReady()))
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
        else
            client.retryOpening(target, mc.thePlayer != null, report);
        if (++ticks > GIVE_UP_AFTER) {
            report.add("ERROR gave up, screen: " + mc.currentScreen);
            finish(mc);
            return;
        }
        if (mc.thePlayer == null)
            return;
        playedTicks++;
        if (playedTicks % 100 == 0)
            Watchdog.progress("played " + playedTicks + " ticks", Watchdog.STEP);
        if (playedTicks == 100) {
            sound = new SoundSource("random.click", mc.thePlayer);
            new ClientSound(sound).play(false);
            checks.check("a sound is remembered", SoundHandler.playingSounds.containsKey(sound.key));
            startMessage();
        }
        // Seen from the front, so that the whole outline is in the picture.
        if (playedTicks == 120) {
            mc.displayGuiScreen(null);
            mc.gameSettings.hideGUI = true;
            mc.gameSettings.thirdPersonView = 2;
        }
        if (playedTicks == 180) {
            // On a server, either of the two shows that it uses records: then both must have arrived.
            boolean expected = server ? ContentSystem.usesRecords() || Content.CLIENT_PLAYERS.own().selected(RecordOutline.SHELF.slot()) != null
                : !StartChecks.hasCustomNpcs() || ContentSystem.configured();
            if (expected) {
                checks.check("records are live", ContentSystem.usesRecords());
                checks.check("the selected outline arrived", PlayerOutlines.selected(mc.thePlayer) != null);
                checks.check("the outline was drawn: " + PlayerOutlines.drawn(), PlayerOutlines.drawn() > 0);
                checks.check("the selected overlay arrived", PlayerOverlays.selected(mc.thePlayer) != null);
                // With CustomNPC+ its overlay loop draws, which doesn't count.
                if (!StartChecks.hasCustomNpcs())
                    checks.check("the overlay was drawn: " + PlayerOverlays.drawn(), PlayerOverlays.drawn() > 0);
                checks.check("the selected aura arrived", PlayerAuras.selected(mc.thePlayer) != null);
                if (!StartChecks.hasCustomNpcs()) {
                    checks.check("the aura was spawned: " + PlayerAuras.drawn(), PlayerAuras.drawn() > 0);
                    checks.check("the active form arrived", DrawnForm.selected(mc.thePlayer) != null);
                }
                ScreenShotHelper.saveScreenshot(mc.mcDataDir, "outline.png", mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
            }
            mc.gameSettings.thirdPersonView = 0;
            mc.gameSettings.hideGUI = false;
        }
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
            checks.check("form wheel key is in the controls: " + formWheel, formWheel);
            checks.check("the login values arrived", Hooks.SERVER_VALUES.get().discordURL() != null);
            checks.check("a finished sound is forgotten", !SoundHandler.playingSounds.containsKey(sound.key));
            checks.check("an unfinished message waits", unfinishedMessages() == 1);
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
            client.open(target);
    }

    /** The first of two pieces. */
    private static void startMessage() {
        try {
            received().add(UUID.randomUUID(), 20000, 0, Unpooled.buffer().writeZero(10000));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static int unfinishedMessages() {
        return ReflectionHelper.<Map<?, ?>, MessageAssembler>getPrivateValue(MessageAssembler.class, received(), "messages").size();
    }

    private static MessageAssembler received() {
        return ReflectionHelper.getPrivateValue(LargeAbstractPacket.class, null, "RECEIVED");
    }

    private void finish(Minecraft mc) {
        finished = true;
        if (left) {
            checks.check("unfinished messages are dropped after leaving", unfinishedMessages() == 0);
            if (!StartChecks.hasCustomNpcs())
                checks.check("the login values are forgotten after leaving", Hooks.SERVER_VALUES.get().discordURL() == null);
        }
        checks.loadedClasses();
        FixtureMod.finish(report, target + "-start");
        mc.shutdown();
    }
}
