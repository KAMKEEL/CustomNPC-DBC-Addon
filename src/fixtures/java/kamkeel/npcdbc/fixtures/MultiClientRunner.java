package kamkeel.npcdbc.fixtures;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import kamkeel.npcdbc.ContentSystem;
import kamkeel.npcdbc.client.render.ClientRecords;
import kamkeel.npcdbc.client.render.DrawnForm;
import kamkeel.npcdbc.client.render.PlayerAuras;
import kamkeel.npcdbc.client.render.PlayerOutlines;
import kamkeel.npcdbc.client.render.PlayerOverlays;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.form.FormBook;
import kamkeel.npcdbc.core.form.RecordForm;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ScreenShotHelper;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A client of the two-player run: does what the server asks for, and answers with what it saw. */
public class MultiClientRunner {
    /** How long the data and then the picture may take to follow a change. */
    private static final int DATA_TICKS = 20 * 20, DRAW_TICKS = 40;
    /** How long the server may take between two commands, such as while it starts again. */
    private static final int IDLE_SECONDS = 600;
    /** Fewer pixels of a color than this are chance, more are the thing itself. */
    private static final int PIXELS = 150;

    private final String port;
    private final GameClient client = new GameClient();
    private final String self = Minecraft.getMinecraft().getSession().getUsername();
    private final MultiFiles files = new MultiFiles(GameClient.serverReports().resolve("multi").toFile());
    private List<String> report = Collections.synchronizedList(new ArrayList<String>());
    private List<String> command;
    private long number;
    private int ticks, drawn, joinedTicks, menuTicks;
    private int outlinesBefore;
    private int[] before;
    private boolean quit;

