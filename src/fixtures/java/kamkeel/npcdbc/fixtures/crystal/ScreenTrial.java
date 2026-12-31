package kamkeel.npcdbc.fixtures.crystal;

import com.crystalgui.application.ApplicationRuntime;
import com.crystalgui.screen.CgUiScreen;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.text.UIText;
import com.crystalgraphics.platform.input.CgSystemInput;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;
import kamkeel.npcdbc.fixtures.AdminPackets;
import kamkeel.npcdbc.fixtures.ForgedPackets;
import kamkeel.npcdbc.fixtures.SyncedContent;
import kamkeel.npcdbc.fixtures.Watchdog;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiDisconnected;
import net.minecraft.client.gui.GuiDownloadTerrain;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ScreenShotHelper;
import org.joml.Vector3f;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

/**
 * Opens a CrystalGUI screen from the client, uses it with real input events and checks what the server got.
 */
public class ScreenTrial {
    private static final long STEP_MILLIS = 1500;
    private static final int MAX_WAITS = 20;
    private static final int MEASURE_MILLIS = 5000;

    private final Minecraft mc = Minecraft.getMinecraft();
    private final List<String> report;
    private final List<Step> steps = new ArrayList<>();
    private int index, waits, printed = -1, errors;
    private volatile String refusal;
    private AdminPackets admin;
    private long nextAt;
    private int frames;
    private long framesSince;
    private volatile boolean done;

    private interface Step {
        void run() throws Exception;
    }

    /**
     * @param connect joins the dedicated server again, or null in single-player
     */
    public ScreenTrial(List<String> report, Runnable connect) {
        this.report = report;
        nextAt = System.currentTimeMillis() + 5000;
        steps.add(() -> {
            mc.gameSettings.thirdPersonView = 2;
            mc.gameSettings.limitFramerate = 260;
            Display.setVSyncEnabled(false);
            Display.setDisplayMode(new DisplayMode(1600, 900));
            Method resize = ReflectionHelper.findMethod(Minecraft.class, mc, new String[]{"resize", "func_71370_a"}, int.class, int.class);
            resize.invoke(mc, 1600, 900);
        });
        // DBC opens its own menu shortly after joining.
        steps.add(this::showWorld);
        steps.add(() -> screenshot("1-world-before"));
        measureFrames("world");
        openPanel();
        measureFrames("screen");
        steps.add(() -> screenshot("2-screen"));
        steps.add(() -> click("formName", 0.5f, 0.5f));
        steps.add(() -> type("Super Saiyan É"));
        steps.add(() -> click("color", 0.25f, 0.6f));
        steps.add(() -> click("save", 0.5f, 0.5f));
        steps.add(() -> {
            report.add("      server answered: " + answer());
            check("server got name, color and click", answer().matches("Server saved npcdbc:custom/super_saiyan_e (?!FFFFFFFF)\\w{8} \\(1\\)"));
            screenshot("3-saved");
        });
        for (int scale = 1; scale <= 3; scale++) {
            int guiScale = scale;
            steps.add(() -> {
                mc.gameSettings.guiScale = guiScale;
                ScaledResolution size = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
                mc.currentScreen.setWorldAndResolution(mc, size.getScaledWidth(), size.getScaledHeight());
            });
            steps.add(() -> screenshot("4-gui-scale-" + guiScale));
        }
        // 1.7.10 disconnects a client whose packet is over about 32 KB, so Crystal has to split this. Sent without showing it, see AGENT.md.
        String large = String.join("", Collections.nCopies(10000, "0123456789"));
        steps.add(() -> on("unlimited", field -> {
            ((TextField) field).onSubmit.emit(large);
            return null;
        }));
        steps.add(() -> check("server got the large client message", answer().equals("large " + large.length() + "/" + large.hashCode())));
        steps.add(() -> on("unlimited", element -> {
            TextField field = (TextField) element;
            for (int length = 250; length <= 2000; length *= 2) {
                field.setText(large.substring(0, length));
                long start = System.nanoTime();
                field.caretX(0);
                report.add("      measuring a field of " + length + " characters takes " + (System.nanoTime() - start) / 1000000 + " ms");
            }
            field.setText("");
            return null;
        }));
        steps.add(this::showWorld);
        steps.add(() -> {
            check("application ended with its screen", running() == 0);
            if (connect == null)
                check("server closed the session, " + FormKeysApp.OPEN_SESSIONS + " left", FormKeysApp.OPEN_SESSIONS.get() == 0);
            screenshot("5-world-after");
        });
        measureFrames("world after the screen");
        if (connect == null)
            measureSky();
        steps.add(() -> FormKeysApp.KIND.open().at("refuse").show().onError(error -> refusal = error.toString()));
        steps.add(() -> check("refused by the server: " + refusal, refusal != null && refusal.contains(FormKeysApp.REFUSED) && running() == 0));
        steps.add(() -> {
            showWorld();
            for (KeyBinding key : mc.gameSettings.keyBindings)
                if (key.getKeyCode() == Keyboard.KEY_LMENU)
                    report.add("      on Left Alt: " + key.getKeyDescription());
            KeyBinding.onTick(Keyboard.KEY_LMENU);
        });
        steps.add(() -> {
            check("Left Alt, which DBC uses, opens no screen", mc.currentScreen == null);
            mc.displayGuiScreen(null);
        });
        steps.add(() -> mc.displayGuiScreen(new GuiInventory(mc.thePlayer)));
        steps.add(() -> screenshot("6-inventory-after"));
        steps.add(() -> mc.displayGuiScreen(null));
        if (connect != null)
            onDedicatedServer(connect);
        FMLCommonHandler.instance().bus().register(this);
    }

