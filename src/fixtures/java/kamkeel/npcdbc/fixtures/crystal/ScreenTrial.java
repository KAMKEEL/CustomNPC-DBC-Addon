package kamkeel.npcdbc.fixtures.crystal;

import com.crystalgui.net.window.ClientWindows;
import com.crystalgui.net.window.ServerWindows;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.HostPointer;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.text.UIText;
import com.crystalgraphics.platform.input.CgSystemInput;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.util.ScreenShotHelper;
import org.joml.Vector3f;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;

import java.io.File;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Opens a CrystalGUI screen from the client, uses it with real input events and checks what the server got.
 */
public class ScreenTrial {
    private static final long STEP_MILLIS = 1500;
    private static volatile FormKeysModel lastModel;

    private final Minecraft mc = Minecraft.getMinecraft();
    private final List<String> report;
    private final List<Step> steps = new ArrayList<>();
    private TrialScreen screen;
    private int index;
    private long nextAt;
    private volatile boolean done;

    private interface Step {
        void run() throws Exception;
    }

    public static void registerServer() {
        ServerWindows.openable(FormKeysPanel.TYPE, (viewer, args) -> lastModel = new FormKeysModel());
    }

    public ScreenTrial(List<String> report) {
        this.report = report;
        nextAt = System.currentTimeMillis() + 5000;
        steps.add(() -> {
            mc.gameSettings.thirdPersonView = 2;
            Display.setDisplayMode(new DisplayMode(1600, 900));
            Method resize = ReflectionHelper.findMethod(Minecraft.class, mc, new String[]{"resize", "func_71370_a"}, int.class, int.class);
            resize.invoke(mc, 1600, 900);
        });
        // DBC opens its own menu shortly after joining.
        steps.add(this::showWorld);
        steps.add(() -> screenshot("1-world-before"));
        steps.add(() -> {
            screen = new TrialScreen();
            mc.displayGuiScreen(screen);
        });
        steps.add(this::requestPanel);
        steps.add(() -> screenshot("2-screen"));
        steps.add(() -> click("formName", 0.5f, 0.5f));
        steps.add(() -> type("Super Saiyan É"));
        steps.add(() -> click("color", 0.25f, 0.6f));
        steps.add(() -> click("save", 0.5f, 0.5f));
        steps.add(() -> {
            report.add("      server has: name=" + lastModel.name + " color=" + String.format("%08X", lastModel.color) + " saves=" + lastModel.saves);
            report.add("      client shows: " + ((UIText) find("answer")).getText());
            report.add((lastModel.saves == 1 && lastModel.color != 0xFFFFFFFF && lastModel.answer().equals(((UIText) find("answer")).getText()) ? "OK   " : "ERROR") + " server and client agree");
            screenshot("3-saved");
        });
        for (int scale = 1; scale <= 3; scale++) {
            int guiScale = scale;
            steps.add(() -> {
                mc.gameSettings.guiScale = guiScale;
                ScaledResolution size = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
                screen.setWorldAndResolution(mc, size.getScaledWidth(), size.getScaledHeight());
            });
            steps.add(() -> screenshot("4-gui-scale-" + guiScale));
        }
        // 1.7.10 disconnects a client whose packet is over about 32 KB, so Crystal has to split this. Sent without showing it, see AGENT.md.
        String large = String.join("", Collections.nCopies(10000, "0123456789"));
        steps.add(() -> ((TextField) find("unlimited")).onSubmit.emit(large));
        steps.add(() -> {
            report.add((large.equals(lastModel.large) ? "OK   " : "ERROR") + " large client message, server has " + lastModel.large.length() + " of " + large.length() + " characters");
        });
        steps.add(() -> {
            TextField field = (TextField) find("unlimited");
            for (int length = 250; length <= 2000; length *= 2) {
                field.setText(large.substring(0, length));
                long start = System.nanoTime();
                field.caretX(0);
                report.add("      measuring a field of " + length + " characters takes " + (System.nanoTime() - start) / 1000000 + " ms");
            }
            field.setText("");
        });
        steps.add(this::showWorld);
        steps.add(() -> {
            int open = ClientWindows.client().windowCount();
            report.add((open == 0 ? "OK   " : "ERROR") + " window closed, " + open + " left");
            screenshot("5-world-after");
        });
        steps.add(() -> {
            mc.displayGuiScreen(new TrialScreen());
            requestPanel();
            mc.displayGuiScreen(null);
        });
        steps.add(() -> {
            int open = ClientWindows.client().windowCount();
            report.add((open == 0 ? "OK   " : "ERROR") + " screen closed before the answer, " + open + " windows left");
        });
        steps.add(() -> mc.displayGuiScreen(new GuiInventory(mc.thePlayer)));
        steps.add(() -> screenshot("6-inventory-after"));
        steps.add(() -> mc.displayGuiScreen(null));
        FMLCommonHandler.instance().bus().register(this);
    }

    public boolean isDone() {
        return done;
    }

    @SubscribeEvent
    public void renderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || done || System.currentTimeMillis() < nextAt)
            return;
        nextAt = System.currentTimeMillis() + STEP_MILLIS;
        try {
            steps.get(index).run();
        } catch (Throwable t) {
            report.add("ERROR screen step " + index + ": " + t);
            t.printStackTrace();
        }
        if (++index == steps.size()) {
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

    private void requestPanel() {
        ClientWindows.requestOpen(FormKeysPanel.TYPE, null, granted -> {
            report.add("      open granted: " + granted);
            if (!granted && mc.currentScreen instanceof TrialScreen)
                mc.displayGuiScreen(null);
        });
    }

    private UIElement find(String id) {
        UIElement element = ClientWindows.client().windows().get(0).root().querySelector("#" + id);
        if (element == null)
            throw new IllegalStateException("No element " + id);
        return element;
    }

    private void click(String id, float acrossX, float acrossY) {
        Box box = find(id).box();
        Vector3f point = box.localToWorld().transformPosition(new Vector3f(box.width() * acrossX, box.height() * acrossY, 0));
        report.add("      click " + id + " at " + (int) point.x + "," + (int) point.y);
        mouse(point, HostPointer.NO_BUTTON, false);
        mouse(point, 0, true);
        mouse(point, 0, false);
    }

    private void mouse(Vector3f point, int button, boolean pressed) {
        screen.document.input().consumeMouseEvent(HostPointer.of((int) point.x, (int) point.y, 0, 0, button, pressed, 0, System.currentTimeMillis()));
    }

    private void type(String text) {
        for (char character : text.toCharArray())
            for (boolean pressed : new boolean[]{true, false})
                screen.document.input().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event(character, 0, pressed, false, System.currentTimeMillis()));
    }

    private void screenshot(String name) {
        ScreenShotHelper.saveScreenshot(new File(mc.mcDataDir, "fixture-reports"), name + ".png", mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
    }
}
