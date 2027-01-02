package kamkeel.npcdbc.fixtures.editor;

import com.crystalgui.application.AppContext;
import java.util.Arrays;
import com.crystalgui.widget.control.TextField;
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

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Library, preview and inspector side by side. Built by the client on the application's own thread, so nothing here may
 * touch Minecraft.
 */
final class EditorPage extends UIElement {
    private static final StyleSheet STYLE = StyleSheet.parse("""
        .editor { width: 100%; height: 100%; padding: 12px; gap: 8px; background-color: #101014F0; }
        .editor .bar { flex-direction: row; gap: 8px; align-items: center; flex-shrink: 0; }
        .editor .grow { flex-grow: 1; }
        .editor-split { width: 100%; height: 0px; flex-grow: 1; }
        .editor .panel { width: 100%; height: 100%; color: #202020; overflow: hidden; }
        .editor .panel > * { flex-shrink: 0; }
        .editor .heading { font-size: 30px; }
        .editor .hint { font-size: 16px; color: #505050; }
        .editor .tags { width: 100%; flex-shrink: 0; font-size: 16px; min-height: 28px; white-space: nowrap;
            overflow: hidden; }
        .editor .tag-panel { flex-direction: column; gap: 4px; padding: 8px; min-width: 300px; color: #E8E8E8;
            background-color: #202028; outline: 2px solid #808080; }
        .editor .tag-list { flex-direction: column; gap: 4px; }
        .editor .tag-panel button { font-size: 16px; min-height: 28px; }
        .editor .tag-panel .hint { color: #A0A0A0; }
        .editor .library-tabs, .editor .inspector-tabs { width: 100%; height: 0px; flex-grow: 1; }
        .editor .inspector-body { height: 0px; flex-grow: 1; }
        .editor tabview .tab-panes { height: 0px; flex-grow: 1; color: #E8E8E8; }
        .editor tabview .tab-pane { width: 100%; height: 100%; padding: 4px; }
        .editor tabview tab { font-size: 16px; padding-left: 4px; padding-right: 4px; }
        .editor treeview { width: 100%; height: 100%; }
        .editor .record-row { flex-direction: row; gap: 6px; align-items: center; width: 100%; }
        .editor .record-row:hover { background-color: #FFFFFF20; }
        .editor .record-row:state(selected) { background-color: #3C8527C0; }
        .editor .record-twisty { width: 16px; }
        .editor .record-row textfield { width: 200px; }
        .editor .preview-view { width: 100%; height: 0px; flex-grow: 1; background-color: #202028E0; }
        .editor .preview-card { width: 100%; height: 0px; flex-grow: 1; padding: 16px; gap: 6px; color: #E8E8E8;
            background-color: #202028E0; }
        .editor .fields { width: 100%; height: 100%; color: #E8E8E8; }
        /* Rows stand apart, so that a label reads as its own control's and not the one's above. */
        .editor .fields configurator { flex-direction: row; flex-wrap: wrap; align-items: center; width: 100%;
            padding: 9px 4px; row-gap: 2px; }
        .editor .fields .mask-toggle { width: 100%; }
        /* Without these the list's names are dark on dark. */
        .editor .mask-panel { background-color: #202028; outline: 2px solid #808080; min-width: 200px; }
        .editor .mask-panel checkbox { color: #E8E8E8; }
        .editor .mask-panel checkbox:disabled { color: #707070; }
        .editor .fields .config-label { width: 40%; flex-shrink: 0; white-space: normal; }
        .editor .fields .config-value { width: 0px; flex-grow: 1; }
        .editor .fields .marks { width: 102px; flex-shrink: 0; flex-direction: row; justify-content: flex-end; }
        .editor .fields .clearing { width: 28px; flex-shrink: 0; flex-direction: row; justify-content: center; }
        .editor .fields .marks button { font-size: 16px; min-height: 28px; }
        .editor .fields .hint { color: #A0A0A0; }
        .editor .fields .origin { width: 100%; flex-direction: row; justify-content: flex-end; }
        .editor .fields .origin-end { width: 120px; flex-shrink: 0; }
        .editor .fields slider { padding-left: 10px; padding-right: 10px; }
        /* Room for "-100.000"; the slider takes what is left. */
        .editor .fields slidercontrol numbercontrol { width: 120px; }
        /* Beside that box a track under 80px is only a knob: the number takes it all, and the label still drags it. */
        .editor .fields slidercontrol { width: 100%; container-type: inline-size; }
        @container (max-width: 228px) {
            .editor .fields slidercontrol slider { display: none; }
            .editor .fields slidercontrol numbercontrol { width: 100%; }
        }
        .editor .fields .long-choice .config-label { flex-basis: 100%; }
        .editor .fields slider::part(thumb) {
            width: 20px; height: 22px; margin-left: -10px; margin-right: -10px; }
        /* A border is only drawn with its style named. */
        /* Unsaved is a yellow bar and tint; the selection keeps its green fill and only gets the bar. */
        .editor .record-row { border-left: 6px solid #00000000; }
        .editor .record-row.unsaved { border-left: 6px solid #ffd21f; background-color: #d9b52e59; }
        .editor .record-row.unsaved:hover { background-color: #d9b52e80; }
        .editor .record-row.unsaved:state(selected) { background-color: #3c7a28; }
        .editor .heading.unsaved { background-color: #d9b52e59; }
        .editor tabview tab.unsaved { border-bottom: 5px solid #ffd21f; }
        .editor .record-row.context { opacity: 0.5; }
        .editor #search { width: 100%; flex-shrink: 0; }
        /* Without these Crystal's theme dims the hint to half of a grey. */
        .editor textfield:blank { color: #C8C8C8; }
        .editor textfield::placeholder { color: #C8C8C8; }
        menuitem { min-height: 32px; }
        menuitem::part(label) { font-size: 20px; }
        dialog .prompt-caption, dialog .prompt-detail, dialog button { font-size: 20px; }
        .editor .look .clearing { width: 28px; flex-shrink: 0; flex-direction: row; justify-content: center; }
        .editor .look button { font-size: 16px; min-height: 28px; }
        .editor .fields .overrides { width: 100%; flex-direction: column; flex-shrink: 0; padding-top: 12px; }
        .editor .fields .section-heading { font-size: 20px; padding: 4px; }
        .editor #found { width: 100%; flex-shrink: 0; }
        .editor .costs { width: 100%; padding: 4px; gap: 2px; flex-shrink: 0; }
        .editor .cost-line { width: 100%; flex-direction: row; align-items: center; gap: 6px; }
        .editor .cost-level { width: 66px; flex-shrink: 0; }
        .editor .cost-head { width: 0px; flex-grow: 1; }
        .editor .cost-cell { width: 0px; flex-grow: 1; flex-direction: row; align-items: center; gap: 4px; padding: 2px; }
        .editor .cost-cell numbercontrol { width: 0px; flex-grow: 1; }
        .editor .cost-cell .hint, .editor .cost-cell button { width: 78px; flex-shrink: 0; }
        .editor .cost-cell button { font-size: 16px; min-height: 28px; }
        .editor .cost-cell .dimmed { opacity: 0.5; }
        .editor .inherited-value .config-value { opacity: 0.5; }
        .editor .own-value { background-color: #3C852740; }
        /* A race's rows say Remove in words, and a removed value looks like neither of the others. */
        .editor .fields .race-row .config-label { width: 34%; }
        .editor .fields .race-row .marks { width: 172px; }
        .editor .fields .race-row .clearing { width: 98px; }
        .editor .fields .race-row .origin-end { width: 0px; }
        .editor .fields .removed-value { background-color: #B0383860; }
        .editor .fields .removed-value .config-value { opacity: 0.35; }
        .editor .look { width: 100%; max-height: 330px; color: #E8E8E8; background-color: #202028E0; }
        .editor .look configurator { flex-direction: row; width: 100%; padding: 2px 4px; }
        .editor .slot { width: 100%; min-height: 36px; justify-content: center; padding: 4px; outline: 2px solid #808080; }
        .editor .slot.accepting { outline: 3px solid #6CC349; background-color: #3C852760; }
        .editor .preview .bar { flex-wrap: wrap; }
        /* The page's size is the window's, in pixels. A third of it is the inspector. */
        @media (max-width: 1300px) {
            .editor { padding: 6px; gap: 6px; }
            .editor .heading { font-size: 24px; }
            .editor .fields { --config-control-min-width: 0px; }
            /* A label takes its own line, and its control and buttons the next. */
            .editor .fields .config-label { flex-basis: 100%; }
            .editor .preview .bar { gap: 4px; }
        }
        @media (max-width: 900px) {
            .editor .hint { font-size: 14px; }
            .editor tabview tab { font-size: 14px; padding-left: 3px; padding-right: 3px; }
            /* And the buttons the line after the control. */
            .editor .fields .config-value, .editor .fields .marks { width: 100%; }
            .editor .fields .origin-end { width: 0px; }
            .editor .look text { white-space: normal; }
            .editor .cost-level { width: 56px; }
            .editor .cost-cell { flex-direction: column; align-items: stretch; }
            .editor .cost-cell numbercontrol, .editor .cost-cell .hint, .editor .cost-cell button { width: 100%; }
            .editor .cost-cell numbercontrol { flex-grow: 0; }
        }
        @media (max-width: 700px) {
            /* Panes give up their content's width, so that the inspector keeps enough for a row. */
            .editor .split-pane { min-width: 0px; }
            .editor .inspector-pane { min-width: 270px; }
        }
        @media (max-height: 600px) {
            .editor { padding: 4px; gap: 4px; }
            .editor .heading { font-size: 20px; }
            .editor .look { max-height: 140px; }
        }
        """);

