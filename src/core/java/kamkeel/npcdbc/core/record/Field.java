package kamkeel.npcdbc.core.record;

import kamkeel.npcdbc.core.key.ContentKind;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/**
 * One value of a record type: its name in the file, its type and its default. A value that doesn't fit gives the
 * default, or the closest limit, and adds a problem.
 */
public final class Field<T> {
    /** What a field holds. */
    public enum Type {
        INTEGER, WHOLE, DECIMAL, TEXT, FLAG, COLOR, REFERENCE, CHOICE, PER_LEVEL, LIST, EMBED
    }

    private interface Reader<T> {
        T read(Resolved.Node node, List<String> problems);
    }

    private final String name;
    private final Type type;
    /** The value of an unset field as a record would hold it; null without one. */
    private final Value fallback;
    private final Reader<T> reader;

    private Field(String name, Type type, Value fallback, Reader<T> reader) {
        this.name = name;
        this.type = type;
        this.fallback = fallback;
        this.reader = reader;
    }

    public static Field<Integer> integer(String name, int fallback, int min, int max) {
        return new Field<>(name, Type.INTEGER, Value.constant(fallback), (node, problems) -> {
            Number number = constant(node, name, Number.class, "a number", problems);
            if (number == null)
                return fallback;
            long value = number.longValue();
            if (value < min || value > max)
                problems.add(name + ": " + value + " is not from " + min + " to " + max);
            return (int) Math.max(min, Math.min(value, max));
        });
    }

    public static Field<Long> whole(String name, long fallback) {
        return new Field<>(name, Type.WHOLE, Value.constant(fallback), (node, problems) -> {
            Number number = constant(node, name, Number.class, "a number", problems);
            return number == null ? fallback : number.longValue();
        });
    }

    /** A value outside the limits gives the closest one. */
    public static Field<Float> decimal(String name, float fallback, float min, float max) {
        Value unset = Float.isNaN(fallback) ? null : Value.constant(Double.parseDouble(Float.toString(fallback)));
        return new Field<>(name, Type.DECIMAL, unset, (node, problems) -> {
            Number number = constant(node, name, Number.class, "a number", problems);
            if (number == null)
                return fallback;
            float value = number.floatValue();
            if (!(value >= min && value <= max))
                problems.add(name + ": " + number + " is not from " + min + " to " + max);
            return Float.isNaN(value) ? fallback : Math.max(min, Math.min(value, max));
        });
    }

    /** Null if unset. */
    public static Field<String> text(String name) {
        return new Field<>(name, Type.TEXT, null, (node, problems) -> constant(node, name, String.class, "text", problems));
    }

    public static Field<String> text(String name, String fallback) {
        return new Field<>(name, Type.TEXT, Value.constant(fallback), (node, problems) -> {
            String text = constant(node, name, String.class, "text", problems);
            return text == null ? fallback : text;
        });
    }

    public static Field<Boolean> flag(String name, boolean fallback) {
        return new Field<>(name, Type.FLAG, Value.constant(fallback), (node, problems) -> {
            Boolean flag = constant(node, name, Boolean.class, "true or false", problems);
            return flag == null ? fallback : flag;
        });
    }

    /** The record embedded in the slot {@code name}, with its overrides. Null without one of the wanted kind. */
    public static <E> Field<E> embed(String name, ContentKind kind, RecordType<E> type) {
        return new Field<>(name, Type.EMBED, null, (node, problems) -> {
            Resolved.Embedded embedded = node.embeds().get(name);
            if (embedded == null)
                return null;
            if (embedded.record().kind() != kind) {
                problems.add(name + ": " + embedded.record().key() + " is not of the kind " + kind.getName());
                return null;
            }
            return type.create(new RecordValues(embedded.record(), embedded.node(), type, problems));
        });
    }