    private void onDedicatedServer(Runnable connect) {
        steps.add(() -> compareWithServer("first join"));
        steps.add(() -> {
            ForgedPackets.send(mc.thePlayer.getCommandSenderName());
            admin = new AdminPackets();
            admin.send();
        });

        openPanel();
        steps.add(() -> click("travel", 0.5f, 0.5f));
        waitFor("in the Nether", () -> mc.theWorld != null && mc.theWorld.provider.dimensionId == -1 && !(mc.currentScreen instanceof GuiDownloadTerrain));
        steps.add(this::showWorld);
        steps.add(() -> screenshot("7-nether"));
        openPanel();
        steps.add(() -> click("save", 0.5f, 0.5f));
        steps.add(() -> check("panel works after changing dimension", answer().endsWith("(1)")));

        steps.add(() -> click("kick", 0.5f, 0.5f));
        waitFor("kicked with the panel open", () -> mc.theWorld == null && disconnectedFor("fixture kick"));
        steps.add(() -> screenshot("8-kicked"));
        steps.add(() -> check("still on the disconnected screen", disconnectedFor("fixture kick")));

        steps.add(connect::run);
        waitFor("joined again", () -> mc.thePlayer != null && !(mc.currentScreen instanceof GuiDownloadTerrain));
        steps.add(this::showWorld);
        steps.add(this::showWorld);
        openPanel();
        steps.add(() -> click("save", 0.5f, 0.5f));
        steps.add(() -> check("panel works after joining again", answer().endsWith("(1)")));
        steps.add(() -> compareWithServer("second join"));
        steps.add(() -> mc.displayGuiScreen(null));
        // The server made the player an op at the second login.
        steps.add(() -> admin.send());
        steps.add(this::showWorld);
    }

    /**
     * The test server runs in the same folder, so its report is at hand.
     */
    private void compareWithServer(String when) throws IOException {
        List<String> server = Files.readAllLines(new File(mc.mcDataDir, "server/fixture-reports/dedicated.txt").toPath(), StandardCharsets.UTF_8);
        server.removeIf(line -> !line.startsWith("SYNC"));
        List<String> client = SyncedContent.describe(mc.thePlayer.getUniqueID());
        check("synced content, " + when + ": " + client.size() + " values", !server.isEmpty() && server.equals(client));
    }

    private boolean disconnectedFor(String reason) {
        if (!(mc.currentScreen instanceof GuiDisconnected))
            return false;
        IChatComponent message = ReflectionHelper.getPrivateValue(GuiDisconnected.class, (GuiDisconnected) mc.currentScreen, "message", "field_146304_f");
        return message.getUnformattedText().contains(reason);
    }

    private void openPanel() {
        steps.add(() -> {
            mc.gameSettings.guiScale = 2;
            FormKeysApp.KIND.open().show().onError(error -> report.add("ERROR the panel did not open: " + error));
        });
        waitFor("panel opened", () -> running() == 1 && CgUiScreen.presentedFrames() > 0 && !text("forms").isEmpty());
    }

    private static int running() {
        return ApplicationRuntime.client().applications().running(FormKeysApp.KIND).size();
    }

