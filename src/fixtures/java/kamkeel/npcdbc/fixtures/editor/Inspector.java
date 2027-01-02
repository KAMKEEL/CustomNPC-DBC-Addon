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
import com.crystalgui.widget.config.ValueControl;
import com.crystalgui.widget.config.control.ColorControl;
import com.crystalgui.widget.config.control.MaskControl;
import com.crystalgui.widget.config.control.SliderControl;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.layout.Tab;
import com.crystalgui.widget.layout.TabView;
import com.crystalgui.widget.overlay.Popover;
import com.crystalgui.widget.text.UIText;
import kamkeel.npcdbc.fixtures.editor.SampleData.Entry;
import kamkeel.npcdbc.fixtures.editor.SampleData.FieldDef;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The open record's fields, a tab per category of the old editor, with groups that unfold inside one. An inherited value
 * is greyed and names its parent; an own one has reset.
 */
final class Inspector extends UIElement {
    private final SampleData data;
    private final Runnable edited;
    private final Popups popups;
    private final Map<SampleData.Kind, Page> pages = new EnumMap<>(SampleData.Kind.class);
    /** The section whose widgets are being built. */
    private Section making;
    /** Where a row being built puts its marks: an override's rows go with their blocks. */
    private List<Runnable> adding;
    private final UIText name = new UIText("");
    private final UIText parent = new UIText("");
    /** One line naming the tags, which drops down to change them. */
    private final Button tags = new Button("");
    private final Popover tagPanel = new Popover();
    private final UIElement tagList = new UIElement();
    private final TextField newTag = new TextField();
    private final Consumer<Races.Race> onRace;
    private final UIElement body = new UIElement();
    private final Set<String> unfolded = new HashSet<>();
    private static final int NARROW_SLIDER = 228;

    private String openTab;
    /** The override whose rows are being built; null for the general look. */
    private SampleData.RaceOverride building;
    /** The overrides that are unfolded. */
    private final Set<SampleData.RaceOverride> openOverrides = new HashSet<>();
    /** The races the Display tab was built to offer. */
    private List<Races.Race> offered;
    Entry entry;

    Inspector(SampleData data, Popups popups, Runnable edited, Consumer<Races.Race> onRace) {
        this.onRace = onRace;
        this.popups = popups;
        this.data = data;
        this.edited = edited;
        addClass("inspector");
        addClass("panel");
        name.addClass("heading");
        parent.addClass("hint");
        tags.addClass("tags");
        tags.setId("tags");
        tags.onPressed.connect(() -> {
            if (tagPanel.isOpen())
                tagPanel.hide();
            else
                tagPanel.showFor(tags, tags);
        });
        tagPanel.addClass("tag-panel");
        tagList.addClass("tag-list");
        newTag.setId("add-tag");
        newTag.setMaxLength(30);
        newTag.setPlaceholder("Add tag, Enter");
        newTag.setPlaceholderShownUnfocused(true);
        newTag.onSubmit.connect(value -> {
            String tag = value.trim();
            if (entry == null || tag.isEmpty() || entry.allTags().contains(tag))
                return;
            entry.tags.add(tag);
            newTag.setText("");
            showTags();
            edited.run();
        });
        tagPanel.append(tagList, newTag);
        body.addClass("inspector-body");
        append(name, parent, tags, tagPanel, body);
    }

    /** The widgets for one kind of record, built once and bound to each record of that kind as it is opened. */
    private static final class Page {
        final UIElement root;
        /** By category; in tabs when there is more than one. */
        final Map<String, Section> sections = new LinkedHashMap<>();
        final Map<String, Tab> tabs = new LinkedHashMap<>();

        Page(UIElement root) {
            this.root = root;
        }
    }

    /** A tab's fields, whose panel is built the first time the tab is shown. */
    private static final class Section {
        final String category;
        final List<FieldDef> fields;
        final UIElement holder;
        final List<Runnable> binds = new ArrayList<>(), marks = new ArrayList<>(), overrideMarks = new ArrayList<>();
        ConfiguratorPanel panel;
        /** Builds the race overrides of the record shown, which differ in number from record to record. */
        Runnable overrides;
        /** The record its widgets are bound to; null when they have to be bound again. */
        Entry shown;

        Section(String category, List<FieldDef> fields, UIElement holder) {
            this.category = category;
            this.fields = fields;
            this.holder = holder;
        }
    }

