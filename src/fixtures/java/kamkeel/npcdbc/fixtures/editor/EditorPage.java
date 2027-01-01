package kamkeel.npcdbc.fixtures.editor;

import com.crystalgui.application.AppContext;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.sheet.StyleSheetRegistry;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.layout.SplitView;
import com.crystalgui.widget.layout.Tab;
import com.crystalgui.widget.layout.TabView;
import com.crystalgui.widget.text.UIText;
import kamkeel.npcdbc.fixtures.editor.SampleData.Entry;
import kamkeel.npcdbc.fixtures.editor.SampleData.Kind;

import java.util.EnumMap;
import java.util.Map;

/**
 * Library, preview and inspector side by side. Built by the client on the application's own thread, so nothing here may
 * touch Minecraft.
 */
final class EditorPage extends UIElement {
    private static final StyleSheet STYLE = StyleSheet.parse("""
        .editor { width: 100%; height: 100%; padding: 12px; gap: 8px; background-color: #101014A0; }
        .editor .bar { flex-direction: row; gap: 8px; align-items: center; flex-shrink: 0; }
        .editor .grow { flex-grow: 1; }
        .editor-split { width: 100%; height: 0px; flex-grow: 1; }
        .editor .panel { width: 100%; height: 100%; color: #202020; overflow: hidden; }
        .editor .panel > * { flex-shrink: 0; }
        .editor .heading { font-size: 30px; }
        .editor .hint { font-size: 16px; color: #505050; }
        .editor .library-tabs, .editor .inspector-tabs { width: 100%; height: 0px; flex-grow: 1; }
        .editor .inspector-body { height: 0px; flex-grow: 1; }
        .editor tabview .__panes__ { height: 0px; flex-grow: 1; color: #E8E8E8; }
        .editor tabview .__pane__ { width: 100%; height: 100%; padding: 4px; }
        .editor .library-tabs tab { font-size: 16px; padding-left: 5px; padding-right: 5px; }
        .editor treeview { width: 100%; height: 100%; }
        .editor .record-row { flex-direction: row; gap: 6px; align-items: center; width: 100%; }
        .editor .record-row:hover { background-color: #FFFFFF20; }
        .editor .record-row.__selected__ { background-color: #3C8527C0; }
        .editor .record-twisty { width: 16px; }
        .editor .record-row textfield { width: 200px; }
        .editor .preview-view { width: 100%; height: 0px; flex-grow: 1; background-color: #202028E0; }
        .editor .fields { width: 100%; height: 100%; }
        .editor .fields .__configurator__ { flex-direction: row; flex-wrap: wrap; width: 100%; padding: 4px; }
        .editor .fields .marks { width: 100%; flex-direction: row; justify-content: flex-end; align-items: center; gap: 8px;
            padding-right: 14px; }
        .editor .fields .marks .hint { color: #A0A0A0; }
        .editor .inherited-value .__inline__ { opacity: 0.5; }
        .editor .own-value { background-color: #3C852740; }
        .editor .slot-row { width: 100%; padding: 4px; flex-shrink: 0; }
        .editor .slot-label { width: 150px; }
        .editor .slot { flex-grow: 1; height: 36px; justify-content: center; padding: 4px; outline: 2px #808080; }
        .editor .slot.accepting { outline: 3px #6CC349; background-color: #3C852760; }
        """);

    final SampleData data = new SampleData();
    final Map<Kind, RecordTree> trees = new EnumMap<>(Kind.class);
    final Map<Kind, Tab> tabs = new EnumMap<>(Kind.class);
    final PreviewPane preview = new PreviewPane();
    final Inspector inspector;
    final TabView library = new TabView();
    final SplitView split = new SplitView();
    final UIText status = new UIText("Trial: sample data, nothing is sent to the server or saved");
    /** The form the preview shows, which stays while another kind is inspected. */
    private Entry form;

    EditorPage(AppContext app) {
        addClass("editor");
        setId("editor");
        whileConnected(() -> {
            // A kind's sheet(...) reaches only its route pages, so the theme is added here.
            StyleSheet ore = StyleSheetRegistry.of("crystalgui:ore");
            StyleEngine styles = document().styles();
            styles.addStylesheet(ore);
            styles.addStylesheet(STYLE);
            return () -> {
                styles.removeStylesheet(STYLE);
                styles.removeStylesheet(ore);
            };
        });
        inspector = new Inspector(data, this::showDraft);

        UIText title = new UIText("Record editor (trial)");
        title.addClass("heading");
        UIElement space = new UIElement();
        space.addClass("grow");
        UIElement top = new UIElement();
        top.addClass("bar");
        top.append(title, space, button("save", "Save", () -> status.setText("Trial: Save would send the draft; nothing is saved")),
            button("cancel", "Cancel", this::reset), button("close", "Close", app::close));

        UIElement left = new UIElement();
        left.addClass("panel");
        library.addClass("library-tabs");
        left.append(library);
        split.addClass("editor-split");
        split.first(left).second(preview);
        split.addPane().append(inspector);
        split.setWeights(28, 41, 31);
        split.setPaneSizeLimits(0, 220, 100000);
        split.setPaneSizeLimits(1, 220, 100000);
        split.setPaneSizeLimits(2, 300, 100000);
        status.addClass("hint");
        status.setId("status");
        append(top, split, status);
        fillLibrary();
        open(data.find(Kind.FORM, "Super Saiyan 2"));
    }

    private void fillLibrary() {
        for (Kind kind : Kind.values()) {
            Tab tab = library.addTab(kind.tab);
            tab.setId("kind-" + kind.noun);
            RecordTree tree = new RecordTree(data.top(kind), this::open, status::setText);
            tab.content().append(tree);
            trees.put(kind, tree);
            tabs.put(kind, tab);
        }
    }

    /** Null only refreshes what is open, after the tree changed. */
    private void open(Entry entry) {
        if (entry == null)
            data.forgetDeleted();
        var forms = data.top(Kind.FORM).children;
        Entry first = forms.isEmpty() ? null : forms.get(0);
        if (form != null && !SampleData.holds(form))
            form = first;
        Entry target = entry != null ? entry : inspector.entry;
        if (target == null || !SampleData.holds(target))
            target = first;
        if (target == null) {
            inspector.clear();
            showDraft();
            return;
        }
        if (target.kind == Kind.FORM)
            form = target;
        inspector.open(target);
        showDraft();
    }

    private void showDraft() {
        if (form == null) {
            preview.title("Preview: no form");
            preview.size(1);
            DraftPreview.clear();
            return;
        }
        preview.title("Preview: " + form.name);
        preview.size(((Double) value("size")).floatValue());
        DraftPreview.publish((String) value("hairType"), (Integer) value("hairColor"), (Integer) value("eyeColor"),
            (Integer) value("bodyColor"), (Integer) value("furColor"), ((Double) value("size")).floatValue(),
            ((Double) value("width")).floatValue(), (Boolean) value("berserk"));
    }

    private Button button(String id, String label, Runnable action) {
        Button button = new Button(label);
        button.setId(id);
        button.onPressed.connect(action::run);
        return button;
    }

    private Object value(String field) {
        return form.value(data.field(Kind.FORM, field));
    }

    private void reset() {
        data.restore();
        trees.values().forEach(RecordTree::reload);
        form = null;
        open(data.find(Kind.FORM, "Super Saiyan 2"));
        status.setText("Trial: the sample data is back as it was");
    }
}