    MultiClientRunner(String port) {
        this.port = port;
        // Only a stall is written there. What a command finds goes to the server, which decides.
        Watchdog.watching(Collections.synchronizedList(new ArrayList<String>()), self + "-multi", Watchdog.STEP);
        Watchdog.progress("waiting for the server", IDLE_SECONDS);
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END)
            return;
        Minecraft mc = Minecraft.getMinecraft();
        mc.gameSettings.pauseOnLostFocus = false;
        if (GameClient.serverReports().resolve("multi/abort").toFile().exists())
            Watchdog.end("the run was given up");
        if (quit)
            return;
        // The first command is to join, which no server asks for.
        if (number == 0 && command == null) {
            if (!GameClient.isInMenu() || ++menuTicks < 40 || !client.serverIsReady())
                return;
            command = Collections.singletonList("first-join");
        }
        if (command == null) {
            long next = files.next(self, number);
            if (next == 0) {
                Watchdog.alive(IDLE_SECONDS);
                return;
            }
            number = next;
            command = files.command(self, number);
            ticks = 0;
            report.clear();
            Watchdog.progress(String.join(" ", command), Watchdog.STEP);
        }
        try {
            if (!run(mc))
                return;
        } catch (Throwable t) {
            report.add("ERROR " + t + " at " + (t.getStackTrace().length > 0 ? t.getStackTrace()[0] : ""));
            t.printStackTrace();
        }
        if (number != 0)
            files.answer(self, number, new ArrayList<>(report));
        report.clear();
        command = null;
        if (number == 0)
            number = 1;
        Watchdog.progress("waiting for the server", IDLE_SECONDS);
    }

    /** True when the command is done. */
    private boolean run(Minecraft mc) {
        ticks++;
        switch (command.get(0)) {
            case "first-join":
            case "join":
                if (ticks == 1) {
                    joinedTicks = 0;
                    client.connect(port);
                }
                client.retryConnecting(port, report);
                return mc.thePlayer != null && ++joinedTicks >= 40;
            case "leave":
                if (ticks == 1)
                    GameClient.leave();
                return GameClient.isInMenu();
            case "look":
                return look(mc, command);
            case "quit":
                quit = true;
                files.answer(self, number, new ArrayList<>(report));
                FixtureMod.finish(new ArrayList<String>(), self + "-multi");
                mc.shutdown();
                return false;
            default:
                report.add("ERROR unknown command " + command);
                return true;
        }
    }

    private boolean look(Minecraft mc, List<String> asked) {
        String label = asked.get(1), menuName = asked.size() > 5 ? asked.get(5) : "";
        boolean inForm = asked.get(2).equals("form"), auraOn = Boolean.parseBoolean(asked.get(3));
        int expectedHair = Integer.parseInt(asked.get(4));
        EntityPlayer subject = mc.theWorld == null ? null : mc.theWorld.getPlayerEntityByName(MultiScene.SUBJECT);
        if (drawn == 0) {
            // Until the server's messages are in
            if (ticks < DATA_TICKS && (subject == null || (DrawnForm.selected(subject) != null) != inForm
                || inForm && DrawnForm.selected(subject).looks().colors().hair() != expectedHair))
                return false;
            mc.displayGuiScreen(null);
            mc.gameSettings.thirdPersonView = 0;
            mc.gameSettings.hideGUI = true;
            mc.thePlayer.rotationPitch = 0;
            drawn = ticks;
        }
        int outlines = PlayerOutlines.drawn();
        if (ticks < drawn + DRAW_TICKS) {
            if (ticks == drawn + DRAW_TICKS / 2)
                outlinesBefore = outlines;
            return false;
        }
        drawn = 0;
        check("this client knows that the server uses records", ContentSystem.usesRecords());
        if (subject == null) {
            check("the subject is in sight", false);
            return true;
        }
        DrawnForm form = DrawnForm.selected(subject);
        if (inForm) {
            check("the subject is in a form", form != null);
            if (form != null) {
                int hair = form.looks().colors().hair();
                check("with their own hair color: " + Integer.toHexString(hair), hair == expectedHair);
            }
            if (!menuName.isEmpty()) {
                RecordForm record = new FormBook(Content.CLIENT_RESOLVER).active(ClientRecords.of(subject));
                check("the record is as its changed file says", record != null && record.menuName().equals(menuName));
            }
            check("the form's aura is theirs", PlayerAuras.selected(subject) != null);
            check("the form's outline is theirs", PlayerOutlines.selected(subject, true) != null);
            check("and is being drawn", outlines > outlinesBefore);
            check("the form's overlay is on them", PlayerOverlays.shown(subject).size() == 1);
        } else {
            check("the subject is in no form", form == null);
            check("and has no aura, outline or overlay", PlayerAuras.selected(subject) == null
                && PlayerOutlines.selected(subject, true) == null && PlayerOverlays.shown(subject).isEmpty());
        }
        // Vanilla's hints are drawn over the picture
        mc.guiAchievement.func_146257_b();
        int[] pixels = screenshot(mc, self + "_" + label + ".png");
        if (label.equals("before"))
            before = pixels;
        if (before == null) {
            check("a picture from before to compare with", false);
            return true;
        }
        for (int i = 0; i < pixels.length; i++) {
            int more = pixels[i] - before[i];
            String what = "pixels of the " + MultiScene.COLORS[i] + " color: " + pixels[i] + ", " + before[i] + " before";
            boolean aura = MultiScene.COLORS[i].equals("aura");
            // The aura tints the others, so with it on only its own color counts.
            if (label.equals("before") || auraOn && !aura)
                report.add(what);
            else
                check(what, inForm && (auraOn || !aura) ? more >= PIXELS : more < PIXELS);
        }
        return true;
    }

    /** Saves the picture and counts the pixels of each of the scene's colors. */
    private int[] screenshot(Minecraft mc, String name) {
        ScreenShotHelper.saveScreenshot(mc.mcDataDir, name, mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
        try {
            BufferedImage image = ImageIO.read(new File(mc.mcDataDir, "screenshots/" + name));
            int[] counts = new int[MultiScene.HUES.length];
            float[] hsb = new float[3];
            for (int x = 0; x < image.getWidth(); x++) {
                for (int y = 0; y < image.getHeight(); y++) {
                    int rgb = image.getRGB(x, y);
                    Color.RGBtoHSB(rgb >> 16 & 0xff, rgb >> 8 & 0xff, rgb & 0xff, hsb);
                    if (hsb[1] < MultiScene.SATURATION || hsb[2] < 0.3f)
                        continue;
                    for (int i = 0; i < counts.length; i++) {
                        float away = Math.abs(hsb[0] * 360 - MultiScene.HUES[i]);
                        if (Math.min(away, 360 - away) <= MultiScene.WIDTHS[i])
                            counts[i]++;
                    }
                }
            }
            return counts;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private void check(String what, boolean met) {
        report.add((met ? "OK " : "ERROR ") + what);
    }
}
