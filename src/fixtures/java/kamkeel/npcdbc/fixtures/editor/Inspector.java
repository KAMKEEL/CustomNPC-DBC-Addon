package kamkeel.npcdbc.fixtures.editor;

import com.crystalgui.core.config.ConfigDescriptor;
import com.crystalgui.core.property.Property;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.DragEvent;
import com.crystalgui.ui.service.TransferData;
import com.crystalgui.widget.config.Configurator;
import com.crystalgui.widget.config.ConfiguratorPanel;
import com.crystalgui.widget.config.control.ColorControl;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.layout.Tab;
import com.crystalgui.widget.layout.TabView;
import com.crystalgui.widget.text.UIText;
import kamkeel.npcdbc.fixtures.editor.SampleData.Entry;
import kamkeel.npcdbc.fixtures.editor.SampleData.FieldDef;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The open record's fields, a tab per group. An inherited value is greyed and names its parent; an own one has reset.
 */
final class Inspector extends UIElement {
    private final SampleData data;
    private final Runnable edited;
    private final List<Runnable> marks = new ArrayList<>();
    private final UIText name = new UIText("");
    private final UIText parent = new UIText("");
    private final UIElement body = new UIElement();
    private String openTab;
    Entry entry;

    Inspector(SampleData data, Runnable edited) {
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
        parent.setText(entry.parent.isTop() ? "No parent" : "Child of " + entry.parent.name);

        Map<String, List<FieldDef>> groups = new LinkedHashMap<>();
        for (FieldDef field : data.fields(entry.kind))
            groups.computeIfAbsent(field.tab(), tab -> new ArrayList<>()).add(field);
        TabView tabs = new TabView();
        tabs.addClass("inspector-tabs");
        String wanted = openTab;
        Tab reopen = null;
        for (var group : groups.entrySet()) {
            Tab tab = tabs.addTab(group.getKey());
            tab.setId("tab-" + group.getKey());
            ConfiguratorPanel panel = new ConfiguratorPanel();
            panel.addClass("fields");
            for (FieldDef field : group.getValue()) {
                if (field.type() == SampleData.Type.SLOT)
                    panel.append(slot(field));
                else
                    row(panel, field);
            }
            tab.content().append(panel);
            if (group.getKey().equals(wanted))
                reopen = tab;
        }
        tabs.onTabSelected.connect(tab -> openTab = tab == null ? null : tab.getText());
        if (reopen != null)
            tabs.selectTab(reopen);
        body.append(tabs);
        refreshMarks();
    }

    void clear() {
        entry = null;
        marks.clear();
        body.removeAll();
        name.setText("Nothing open");
        parent.setText("");
    }

    void refreshMarks() {
        marks.forEach(Runnable::run);
    }

    private void row(ConfiguratorPanel panel, FieldDef field) {
        Entry shown = entry;
        Configurator row = switch (field.type()) {
            case NUMBER -> panel.prop(ConfigDescriptor.number(field.id(), field.label()).range(field.min(), field.max())
                    .decimals(2),
                property(shown, field, Double.class));
            case COLOR -> panel.prop(ConfigDescriptor.color(field.id(), field.label()), property(shown, field, Integer.class));
            case FLAG -> panel.prop(ConfigDescriptor.bool(field.id(), field.label()), property(shown, field, Boolean.class));
            case SELECT -> panel.prop(ConfigDescriptor.select(field.id(), field.label(), field.options()),
                property(shown, field, String.class));
            case TEXT -> panel.prop(ConfigDescriptor.text(field.id(), field.label()), property(shown, field, String.class));
            case SLOT -> throw new IllegalStateException("A slot is no row");
        };
        row.setId("field-" + field.id());
        if (row.control() instanceof ColorControl color)
            color.zeroLabel("player's own");
        row.append(marks(row, field));
    }

    private <T> Property<T> property(Entry shown, FieldDef field, Class<T> type) {
        return Property.derived(() -> type.cast(shown.value(field)), value -> {
            shown.set(field, value);
            changed();
        });
    }

    /** Where the value comes from, with reset on an own one. */
    private UIElement marks(UIElement row, FieldDef field) {
        Entry shown = entry;
        UIElement line = new UIElement();
        line.addClass("marks");
        UIText origin = new UIText("");
        origin.addClass("hint");
        Button reset = new Button("Reset");
        reset.setId("reset-" + field.id());
        reset.onPressed.connect(() -> {
            shown.own.remove(field.id());
            changed();
        });
        line.append(origin, reset);
        marks.add(() -> {
            Entry source = shown.source(field);
            boolean own = source == shown;
            mark(row, "own-value", own);
            mark(row, "inherited-value", !own && source != null);
            origin.setText(own ? "Changed here" : source != null ? "From " + source.name : "Default");
            reset.setDisplayed(own);
        });
        return line;
    }

    private UIElement slot(FieldDef field) {
        Entry shown = entry;
        UIElement row = new UIElement();
        row.addClass("slot-row");
        UIText label = new UIText(field.label());
        label.addClass("slot-label");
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
        UIElement line = new UIElement();
        line.addClass("bar");
        line.append(label, slot, clear);
        row.append(line, marks(row, field));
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
            held.setText(value == null ? "Drop " + article(field.slot().noun) + " here" : value.name);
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

    private static void mark(UIElement element, String name, boolean on) {
        if (on)
            element.addClass(name);
        else
            element.removeClass(name);
    }
}
