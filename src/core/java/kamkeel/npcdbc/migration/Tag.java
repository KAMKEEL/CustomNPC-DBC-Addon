package kamkeel.npcdbc.migration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A compound of 1.2.1 data, read as 1.2.1's NBT getters read it: a missing or wrong value is 0, false or empty. It
 * remembers which keys were asked for, so that the rest can be reported.
 */
final class Tag {
    private final Map<?, ?> values;
    private final String path;
    private final Report report;
    private final Set<String> read = new HashSet<>();
    private final Map<String, List<Tag>> children = new HashMap<>();

    Tag(Map<?, ?> values, String path, Report report) {
        this.values = values;
        this.path = path;
        this.report = report;
    }

    String path() {
        return path;
    }

    boolean has(String key) {
        read.add(key);
        return values.containsKey(key);
    }

    private Object get(String key) {
        read.add(key);
        return values.get(key);
    }

    /** Whether the key holds a float, the only type that 1.2.1 takes a form's width from. */
    boolean isFloat(String key) {
        return get(key) instanceof Float;
    }

    boolean isInt(String key) {
        return get(key) instanceof Integer;
    }

    /** The keys, without counting them as read. */
    List<String> keys() {
        List<String> keys = new ArrayList<>();
        values.keySet().forEach(key -> keys.add(String.valueOf(key)));
        return keys;
    }

    int integer(String key) {
        return integer(key, 0);
    }

    int integer(String key, int missing) {
        Object value = get(key);
        if (value == null)
            return missing;
        if (value instanceof Float || value instanceof Double)
            return (int) Math.floor(((Number) value).doubleValue());
        return value instanceof Number ? ((Number) value).intValue() : 0;
    }

    long whole(String key) {
        Object value = get(key);
        return value instanceof Number ? ((Number) value).longValue() : 0;
    }

    boolean flag(String key) {
        return integer(key) != 0;
    }

    boolean flag(String key, boolean missing) {
        return has(key) ? flag(key) : missing;
    }

    /** Null, and reported, for a number that is not finite. */
    Float decimal(String key) {
        return decimal(key, 0);
    }

    Float decimal(String key, float missing) {
        Object value = get(key);
        if (value == null)
            return missing;
        if (!(value instanceof Number))
            return 0f;
        float number = ((Number) value).floatValue();
        if (Float.isNaN(number) || Float.isInfinite(number)) {
            report.repaired(path + "." + key, value + " can't be kept, so the value of a new record is used");
            return null;
        }
        return number;
    }

    String text(String key) {
        Object value = get(key);
        if (value instanceof String)
            return (String) value;
        return value instanceof Number ? value.toString() : "";
    }

    /** An empty one if it is missing. */
    Tag compound(String key) {
        Object value = get(key);
        List<Tag> known = children.get(key);
        if (known == null) {
            Map<?, ?> map = value instanceof Map ? (Map<?, ?>) value : new HashMap<>();
            known = new ArrayList<>();
            known.add(new Tag(map, path + "." + key, report));
            children.put(key, known);
        }
        return known.get(0);
    }

    List<Tag> compounds(String key) {
        Object value = get(key);
        List<Tag> known = children.get(key);
        if (known == null) {
            known = new ArrayList<>();
            if (value instanceof List) {
                for (Object each : (List<?>) value) {
                    if (each instanceof Map)
                        known.add(new Tag((Map<?, ?>) each, path + "." + key + "[" + known.size() + "]", report));
                }
            }
            children.put(key, known);
        }
        return known;
    }

    List<String> texts(String key) {
        List<String> texts = new ArrayList<>();
        Object value = get(key);
        if (value instanceof List) {
            for (Object each : (List<?>) value) {
                if (each instanceof String)
                    texts.add((String) each);
            }
        }
        return texts;
    }

    List<Integer> numbers(String key) {
        List<Integer> numbers = new ArrayList<>();
        Object value = get(key);
        if (value instanceof List) {
            for (Object each : (List<?>) value) {
                if (each instanceof Number)
                    numbers.add(((Number) each).intValue());
            }
        }
        return numbers;
    }

    /** A list of compounds that each hold one number, as CustomNPC+ saves a set. */
    List<Integer> numbers(String key, String member) {
        List<Integer> numbers = new ArrayList<>();
        compounds(key).forEach(each -> numbers.add(each.integer(member)));
        return numbers;
    }

    /** Counts a key as read that is left out on purpose. */
    void ignore(String... keys) {
        for (String key : keys)
            read.add(key);
    }

    /** Reports every key that was never asked for, also inside compounds that were. */
    void reportUnread() {
        for (String key : keys()) {
            if (!read.contains(key))
                report.add(Report.Kind.PASSED_OVER, path + "." + key, "nothing reads it");
            else
                children.getOrDefault(key, new ArrayList<>()).forEach(Tag::reportUnread);
        }
    }
}
