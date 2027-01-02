package kamkeel.npcdbc.fixtures.editor;

import com.crystalgui.core.config.ConfigDescriptor;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.config.control.NumberControl;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;
import kamkeel.npcdbc.fixtures.editor.SampleData.Entry;

import java.util.ArrayList;
import java.util.List;

/**
 * A skill's TP and mind cost, a row for each level up to the max level. Crystal's ArrayControl can't say where an entry
 * comes from and its MatrixControl is square, so the rows are made of the number fields those use.
 */
final class CostTable extends UIElement {
    private static final String[] IDS = {"tpCost", "mindCost"};

    private Entry entry;
    private final SampleData data;
    private final Runnable edited;
    private final List<Runnable> cells = new ArrayList<>();
    private int levels = -1;

    CostTable(SampleData data, Entry entry, Runnable edited) {
        this.data = data;
        this.entry = entry;
        this.edited = edited;
        addClass("costs");
        setId("costs");
    }

    /** The same rows for another skill; {@link #refresh} then fills them. */
    void show(Entry shown) {
        entry = shown;
    }

    void refresh() {
        int wanted = (int) (double) entry.value(data.field(entry.kind, "maxLevel"));
        if (wanted != levels)
            rebuild(wanted);
        cells.forEach(Runnable::run);
    }

    private void rebuild(int wanted) {
        levels = wanted;
        cells.clear();
        removeAll();
        UIElement head = line();
        head.append(text("Level", "cost-level"), text("TP", "cost-head"), text("Mind", "cost-head"));
        append(head);
        for (int level = 1; level <= levels; level++) {
            UIElement line = line();
            line.append(text(String.valueOf(level), "cost-level"));
            for (String id : IDS)
                line.append(cell(id, level));
            append(line);
        }
    }

    private UIElement cell(String id, int level) {
        String key = id + "." + level;
        NumberControl number = new NumberControl(
            ConfigDescriptor.number(key, "").integral(true).decimals(0).range(0, 1_000_000_000), 0);
        number.setId("cost-" + key);
        number.changed.connect(value -> {
            int typed = (int) (double) value;
            if (entry.cost(id, level).value() == typed)
                return;
            entry.own.put(key, typed);
            edited.run();
        });
        Button reset = new Button("Reset");
        reset.setId("reset-" + key);
        reset.onPressed.connect(() -> {
            entry.own.remove(key);
            edited.run();
        });
        UIText origin = new UIText("");
        origin.addClass("hint");
        UIElement cell = new UIElement();
        cell.addClass("cost-cell");
        cell.append(number, reset, origin);
        cells.add(() -> {
            SampleData.Cost cost = entry.cost(id, level);
            boolean own = cost.from() == entry && cost.level() == level;
            if (!number.isEditing())
                number.setValue((double) cost.value());
            Inspector.mark(cell, "own-value", own);
            Inspector.mark(number, "dimmed", !own);
            reset.setDisplayed(own);
            origin.setDisplayed(!own);
            origin.setText(cost.from() == null ? "not set" : cost.level() < level ? "as lv " + cost.level()
                : "from parent");
        });
        return cell;
    }

    private static UIElement line() {
        UIElement line = new UIElement();
        line.addClass("cost-line");
        return line;
    }

    private static UIText text(String text, String style) {
        UIText label = new UIText(text);
        label.addClass(style);
        return label;
    }
}