    void open(Entry opened) {
        if (opened != entry) {
            leaveFields();
            popups.close();
            tagPanel.hide();
            newTag.setText("");
        }
        entry = opened;
        name.setText(entry.label());
        tags.setDisplayed(true);
        parent.setText((entry.parent.isTop() ? "No parent" : "Child of " + entry.parent.label())
            + (entry.number == 0 ? "" : ", ID " + entry.number) + ", " + entry.key);
        showTags();

        String wanted = openTab;
        Page page = pages.computeIfAbsent(entry.kind, this::page);
        // Values may have changed under the same record, so what is bound is no longer trusted.
        pages.values().forEach(each -> each.sections.values().forEach(section -> section.shown = null));
        if (!body.children().contains(page.root)) {
            body.removeAll();
            body.append(page.root);
        }
        if (page.tabs.isEmpty()) {
            fill(page.sections.values().iterator().next());
            return;
        }
        TabView tabs = (TabView) page.root;
        Tab tab = page.tabs.get(wanted);
        if (tab == null)
            tab = tabs.getSelectedTab();
        else
            tabs.selectTab(tab);
        fill(page.sections.get(tab.getText()));
    }

    /** A box being typed in writes to its record when it loses the focus, so it does before the record changes. */
    private void leaveFields() {
        if (document() == null)
            return;
        for (UIElement at = document().focus().focused(); at != null; at = at.parentElement())
            if (at == this) {
                document().focus().clear();
                return;
            }
    }

    private Page page(SampleData.Kind kind) {
        Map<String, List<FieldDef>> categories = new LinkedHashMap<>();
        for (FieldDef field : data.fields(kind))
            categories.computeIfAbsent(field.tab(), tab -> new ArrayList<>()).add(field);
        if (categories.size() == 1) {
            Page page = new Page(new UIElement());
            page.root.addClass("inspector-body");
            page.sections.put("", new Section("", categories.values().iterator().next(), page.root));
            return page;
        }
        TabView tabs = new TabView();
        tabs.setTabOverflow(TabView.TabOverflow.WRAP);
        tabs.addClass("inspector-tabs");
        Page page = new Page(tabs);
        categories.forEach((category, fields) -> {
            Tab tab = tabs.addTab(category);
            tab.setId("tab-" + category);
            page.tabs.put(category, tab);
            page.sections.put(category, new Section(category, fields, tab.content()));
        });
        tabs.onTabSelected.connect(tab -> {
            if (tab == null || entry == null || entry.kind != kind)
                return;
            openTab = tab.getText();
            Section section = page.sections.get(openTab);
            // The form's races are chosen in another tab.
            if (section.shown == entry && section.overrides != null && !offered.equals(races()))
                section.overrides.run();
            fill(section);
        });
        return page;
    }

    private void fill(Section section) {
        if (section.shown == entry)
            return;
        section.shown = entry;
        if (section.panel == null) {
            section.panel = panel(section);
            section.holder.append(section.panel);
        } else {
            section.binds.forEach(Runnable::run);
        }
        if (section.overrides != null)
            section.overrides.run();
        refreshMarks();
    }

    private ConfiguratorPanel panel(Section section) {
        making = section;
        adding = section.marks;
        ConfiguratorPanel panel = new ConfiguratorPanel();
        panel.addClass("fields");
        Map<String, ConfiguratorGroup> groups = new HashMap<>();
        for (FieldDef field : section.fields)
            add(panel, field.group().isEmpty() ? panel
                : groups.computeIfAbsent(field.group(), title -> group(panel, panel, title)).content(), field);
        if (entry.kind == SampleData.Kind.FORM && section.category.equals(SampleData.DISPLAY)) {
            UIElement overrides = new UIElement();
            overrides.addClass("overrides");
            panel.append(overrides);
            section.overrides = () -> {
                overrides.removeAll();
                overrides(section, overrides);
                refreshMarks();
            };
        }
        return panel;
    }

    private void add(ConfiguratorPanel panel, UIElement parent, FieldDef field) {
        if (field.type() == SampleData.Type.SLOT)
            parent.append(slot(field));
        else if (field.type() == SampleData.Type.COSTS)
            parent.append(costs());
        else if (field.type() == SampleData.Type.MASK)
            races(panel, parent, field);
        else
            row(panel, parent, field);
    }

    private List<Races.Race> races() {
        return Races.ALL.stream().filter(each -> data.isFor(entry, each)).toList();
    }