    /** The constant of {@code fallback}'s enum with the written name, in any case. */
    public static <E extends Enum<E>> Field<E> choice(String name, E fallback) {
        return new Field<>(name, Type.CHOICE, Value.constant(fallback.name()), (node, problems) -> {
            String text = constant(node, name, String.class, "text", problems);
            if (text == null)
                return fallback;
            for (E each : fallback.getDeclaringClass().getEnumConstants()) {
                if (each.name().equalsIgnoreCase(text))
                    return each;
            }
            problems.add(name + ": there is no " + text);
            return fallback;
        });
    }

    /** What a list's factory reads one entry with. */
    public interface Entry {
        String id();

        <T> T get(Field<T> field);
    }

    /** A list's entries in order, empty without any. */
    public static <E> Field<List<E>> list(String name, Function<Entry, E> factory) {
        return new Field<>(name, Type.LIST, null, (node, problems) -> {
            List<E> list = new ArrayList<>();
            for (Resolved.Entry entry : node.lists().getOrDefault(name, Collections.<Resolved.Entry>emptyList()))
                list.add(factory.apply(entry(name, entry, problems)));
            return Collections.unmodifiableList(list);
        });
    }

    private static Entry entry(String list, Resolved.Entry entry, List<String> problems) {
        return new Entry() {
            @Override
            public String id() {
                return entry.id();
            }

            @Override
            public <T> T get(Field<T> field) {
                List<String> found = new ArrayList<>();
                T value = field.read(entry.node(), found);
                for (String problem : found)
                    problems.add(list + " " + entry.id() + ": " + problem);
                return value;
            }
        };
    }

    public static Field<Integer> color(String name, int fallback) {
        return new Field<>(name, Type.COLOR, Value.color(fallback), (node, problems) -> {
            Long rgb = of(node, name, Value.Kind.COLOR, "a color", Long.class::cast, problems);
            return rgb == null ? fallback : rgb.intValue();
        });
    }

    /** Null if unset. Whether the target still exists is for whoever follows it. */
    public static Field<RecordId> reference(String name) {
        return new Field<>(name, Type.REFERENCE, null, (node, problems) ->
            of(node, name, Value.Kind.REFERENCE, "a reference", RecordId.class::cast, problems));
    }

    /**
     * The values {@code name.1} to {@code name.<levels>}, none negative. A level without one takes the closest lower
     * one, and {@code fallback} without any.
     */
    public static Field<int[]> perLevel(String name, int levels, int fallback) {
        return new Field<>(name, Type.PER_LEVEL, Value.constant(fallback), (node, problems) -> {
            int[] values = new int[levels];
            int last = fallback;
            for (int level = 1; level <= levels; level++) {
                String each = name + "." + level;
                Number number = constant(node, each, Number.class, "a number", problems);
                if (number != null && number.longValue() < 0)
                    problems.add(each + ": " + number + " is negative");
                else if (number != null)
                    last = (int) Math.min(number.longValue(), Integer.MAX_VALUE);
                values[level - 1] = last;
            }
            return values;
        });
    }

    public String name() {
        return name;
    }

    public Type type() {
        return type;
    }

    /** What an unset field reads as, written as a value. Null where that is no single value. */
    public Value fallback() {
        return fallback;
    }

    T read(Resolved.Node node, List<String> problems) {
        return reader.read(node, problems);
    }

    private static <D> D constant(Resolved.Node node, String name, Class<D> type, String wanted, List<String> problems) {
        return of(node, name, Value.Kind.CONSTANT, wanted, data -> type.isInstance(data) ? type.cast(data) : null, problems);
    }

    /** Null if unset or not what is wanted. */
    private static <D> D of(Resolved.Node node, String name, Value.Kind kind, String wanted,
                            Function<Object, D> cast, List<String> problems) {
        Value value = node.get(name);
        if (value == null)
            return null;
        D data = value.kind() == kind ? cast.apply(value.data()) : null;
        if (data == null)
            problems.add(name + ": " + value + " is not " + wanted);
        return data;
    }
}
