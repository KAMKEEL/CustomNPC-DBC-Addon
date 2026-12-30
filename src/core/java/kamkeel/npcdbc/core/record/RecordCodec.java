package kamkeel.npcdbc.core.record;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A record as maps, lists, strings, numbers and booleans, which files and packets write out. Reading refuses
 * whatever it does not understand, so that saving again can't lose it. A constant's number must arrive as a Long,
 * Integer, Float or Double, whichever was written: Gson's default makes every number a Double.
 */
public final class RecordCodec {
    public static final int FORMAT = 1;

    private RecordCodec() {
    }

    public static Map<String, Object> write(ContentRecord record) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("format", FORMAT);
        out.put("id", record.id().toString());
        out.put("kind", record.kind().getName());
        out.put("key", record.key().toString());
        if (record.parent() != null)
            out.put("parent", record.parent().toString());
        out.put("fields", writeFields(record.fields()));
        return out;
    }

    /** @throws IllegalArgumentException if the tree is not a record this version understands */
    public static ContentRecord read(Object tree) {
        Reader in = new Reader(tree, "record");
        Object format = in.take("format");
        if (!(format instanceof Number) || ((Number) format).doubleValue() != FORMAT)
            throw new IllegalArgumentException("Unknown record format " + format);
        RecordId id = id(in.take("id"));
        ContentKind kind = ContentKind.valueOf(text(in.take("kind")).toUpperCase(Locale.ROOT));
        ResourceKey key = ResourceKey.parse(text(in.take("key")));
        if (key == null)
            throw new IllegalArgumentException("Bad key");
        Object parent = in.take("parent");
        Fields fields = readFields(in.take("fields"));
        in.done();
        return new ContentRecord(id, kind, key, parent == null ? null : id(parent), fields);
    }

    private static Map<String, Object> writeFields(Fields fields) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (!fields.values().isEmpty()) {
            Map<String, Object> values = new LinkedHashMap<>();
            fields.values().forEach((name, value) -> values.put(name, writeValue(value)));
            out.put("values", values);
        }
        if (!fields.lists().isEmpty()) {
            Map<String, Object> lists = new LinkedHashMap<>();
            fields.lists().forEach((name, changes) -> {
                List<Object> list = new ArrayList<>();
                changes.forEach(change -> list.add(writeChange(change)));
                lists.put(name, list);
            });
            out.put("lists", lists);
        }
        if (!fields.embeds().isEmpty()) {
            Map<String, Object> embeds = new LinkedHashMap<>();
            fields.embeds().forEach((slot, embed) -> embeds.put(slot, writeEmbed(embed)));
            out.put("embeds", embeds);
        }
        return out;
    }

    private static Fields readFields(Object tree) {
        Reader in = new Reader(tree, "fields");
        Fields.Builder fields = Fields.builder();
        in.each("values", (name, value) -> fields.set(name, readValue(value)));
        in.each("lists", (name, list) -> {
            if (!(list instanceof List))
                throw new IllegalArgumentException("List " + name + " is not a list");
            for (Object change : (List<?>) list)
                fields.change(name, readChange(change));
        });
        in.each("embeds", (slot, embed) -> fields.embed(slot, readEmbed(embed)));
        in.done();
        return fields.build();
    }

    public static Map<String, Object> writeValue(Value value) {
        Object data = value.kind() == Value.Kind.REFERENCE ? value.data().toString() : value.data();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put(value.kind().name().toLowerCase(Locale.ROOT), data);
        return out;
    }

    /** @throws IllegalArgumentException as {@link #read} */
    public static Value readValue(Object tree) {
        if (!(tree instanceof Map) || ((Map<?, ?>) tree).size() != 1)
            throw new IllegalArgumentException("A value is written with its kind: " + tree);
        Map.Entry<?, ?> entry = ((Map<?, ?>) tree).entrySet().iterator().next();
        Value.Kind kind = Value.Kind.valueOf(text(entry.getKey()).toUpperCase(Locale.ROOT));
        Object data = entry.getValue();
        switch (kind) {
            case CONSTANT:
                return Value.constant(data);
            case COLOR:
                // Some readers give every number as a double.
                if (!(data instanceof Number) || ((Number) data).doubleValue() != ((Number) data).intValue())
                    throw new IllegalArgumentException("Not a color: " + data);
                return Value.color(((Number) data).intValue());
            case REFERENCE:
                return Value.reference(id(data));
            default:
                return Value.reserved(kind, text(data));
        }
    }

    private static Map<String, Object> writeChange(EntryChange change) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put(change.type().name().toLowerCase(Locale.ROOT), change.id());
        if (change.afterId() != null)
            out.put("after", change.afterId());
        if (change.isFirst())
            out.put("first", true);
        if (change.type() != EntryChange.Type.REMOVE)
            out.put("fields", writeFields(change.fields()));
        return out;
    }

    private static EntryChange readChange(Object tree) {
        Reader in = new Reader(tree, "list change");
        EntryChange change = null;
        for (EntryChange.Type type : EntryChange.Type.values()) {
            Object id = in.take(type.name().toLowerCase(Locale.ROOT));
            if (id == null)
                continue;
            if (change != null)
                throw new IllegalArgumentException("A list change does one thing: " + tree);
            if (type == EntryChange.Type.REMOVE) {
                change = EntryChange.remove(text(id));
            } else {
                Fields fields = readFields(in.take("fields"));
                change = type == EntryChange.Type.ADD ? EntryChange.add(text(id), fields) : EntryChange.edit(text(id), fields);
                Object after = in.take("after");
                Object first = in.take("first");
                if (after != null && first != null)
                    throw new IllegalArgumentException("An entry has one place: " + tree);
                if (after != null)
                    change = change.after(text(after));
                if (Boolean.TRUE.equals(first))
                    change = change.first();
                else if (first != null)
                    throw new IllegalArgumentException("first is true or absent: " + tree);
            }
        }
        in.done();
        if (change == null)
            throw new IllegalArgumentException("Unknown list change: " + tree);
        return change;
    }

    private static Map<String, Object> writeEmbed(Embed embed) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (embed.isNone())
            out.put("none", true);
        if (embed.target() != null)
            out.put("target", embed.target().toString());
        if (!embed.isNone())
            out.put("overrides", writeFields(embed.overrides()));
        return out;
    }

    private static Embed readEmbed(Object tree) {
        Reader in = new Reader(tree, "embed");
        Object none = in.take("none");
        Embed embed;
        if (none != null) {
            if (!Boolean.TRUE.equals(none))
                throw new IllegalArgumentException("none is true or absent: " + tree);
            embed = Embed.none();
        } else {
            Object target = in.take("target");
            Fields overrides = readFields(in.take("overrides"));
            embed = target == null ? Embed.override(overrides) : Embed.of(id(target), overrides);
        }
        in.done();
        return embed;
    }

    private static String text(Object value) {
        if (!(value instanceof String))
            throw new IllegalArgumentException("Not a text: " + value);
        return (String) value;
    }

    private static RecordId id(Object value) {
        RecordId id = RecordId.parse(text(value));
        if (id == null)
            throw new IllegalArgumentException("Not a record ID: " + value);
        return id;
    }

    private interface Each {
        void accept(String name, Object value);
    }

    /** Takes a map apart and notices what is left. */
    private static final class Reader {
        private final Map<Object, Object> left;
        private final String what;

        Reader(Object tree, String what) {
            if (!(tree instanceof Map))
                throw new IllegalArgumentException("Not a " + what + ": " + tree);
            left = new LinkedHashMap<>((Map<?, ?>) tree);
            this.what = what;
        }

        Object take(String name) {
            return left.remove(name);
        }

        void each(String name, Each each) {
            Object map = take(name);
            if (map == null)
                return;
            if (!(map instanceof Map))
                throw new IllegalArgumentException(name + " is not a map");
            ((Map<?, ?>) map).forEach((key, value) -> each.accept(text(key), value));
        }

        void done() {
            if (!left.isEmpty())
                throw new IllegalArgumentException("Unknown in a " + what + ": " + left.keySet());
        }
    }
}