    /**
     * Blocks with the Display rows again, each for the races it names, as children of the general ones. Opening one
     * previews its first race.
     */
    private void overrides(Section tab, UIElement section) {
        Entry shown = entry;
        offered = races();
        tab.overrideMarks.clear();
        UIText heading = new UIText("Race overrides");
        heading.addClass("section-heading");
        section.append(heading);
        inheritedOverrides(shown).forEach(line -> {
            UIText inherited = new UIText(line);
            inherited.addClass("hint");
            section.append(inherited);
        });
        making = tab;
        adding = tab.overrideMarks;
        for (int i = 0; i < shown.overrides.size(); i++)
            override(tab, section, shown, shown.overrides.get(i), "block" + (i + 1));
        Button add = new Button("Add override");
        add.setId("add-override");
        add.onPressed.connect(() -> {
            var block = new SampleData.RaceOverride(Set.of(), Map.of());
            shown.overrides.add(block);
            openOverrides.add(block);
            tab.overrides.run();
            edited.run();
        });
        section.append(add);
    }

    private static List<String> inheritedOverrides(Entry shown) {
        var lines = new ArrayList<String>();
        for (Entry at = shown.parent; at != null; at = at.parent)
            for (SampleData.RaceOverride block : at.overrides)
                if (!block.races.isEmpty())
                    lines.add(names(block) + ": overridden by " + at.label());
        return lines;
    }

    private static String names(SampleData.RaceOverride block) {
        return block.races.isEmpty() ? "No races yet" : String.join(", ", labels(block.races));
    }

    private void override(Section tab, UIElement section, Entry shown, SampleData.RaceOverride block, String id) {
        ConfiguratorPanel panel = tab.panel;
        ConfiguratorGroup group = new ConfiguratorGroup(names(block), !openOverrides.contains(block));
        group.setId("override-" + id);
        group.collapsedChanged.connect(collapsed -> {
            if (collapsed)
                openOverrides.remove(block);
            else
                openOverrides.add(block);
            if (!collapsed)
                preview(block);
            else if (previews(block))
                onRace.accept(null);
        });
        section.append(group);

        // One the form no longer has stays listed, so that it can be unticked.
        List<String> listed = Races.ALL.stream()
            .filter(race -> offered.contains(race) || block.races.contains(race.id()))
            .map(Races.Race::label).toList();
        Configurator races = panel.propTo(group.content(),
            ConfigDescriptor.mask("races-" + id, "Races", listed).emptyText("None"),
            Property.derived(() -> labels(block.races), value -> {
                var chosen = Races.ALL.stream().filter(race -> value.contains(race.label())).map(Races.Race::id)
                    .toList();
                if (chosen.equals(List.copyOf(block.races)))
                    return;
                boolean previewed = previews(block);
                block.races.clear();
                block.races.addAll(chosen);
                if (openOverrides.contains(block))
                    preview(block);
                else if (previewed && !previews(block))
                    onRace.accept(null);
                changed();
            }));
        races.setId("field-races-" + id);
        popups.dress(races);
        named(races, () -> block.races);
        // A race is in one block at most. Blocks are kept in step in place: building them anew would take away
        // whatever is being clicked as a list closes.
        UIText title = group.head().children().stream().filter(UIText.class::isInstance).map(UIText.class::cast)
            .findFirst().orElseThrow();
        adding.add(() -> {
            title.setText(names(block));
            for (UIElement child : listOf(races).panel().children())
                if (child instanceof Checkbox box)
                    box.setEnabled(box.isChecked() || Races.ALL.stream()
                        .anyMatch(race -> race.label().equals(box.getLabel()) && offered.contains(race)
                            && shown.override(race.id()) == null));
        });

        building = block;
        for (FieldDef field : tab.fields)
            add(panel, group.content(), field);
        building = null;

        Button remove = new Button("Remove this override");
        remove.setId("race-remove-" + id);
        remove.onPressed.connect(() -> {
            if (previews(block))
                onRace.accept(null);
            openOverrides.remove(block);
            shown.overrides.remove(block);
            tab.overrides.run();
            edited.run();
        });
        group.content().append(remove);
    }

    private static MaskControl listOf(UIElement element) {
        if (element instanceof MaskControl mask)
            return mask;
        return element.children().stream().map(Inspector::listOf).filter(Objects::nonNull).findFirst().orElse(null);
    }

    private boolean previews(SampleData.RaceOverride block) {
        Races.Race chosen = DraftPreview.base.race();
        return chosen != null && block.races.contains(chosen.id());
    }