    final SampleData data = new SampleData();
    final Map<Kind, RecordTree> trees = new EnumMap<>(Kind.class);
    final Map<Kind, Tab> tabs = new EnumMap<>(Kind.class);
    final PreviewPane preview;
    final Inspector inspector;
    final TabView library = new TabView();
    final TextField search = new TextField();
    final UIText found = new UIText("");
    final SplitView split = new SplitView();
    final UIText status = new UIText("Trial: sample data, nothing is sent to the server or saved");
    private boolean formAura, auraCharacter;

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
        Popups popups = new Popups(this);
        preview = new PreviewPane(popups);
        inspector = new Inspector(data, popups, this::showDraft, race -> {
            preview.race(race);
            showDraft();
        });
        preview.onLook = this::showDraft;
        preview.onToggle = () -> {
            if (inspector.entry.kind == Kind.AURA)
                auraCharacter = !auraCharacter;
            else
                formAura = !formAura;
            showDraft();
        };

        UIText title = new UIText("Record editor (trial)");
        title.addClass("heading");
        UIElement space = new UIElement();
        space.addClass("grow");
        UIElement top = new UIElement();
        top.addClass("bar");
        top.append(title, space, button("save", "Save", this::save),
            button("cancel", "Cancel", this::reset), button("close", "Close", app::close));

