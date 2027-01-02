package kamkeel.npcdbc.fixtures.editor;

import kamkeel.npcdbc.core.key.KeyNames;
import kamkeel.npcdbc.core.key.ResourceKey;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.Set;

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

    /** The category of a form's fields that a race's look can change. */
    static final String DISPLAY = "Display";
    /** A form is for any race, or for those its list names. */
    static final String ANY_RACE = "anyRace", RACES = "races";

    enum Type { SELECT, MASK, COLOR, NUMBER, INTEGER, FLAG, TEXT, SLOT, COSTS }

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

    /** A race's value that takes the general one away: the race keeps its normal look there. */
    static final Object REMOVED = new Object();

    /** What some races look different in, as a child of the form's general look. */
    static final class RaceOverride {
        /** By name. */
        final Set<String> races = new LinkedHashSet<>();
        final Map<String, Object> own = new LinkedHashMap<>();

        RaceOverride(Set<String> races, Map<String, Object> own) {
            this.races.addAll(races);
            this.own.putAll(own);
        }
    }

    /** Where a shown value comes from: the record, and the race if from its look. Neither where nothing sets it. */
    record Source(Entry from, String race, Object value, boolean removed) {
    }

    /** A name without its color codes. */
    static String plain(String name) {
        return name.replaceAll("(?i)[&\u00a7][0-9a-fk-or]", "").trim();
    }

    /** How a record of the kind shows a typed name: only forms and auras have a menu name, where codes color it. */
    static String labelled(Kind kind, String name) {
        return kind == Kind.FORM || kind == Kind.AURA ? plain(name) : name.trim();
    }

    static final class Entry {
        String name;
        final Kind kind;
        /** As a record's key, it is made from the first name and stays. */
        final String key;
        /** The number 1.2.1 and its scripts know it by; 0 for none. */
        int number;
        /** A record's own; it has its parents' too. */
        final Set<String> tags = new LinkedHashSet<>();
        Entry parent;
        final List<Entry> children = new ArrayList<>();
        final Map<String, Object> own = new LinkedHashMap<>();
        /** Only forms have them. */
        final List<RaceOverride> overrides = new ArrayList<>();

        Entry(Kind kind, String name, String key, Entry parent) {
            this.kind = kind;
            this.name = name;
            this.parent = parent;
            this.key = key;
            if (parent != null)
                parent.children.add(this);
        }

        Set<String> allTags() {
            Set<String> all = new LinkedHashSet<>();
            for (Entry at = this; at != null; at = at.parent)
                all.addAll(at.tags);
            return all;
        }

        /** What the editor calls it: its own menu name without the color codes, else the name it was made with. */
        String label() {
            if (own.get("menuName") instanceof String menu && !plain(menu).isEmpty())
                return plain(menu);
            return name;
        }

        /** Renaming changes the menu name where the record has one. */
        void rename(String text) {
            if (own.containsKey("menuName"))
                own.put("menuName", text);
            else
                name = text;
        }

        /** Whether the text is part of its name, a tag or its key, or is its number. */
        boolean matches(String query) {
            if (isTop())
                return false;
            String text = query.toLowerCase(Locale.ROOT);
            return label().toLowerCase(Locale.ROOT).contains(text) || key.contains(text)
                || allTags().stream().anyMatch(tag -> tag.toLowerCase(Locale.ROOT).contains(text))
                || number != 0 && (text.equals("#" + number) || text.equals(Integer.toString(number)));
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
            return find(field, null).value();
        }

        /** The record's override that has the race, or null. */
        RaceOverride override(String race) {
            return overrides.stream().filter(look -> look.races.contains(race)).findFirst().orElse(null);
        }

        /**
         * What the race shows. Its look is a child of the general one: its own values, looked for up the parents, go
         * before the general value. A null race is the general look.
         */
        Source find(FieldDef field, String race) {
            if (race != null)
                for (Entry at = this; at != null; at = at.parent) {
                    RaceOverride look = at.override(race);
                    if (look != null && look.own.containsKey(field.id())) {
                        Object value = look.own.get(field.id());
                        boolean removed = value == REMOVED;
                        return new Source(at, race, removed ? field.fallback() : value, removed);
                    }
                }
            Entry source = source(field);
            return source == null ? new Source(null, null, field.fallback(), false)
                : new Source(source, null, source.own.get(field.id()), false);
        }

        /**
         * What a row shows: with no override the general value, else the override's own, and without one what its
         * first race gets from the parents and the general look.
         */
        Source shown(FieldDef field, RaceOverride block) {
            String race = block == null || block.races.isEmpty() ? null : block.races.iterator().next();
            if (block == null || !block.own.containsKey(field.id()))
                return find(field, race);
            Object value = block.own.get(field.id());
            boolean removed = value == REMOVED;
            return new Source(this, race, removed ? field.fallback() : value, removed);
        }

        /** Where an override's values, or with null the general ones, are written. */
        Map<String, Object> layer(RaceOverride block) {
            return block == null ? own : block.own;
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
        void set(FieldDef field, RaceOverride block, Object value) {
            // A row shows only its first race's value, and another race may get a different one.
            boolean same = block == null || block.own.containsKey(field.id()) || block.races.isEmpty()
                ? Objects.equals(shown(field, block).value(), value)
                : block.races.stream().allMatch(race -> Objects.equals(find(field, race).value(), value));
            if (same)
                return;
            // A race picking no color takes the general one away.
            boolean none = block != null && Integer.valueOf(0).equals(value) && value.equals(field.fallback());
            layer(block).put(field.id(), none ? REMOVED : value);
        }
    }

    private static final List<String> STATS = List.of("Melee", "Defense", "Body", "Stamina", "EnergyPower",
        "EnergyPool", "Speed", "RegenRateBody", "RegenRateStamina", "RegenRateEnergy", "FlySpeed");

    /** A record as it was last saved, its children in their order. */
    private record Saved(String name, Entry parent, Map<String, Object> own, List<Entry> children, Set<String> tags,
                         List<SavedOverride> overrides) {
    }

    private record SavedOverride(Set<String> races, Map<String, Object> own) {
    }

    private static List<SavedOverride> overrides(Entry entry) {
        return entry.overrides.stream()
            .map(look -> new SavedOverride(new LinkedHashSet<>(look.races), new LinkedHashMap<>(look.own))).toList();
    }

    private final int[] numbered = new int[Kind.values().length];
    private final Map<Entry, Saved> saved = new LinkedHashMap<>();
    private final Map<Kind, Entry> tops = new LinkedHashMap<>();
    private final Map<Kind, List<FieldDef>> fields = new LinkedHashMap<>();

    SampleData() {
        for (Kind kind : Kind.values()) {
            tops.put(kind, new Entry(kind, "All " + kind.tab.toLowerCase(), "", null));
            fields.put(kind, new ArrayList<>());
        }
        formFields(new Fields(fields.get(Kind.FORM)));
        auraFields(new Fields(fields.get(Kind.AURA)).in("Aura", ""));
        outlineFields(new Fields(fields.get(Kind.OUTLINE)).in("Outline", ""));
        overlayFields(new Fields(fields.get(Kind.OVERLAY)).in("Overlay", ""));
        skillFields(new Fields(fields.get(Kind.SKILL)).in("Skill", ""));
        addSamples();
        save();
    }

    void save() {
        saved.clear();
        tops.values().forEach(this::save);
    }

    private void save(Entry entry) {
        saved.put(entry, new Saved(entry.name, entry.parent, new LinkedHashMap<>(entry.own),
            List.copyOf(entry.children), new LinkedHashSet<>(entry.tags), overrides(entry)));
        entry.children.forEach(this::save);
    }

    /** Back to what was last saved, under the same tops. */
    void revert() {
        saved.forEach((entry, was) -> {
            entry.name = was.name();
            entry.parent = was.parent();
            entry.own.clear();
            entry.own.putAll(was.own());
            entry.children.clear();
            entry.children.addAll(was.children());
            entry.tags.clear();
            entry.tags.addAll(was.tags());
            entry.overrides.clear();
            was.overrides().forEach(look -> entry.overrides.add(new RaceOverride(look.races(), look.own())));
        });
    }

    /** Whether the record is new, or its name, parent, own values or children's order differ from the saved ones. */
    boolean unsaved(Entry entry) {
        Saved was = saved.get(entry);
        return was == null || !entry.name.equals(was.name()) || entry.parent != was.parent()
            || !same(entry.own, was.own()) || reordered(entry.children, was.children())
            || !entry.tags.equals(was.tags()) || !same(overrides(entry), was.overrides());
    }

    private static boolean same(List<SavedOverride> now, List<SavedOverride> was) {
        if (now.size() != was.size())
            return false;
        for (int i = 0; i < now.size(); i++)
            if (!now.get(i).races().equals(was.get(i).races()) || !same(now.get(i).own(), was.get(i).own()))
                return false;
        return true;
    }

    /** Only the order of those who were and still are children counts. */
    private static boolean reordered(List<Entry> now, List<Entry> was) {
        return !now.stream().filter(was::contains).toList().equals(was.stream().filter(now::contains).toList());
    }

    /** Whether a record of the kind is unsaved or was deleted. */
    boolean unsaved(Kind kind) {
        int[] records = new int[1];
        if (anyUnsaved(tops.get(kind), records))
            return true;
        return records[0] != saved.keySet().stream().filter(entry -> entry.kind == kind).count();
    }

    private boolean anyUnsaved(Entry at, int[] records) {
        records[0]++;
        if (unsaved(at))
            return true;
        for (Entry child : at.children)
            if (anyUnsaved(child, records))
                return true;
        return false;
    }

    /** A number typed back is the same value, whatever class it now has. */
    private static boolean same(Map<String, Object> now, Map<String, Object> was) {
        if (!now.keySet().equals(was.keySet()))
            return false;
        return now.entrySet().stream().allMatch(value -> value.getValue() instanceof Number number
            && was.get(value.getKey()) instanceof Number before
            ? number.doubleValue() == before.doubleValue()
            : Objects.equals(value.getValue(), was.get(value.getKey())));
    }

    private void addSamples() {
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

        for (Entry saiyan : List.of(ssj, god)) {
            saiyan.own.put(ANY_RACE, false);
            saiyan.own.put(RACES, Set.of("dbc:saiyan", "dbc:half_saiyan"));
        }

        tag("saiyan", ssj, find(Kind.AURA, "Golden aura"), wave);
        tag("god", god, find(Kind.AURA, "God aura"), find(Kind.AURA, "Blue aura"));
        tag("boss", find(Kind.FORM, "Berserker"));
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
        at.overrides.forEach(look ->
            look.own.values().removeIf(value -> value instanceof Entry linked && !holds(linked)));
        at.children.forEach(SampleData::forgetDeleted);
    }

    boolean isFor(Entry form, Races.Race race) {
        return (Boolean) form.value(field(Kind.FORM, ANY_RACE))
            || ((Set<?>) form.value(field(Kind.FORM, RACES))).contains(race.id());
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

    /** How many records of the kind the search finds. */
    int matches(Kind kind, String query) {
        return matches(tops.get(kind), query);
    }

    private static int matches(Entry at, String query) {
        int found = at.matches(query) ? 1 : 0;
        for (Entry child : at.children)
            found += matches(child, query);
        return found;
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

    /** A new record under {@code parent}, with a name and key that {@link #refusal} allows. */
    Entry create(Entry parent, String name, String key) {
        return add(parent.kind, name, "custom/" + key, parent);
    }

    /** Why no record of the kind under {@code top} may have this name and key after "custom/"; null if one may. */
    static String refusal(Entry top, String name, String key) {
        String noun = top.kind.noun, shown = labelled(top.kind, name);
        if (shown.isEmpty())
            return "Type a name.";
        if (any(top, entry -> entry.label().equals(shown)))
            return "Another " + noun + " has this name.";
        if (key.isEmpty())
            return "Type a key.";
        if (!key.equals(key.toLowerCase(Locale.ROOT)))
            return "A key is lower case.";
        if (key.contains("/") || ResourceKey.parse(ResourceKey.NAMESPACE + ":" + ResourceKey.CUSTOM_PREFIX + key) == null)
            return "Not a usable key: use a to z, 0 to 9, _ - and dots, not at the end.";
        if (any(top, entry -> entry.key.equals(ResourceKey.CUSTOM_PREFIX + key)))
            return "Another " + noun + " has this key.";
        return null;
    }

    /** The key made from the name, numbered while a record under {@code top} has it. */
    static String freeKey(Entry top, String name) {
        return KeyNames.unique(KeyNames.from(labelled(top.kind, name), top.kind.noun),
            key -> any(top, entry -> entry.key.equals(key.getPath()))).getPath();
    }

    private static boolean any(Entry at, Predicate<Entry> matches) {
        return !at.isTop() && matches.test(at) || at.children.stream().anyMatch(child -> any(child, matches));
    }

    private Entry add(Kind kind, String name, Entry parent, Object... values) {
        return add(kind, name, "custom/" + KeyNames.from(name, kind.noun), parent, values);
    }

    private Entry add(Kind kind, String name, String key, Entry parent, Object... values) {
        Entry entry = new Entry(kind, name, key, parent == null ? tops.get(kind) : parent);
        if (kind != Kind.OVERLAY)
            entry.number = ++numbered[kind.ordinal()];
        if (fields.get(kind).stream().anyMatch(field -> field.id().equals("menuName")))
            entry.own.put("menuName", name);
        for (int i = 0; i < values.length; i += 2)
            entry.own.put((String) values[i], values[i + 1]);
        return entry;
    }

    private static void tag(String tag, Entry... entries) {
        for (Entry entry : entries)
            entry.tags.add(tag);
    }

    private static void formFields(Fields f) {
        f.in("General", "");
        // Any race also covers ones added later, so that an empty list means none.
        f.flag(ANY_RACE, "Any race", true);
        f.races();
        f.menuName();
        f.number("strength", "Strength", 1, -10000, 10000);
        f.number("dexterity", "Dexterity", 1, -10000, 10000);
        f.number("willpower", "Willpower", 1, -10000, 10000);
        f.flag("fromParentOnly", "Transform from parent only");
        f.slot("parentForm", "Parent Form", Kind.FORM);
        f.slot("childForm", "Child Form", Kind.FORM);
        f.text("ascendSound", "Ascend Sound");
        f.text("descendSound", "Descend Sound");

        f.in(DISPLAY, "");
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
        f.color("furColor", "Fur color");
        f.select("furType", "Fur", "None", "None", "GT", "Daima", "Saviour From Heaven");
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

        /** The values are races' names; none chosen to start with. */
        void races() {
            add(RACES, "Races", Type.MASK, Set.of(), 0, 0, Races.ALL.stream().map(Races.Race::label).toList(), null);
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
