package kamkeel.npcdbc.fixtures.editor;

import com.crystalgui.core.config.ConfigDescriptor;
import com.crystalgui.core.property.Property;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.DragEvent;
import com.crystalgui.ui.service.TransferData;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.config.Configurator;
import com.crystalgui.widget.config.ConfiguratorGroup;
import com.crystalgui.widget.config.ConfiguratorPanel;
import com.crystalgui.widget.config.ConfigControl;
import com.crystalgui.widget.config.control.ColorControl;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.layout.Tab;
import com.crystalgui.widget.layout.TabView;
import com.crystalgui.widget.text.UIText;
import kamkeel.npcdbc.fixtures.editor.SampleData.Entry;
import kamkeel.npcdbc.fixtures.editor.SampleData.FieldDef;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The open record's fields, a tab per category of the old editor, with groups that unfold inside one. An inherited value
 * is greyed and names its parent; an own one has reset.
 */
final class Inspector extends UIElement {
    private final SampleData data;
    private final Runnable edited;
    private final Popups popups;
    private final List<Runnable> marks = new ArrayList<>();
    private final UIText name = new UIText("");
    private final UIText parent = new UIText("");
    private final UIElement body = new UIElement();
    private final Set<String> unfolded = new HashSet<>();
    private String openTab;
    Entry entry;

    Inspector(SampleData data, Popups popups, Runnable edited) {
        this.popups = popups;
        this.data = data;
        this.edited = edited;
        addClass("inspector");
        addClass("panel");
        name.addClass("heading");
        parent.addClass("hint");
        body.addClass("inspector-body");
        append(name, parent, body);
    }

    void open(Entry opened) {
        entry = opened;
        marks.clear();
        body.removeAll();
        name.setText(entry.name);
        var tags = entry.allTags();
        parent.setText((entry.parent.isTop() ? "No parent" : "Child of " + entry.parent.name)
            + (entry.number == 0 ? "" : ", ID " + entry.number) + ", " + entry.key
            + (tags.isEmpty() ? "" : ", tags: " + String.join(", ", tags)));

        Map<String, List<FieldDef>> categories = new LinkedHashMap<>();
        for (FieldDef field : data.fields(entry.kind))
            categories.computeIfAbsent(field.tab(), tab -> new ArrayList<>()).add(field);
        if (categories.size() == 1) {
            body.append(panel(categories.values().iterator().next()));
            refreshMarks();
            return;
        }
        TabView tabs = new TabView();
        tabs.setTabOverflow(TabView.TabOverflow.WRAP);
        tabs.addClass("inspector-tabs");
        String wanted = openTab;
        Tab reopen = null;
        for (var category : categories.entrySet()) {
            Tab tab = tabs.addTab(category.getKey());
            tab.setId("tab-" + category.getKey());
            tab.content().append(panel(category.getValue()));
            if (category.getKey().equals(wanted))
                reopen = tab;
        }
        tabs.onTabSelected.connect(tab -> openTab = tab == null ? null : tab.getText());
        if (reopen != null)
            tabs.selectTab(reopen);
        body.append(tabs);
        refreshMarks();
    }

    private ConfiguratorPanel panel(List<FieldDef> fields) {
        ConfiguratorPanel panel = new ConfiguratorPanel();
        panel.addClass("fields");
        Map<String, ConfiguratorGroup> groups = new HashMap<>();
        for (FieldDef field : fields) {
            UIElement parent = field.group().isEmpty() ? panel
                : groups.computeIfAbsent(field.group(), title -> group(panel, title)).content();
            if (field.type() == SampleData.Type.SLOT)
                parent.append(slot(field));
            else if (field.type() == SampleData.Type.COSTS)
                parent.append(costs());
            else
                row(panel, parent, field);
        }
        return panel;
    }

    private ConfiguratorGroup group(ConfiguratorPanel panel, String title) {
        ConfiguratorGroup group = new ConfiguratorGroup(title, !unfolded.contains(title));
        group.setId("group-" + title.replace(' ', '-'));
        group.collapsedChanged.connect(collapsed -> {
            if (collapsed)
                unfolded.remove(title);
            else
                unfolded.add(title);
        });
        panel.append(group);
        return group;
    }