    private void waitFor(String what, BooleanSupplier condition) {
        steps.add(() -> {
            boolean met = condition.getAsBoolean();
            if (!met && ++waits < MAX_WAITS) {
                index--;
                return;
            }
            waits = 0;
            check(what, met);
            if (!met)
                index = steps.size() - 1;
        });
    }

    /** The fixture world is slow by itself. The empty sky shows what the screen costs. */
    private void measureSky() {
        steps.add(() -> {
            mc.gameSettings.thirdPersonView = 0;
            mc.thePlayer.rotationPitch = -90;
        });
        measureFrames("sky");
        openPanel();
        measureFrames("sky with the screen");
        steps.add(this::showWorld);
        measureFrames("sky after the screen");
        steps.add(() -> {
            mc.gameSettings.thirdPersonView = 2;
            mc.thePlayer.rotationPitch = 0;
        });
        measureFrames("world at the end");
    }

    private void measureFrames(String what) {
        steps.add(() -> {
            frames = 0;
            framesSince = System.nanoTime();
            nextAt = System.currentTimeMillis() + MEASURE_MILLIS;
        });
        steps.add(() -> report.add("      frames per second, " + what + ": " + Math.round(frames * 1e10 / (System.nanoTime() - framesSince)) / 10.0));
    }

    private void check(String what, boolean passed) {
        report.add((passed ? "OK    " : "ERROR ") + what);
    }

    private String answer() {
        return text("answer");
    }

    public boolean isDone() {
        return done;
    }

    @SubscribeEvent
    public void renderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.END)
            frames++;
        if (event.phase != TickEvent.Phase.END || done || System.currentTimeMillis() < nextAt)
            return;
        nextAt = System.currentTimeMillis() + STEP_MILLIS;
        // A step that waits runs again, and is still the same step
        String name = "screen step " + index;
        if (printed != index) {
            printed = index;
            errors = Watchdog.stepStarted(name);
        }
        try {
            steps.get(index).run();
        } catch (Throwable t) {
            report.add("ERROR screen step " + index + ": " + t);
            t.printStackTrace();
        }
        // A step that waits has put the index back
        if (++index != printed)
            Watchdog.stepDone(name, errors);
        if (index == steps.size()) {
            FMLCommonHandler.instance().bus().unregister(this);
            done = true;
        }
    }

    /**
     * DBC hides its HUD when Minecraft has no input focus, and Minecraft refuses the focus while another window is in front.
     */
    private void showWorld() {
        mc.displayGuiScreen(null);
        report.add("      world shown, input focus: " + mc.inGameHasFocus + ", window in front: " + Display.isActive());
        mc.inGameHasFocus = true;
    }

    /**
     * The screen's elements belong to the application's thread, so this runs there and waits.
     */
    private static <T> T on(String id, Function<UIElement, T> work) {
        AtomicReference<T> result = new AtomicReference<>();
        boolean shown = CgUiScreen.runOnScreen(document -> {
            UIElement element = document.getElementById(id);
            if (element == null)
                throw new IllegalStateException("No element " + id);
            result.set(work.apply(element));
        });
        if (!shown)
            throw new IllegalStateException("No Crystal screen, but " + Minecraft.getMinecraft().currentScreen);
        return result.get();
    }

    private static String text(String id) {
        return on(id, element -> ((UIText) element).getText());
    }

    private void click(String id, float acrossX, float acrossY) {
        on(id, element -> {
            Box box = element.box();
            Vector3f point = box.localToWorld().transformPosition(new Vector3f(box.width() * acrossX, box.height() * acrossY, 0));
            report.add("      click " + id + " at " + (int) point.x + "," + (int) point.y);
            UIDocument document = element.document();
            CgUiScreen.hostPointer(document, point.x, point.y, -1, false);
            CgUiScreen.hostPointer(document, point.x, point.y, 0, true);
            CgUiScreen.hostPointer(document, point.x, point.y, 0, false);
            return null;
        });
    }

    private void type(String text) {
        for (char character : text.toCharArray())
            for (boolean pressed : new boolean[]{true, false})
                CgUiScreen.keyboard().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event(character, 0, pressed, false, System.currentTimeMillis()));
    }

    private void screenshot(String name) {
        ScreenShotHelper.saveScreenshot(new File(mc.mcDataDir, "fixture-reports"), name + ".png", mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
    }
}
