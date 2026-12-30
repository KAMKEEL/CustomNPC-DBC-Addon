package kamkeel.npcdbc.core.player;

import kamkeel.npcdbc.core.record.RecordCodec;
import kamkeel.npcdbc.core.record.RecordId;

import java.util.LinkedHashMap;
import java.util.Map;

/** A player's records as a tree, as {@link RecordCodec} does for a record. */
public final class PlayerCodec {
    public static final int FORMAT = 1;

    private PlayerCodec() {
    }

    public static Map<String, Object> write(PlayerRecords records) {
        Map<String, Object> owned = new LinkedHashMap<>();
        records.owned().forEach((id, values) -> {
            Map<String, Object> out = new LinkedHashMap<>();
            values.forEach((name, value) -> out.put(name, RecordCodec.writeValue(value)));
            owned.put(id.toString(), out);
        });
        Map<String, Object> selected = new LinkedHashMap<>();
        records.selections().forEach((slot, id) -> selected.put(slot, id.toString()));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("format", FORMAT);
        out.put("owned", owned);
        out.put("selected", selected);
        return out;
    }

    /** @throws IllegalArgumentException for anything this version does not understand, so that saving can't lose it */
    public static PlayerRecords read(Object tree) {
        Map<?, ?> in = map(tree, "a player's records");
        Object format = in.get("format");
        if (!(format instanceof Number) || ((Number) format).doubleValue() != FORMAT)
            throw new IllegalArgumentException("Unknown player format " + format);
        if (in.size() != 3)
            throw new IllegalArgumentException("A player file has format, owned and selected, not " + in.keySet());

        PlayerRecords records = new PlayerRecords();
        map(in.get("owned"), "owned").forEach((key, values) -> {
            RecordId id = id(key);
            records.add(id);
            map(values, "the values of " + key).forEach((name, value) -> records.set(id, (String) name, RecordCodec.readValue(value)));
        });
        map(in.get("selected"), "selected").forEach((slot, id) -> records.select((String) slot, id(id)));
        return records;
    }

    private static Map<?, ?> map(Object tree, String what) {
        if (!(tree instanceof Map))
            throw new IllegalArgumentException("Missing or not a map: " + what);
        return (Map<?, ?>) tree;
    }

    private static RecordId id(Object text) {
        RecordId id = text instanceof String ? RecordId.parse((String) text) : null;
        if (id == null)
            throw new IllegalArgumentException("Not a record ID: " + text);
        return id;
    }
}