    void clear() {
        entry = null;
        marks.clear();
        body.removeAll();
        name.setText("Nothing open");
        parent.setText("");
    }

    void title(boolean unsaved) {
        name.setText(unsaved ? entry.name + " *" : entry.name);
        mark(name, "unsaved", unsaved);
    }

    void refreshMarks() {
        marks.forEach(Runnable::run);
    }

    private void row(ConfiguratorPanel panel, UIElement parent, FieldDef field) {
        Entry shown = entry;
        Configurator row = switch (field.type()) {
            case NUMBER -> panel.propTo(parent, number(field), property(shown, field, Double.class));
            case INTEGER -> panel.propTo(parent, number(field), whole(shown, field));
            case COLOR -> panel.propTo(parent, ConfigDescriptor.color(field.id(), field.label()), color(shown, field));
            case FLAG -> panel.propTo(parent, ConfigDescriptor.bool(field.id(), field.label()),
                property(shown, field, Boolean.class));
            case SELECT -> panel.propTo(parent, ConfigDescriptor.select(field.id(), field.label(), field.options()),
                property(shown, field, String.class));
            case TEXT -> panel.propTo(parent, ConfigDescriptor.text(field.id(), field.label()),
                field.id().equals("menuName") ? menuName(shown, field) : property(shown, field, String.class));
            case SLOT, COSTS -> throw new IllegalStateException("Not a row of one value");
        };
        row.setId("field-" + field.id());
        if (row.control() instanceof ColorControl color)
            color.zeroLabel("player's own");
        // A color whose fallback is 0 may be none; outlines and overlays always have one.
        boolean mayBeNone = field.type() == SampleData.Type.COLOR && (Integer) field.fallback() == 0;
        marks(row, field, mayBeNone ? none(shown, field) : null);
        popups.dress(row);
        if (field.id().equals("menuName"))
            showOnBlur(row.control(), shown, field);
    }

    /** As the old editor: an empty menu name is not taken, and the one before it stays. */
    private Property<String> menuName(Entry shown, FieldDef field) {
        return Property.derived(() -> (String) shown.value(field), value -> {
            if (value.isBlank())
                return;
            shown.set(field, value);
            changed();
        });
    }

    private void showOnBlur(UIElement element, Entry shown, FieldDef field) {
        if (element instanceof TextField text)
            text.onBlur.attachListener((blurred, event) -> text.setText((String) shown.value(field)), false, true);
        element.children().forEach(child -> showOnBlur(child, shown, field));
    }

    private static ConfigDescriptor number(FieldDef field) {
        var number = ConfigDescriptor.number(field.id(), field.label())
            .integral(field.type() == SampleData.Type.INTEGER)
            .decimals(field.type() == SampleData.Type.INTEGER ? 0 : 3);
        // A slider over thousands moves in steps nobody wants, so those are typed.
        return field.max() - field.min() <= 200 ? number.range(field.min(), field.max()) : number;
    }

    private <T> Property<T> property(Entry shown, FieldDef field, Class<T> type) {
        return Property.derived(() -> type.cast(shown.value(field)), value -> {
            shown.set(field, value);
            changed();
        });
    }

    private Property<Integer> color(Entry shown, FieldDef field) {
        return Property.derived(() -> (Integer) shown.value(field), value -> {
            shown.set(field, Popups.opaque(value));
            changed();
        });
    }

    /** No color, so DBC's or the player's own shows. Reset takes the parent's instead. */
    private Button none(Entry shown, FieldDef field) {
        Button clear = new Button("x");
        clear.setId("clear-" + field.id());
        clear.onPressed.connect(() -> {
            shown.own.put(field.id(), 0);
            changed();
        });
        marks.add(() -> clear.setDisplayed((Integer) shown.value(field) != 0));
        return clear;
    }

