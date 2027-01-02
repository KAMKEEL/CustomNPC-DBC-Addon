package kamkeel.npcdbc.fixtures.editor;

import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgui.core.collection.tree.FilteredTreeSource;
import com.crystalgui.core.collection.tree.TreeDataSource;
import com.crystalgui.core.collection.tree.TreeRow;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.ui.service.Input;
import com.crystalgui.widget.collection.tree.TreeClipboard;
import com.crystalgui.widget.collection.tree.TreeEditModel;
import com.crystalgui.widget.collection.tree.TreeEditing;
import com.crystalgui.widget.collection.tree.TreeRenderer;
import com.crystalgui.widget.collection.tree.TreeView;
import com.crystalgui.core.command.Commands;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.overlay.ContextMenu;
import com.crystalgui.widget.overlay.InputDialog;
import com.crystalgui.widget.text.UIText;
import kamkeel.npcdbc.fixtures.editor.SampleData.Entry;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * One kind's records as a tree by parent: drag onto a record to change its parent, between records to reorder, and out
 * of the tree onto a slot. A click without a drag opens the record.
 */
final class RecordTree extends TreeView<Entry> implements TreeEditModel<Entry> {
    private static final float CLICK_PIXELS = 6;

    private final Map<UIElement, Row> rows = new WeakHashMap<>();
    private final TreeEditing<Entry> editing;
    private final Consumer<Entry> opened;
    private final Consumer<String> told;
    private final Entry top;
    private final FilteredTreeSource<Entry> filtered;
    private final Predicate<Entry> unsaved;
    /** Asks for a record under the first, and hands on the one made, if any. */
    private final BiConsumer<Entry, Consumer<Entry>> create;
    /** What the search box looks for; null while it is empty. */
    private Predicate<Entry> searched;
    private final TreeClipboard<Entry> clipboard = new TreeClipboard<>();

    private record Row(UIText twisty, UIText label, TextField field, Entry[] item) {
    }

    RecordTree(Entry top, Consumer<Entry> opened, Consumer<String> told, Predicate<Entry> unsaved,
               BiConsumer<Entry, Consumer<Entry>> create) {
        super(new FilteredTreeSource<>(source(top)));
        this.top = top;
        filtered = (FilteredTreeSource<Entry>) getSource();
        this.unsaved = unsaved;
        this.create = create;
        this.opened = opened;
        this.told = told;
        editing = new TreeEditing<>(this, element -> rows.containsKey(element) ? rows.get(element).item()[0] : null,
            this::refresh, clipboard);
        editing.setModel(this);
        setItemHeight(30);
        setRenderer(new TreeRenderer<Entry>() {
            @Override
            public UIElement createTemplate() {
                return template();
            }

            @Override
            public void bind(Entry entry, TreeRow<Entry> row, int index, UIElement template) {
                Row parts = rows.get(template);
                parts.item()[0] = entry;
                parts.twisty().setText(!row.expandable() ? "" : row.expanded() ? "-" : "+");
                name(template, parts, entry);
                editing.bindRow(template, parts.label(), parts.field(), entry);
            }
        });
        expandSubtrees(List.of(top));
        onRowActivated.connect(index -> {
            TreeRow<Entry> row = index == null ? null : rowAt(index);
            if (row != null && !row.item().isTop())
                opened.accept(row.item());
        });
        suppressDefaultContextMenu();
        ContextMenu.attach(this, Commands.process(), this::menu);
    }

    /** What a right-click offers on the record under it, or beside the records. */
    private ContextMenu menu(UIElement pressed) {
        Row row = null;
        for (UIElement at = pressed; at != null && row == null; at = at.parentElement())
            row = rows.get(at);
        Entry clicked = row == null ? top : row.item()[0];
        String noun = top.kind.noun;
        return ContextMenu.builder().rows(menu -> {
            if (!clicked.isTop())
                menu.addItem("New " + noun + " under " + clicked.label()).onPressed.connect(() -> add(clicked));
            menu.addItem("New " + noun).onPressed.connect(() -> add(top));
            if (!clicked.isTop())
                menu.addItem("Delete " + clicked.label() + "...").onPressed.connect(() -> delete(List.of(clicked)));
        });
    }

    private void add(Entry parent) {
        create.accept(parent, made -> {
            told.accept("Made " + made.label() + (parent.isTop() ? "" : " under " + parent.label()));
            setExpanded(parent, true);
            refresh();
            opened.accept(made);
        });
    }

    /** Shows only the matching records and their parents; null shows all. */
    void search(Predicate<Entry> match) {
        if (match == null && searched == null)
            return;
        searched = match;
        filtered.setFilter(match);
        // What was folded stays so unless a match may be inside.
        if (match != null)
            expandSubtrees(filtered.roots());
        refresh();
        mark();
    }

    /** Stars the unsaved records among the rows on screen, without rebuilding them. */
    void mark() {
        for (UIElement element : realisedRows().values()) {
            Row row = rows.get(element);
            if (row != null && row.item()[0] != null)
                name(element, row, row.item()[0]);
        }
    }

    private void name(UIElement element, Row row, Entry entry) {
        // The top stands for the order of the records right under it.
        boolean changed = unsaved.test(entry);
        row.label().setText(changed ? entry.label() + " *" : entry.label());
        Inspector.mark(element, "unsaved", changed);
        // A parent that is only there to show where a match is.
        Inspector.mark(element, "context", searched != null && !searched.test(entry));
    }

