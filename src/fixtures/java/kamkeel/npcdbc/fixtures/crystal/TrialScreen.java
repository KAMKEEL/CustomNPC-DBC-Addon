package kamkeel.npcdbc.fixtures.crystal;

import com.crystalgraphics.api.render.CgRenderPipeline;
import com.crystalgraphics.platform.gl.state.CgGlState;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.net.window.ClientWindowContext;
import com.crystalgui.net.window.ClientWindows;
import com.crystalgui.net.window.WindowMount;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.HostPointer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;

/**
 * Shows a CrystalGUI panel sent by the server inside an ordinary Minecraft screen, without Crystal's desktop.
 */
public class TrialScreen extends GuiScreen implements WindowMount {
    private static final String STYLE = ".form-keys { width: 260px; background-color: #202028F0; border-radius: 4px; }";

    final UIDocument document = new UIDocument();
    private ClientWindowContext context;
    private UIElement content;
    private final long opened = System.nanoTime();
    private long lastFrame = opened;
    private boolean closed;
    private volatile boolean closedByServer;

    public TrialScreen() {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse(STYLE));
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        ClientWindows.client().setMount(this);
    }

    /**
     * The window can arrive after the player closed the screen, and would otherwise stay open on the server.
     */
    @Override
    public MountedWindow mount(ClientWindowContext context) {
        if (this.context != null)
            this.context.userClosed();
        if (closed)
            context.userClosed();
        this.context = closed ? null : context;
        show(context.root());
        return new MountedWindow() {
            /**
             * Runs on the network thread when the player is disconnected.
             */
            @Override
            public void closedByServer(String reason) {
                if (TrialScreen.this.context == context)
                    closedByServer = true;
            }

            @Override
            public void focus() {
            }

            @Override
            public void contentReplaced(UIElement newRoot) {
                show(newRoot);
            }
        };
    }

    private void show(UIElement root) {
        if (content != null)
            document.remove(content);
        content = root;
        document.append(root);
    }

    @Override
    public void updateScreen() {
        if (closedByServer)
            mc.displayGuiScreen(null);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        long now = System.nanoTime();
        float seconds = (now - lastFrame) / 1e9f;
        lastFrame = now;
        int scale = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight).getScaleFactor();

        CgGlState.invalidateAllIfPresent();
        CgRenderPipeline.getInstance().getFrameData().timeSecs = (now - opened) / 1e9f;
        try {
            document.boxes().setUiScale(scale);
            document.frame(seconds, (float) mc.displayWidth / scale, (float) mc.displayHeight / scale);
            CgUiPaintContext paint = CgUiPaintContext.getInstance();
            paint.beginFrame(mc.displayWidth, mc.displayHeight);
            try {
                document.paint(paint);
            } finally {
                paint.endFrame();
            }
        } finally {
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL20.glUseProgram(0);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            CgGlState.invalidateAllIfPresent();
        }
    }

    @Override
    public void handleMouseInput() {
        document.input().consumeMouseEvent(HostPointer.of(Mouse.getEventX(), mc.displayHeight - Mouse.getEventY(), Mouse.getEventDX(), -Mouse.getEventDY(),
            Mouse.getEventButton(), Mouse.getEventButtonState(), HostPointer.scroll(Mouse.getEventDWheel() / 120f), Mouse.getEventNanoseconds() / 1000000));
    }

    @Override
    public void handleKeyboardInput() {
        boolean used = document.input().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event(Keyboard.getEventCharacter(), Keyboard.getEventKey(),
            Keyboard.getEventKeyState(), Keyboard.isRepeatEvent(), Keyboard.getEventNanoseconds() / 1000000));
        if (!used && Keyboard.getEventKeyState() && Keyboard.getEventKey() == Keyboard.KEY_ESCAPE)
            mc.displayGuiScreen(null);
        mc.func_152348_aa(); // screenshot and fullscreen keys
    }

    @Override
    public void onGuiClosed() {
        closed = true;
        Keyboard.enableRepeatEvents(false);
        if (context != null)
            context.userClosed();
        context = null;
    }

    /**
     * Pausing single-player would stop the server from answering.
     */
    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
