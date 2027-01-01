package kamkeel.npcdbc.fixtures.editor;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.ApplicationRuntime;
import com.crystalgui.application.Presentation;
import com.crystalgui.screen.CgUiScreen;
import com.crystalgui.style.sheet.StyleSheet;

/**
 * The editor trial as a game screen. It holds no server state, so opening it asks the server nothing.
 */
final class EditorTrial {
    static final ApplicationKind KIND = ApplicationKind.define("npcdbcfixtures:editor-trial").title("Record editor (trial)")
        .presents(Presentation.SCREEN)
        .screen(screen -> screen.fills().destroyOnClose())
        .content(EditorPage::new)
        .build();

    // Crystal gives every application's screen a "Show in a window" button, on a layer the page's sheets don't reach.
    private static final StyleSheet NO_WINDOW = StyleSheet.parse(
        ".__app-screen__.__app-npcdbcfixtures-editor-trial__ > .__app-screen-bar__ { display: none; }");
    private static boolean prepared;

    private EditorTrial() {
    }

    /** Client thread. */
    static void open() {
        if (!prepared) {
            prepared = true;
            DraftPreview.install();
            // No CrystalGuiPlugin lists it: that would load it on a server too.
            ApplicationRuntime.client().applications().install(KIND);
            CgUiScreen.execute(() -> CgUiScreen.desktop().document().styles().addStylesheet(NO_WINDOW));
        }
        KIND.open().show();
    }
}
