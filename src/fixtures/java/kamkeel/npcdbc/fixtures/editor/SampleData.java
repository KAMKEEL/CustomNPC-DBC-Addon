package kamkeel.npcdbc.fixtures.editor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Made-up records with inheritance, kept in memory only. Not the real record model: it is here to try the editor.
 */
final class SampleData {
    enum Kind {
        FORM("Forms", "form"), AURA("Auras", "aura"), OUTLINE("Outlines", "outline"), OVERLAY("Overlays", "overlay"),
        SKILL("Skills", "skill");

        final String tab, noun;

        Kind(String tab, String noun) {
            this.tab = tab;
            this.noun = noun;
        }
    }

    enum Type { SELECT, COLOR, NUMBER, FLAG, TEXT, SLOT }

    /** A color of 0 leaves the player's own. */
    record FieldDef(String id, String label, String tab, Type type, Object fallback, float min, float max,
                    List<String> options, Kind slot) {
    }

    static final class Entry {
        String name;
        final Kind kind;
        Entry parent;
        final List<Entry> children = new ArrayList<>();
        final Map<String, Object> own = new LinkedHashMap<>();

        Entry(Kind kind, String name, Entry parent) {
            this.kind = kind;
            this.name = name;
            this.parent = parent;
            if (parent != null)
                parent.children.add(this);
        }

        /** The invisible top of a kind's tree, which is no record. */
        boolean isTop() {
            return parent == null;
        }

        /** The record that has this value, this one or a parent. Null where nothing sets it. */
        Entry source(FieldDef field) {
            for (Entry at = this; at != null; at = at.parent)
                if (at.own.containsKey(field.id()))
                    return at;
            return null;
        }

        Object value(FieldDef field) {
            Entry source = source(field);
            return source == null ? field.fallback() : source.own.get(field.id());
        }

        /** Setting what is already shown leaves an inherited value inherited. */
        void set(FieldDef field, Object value) {
            if (!Objects.equals(value(field), value))
                own.put(field.id(), value);
        }
    }

    private static final List<String> HAIR = List.of("base", "ssj", "ssj2", "ssj3", "ssj4", "raditz", "oozaru", "bald");

    private final Map<Kind, Entry> tops = new LinkedHashMap<>();
    private final Map<Kind, List<FieldDef>> fields = new LinkedHashMap<>();

    SampleData() {
        for (Kind kind : Kind.values())
            tops.put(kind, new Entry(kind, "All " + kind.tab.toLowerCase(), null));

        fields.put(Kind.FORM, List.of(
            select("hairType", "Hair", "Looks", "base", HAIR), color("hairColor", "Hair color", "Looks"),
            color("eyeColor", "Eye color", "Looks"), color("bodyColor", "Body color", "Looks"),
            color("furColor", "Fur color", "Looks"), number("size", "Size", "Looks", 1, 0.5f, 2),
            number("width", "Width", "Looks", 1, 0.5f, 2), flag("berserk", "Berserk eyes", "Looks"),
            slot("aura", "Aura", Kind.AURA), slot("outline", "Outline", Kind.OUTLINE),
            slot("overlay", "Overlay", Kind.OVERLAY), slot("next", "Next form", Kind.FORM),
            slot("previous", "Previous form", Kind.FORM),
            number("strength", "Strength x", "Stats", 1, 0, 20), number("dexterity", "Dexterity x", "Stats", 1, 0, 20),
            number("willpower", "Willpower x", "Stats", 1, 0, 20), number("kiDrain", "Ki drain", "Stats", 0, 0, 100),
            number("maxHeat", "Max heat", "Stats", 0, 0, 1000)));
        fields.put(Kind.AURA, List.of(color("color", "Color", "Looks"),
            select("shape", "Shape", "Looks", "base", List.of("base", "god", "blue", "rose")),
            number("speed", "Speed", "Looks", 20, 0, 100), flag("lightning", "Lightning", "Looks")));
        fields.put(Kind.OUTLINE, List.of(color("color", "Color", "Looks"), number("size", "Thickness", "Looks", 1, 0, 5),
            flag("pulse", "Pulsing", "Looks")));
        fields.put(Kind.OVERLAY, List.of(color("color", "Color", "Looks"), number("opacity", "Opacity", "Looks", 1, 0, 1),
            new FieldDef("texture", "Texture", "Looks", Type.TEXT, "", 0, 0, List.of(), null)));
        fields.put(Kind.SKILL, List.of(number("levels", "Levels", "Stats", 10, 1, 100),
            number("tpCost", "TP per level", "Stats", 100, 0, 100000), flag("hidden", "Hidden", "Stats")));

        restore();
    }

