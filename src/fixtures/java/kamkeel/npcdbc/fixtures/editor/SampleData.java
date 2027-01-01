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

    enum Type { SELECT, COLOR, NUMBER, INTEGER, FLAG, TEXT, SLOT, COSTS }

    /**
     * A field under the category and name the old editor of its kind gives it. {@code group} unfolds inside the
     * category and is empty for none. A color of 0 is unset, and numbers of both kinds are doubles.
     */
    record FieldDef(String id, String label, String tab, String group, Type type, Object fallback, float min, float max,
                    List<String> options, Kind slot) {
    }

    /** A level's cost, the record that sets it and the level it is set at; no record where none does. */
    record Cost(int value, Entry from, int level) {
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
            // As in RecordForm, a form's menu name is its own and no child takes it.
            boolean ownOnly = kind == Kind.FORM && field.id().equals("menuName");
            for (Entry at = this; at != null; at = ownOnly ? null : at.parent)
                if (at.own.containsKey(field.id()))
                    return at;
            return null;
        }

        Object value(FieldDef field) {
            Entry source = source(field);
            return source == null ? field.fallback() : source.own.get(field.id());
        }

        /**
         * The cost of a level as the record reads it: a level's own or a parent's, and without either the closest lower
         * level's.
         */
        Cost cost(String id, int wanted) {
            Cost cost = new Cost(0, null, 0);
            for (int level = 1; level <= wanted; level++)
                for (Entry at = this; at != null; at = at.parent)
                    if (at.own.get(id + "." + level) instanceof Integer value) {
                        cost = new Cost(value, at, level);
                        break;
                    }
            return cost;
        }

        /** Setting what is already shown leaves an inherited value inherited. */
        void set(FieldDef field, Object value) {
            if (!Objects.equals(value(field), value))
                own.put(field.id(), value);
        }
    }

    private static final List<String> STATS = List.of("Melee", "Defense", "Body", "Stamina", "EnergyPower",
        "EnergyPool", "Speed", "RegenRateBody", "RegenRateStamina", "RegenRateEnergy", "FlySpeed");

    private final Map<Kind, Entry> tops = new LinkedHashMap<>();
    private final Map<Kind, List<FieldDef>> fields = new LinkedHashMap<>();

    SampleData() {
        for (Kind kind : Kind.values()) {
            tops.put(kind, new Entry(kind, "All " + kind.tab.toLowerCase(), null));
            fields.put(kind, new ArrayList<>());
        }
        formFields(new Fields(fields.get(Kind.FORM)));
        auraFields(new Fields(fields.get(Kind.AURA)).in("Aura", ""));
        outlineFields(new Fields(fields.get(Kind.OUTLINE)).in("Outline", ""));
        overlayFields(new Fields(fields.get(Kind.OVERLAY)).in("Overlay", ""));
        skillFields(new Fields(fields.get(Kind.SKILL)).in("Skill", ""));
        restore();
    }

    /** Back to the records it started with, under the same tops. */
    void restore() {
        tops.values().forEach(top -> top.children.clear());

        Entry edge = add(Kind.OUTLINE, "Black edge", null, "innerColor", 0xFF101010, "outerColor", 0xFF303030);
        Entry glow = add(Kind.OUTLINE, "White glow", edge, "innerColor", 0xFFFFFFFF, "outerColor", 0xFF66CCFF,
            "size", 2.0);
        Entry gold = add(Kind.AURA, "Golden aura", null, "color1", 0xFFFFE066, "speed", 30.0, "outline", glow);
        add(Kind.AURA, "Golden lightning", gold, "hasLightning", true);
        add(Kind.AURA, "God aura", null, "type3D", "SS God", "color1", 0xFFFF4A5A, "outline", edge,
            "outlineAlwaysOn", true);
        add(Kind.AURA, "Blue aura", null, "type3D", "SS Blue", "color1", 0xFF3AB6FF);
        Entry chest = add(Kind.OVERLAY, "Savior chest", null, "texture", "npcdbc:textures/sd/savior/saviorchest.png",
            "part", "Chest", "color", 0xFF30D5C8, "glow", true);
        add(Kind.OVERLAY, "Savior eyes", chest, "texture", "npcdbc:textures/sd/savior/savioreyes.png", "part", "Face",
            "color", 0xFFE8334A);
        Entry wave = add(Kind.SKILL, "Kamehameha", null, "description", "A ki wave fired from both hands.",
            "maxLevel", 5.0, "tpCost.1", 100, "tpCost.3", 500, "mindCost.1", 2);
        add(Kind.SKILL, "Super Kamehameha", wave, "tpCost.2", 900);
        add(Kind.SKILL, "Instant transmission", null, "description", "Move to a ki signature at once.",
            "tpCost.1", 5000);

        Entry ssj = add(Kind.FORM, "Super Saiyan", null, "hairType", "SSJ", "hairColor", 0xFFFFE45C,
            "eyeColor", 0xFF30D5C8, "aura", gold, "strength", 2.0, "dexterity", 2.0, "willpower", 2.0,
            "kiDrain.percent", 3.0);
        Entry ssj2 = add(Kind.FORM, "Super Saiyan 2", ssj, "hairType", "SSJ2", "strength", 3.0,
            "kiDrain.percent", 5.0);
        Entry ssj3 = add(Kind.FORM, "Super Saiyan 3", ssj, "hairType", "SSJ3", "strength", 5.0);
        ssj.own.put("childForm", ssj2);
        ssj2.own.put("parentForm", ssj);
        ssj3.own.put("parentForm", ssj2);
        Entry god = add(Kind.FORM, "Super Saiyan God", null, "hairColor", 0xFFE8334A, "eyeColor", 0xFFE8334A,
            "strength", 6.0);
        add(Kind.FORM, "Super Saiyan Blue", god, "hairType", "SSJ", "hairColor", 0xFF3AB6FF, "eyeColor", 0xFF3AB6FF);
        add(Kind.FORM, "Berserker", null, "hairType", "Raditz", "bodyColor", 0xFF7FB35A, "size", 1.4, "width", 1.3,
            "eyeMode", "Berserk", "hairColor", 0xFF2E7D32);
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
        if (fields.get(kind).stream().anyMatch(field -> field.id().equals("menuName")))
            entry.own.put("menuName", name);
        for (int i = 0; i < values.length; i += 2)
            entry.own.put((String) values[i], values[i + 1]);
        return entry;
    }

    private static void formFields(Fields f) {
        f.in("General", "");
        f.select("race", "Race", "All Races", "All Races", "Human", "All Saiyans", "Pure Saiyan", "Half-Saiyan",
            "Namekian", "Arcosian", "Majin");
        f.menuName();
        f.number("strength", "Strength", 1, -10000, 10000);
        f.number("dexterity", "Dexterity", 1, -10000, 10000);
        f.number("willpower", "Willpower", 1, -10000, 10000);
        f.flag("fromParentOnly", "Transform from parent only");
        f.slot("parentForm", "Parent Form", Kind.FORM);
        f.slot("childForm", "Child Form", Kind.FORM);
        f.text("ascendSound", "Ascend Sound");
        f.text("descendSound", "Descend Sound");

        f.in("Display", "");
        f.number("size", "Form Size", 1, 0.5f, 2);
        f.number("width", "Form Width", 1, 0.5f, 2);
        f.flag("customizable", "Player customization");
        f.slot("aura", "Aura", Kind.AURA);
        f.color("auraColor", "Aura color");
        f.color("kiBarColor", "Ki Bar");
        f.color("eyeColor", "Eye");
        f.select("eyeMode", "Eye mode", "Normal", "Normal", "Berserk", "Pupils");
        f.flag("eyebrows", "Eyebrows", true);
        f.color("bodyColor", "Body");
        f.color("bodyC1", "Body C1");
        f.color("bodyC2", "Body C2");
        f.color("bodyC3", "Body C3");
        f.color("furColor", "Fur");
        f.flag("hasFur", "Has fur");
        f.select("furType", "Type", "GT", "GT", "Daima", "Legend");
        f.color("hairColor", "Hair");
        f.select("hairType", "Hair Type", "Base", "Base", "SSJ", "SSJ2", "SSJ3", "SSJ4", "Oozaru", "Raditz");
        f.slot("overlay", "Overlays", Kind.OVERLAY);

        f.in("Mastery", "");
        f.number("maxLevel", "Max Level", 1, -10000, 10000);
        f.number("multiFlat", "Multi Flat", 1, -10000, 10000);
        f.number("multiMinMax", "Multi Min/Max", 1, -10000, 10000);
        f.number("multiPerLevel", "Multi Per Level", 1, -10000, 10000);
        f.number("instantLevel", "Instant Transform Lvl", 1, -10000, 10000);
        f.in("Mastery", "Health Requirement Settings");
        f.number("health.requirement", "Requirement", 100, 0, 100);
        f.curve("health");
        f.in("Mastery", "Ki Drain Settings");
        f.number("kiDrain.percent", "Drain Percent", 1, -100, 100);
        f.integer("kiDrain.timer", "Drain Timer", 100, 10, 200);
        f.curve("kiDrain");
        f.in("Mastery", "Power Point Settings");
        f.flag("powerPoint.enabled", "Enabled");
        f.number("powerPoint.bonus", "Power Point bonus", 1, 0, 10000);
        f.number("powerPoint.full", "Bonus at full points", 1, -1, 10000);
        f.integer("powerPoint.growth", "Growth", 0, 0, 10000);
        f.integer("powerPoint.cost", "Cost", 100, 0, 10000);
        f.curve("powerPoint");
        f.in("Mastery", "Absorption Settings");
        f.flag("absorption.enabled", "Enabled");
        f.number("absorption.bonus", "Absorption Bonus", 1, 0, 10000);
        f.in("Mastery", "Destroyer Settings");
        f.flag("destroyer.enabled", "Enabled");
        f.number("destroyer.damage", "Ki Damage Multi", 100, 0, 10000);
        f.curve("destroyer");
        f.in("Mastery", "Heat Settings");
        f.integer("heat.time", "Heat Time", 0, 0, 600);
        f.curve("heat");
        f.in("Mastery", "Pain Settings");
        f.integer("pain.time", "Pain Time", 0, 0, 600);
        f.curve("pain");
        f.integer("pain.threshold", "Pain Threshold", 25, 0, 100);
        f.in("Mastery", "Dodge Settings");
        f.number("dodge.chance", "Dodge Chance", 0, 0, 100);
        f.curve("dodge");
        f.in("Mastery", "Damage Negation Settings");
        f.number("negation.amount", "Damage Negation", 0, 0, 100);
        f.curve("negation");
        f.in("Mastery", "Movement Speed Settings");
        f.number("movement.speed", "Movement Speed", 1, 0, 100);
        f.curve("movement");
        f.in("Mastery", "Tail Settings");
        f.number("tail.cut", "Cut Tail on Disk Hit (%)", 100, 0, 100);
        f.curve("tail");
        for (String gain : List.of("Update", "Attack", "Damaged", "Fire Ki")) {
            String id = "gain." + gain.replace(" ", "");
            f.in("Mastery", gain + " Gain Settings");
            f.number(id, gain + " Gain", gain.equals("Update") ? 0.01 : 0.03, 0, 10000);
            f.number(id + ".flat", "Flat Mind", 1, 0, 10000);
            f.number(id + ".per", "Per Mind", 0.001, 0, 10000);
            f.number(id + ".max", "Max Mind", 5, 0, 10000);
            f.number(id + ".div", "Multi Div Plus", 100, 0, 10000);
        }

        f.in("Stackable", "");
        f.flag("vanillaStackable", "Vanilla Stackable");
        f.flag("kaiokenStackable", "Kaioken Stackable");
        f.flag("uiStackable", "UI Stackable");
        f.number("uiMultiplier", "UI Multiplier", 1, -10000, 10000);
        f.number("uiLevelRatio", "UI Level Ratio", 1, -10000, 10000);
        f.flag("godStackable", "GoD Stackable");
        f.number("godMultiplier", "GoD Multiplier", 1, -10000, 10000);
        f.flag("mysticStackable", "Mystic Stackable");
        f.number("mysticMultiplier", "Mystic Multiplier", 1, -10000, 10000);
        f.flag("customStackable", "Custom Stackable");
        f.slot("fusion", "Fusion", Kind.FORM);
        f.slot("legendary", "Legendary", Kind.FORM);
        f.slot("divine", "Divine", Kind.FORM);
        f.slot("majin", "Majin", Kind.FORM);

        for (String stat : STATS) {
            f.in("Advanced", stat);
            f.flag("adv." + stat, stat);
            f.integer("adv." + stat + ".bonus", "Bonus", 0, 0, 9999999);
            f.number("adv." + stat + ".multi", "Multi", 1, 0, 10000);
        }

        f.in("Attributes", "Attributes");
        for (String attribute : List.of("Damage", "Defense", "Resistance"))
            f.number("attribute." + attribute, attribute, 1, -10000, 10000);
        f.in("Attributes", "Magic Attributes");
        for (String attribute : List.of("Magic Damage", "Magic Boost", "Magic Defense", "Magic Resistance"))
            f.number("magic." + attribute, attribute, 1, -10000, 10000);
    }

    private static void auraFields(Fields f) {
        f.menuName();
        f.flag("overrideDBCAura", "Overrides DBC forms");
        f.flag("copyDBCSuperformColors", "Copy DBC Aura colors");
        f.slot("secondaryAura", "Secondary Aura", Kind.AURA);
        f.slot("outline", "Outline", Kind.OUTLINE);
        f.flag("outlineAlwaysOn", "Outline always on");
        f.select("type3D", "3D Type", "Base", "None", "Base", "SS God", "SS Blue", "SS Blue Evo", "SS Rose",
            "SS Rose Evo", "Golden Arco", "UI", "GoD");
        f.select("type2D", "2D Type", "Default", "None", "Default", "Base", "SS God", "SS Blue", "SS Blue Evo",
            "SS Rose", "SS Rose Evo", "Golden Arco", "UI", "MUI", "GoD", "GoD Toppo", "Jiren");
        f.color("color1", "Color 1");
        f.color("color2", "Color 2");
        f.color("color3", "Color 3");
        f.integer("alpha", "Alpha", -1, -1, 255);
        f.number("size", "Size", 1, 0.05f, 10);
        f.integer("speed", "Speed", -1, -1, 100);
        f.flag("hasLightning", "Has Lightning");
        f.color("lightningColor", "Lightning Color");
        f.integer("lightningAlpha", "Lightning Alpha", 255, 0, 255);
        f.integer("lightningSpeed", "Lightning Speed", -1, -1, 8);
        f.integer("lightningIntensity", "Lightning Intensity", -1, -1, 8);
        f.flag("hasKaioken", "Has Kaioken");
        f.flag("kaiokenOverrides", "Kaioken Override");
        f.color("kaiokenColor", "Kaioken Color");
        f.integer("kaiokenAlpha", "Kaioken Alpha", -1, -1, 255);
        f.number("kaiokenSize", "Kaioken Size", 1, 0, 5);
        f.flag("kettleMode", "Kettle Mode Enabled");
        f.flag("kettleModeCharging", "Only when charging");
        f.text("auraSound", "Sound");
        f.text("kaiokenSound", "Kaioken Sound");
    }

    private static void outlineFields(Fields f) {
        f.color("innerColor", "Color 1", 0xFF00FFFF);
        f.color("outerColor", "Color 2", 0xFFFFFFFF);
        f.number("size", "Size", 1, 0, 10);
        f.number("speed", "Speed", 1, 0, 50);
        f.number("noiseSize", "Noise Size", 1, 0, 50);
        f.number("colorSmoothness", "Color Smoothness", 0.2, 0, 1);
        f.number("colorInterpolation", "Color Interpolation", 0.55, 0, 1);
        f.number("pulsingSpeed", "Pulsing Speed", 0, 0, 50);
    }

    private static void overlayFields(Fields f) {
        f.text("texture", "Texture");
        f.select("part", "Type", "ALL", "ALL", "Face", "Eyebrows", "EyeWhite", "LeftEye", "RightEye", "Nose", "Mouth",
            "Chest", "Arms", "RightArm", "LeftArm", "Legs", "RightLeg", "LeftLeg");
        f.flag("glow", "Glow");
        f.select("colorType", "Color", "Custom", "Custom", "Eye", "Hair", "Fur", "BodyCM", "BodyC1", "BodyC2",
            "BodyC3");
        f.color("color", "Custom color", 0xFFFFFFFF);
        f.number("alpha", "Alpha", 1, 0, 1);
    }

    /** No old editor has skills, so these are the names of what a skill holds. */
    private static void skillFields(Fields f) {
        f.text("description", "Description");
        f.integer("maxLevel", "Max level", 1, 1, 10);
        f.costs();
    }

    /** Adds fields to one kind's list, under the category and group last named. */
    private static final class Fields {
        private final List<FieldDef> to;
        private String tab = "", group = "";

        Fields(List<FieldDef> to) {
            this.to = to;
        }

        Fields in(String tab, String group) {
            this.tab = tab;
            this.group = group;
            return this;
        }

        private void add(String id, String label, Type type, Object fallback, float min, float max,
                         List<String> options, Kind slot) {
            to.add(new FieldDef(id, label, tab, group, type, fallback, min, max, options, slot));
        }

        void select(String id, String label, String fallback, String... options) {
            add(id, label, Type.SELECT, fallback, 0, 0, List.of(options), null);
        }

        void color(String id, String label) {
            color(id, label, 0);
        }

        void color(String id, String label, int fallback) {
            add(id, label, Type.COLOR, fallback, 0, 0, List.of(), null);
        }

        void number(String id, String label, double fallback, float min, float max) {
            add(id, label, Type.NUMBER, fallback, min, max, List.of(), null);
        }

        void integer(String id, String label, double fallback, float min, float max) {
            add(id, label, Type.INTEGER, fallback, min, max, List.of(), null);
        }

        void flag(String id, String label) {
            flag(id, label, false);
        }

        void flag(String id, String label, boolean fallback) {
            add(id, label, Type.FLAG, fallback, 0, 0, List.of(), null);
        }

        /** The per level costs, which are one table. */
        void costs() {
            add("costs", "Costs", Type.COSTS, null, 0, 0, List.of(), null);
        }

        void text(String id, String label) {
            add(id, label, Type.TEXT, "", 0, 0, List.of(), null);
        }

        /** A new record's, as in the records and the old editors. It is never empty. */
        void menuName() {
            add("menuName", "Menu Name", Type.TEXT, "&aNEW", 0, 0, List.of(), null);
        }

        void slot(String id, String label, Kind kind) {
            add(id, label, Type.SLOT, null, 0, 0, List.of(), kind);
        }

        /** The three numbers most mastery settings scale by. */
        void curve(String id) {
            number(id + ".flatMulti", "Flat Multi", 1, -10000, 10000);
            number(id + ".perLevel", "Per Level", 0.01, -10000, 10000);
            number(id + ".minMax", "Min Max", 1, -10000, 10000);
        }
    }
}
