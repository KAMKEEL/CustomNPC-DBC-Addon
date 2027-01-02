package kamkeel.npcdbc.core.record;

import kamkeel.npcdbc.core.key.ContentKind;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One row of an editor: the fields it changes, what it is called and where it goes, and what may be saved there.
 * Types and defaults are the fields'. Limits are what 1.2.1's editors allowed, within what reading keeps; records
 * converted from 1.2.1 can hold values outside them.
 *
 * @param category the old editor's, "" for a value no editor shows
 * @param group    unfolds inside the category, "" for none
 * @param options  of a {@code SELECT} what can be picked, of {@code NAMES} the names
 * @param slot     the kind a {@code SLOT} takes, null otherwise
 * @param entry    the rows of one entry of a {@code LIST}
 */
public record FieldDef(String label, String category, String group, Control control, List<Field<?>> fields,
                       double min, double max, List<Option> options, ContentKind slot, List<FieldDef> entry) {
    public enum Control {
        NUMBER, INTEGER, FLAG, TEXT,
        /** RGB, or -1 for none where that is the default. */
        COLOR,
        SELECT,
        /** A link or an embedded record. */
        SLOT,
        /** Race names separated by commas, picked from a list. */
        RACES,
        /** Names from {@code options} separated by commas. */
        NAMES,
        /** A cost for each level: one field per value, each named {@code name.level}. */
        COSTS,
        LIST,
        /** No editor shows it; it is only checked. */
        HIDDEN
    }

    /** @param values what picking it sets, by field name */
    public record Option(String label, Map<String, Value> values) {
    }

    private static FieldDef of(String label, Control control, Field<?>... fields) {
        return new FieldDef(label, "", "", control, Collections.unmodifiableList(Arrays.asList(fields)),
            -Float.MAX_VALUE, Float.MAX_VALUE, Collections.<Option>emptyList(), null, Collections.<FieldDef>emptyList());
    }

    public static FieldDef number(String label, Field<Float> field, double min, double max) {
        return of(label, Control.NUMBER, field).range(min, max);
    }

    /** A number without limits of its own. */
    public static FieldDef number(String label, Field<Float> field) {
        return of(label, Control.NUMBER, field);
    }

    public static FieldDef integer(String label, Field<Integer> field, double min, double max) {
        return of(label, Control.INTEGER, field).range(min, max);
    }

    public static FieldDef flag(String label, Field<Boolean> field) {
        return of(label, Control.FLAG, field);
    }

    /** {@code max} is the longest text, in characters. */
    public static FieldDef text(String label, Field<String> field, int max) {
        return of(label, Control.TEXT, field).range(0, max);
    }

    public static FieldDef text(String label, Field<String> field) {
        return of(label, Control.TEXT, field);
    }

    public static FieldDef color(String label, Field<Integer> field) {
        return of(label, Control.COLOR, field);
    }

    public static FieldDef slot(String label, ContentKind kind, Field<?> field) {
        FieldDef def = of(label, Control.SLOT, field);
        return new FieldDef(label, "", "", Control.SLOT, def.fields, def.min, def.max, def.options, kind, def.entry);
    }

    public static FieldDef races(String label, Field<String> field) {
        return of(label, Control.RACES, field);
    }

    public static FieldDef names(String label, Field<String> field, List<String> names) {
        List<Option> options = new ArrayList<>();
        for (String name : names)
            options.add(new Option(name, Collections.<String, Value>emptyMap()));
        return of(label, Control.NAMES, field).options(options);
    }

    /** One text field picked from a list, given as label, value, label, value and so on. */
    public static FieldDef select(String label, Field<?> field, String... labelledValues) {
        List<Option> options = new ArrayList<>();
        for (int i = 0; i < labelledValues.length; i += 2)
            options.add(option(labelledValues[i], field, Value.constant(labelledValues[i + 1])));
        return of(label, Control.SELECT, field).options(options);
    }

    /** One list over several fields; each option says what it sets. */
    public static FieldDef select(String label, List<Option> options, Field<?>... fields) {
        return of(label, Control.SELECT, fields).options(options);
    }

    public static Option option(String label, Field<?> field, Value value) {
        return new Option(label, Collections.singletonMap(field.name(), value));
    }

    /** An option that sets two fields. */
    public static Option option(String label, Field<?> field, Value value, Field<?> second, Value secondValue) {
        Map<String, Value> values = new LinkedHashMap<>();
        values.put(field.name(), value);
        values.put(second.name(), secondValue);
        return new Option(label, Collections.unmodifiableMap(values));
    }

    public static FieldDef costs(String label, double max, Field<?>... fields) {
        return of(label, Control.COSTS, fields).range(0, max);
    }

    public static FieldDef list(String label, Field<?> field, FieldDef... entry) {
        FieldDef def = of(label, Control.LIST, field);
        return new FieldDef(label, "", "", Control.LIST, def.fields, def.min, def.max, def.options, null,
            Collections.unmodifiableList(Arrays.asList(entry)));
    }

    public static FieldDef hidden(Field<?> field) {
        return of("", Control.HIDDEN, field);
    }

    /** This row, checked but not shown. */
    public FieldDef hide() {
        return new FieldDef("", "", "", control == Control.LIST ? control : Control.HIDDEN, fields, min, max, options,
            slot, entry);
    }

    public FieldDef range(double min, double max) {
        return new FieldDef(label, category, group, control, fields, min, max, options, slot, entry);
    }

    private FieldDef options(List<Option> options) {
        return new FieldDef(label, category, group, control, fields, min, max, Collections.unmodifiableList(options),
            slot, entry);
    }

    public FieldDef in(String category, String group) {
        return new FieldDef(label, category, group, control, fields, min, max, options, slot, entry);
    }

    /** The first field's name, which no other row of the record has. */
    public String id() {
        return fields.get(0).name();
    }

    /** Puts the rows under a category and group; hidden ones stay without. */
    public static void add(List<FieldDef> to, String category, String group, FieldDef... rows) {
        for (FieldDef row : rows)
            to.add(row.control == Control.HIDDEN || row.label.isEmpty() ? row : row.in(category, group));
    }
}