    /** Crystal's integral rounds what is shown and dragged, but hands on a typed fraction as it is. */
    private Property<Double> whole(Entry shown, FieldDef field) {
        return Property.derived(() -> (Double) shown.value(field), value -> {
            shown.set(field, (double) Math.round(value));
            changed();
        });
    }

    private UIElement costs() {
        CostTable table = new CostTable(data, entry, this::changed);
        marks.add(table::refresh);
        return table;
    }

    /** Reset beside an own value, and under an inherited one where it comes from. */
    private void marks(UIElement row, FieldDef field, Button clear) {
        Entry shown = entry;
        UIElement line = new UIElement();
        line.addClass("marks");
        UIText origin = new UIText("");
        origin.addClass("hint");
        // Padding does nothing on a text, so a spacer ends it under the control.
        UIElement originLine = new UIElement();
        originLine.addClass("origin");
        UIElement beneathButtons = new UIElement();
        beneathButtons.addClass("origin-end");
        originLine.append(origin, beneathButtons);
        Button reset = new Button("Reset");
        reset.setId("reset-" + field.id());
        reset.onPressed.connect(() -> {
            shown.own.remove(field.id());
            changed();
        });
        // Every row keeps room for both buttons, shown or not, so all controls end at the same place.
        UIElement clearing = new UIElement();
        clearing.addClass("clearing");
        if (clear != null)
            clearing.append(clear);
        line.append(clearing, reset);
        row.append(line);
        row.append(originLine);
        marks.add(() -> {
            Entry source = shown.source(field);
            boolean own = source == shown;
            mark(row, "own-value", own);
            mark(row, "inherited-value", !own && source != null);
            originLine.setDisplayed(!own && source != null);
            origin.setText(source == null ? "" : "From " + source.name);
            reset.setDisplayed(own);
        });
    }

    private UIElement slot(FieldDef field) {
        Entry shown = entry;
        // Shaped like Crystal's own rows, so that its sheet lines this one up with them.
        UIElement row = new UIElement(Configurator.NAME);
        UIText label = new UIText(field.label());
        label.addClass(Configurator.LABEL_CLASS);
        UIElement slot = new UIElement();
        slot.addClass("slot");
        slot.setId("slot-" + field.id());
        UIText held = new UIText("");
        held.setHitTest(false);
        slot.append(held);
        Button clear = new Button("x");
        clear.setId("clear-" + field.id());
        clear.onPressed.connect(() -> {
            shown.own.put(field.id(), null);
            changed();
        });
        UIElement control = new UIElement();
        control.setState(ConfigControl.CONTROL_STATE, true);
        control.append(slot);
        UIElement inline = new UIElement();
        inline.addClass(Configurator.INLINE_CLASS);
        inline.append(control);
        row.append(label, inline);
        marks(row, field, clear);
        slot.events.getGroup(DragEvent.Over.class).attachListener((element, event) -> {
            Entry dragged = TransferData.find(event.getPayload(), Entry.class);
            if (dragged != null && dragged.kind == field.slot() && dragged != shown) {
                slot.addClass("accepting");
                event.preventDefault();
            }
        }, false, true);
        slot.events.getGroup(DragEvent.Leave.class).attachListener((element, event) -> slot.removeClass("accepting"),
            false, true);
        slot.events.getGroup(DragEvent.Drop.class).attachListener((element, event) -> {
            slot.removeClass("accepting");
            Entry dragged = TransferData.find(event.getPayload(), Entry.class);
            if (dragged == null || dragged.kind != field.slot() || dragged == shown)
                return;
            shown.own.put(field.id(), dragged);
            changed();
        }, false, true);
        marks.add(() -> {
            Entry value = (Entry) shown.value(field);
            held.setText(value == null ? "Drop " + article(field.slot().noun) : value.name);
            clear.setDisplayed(value != null);
        });
        return row;
    }

    private static String article(String noun) {
        return ("aeiou".indexOf(noun.charAt(0)) < 0 ? "a " : "an ") + noun;
    }

    private void changed() {
        refreshMarks();
        edited.run();
    }

    static void mark(UIElement element, String name, boolean on) {
        if (on)
            element.addClass(name);
        else
            element.removeClass(name);
    }
}