        UIElement left = new UIElement();
        left.addClass("panel");
        library.addClass("library-tabs");
        library.setTabOverflow(TabView.TabOverflow.WRAP);
        search.setId("search");
        search.setPlaceholder("Search name, tag or ID");
        search.setPlaceholderShownUnfocused(true);
        search.onTextChanged.connect(text -> search());
        library.onTabSelected.connect(tab -> search());
        found.addClass("hint");
        found.setId("found");
        left.append(search);
        left.append(found);
        left.append(library);
        split.addClass("editor-split");
        split.first(left).second(preview);
        var right = split.addPane();
        right.addClass("inspector-pane");
        right.append(inspector);
        split.setWeights(27, 40, 33);
        // Together under 640, the narrowest window Minecraft opens.
        split.setPaneSizeLimits(0, 150, 100000);
        split.setPaneSizeLimits(1, 180, 100000);
        split.setPaneSizeLimits(2, 260, 100000);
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
            RecordTree tree = new RecordTree(data.top(kind), this::open, status::setText, data::unsaved, parent -> {
                // A new record would not match what is searched for.
                search.setText("");
                return data.create(parent);
            });
            tab.content().append(tree);
            trees.put(kind, tree);
            tabs.put(kind, tab);
        }
    }

    private void search() {
        String query = search.getText().trim();
        trees.values().forEach(tree -> tree.search(query.isEmpty() ? null : entry -> entry.matches(query)));
        sayElsewhere();
    }

    private void sayElsewhere() {
        String query = search.getText().trim();
        found.setText(query.isEmpty() ? "" : elsewhere(query));
    }

    /** Where the matches are when the shown kind has none. */
    private String elsewhere(String query) {
        Kind shown = tabs.entrySet().stream().filter(tab -> tab.getValue() == library.getSelectedTab())
            .map(Map.Entry::getKey).findFirst().orElse(null);
        if (shown == null || data.matches(shown, query) > 0)
            return "";
        var others = Arrays.stream(Kind.values()).filter(kind -> data.matches(kind, query) > 0)
            .map(kind -> data.matches(kind, query) + " in " + kind.tab).toList();
        return others.isEmpty() ? "Nothing matches, in any kind."
            : "None in " + shown.tab + ". " + String.join(", ", others) + ".";
    }

    /** Null only refreshes what is open, after the tree changed. */
    private void open(Entry entry) {
        if (entry == null)
            data.forgetDeleted();
        var forms = data.top(Kind.FORM).children;
        Entry target = entry != null ? entry : inspector.entry;
        if (target == null || !SampleData.holds(target))
            target = forms.isEmpty() ? null : forms.get(0);
        if (target == null)
            inspector.clear();
        else
            inspector.open(target);
        showDraft();
    }

    /** The preview follows the kind of what is open. */
    private void showDraft() {
        markUnsaved();
        Entry entry = inspector.entry;
        preview.card(null);
        if (entry == null) {
            preview("Preview: nothing open", null, DraftPreview.Shown.PLAIN, 1);
            return;
        }
        Races.Race race = DraftPreview.base.race();
        String title = "Preview: " + entry.label()
            + (race == null || entry.kind != Kind.FORM || !data.isFor(entry, race) ? "" : " (" + race.label() + ")");
        switch (entry.kind) {
            case FORM -> {
                Entry aura = linked(entry, "aura");
                boolean on = formAura && aura != null;
                boolean outlined = aura != null && (on || flag(aura, "outlineAlwaysOn"));
                Entry overlay = linked(entry, "overlay");
                preview(title, aura == null ? null : on ? "Hide aura" : "Show aura",
                    new DraftPreview.Shown(form(entry), on ? aura(aura, color(entry, "auraColor")) : null,
                        outlined ? outline(linked(aura, "outline")) : null,
                        overlay == null ? null : overlay(overlay), true),
                    (float) number(entry, "size"));
            }
            case AURA -> {
                Entry outline = linked(entry, "outline");
                preview(title, auraCharacter ? "Hide character" : "Show character",
                    new DraftPreview.Shown(null, aura(entry, 0), auraCharacter ? outline(outline) : null, null,
                        auraCharacter), 1);
            }
            case OUTLINE -> preview(title, null, new DraftPreview.Shown(null, null, outline(entry), null, true), 1);
            case OVERLAY -> preview(title, null, new DraftPreview.Shown(null, null, null, overlay(entry), true), 1);
            case SKILL -> {
                preview(title, null, DraftPreview.Shown.PLAIN, 1);
                preview.card(skill(entry));
            }
        }
    }

    private void preview(String title, String toggle, DraftPreview.Shown shown, float size) {
        preview.title(title);
        preview.toggle(toggle);
        preview.wide(shown.aura() != null);
        preview.hasAura(shown.aura() != null);
        preview.size(size);
        DraftPreview.publish(shown);
    }

    private DraftPreview.Form form(Entry entry) {
        return new DraftPreview.Form(text(entry, "hairType").toLowerCase(), color(entry, "hairColor"),
            color(entry, "eyeColor"), color(entry, "bodyColor"), color(entry, "bodyC1"), color(entry, "bodyC2"),
            color(entry, "bodyC3"), color(entry, "furColor"), (float) number(entry, "size"),
            (float) number(entry, "width"), flag(entry, "eyebrows"), text(entry, "eyeMode").equals("Pupils"),
            text(entry, "eyeMode").equals("Berserk"),
            !text(entry, "furType").equals("None"),
            Math.max(0, List.of("GT", "Daima", "Saviour From Heaven").indexOf(text(entry, "furType"))));
    }

    /** {@code formColor} is the form's own aura color, which goes before the aura's. */
    private DraftPreview.AuraDraft aura(Entry entry, int formColor) {
        return new DraftPreview.AuraDraft(text(entry, "type3D"), formColor != 0 ? formColor : color(entry, "color1"),
            color(entry, "color2"), color(entry, "color3"), (int) number(entry, "alpha"),
            (int) number(entry, "speed"), (float) number(entry, "size"), flag(entry, "hasLightning"),
            color(entry, "lightningColor"), (int) number(entry, "lightningAlpha"));
    }

    private DraftPreview.OutlineDraft outline(Entry entry) {
        return entry == null ? null : new DraftPreview.OutlineDraft(color(entry, "innerColor") & 0xFFFFFF,
            color(entry, "outerColor") & 0xFFFFFF, (float) number(entry, "size"), (float) number(entry, "speed"),
            (float) number(entry, "noiseSize"), (float) number(entry, "colorSmoothness"),
            (float) number(entry, "colorInterpolation"), (float) number(entry, "pulsingSpeed"));
    }

    private DraftPreview.OverlayDraft overlay(Entry entry) {
        return new DraftPreview.OverlayDraft(text(entry, "texture"), text(entry, "part"), text(entry, "colorType"),
            color(entry, "color"), (float) number(entry, "alpha"), flag(entry, "glow"));
    }

    private List<String> skill(Entry entry) {
        int levels = (int) number(entry, "maxLevel");
        var lines = new ArrayList<String>();
        lines.add("A skill has no look, so this is its card.");
        lines.add(text(entry, "description"));
        for (int level = 1; level <= levels; level++)
            lines.add("Level " + level + ":  " + entry.cost("tpCost", level).value() + " TP, "
                + entry.cost("mindCost", level).value() + " mind");
        return lines;
    }

    private Object value(Entry entry, String field) {
        Races.Race race = DraftPreview.base.race();
        // A form is shown as the preview's race sees it.
        String look = race != null && entry.kind == Kind.FORM && data.field(entry.kind, field).tab()
            .equals(SampleData.DISPLAY) && data.isFor(entry, race) ? race.id() : null;
        return entry.find(data.field(entry.kind, field), look).value();
    }

    private double number(Entry entry, String field) {
        return (Double) value(entry, field);
    }

    private int color(Entry entry, String field) {
        return (Integer) value(entry, field);
    }

    private boolean flag(Entry entry, String field) {
        return (Boolean) value(entry, field);
    }

    private String text(Entry entry, String field) {
        return (String) value(entry, field);
    }

    private Entry linked(Entry entry, String field) {
        return (Entry) value(entry, field);
    }

    private Button button(String id, String label, Runnable action) {
        Button button = new Button(label);
        button.setId(id);
        button.onPressed.connect(action::run);
        return button;
    }

    private void save() {
        data.save();
        markUnsaved();
        status.setText("Trial: saved until the screen closes; nothing is sent to the server");
    }

    /** Also after anything that may change what a search finds. */
    private void markUnsaved() {
        sayElsewhere();
        trees.values().forEach(RecordTree::mark);
        tabs.forEach((kind, tab) -> {
            boolean changed = data.unsaved(kind);
            tab.setText(changed ? kind.tab + " *" : kind.tab);
            Inspector.mark(tab, "unsaved", changed);
        });
        if (inspector.entry != null)
            inspector.title(data.unsaved(inspector.entry));
    }

    private void reset() {
        data.revert();
        trees.values().forEach(RecordTree::reload);
        formAura = auraCharacter = false;
        open(data.find(Kind.FORM, "Super Saiyan 2"));
        status.setText("Trial: back to what was last saved");
    }
}