    /** An open block shows one of its races, or the general look where the form has none of them. */
    private void preview(SampleData.RaceOverride block) {
        if (!previews(block) || !offered.contains(DraftPreview.base.race()))
            onRace.accept(offered.stream().filter(race -> block.races.contains(race.id())).findFirst().orElse(null));
    }

    /** What sets the ids of an override's rows apart from the general ones. */
    private String suffix() {
        return building == null ? "" : "-block" + (entry.overrides.indexOf(building) + 1);
    }

    private void showTags() {
        Entry shown = entry;
        var all = shown.allTags();
        tags.setText(all.isEmpty() ? "No tags  +" : "Tags: " + String.join(", ", all));
        tagList.removeAll();
        for (String tag : all) {
            if (!shown.tags.contains(tag)) {
                UIText inherited = new UIText(tag + " (inherited)");
                inherited.addClass("hint");
                tagList.append(inherited);
                continue;
            }
            Button remove = new Button(tag + "  x");
            remove.setId("tag-" + tag);
            remove.onPressed.connect(() -> {
                shown.tags.remove(tag);
                showTags();
                edited.run();
            });
            tagList.append(remove);
        }
    }

    private ConfiguratorGroup group(ConfiguratorPanel panel, UIElement parent, String title) {
        ConfiguratorGroup group = new ConfiguratorGroup(title, !unfolded.contains(title));
        group.setId("group-" + title.replace(' ', '-'));
        group.collapsedChanged.connect(collapsed -> {
            if (collapsed)
                unfolded.remove(title);
            else
                unfolded.add(title);
        });
        parent.append(group);
        return group;
    }

    void clear() {
        leaveFields();
        popups.close();
        entry = null;
        body.removeAll();
        tagPanel.hide();
        tags.setDisplayed(false);
        name.setText("Nothing open");
        parent.setText("");
    }

    void title(boolean unsaved) {
        name.setText(unsaved ? entry.label() + " *" : entry.label());
        mark(name, "unsaved", unsaved);
    }

    void refreshMarks() {
        if (entry == null)
            return;
        for (Section section : pages.get(entry.kind).sections.values())
            if (section.shown == entry) {
                section.marks.forEach(Runnable::run);
                section.overrideMarks.forEach(Runnable::run);
            }
    }

    /**
     * Where a slider has no room for a track, only its number box shows. Not by a container query: Crystal keeps every
     * element one asked about until it is laid out with another size, so the rows of closed records were never freed.
     */
    private static void dropNarrowSliders(UIElement element) {
        if (element instanceof SliderControl slider)
            slider.whileConnected(() -> slider.document().scheduler().afterLayout(slider, delta -> {
                if (slider.box() == null)
                    return;
                if (slider.box().width() > NARROW_SLIDER)
                    slider.removeClass("narrow");
                else
                    slider.addClass("narrow");
            })::disconnect);
        element.children().forEach(Inspector::dropNarrowSliders);
    }

    private void row(ConfiguratorPanel panel, UIElement parent, FieldDef field) {
        SampleData.RaceOverride look = building;
        Configurator row = switch (field.type()) {
            case NUMBER -> bound(panel, parent, number(field), () -> property(entry, field, look, Double.class));
            case INTEGER -> bound(panel, parent, number(field), () -> whole(entry, field, look));
            case COLOR -> bound(panel, parent, ConfigDescriptor.color(field.id(), field.label()),
                () -> color(entry, field, look));
            case FLAG -> bound(panel, parent, ConfigDescriptor.bool(field.id(), field.label()),
                () -> property(entry, field, look, Boolean.class));
            case SELECT -> bound(panel, parent,
                ConfigDescriptor.select(field.id(), field.label(), field.options()),
                () -> property(entry, field, look, String.class));
            case TEXT -> bound(panel, parent, ConfigDescriptor.text(field.id(), field.label()),
                () -> field.id().equals("menuName") ? menuName(entry, field)
                    : property(entry, field, look, String.class));
            case SLOT, COSTS, MASK -> throw new IllegalStateException("Not a row of one value");
        };
        row.setId("field-" + field.id() + suffix());
        // A name that the control beside a label cuts off gets the label's line to itself.
        if (field.type() == SampleData.Type.SELECT && field.options().stream().anyMatch(option -> option.length() > 14))
            row.addClass("long-choice");
        if (row.control() instanceof ColorControl color)
            color.zeroLabel("player's own");
        // A color whose fallback is 0 may be none; outlines and overlays always have one.
        boolean mayBeNone = look == null && field.type() == SampleData.Type.COLOR && (Integer) field.fallback() == 0;
        marks(row, field, mayBeNone ? none(field) : null);
        popups.dress(row);
        dropNarrowSliders(row);
        if (field.id().equals("menuName"))
            showOnBlur(row.control(), field);
    }

