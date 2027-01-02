package kamkeel.npcdbc.fixtures.editor;

import com.crystalgraphics.lifecycle.CgGraphicsLifecycle;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.ApplicationRuntime;
import com.crystalgui.application.Presentation;
import com.crystalgui.screen.CgUiScreen;
import com.crystalgui.screen.UiScale;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgraphics.job.CgHostThread;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.client.Minecraft;

/**
 * The editor trial as a game screen. It holds no server state, so opening it asks the server nothing.
 */
final class EditorTrial {
    static final ApplicationKind KIND = ApplicationKind.define("npcdbcfixtures:editor-trial").title("Record editor (trial)")
        .presents(Presentation.SCREEN)
        // Closing hides it, drafts and all, until the world is left.
        .screen(screen -> screen.fills().neverTimesOut())
        .content(EditorPage::new)
        .build();

    // Crystal gives every application's screen a "Show in a window" button, on a layer the page's sheets don't reach.
    private static final StyleSheet NO_WINDOW = StyleSheet.parse(
        ".app-screen.app-npcdbcfixtures-editor-trial > .app-screen-bar { display: none; }");
    private static boolean prepared;
    /** The connection the editor was last opened on; null once it has been ended. */
    private static Object connection;
    /** The size in CSS pixels that a smaller window is scaled down to keep. */
    private static final float DESIGN_WIDTH = 1600, DESIGN_HEIGHT = 900;
    /** Factors at which the game's pixel font stays even enough. */
    private static final float[] STEPS = {1, 0.75f, 2f / 3, 0.5f};

    private EditorTrial() {
    }

    /**
     * Scales the screen, popups included, by the window's size alone: never above what it would draw at anyway, and in
     * steps down from there. Crystal scales a design size to the window, so it is handed the size that gives the factor.
     */
    private static void fit() {
        int width = CgGraphicsLifecycle.getCurrentWidth(), height = CgGraphicsLifecycle.getCurrentHeight();
        float usual = UiScale.desktop(), fits = Math.min(width / DESIGN_WIDTH, height / DESIGN_HEIGHT), scale = usual;
        if (fits < usual) {
            scale = STEPS[STEPS.length - 1];
            for (float step : STEPS)
                if (step <= fits) {
                    scale = step;
                    break;
                }
            // Never larger than it would draw at without this.
            scale = Math.min(usual, scale);
        }
        KIND.screen().designedFor(width / scale, height / scale);
    }

    /** Takes the screen away and keeps the editor. Any thread. */
    static void hide() {
        CgHostThread.CLIENT.run(() -> Minecraft.getMinecraft().displayGuiScreen(null));
    }

    /** The world the editor was opened in is gone, so its drafts are too. */
    public static final class Leaving {
        @SubscribeEvent
        public void clientTick(TickEvent.ClientTickEvent event) {
            if (connection == null || Minecraft.getMinecraft().getNetHandler() == connection)
                return;
            connection = null;
            ApplicationRuntime runtime = ApplicationRuntime.client();
            runtime.host().execute(() -> runtime.applications().running(KIND).forEach(runtime.host()::close));
        }
    }

    /** Client thread. */
    static void open() {
        if (!prepared) {
            prepared = true;
            DraftPreview.install();
            // No CrystalGuiPlugin lists it: that would load it on a server too.
            ApplicationRuntime.client().applications().install(KIND);
            CgUiScreen.execute(() -> CgUiScreen.desktop().document().styles().addStylesheet(NO_WINDOW));
            CgUiScreen.onHostFrame(EditorTrial::fit);
            FMLCommonHandler.instance().bus().register(new Leaving());
        }
        connection = Minecraft.getMinecraft().getNetHandler();
        fit();
        KIND.open().show();
    }
}
