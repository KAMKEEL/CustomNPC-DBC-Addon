package kamkeel.npcdbc.core.record;

import kamkeel.npcdbc.core.aura.AuraDefs;
import kamkeel.npcdbc.core.form.FormDefs;
import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.outline.OutlineDefs;
import kamkeel.npcdbc.core.overlay.OverlayDefs;
import kamkeel.npcdbc.core.skill.SkillDefs;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Whether what a record itself says fits the editor's rows of its kind. It reads nothing else: parents, keys and
 * loops are {@link RecordStore#put}'s, and targets may or may not exist.
 */
public final class RecordCheck {
    private static final Pattern RACE = Pattern.compile("[a-z0-9_]+:[a-z0-9_]+");

    private RecordCheck() {
    }

    /** The rows of an editor of the kind, in the order it shows them. */
    public static List<FieldDef> defs(ContentKind kind) {
        return switch (kind) {
            case FORM -> FormDefs.ALL;
            case AURA -> AuraDefs.ALL;
            case OUTLINE -> OutlineDefs.ALL;
            case OVERLAY -> OverlayDefs.ALL;
            // A default, not SKILL: an exhaustive switch needs a class Java 8 lacks.
            default -> SkillDefs.ALL;
        };
    }

    /**
     * Empty if all is well. Each problem names where it is and is worded the same for the same value, so a record
     * from 1.2.1 that already has some can be compared with its changed version.
     */
    public static List<String> problems(ContentRecord record) {
        List<String> problems = new ArrayList<>();
        check("", record.fields(), defs(record.kind()), false, problems);
        return problems;
    }

    /** @param inRaceLook whether this is an entry that is laid over the record, which can't override an embed */
    private static void check(String path, Fields fields, List<FieldDef> defs, boolean inRaceLook,
                              List<String> problems) {
        Map<String, FieldDef> rows = new HashMap<>();
        Map<String, Field<?>> byName = new HashMap<>();
        for (FieldDef def : defs) {
            for (Field<?> field : def.fields()) {
                rows.put(field.name(), def);
                byName.put(field.name(), field);
            }
        }

        fields.values().forEach((name, value) -> {
            String at = path + name;
            FieldDef def = rows.get(name);
            Field<?> field = byName.get(name);
            int dot = name.lastIndexOf('.');
            if (def == null && dot > 0) {
                def = rows.get(name.substring(0, dot));
                field = byName.get(name.substring(0, dot));
                if (def != null && (def.control() != FieldDef.Control.COSTS
                    || !isLevel(name.substring(dot + 1), (int) def.max())))
                    def = null;
                if (def != null) {
                    number(at, value, 0, Integer.MAX_VALUE, true, field.type(), problems);
                    return;
                }
            }
            if (def == null || def.control() == FieldDef.Control.LIST || field.type() == Field.Type.EMBED
                || field.type() == Field.Type.PER_LEVEL)
                problems.add(at + ": there is no such value");
            else
                value(at, value, def, field, problems);
        });

        fields.lists().forEach((name, changes) -> {
            FieldDef def = rows.get(name);
            if (def == null || byName.get(name).type() != Field.Type.LIST) {
                problems.add(path + name + ": there is no such list");
                return;
            }
            for (EntryChange change : changes) {
                check(path + name + "[" + change.id() + "].", change.fields(), def.entry(),
                    name.equals("raceLooks"), problems);
            }
            if (name.equals("raceLooks"))
                oneLookPerRace(path + name, changes, problems);
        });

        fields.embeds().forEach((slot, embed) -> {
            FieldDef def = rows.get(slot);
            if (def == null || byName.get(slot).type() != Field.Type.EMBED) {
                problems.add(path + slot + ": there is no such slot");
                return;
            }
            if (embed.isNone())
                return;
            if (inRaceLook && embed.target() == null)
                problems.add(path + slot + ": a race's look names the record it uses");
            check(path + slot + ".", embed.overrides(), defs(def.slot()), false, problems);
        });
    }

    private static void value(String at, Value value, FieldDef def, Field<?> field, List<String> problems) {
        // Whatever an unset field reads as may also be written, such as -1 for none.
        if (isFallback(value, field))
            return;
        switch (field.type()) {
            case INTEGER, WHOLE -> number(at, value, def.min(), def.max(), true, field.type(), problems);
            case DECIMAL -> number(at, value, def.min(), def.max(), false, field.type(), problems);
            case FLAG -> {
                if (value.kind() != Value.Kind.CONSTANT || !(value.data() instanceof Boolean))
                    problems.add(at + ": " + value + " is not true or false");
            }
            case COLOR -> {
                if (value.kind() != Value.Kind.COLOR || !(value.data() instanceof Long rgb) || rgb < 0 || rgb > 0xffffff)
                    problems.add(at + ": " + value + " is not a color");
            }
            case REFERENCE -> {
                if (value.kind() != Value.Kind.REFERENCE)
                    problems.add(at + ": " + value + " is not a reference");
            }
            case TEXT, CHOICE -> {
                if (value.kind() == Value.Kind.CONSTANT && value.data() instanceof String text)
                    text(at, text, def, field, problems);
                else
                    problems.add(at + ": " + value + " is not text");
            }
            default -> problems.add(at + ": there is no such value");
        }
    }

    private static boolean isFallback(Value value, Field<?> field) {
        Value fallback = field.fallback();
        if (fallback == null || value.kind() != fallback.kind())
            return false;
        // A decimal's default may be written as a whole number.
        if (value.data() instanceof Number number && fallback.data() instanceof Number other)
            return number.doubleValue() == other.doubleValue();
        return value.equals(fallback);
    }

    private static void number(String at, Value value, double min, double max, boolean whole, Field.Type type,
                               List<String> problems) {
        if (value.kind() != Value.Kind.CONSTANT || !(value.data() instanceof Number number)) {
            problems.add(at + ": " + value + " is not a number");
            return;
        }
        double exact = number.doubleValue();
        // Decimals are read as floats, so a limit such as 0.05 holds as a float.
        boolean within = type == Field.Type.DECIMAL
            ? (float) exact >= (float) min && (float) exact <= (float) max : exact >= min && exact <= max;
        if (!within)
            problems.add(at + ": " + number + " is not from " + plain(min) + " to " + plain(max));
        else if (whole && exact != Math.rint(exact))
            problems.add(at + ": " + number + " is not a whole number");
    }

    private static String plain(double limit) {
        return limit == Math.rint(limit) && Math.abs(limit) < 1e15 ? Long.toString((long) limit) : Double.toString(limit);
    }

    private static void text(String at, String text, FieldDef def, Field<?> field, List<String> problems) {
        switch (def.control()) {
            case SELECT -> {
                boolean offered = def.options().stream().map(option -> option.values().get(field.name()))
                    .anyMatch(value -> value != null && value.data() instanceof String name && name.equalsIgnoreCase(text));
                if (!offered)
                    problems.add(at + ": there is no " + text);
            }
            case NAMES -> {
                for (String name : text.split(",")) {
                    if (!name.trim().isEmpty()
                        && def.options().stream().noneMatch(option -> option.label().equals(name.trim())))
                        problems.add(at + ": there is no " + name.trim());
                }
            }
            case RACES -> {
                for (String name : text.split(",")) {
                    if (!name.trim().isEmpty() && !RACE.matcher(name.trim()).matches())
                        problems.add(at + ": " + name.trim() + " is not a race's name");
                }
            }
            default -> {
                if (text.length() > def.max())
                    problems.add(at + ": longer than " + plain(def.max()) + " characters");
                // Names can't be empty, and color codes alone show nothing.
                if ((field.name().equals("name") || field.name().equals("menuName"))
                    && text.replaceAll("(?i)[&§][0-9a-fk-or]", "").trim().isEmpty())
                    problems.add(at + ": empty");
            }
        }
    }

    private static boolean isLevel(String level, int levels) {
        for (int i = 1; i <= levels; i++) {
            if (level.equals(Integer.toString(i)))
                return true;
        }
        return false;
    }

    /** Within one record. A parent's entry and a child's for the same race are laid one over the other. */
    private static void oneLookPerRace(String path, List<EntryChange> changes, List<String> problems) {
        Map<String, String> races = new LinkedHashMap<>();
        for (EntryChange change : changes) {
            Value value = change.type() == EntryChange.Type.REMOVE ? null : change.fields().values().get("races");
            if (value == null || !(value.data() instanceof String text))
                continue;
            for (String race : text.split(",")) {
                String other = race.trim().isEmpty() ? null : races.put(race.trim(), change.id());
                if (other != null && !other.equals(change.id()))
                    problems.add(path + ": " + race.trim() + " is in the entries " + other + " and " + change.id());
            }
        }
    }
}