    /** Back to the records it started with, under the same tops. */
    void restore() {
        tops.values().forEach(top -> top.children.clear());

        Entry gold = add(Kind.AURA, "Golden aura", null, "color", 0xFFFFE066, "speed", 30.0);
        add(Kind.AURA, "Golden lightning", gold, "lightning", true);
        add(Kind.AURA, "God aura", null, "color", 0xFFFF4A5A, "shape", "god");
        Entry edge = add(Kind.OUTLINE, "Black edge", null, "color", 0xFF101010);
        add(Kind.OUTLINE, "White glow", edge, "color", 0xFFFFFFFF, "size", 2.5);
        add(Kind.OVERLAY, "Tiger stripes", null, "color", 0xFF202020);
        add(Kind.OVERLAY, "God marks", null, "color", 0xFFFF9090, "opacity", 0.6);
        add(Kind.SKILL, "Kamehameha", null, "levels", 5.0);
        add(Kind.SKILL, "Instant transmission", null, "tpCost", 5000.0);

        Entry ssj = add(Kind.FORM, "Super Saiyan", null, "hairType", "ssj", "hairColor", 0xFFFFE45C,
            "eyeColor", 0xFF30D5C8, "aura", gold, "strength", 2.0, "dexterity", 2.0, "willpower", 2.0, "kiDrain", 3.0);
        Entry ssj2 = add(Kind.FORM, "Super Saiyan 2", ssj, "hairType", "ssj2", "strength", 3.0, "kiDrain", 5.0);
        Entry ssj3 = add(Kind.FORM, "Super Saiyan 3", ssj, "hairType", "ssj3", "strength", 5.0);
        ssj.own.put("next", ssj2);
        ssj2.own.put("previous", ssj);
        ssj3.own.put("previous", ssj2);
        Entry god = add(Kind.FORM, "Super Saiyan God", null, "hairColor", 0xFFE8334A, "eyeColor", 0xFFE8334A,
            "strength", 6.0, "size", 1.0);
        add(Kind.FORM, "Super Saiyan Blue", god, "hairType", "ssj", "hairColor", 0xFF3AB6FF, "eyeColor", 0xFF3AB6FF);
        add(Kind.FORM, "Berserker", null, "hairType", "raditz", "bodyColor", 0xFF7FB35A, "size", 1.4, "width", 1.3,
            "berserk", true, "hairColor", 0xFF2E7D32);
    }

    /** Whether the record is still in its tree. */
    static boolean holds(Entry entry) {
        return entry.isTop() || entry.parent.children.contains(entry) && holds(entry.parent);
    }

    /** Drops every link to a deleted record, so that the slot inherits again. */
    void forgetDeleted() {
        tops.values().forEach(SampleData::forgetDeleted);
    }

    private static void forgetDeleted(Entry at) {
        at.own.values().removeIf(value -> value instanceof Entry linked && !holds(linked));
        at.children.forEach(SampleData::forgetDeleted);
    }

    Entry top(Kind kind) {
        return tops.get(kind);
    }

    List<FieldDef> fields(Kind kind) {
        return fields.get(kind);
    }

    FieldDef field(Kind kind, String id) {
        return fields.get(kind).stream().filter(field -> field.id().equals(id)).findFirst().orElseThrow();
    }

    /** Depth first, so null where no record has the name. */
    Entry find(Kind kind, String name) {
        return find(tops.get(kind), name);
    }

    private static Entry find(Entry at, String name) {
        if (at.name.equals(name))
            return at;
        for (Entry child : at.children) {
            Entry found = find(child, name);
            if (found != null)
                return found;
        }
        return null;
    }

    private Entry add(Kind kind, String name, Entry parent, Object... values) {
        Entry entry = new Entry(kind, name, parent == null ? tops.get(kind) : parent);
        for (int i = 0; i < values.length; i += 2)
            entry.own.put((String) values[i], values[i + 1]);
        return entry;
    }

    private static FieldDef select(String id, String label, String tab, String fallback, List<String> options) {
        return new FieldDef(id, label, tab, Type.SELECT, fallback, 0, 0, options, null);
    }

    private static FieldDef color(String id, String label, String tab) {
        return new FieldDef(id, label, tab, Type.COLOR, 0, 0, 0, List.of(), null);
    }

    private static FieldDef number(String id, String label, String tab, double fallback, float min, float max) {
        return new FieldDef(id, label, tab, Type.NUMBER, fallback, min, max, List.of(), null);
    }

    private static FieldDef flag(String id, String label, String tab) {
        return new FieldDef(id, label, tab, Type.FLAG, false, 0, 0, List.of(), null);
    }

    private static FieldDef slot(String id, String label, Kind kind) {
        return new FieldDef(id, label, "Links", Type.SLOT, null, 0, 0, List.of(), kind);
    }
}