    /** A row bound to the open record, and bound again to the next one; an override's rows are built for theirs. */
    @SuppressWarnings("unchecked")
    private <T> Configurator bound(ConfiguratorPanel panel, UIElement parent, ConfigDescriptor descriptor,
                                   Supplier<Property<T>> value) {
        Configurator row = panel.propTo(parent, descriptor, value.get());
        if (building == null) {
            var control = (ValueControl<T>) row.control();
            making.binds.add(() -> control.bind(value.get()));
        }
        return row;
    }

    /** A list to tick races in, shown unless the form is for any. */
    private void races(ConfiguratorPanel panel, UIElement parent, FieldDef field) {
        Configurator row = bound(panel, parent,
            ConfigDescriptor.mask(field.id(), field.label(), field.options()).emptyText("No race"),
            () -> raceList(entry, field));
        row.setId("field-" + field.id());
        named(row, () -> (Set<?>) entry.value(field));
        marks(row, field, null);
        adding.add(() -> row.setDisplayed(!(Boolean) entry.value(data.field(entry.kind, SampleData.ANY_RACE))));
    }

    private Property<Set<String>> raceList(Entry shown, FieldDef field) {
        return Property.derived(() -> labels((Set<?>) shown.value(field)), value -> {
            shown.set(field, null, Races.ALL.stream().filter(each -> value.contains(each.label()))
                .map(Races.Race::id).collect(Collectors.toUnmodifiableSet()));
            changed();
        });
    }

    /** Crystal's list says "Everything" when all are ticked, which does not say which races those are. */
    private void named(UIElement row, Supplier<Set<?>> ids) {
        adding.add(() -> {
            Set<String> names = labels(ids.get());
            if (names.isEmpty())
                return;
            // Taken in now, or Crystal brings the value to the list later and writes its own text again.
            MaskControl mask = listOf(row);
            mask.property().refresh();
            mask.toggle().setText(String.join(", ", names));
        });
    }