    private UIElement template() {
        UIElement row = new UIElement();
        row.addClass("record-row");
        UIText twisty = new UIText("");
        twisty.addClass("record-twisty");
        UIText label = new UIText("");
        TextField field = new TextField();
        field.setMaxLength(40);
        Entry[] item = new Entry[1];
        rows.put(row, new Row(twisty, label, field, item));
        twisty.events.getGroup(MouseEvent.Down.class).attachListener((element, event) -> {
            event.stopPropagation();
            requestToggleAt(indexOfRowElement(row));
        }, false, false);
        row.append(twisty);
        row.append(label);
        editing.installRow(row, null, label, field);
        row.append(field);
        float[] pressed = new float[2];
        row.events.getGroup(MouseEvent.Down.class).attachListener((element, event) -> {
            pressed[0] = event.getPosition().x();
            pressed[1] = event.getPosition().y();
        }, false, true);
        // Opening on the press would swap the inspector away from the slot a drag is meant for.
        row.events.getGroup(MouseEvent.Up.class).attachListener((element, event) -> {
            float x = event.getPosition().x() - pressed[0], y = event.getPosition().y() - pressed[1];
            if (event.getButtonId() == CgMouseCodes.LEFT_BUTTON && item[0] != null && !item[0].isTop()
                && x * x + y * y < CLICK_PIXELS * CLICK_PIXELS)
                opened.accept(item[0]);
        }, false, true);
        return row;
    }

    /** The records under the top were replaced. */
    void reload() {
        clipboard.clear();
        expandSubtrees(getSource().roots());
        refresh();
    }

    /** The row now showing this record, for the trial's own test. */
    UIElement rowOf(String name) {
        for (UIElement element : realisedRows().values()) {
            Row row = rows.get(element);
            if (row != null && row.item()[0] != null && row.item()[0].name.equals(name))
                return element;
        }
        throw new IllegalStateException("No row for " + name);
    }

    private static TreeDataSource<Entry> source(Entry top) {
        return new TreeDataSource<Entry>() {
            @Override
            public List<Entry> roots() {
                return List.of(top);
            }

            @Override
            public List<Entry> children(Entry parent) {
                return parent.children;
            }

            @Override
            public boolean hasChildren(Entry entry) {
                return !entry.children.isEmpty();
            }
        };
    }

    @Override
    public boolean isOrdered() {
        return true;
    }

    @Override
    public Entry parentOf(Entry entry) {
        return entry.parent;
    }

    @Override
    public int indexOf(Entry entry) {
        return entry.parent == null ? -1 : entry.parent.children.indexOf(entry);
    }

    @Override
    public boolean isContainer(Entry entry) {
        return true;
    }

    @Override
    public boolean canEdit(Entry entry) {
        return !entry.isTop();
    }

    @Override
    public String nameOf(Entry entry) {
        return entry.label();
    }

    @Override
    public Object transfer(List<Entry> items) {
        return items.size() == 1 ? items.get(0) : null;
    }

    @Override
    public void move(List<Entry> items, Target<Entry> to) {
        Entry parent = to.parent();
        int index = to.index() < 0 ? parent.children.size() : to.index();
        for (Entry item : items) {
            Entry old = item.parent;
            if (old == parent && old.children.indexOf(item) < index)
                index--;
            old.children.remove(item);
            parent.children.add(index++, item);
            item.parent = parent;
            if (old == parent)
                told.accept("Moved " + item.label() + " within " + parent.label());
            else if (parent.isTop())
                told.accept(item.label() + " has no parent now: it keeps only its own values");
            else
                told.accept(item.label() + " is now under " + parent.label() + ": what it doesn't set follows that");
        }
        changed(parent);
    }

    @Override
    public void copy(List<Entry> items, Target<Entry> to) {
        int index = to.index() < 0 ? to.parent().children.size() : to.index();
        for (Entry item : items) {
            String name = item.label() + " copy";
            Entry copy = new Entry(item.kind, name, SampleData.freeKey(top, name), to.parent());
            copy.own.putAll(item.own);
            if (copy.own.containsKey("menuName"))
                copy.own.put("menuName", copy.name);
            item.overrides.forEach(look ->
                copy.overrides.add(new SampleData.RaceOverride(look.races, look.own)));
            copy.tags.addAll(item.tags);
            to.parent().children.remove(copy);
            to.parent().children.add(index++, copy);
        }
        changed(to.parent());
    }

    @Override
    public void delete(List<Entry> items) {
        if (items.isEmpty())
            return;
        // Holding Shift is the confirmation.
        if (CgModifiers.hasShift(Input.modifiersNow())) {
            remove(items);
            return;
        }
        Entry first = items.get(0);
        String message = items.size() == 1 ? "Delete " + first.label() + "?" : "Delete " + items.size() + " records?";
        boolean parents = items.stream().anyMatch(item -> !item.children.isEmpty());
        InputDialog.confirm(this, "Delete", message, parents ? "Their children move up a level." : null, "Delete",
            () -> remove(items));
    }

    private void remove(List<Entry> items) {
        for (Entry item : items) {
            for (Entry child : item.children) {
                child.parent = item.parent;
                item.parent.children.add(child);
            }
            item.children.clear();
            item.parent.children.remove(item);
        }
        // A paste would bring a deleted record back.
        clipboard.clear();
        changed(top);
    }

    @Override
    public void rename(Entry entry, String name) {
        entry.rename(name);
        changed(entry.parent);
    }

    private void changed(Entry parent) {
        setExpanded(parent, true);
        refresh();
        opened.accept(null);
    }
}