    private static Set<String> labels(Set<?> ids) {
        return Races.ALL.stream().filter(each -> ids.contains(each.id())).map(Races.Race::label)
            .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** As the old editor: an empty menu name is not taken, and the one before it stays. */
    private Property<String> menuName(Entry shown, FieldDef field) {
        return Property.derived(() -> (String) shown.value(field), value -> {
            if (value.isBlank())
                return;
            shown.set(field, null, value);
            changed();
        });
    }

    private void showOnBlur(UIElement element, FieldDef field) {
        if (element instanceof TextField text)
            text.onBlur.attachListener((blurred, event) -> text.setText((String) entry.value(field)), false, true);
        element.children().forEach(child -> showOnBlur(child, field));
    }

    private static ConfigDescriptor number(FieldDef field) {
        var number = ConfigDescriptor.number(field.id(), field.label())
            .integral(field.type() == SampleData.Type.INTEGER)
            .decimals(field.type() == SampleData.Type.INTEGER ? 0 : 3);
        // A slider over thousands moves in steps nobody wants, so those are typed.
        return field.max() - field.min() <= 200 ? number.range(field.min(), field.max()) : number;
    }

    private <T> Property<T> property(Entry shown, FieldDef field, SampleData.RaceOverride look, Class<T> type) {
        return Property.derived(() -> type.cast(shown.shown(field, look).value()), value -> {
            shown.set(field, look, value);
            changed();
        });
    }

    private Property<Integer> color(Entry shown, FieldDef field, SampleData.RaceOverride look) {
        return Property.derived(() -> (Integer) shown.shown(field, look).value(), value -> {
            shown.set(field, look, Popups.opaque(value));
            changed();
        });
    }

    /** No color, so DBC's or the player's own shows. Reset takes the parent's instead. */
    private Button none(FieldDef field) {
        Button clear = new Button("x");
        clear.setId("clear-" + field.id());
        clear.onPressed.connect(() -> {
            entry.own.put(field.id(), 0);
            changed();
        });
        adding.add(() -> clear.setDisplayed((Integer) entry.value(field) != 0));
        return clear;
    }

    /** Crystal's integral rounds what is shown and dragged, but hands on a typed fraction as it is. */
    private Property<Double> whole(Entry shown, FieldDef field, SampleData.RaceOverride look) {
        return Property.derived(() -> (Double) shown.shown(field, look).value(), value -> {
            shown.set(field, look, (double) Math.round(value));
            changed();
        });
    }

    private UIElement costs() {
        CostTable table = new CostTable(data, entry, this::changed);
        making.binds.add(() -> table.show(entry));
        adding.add(table::refresh);
        return table;
    }

    /** For a race: takes the general value away, so that the race keeps its normal look there. */
    private Button removal(FieldDef field, SampleData.RaceOverride look) {
        Button remove = new Button("Remove");
        remove.setId("clear-" + field.id() + suffix());
        remove.onPressed.connect(() -> {
            entry.layer(look).put(field.id(), SampleData.REMOVED);
            changed();
        });
        adding.add(() -> {
            SampleData.Source source = entry.shown(field, look);
            remove.setDisplayed(!source.removed() && !Objects.equals(source.value(), field.fallback()));
        });
        return remove;
    }

    /** Reset beside an own value, and under an inherited one where it comes from. */
    private void marks(UIElement row, FieldDef field, Button clear) {
        SampleData.RaceOverride look = building;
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
        reset.setId("reset-" + field.id() + suffix());
        reset.onPressed.connect(() -> {
            entry.layer(look).remove(field.id());
            changed();
        });
        // Every row keeps room for both buttons, shown or not, so all controls end at the same place.
        UIElement clearing = new UIElement();
        clearing.addClass("clearing");
        if (look != null) {
            row.addClass("race-row");
            clear = removal(field, look);
        }
        if (clear != null)
            clearing.append(clear);
        line.append(clearing, reset);
        row.append(line);
        row.append(originLine);
        adding.add(() -> {
            SampleData.Source source = entry.shown(field, look);
            boolean own = source.from() == entry
                && (look == null ? source.race() == null : look.own.containsKey(field.id()));
            String raceName = Races.ALL.stream().filter(race -> race.id().equals(source.race()))
                .map(Races.Race::label).findFirst().orElse("");
            boolean inherited = !own && source.from() != null;
            mark(row, "own-value", own);
            mark(row, "inherited-value", inherited);
            mark(row, "removed-value", source.removed());
            originLine.setDisplayed(inherited || source.removed());
            String from = !inherited ? "" : source.from() == entry ? "General"
                : source.from().label() + (source.race() == null ? "" : ", " + raceName);
            String by = inherited ? " by " + source.from().label() : "";
            origin.setText(source.removed() ? "Removed for this race" + by : inherited ? "From " + from : "");
            reset.setDisplayed(own);
        });
    }

    private UIElement slot(FieldDef field) {
        SampleData.RaceOverride look = building;
        // Shaped like Crystal's own rows, so that its sheet lines this one up with them.
        UIElement row = new UIElement(Configurator.NAME);
        UIText label = new UIText(field.label());
        label.addClass(Configurator.LABEL_CLASS);
        UIElement slot = new UIElement();
        slot.addClass("slot");
        slot.setId("slot-" + field.id() + suffix());
        UIText held = new UIText("");
        held.setHitTest(false);
        slot.append(held);
        Button clear = new Button("x");
        clear.setId("clear-" + field.id() + suffix());
        clear.onPressed.connect(() -> {
            entry.layer(look).put(field.id(), null);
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
            if (dragged != null && dragged.kind == field.slot() && dragged != entry) {
                slot.addClass("accepting");
                event.preventDefault();
            }
        }, false, true);
        slot.events.getGroup(DragEvent.Leave.class).attachListener((element, event) -> slot.removeClass("accepting"),
            false, true);
        slot.events.getGroup(DragEvent.Drop.class).attachListener((element, event) -> {
            slot.removeClass("accepting");
            Entry dragged = TransferData.find(event.getPayload(), Entry.class);
            if (dragged == null || dragged.kind != field.slot() || dragged == entry)
                return;
            entry.layer(look).put(field.id(), dragged);
            changed();
        }, false, true);
        adding.add(() -> {
            Entry value = (Entry) entry.shown(field, look).value();
            held.setText(value == null ? "Drop " + article(field.slot().noun) : value.label());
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
