package kamkeel.npcdbc.core.player;

import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.core.record.RecordCodec;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.Value;

import java.util.LinkedHashMap;
import java.util.Map;

/** A player's records as a tree, as {@link RecordCodec} does for a record. */
public final class PlayerCodec {
    public static final int FORMAT = 2;

    private PlayerCodec() {
    }

    public static Map<String, Object> write(PlayerRecords records) {
        Map<String, Object> selected = new LinkedHashMap<>();
        records.selections().forEach((slot, id) -> selected.put(slot, id.toString()));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("format", FORMAT);
        out.put("owned", writeValues(records.owned()));
        out.put("progress", writeValues(records.progress()));
        out.put("selected", selected);
        return out;
    }

    private static Map<String, Object> writeValues(Map<RecordId, Map<String, Value>> records) {
        Map<String, Object> out = new LinkedHashMap<>();
        records.forEach((id, values) -> {
            Map<String, Object> written = new LinkedHashMap<>();
            values.forEach((name, value) -> written.put(name, RecordCodec.writeValue(value)));
            out.put(id.toString(), written);
        });
        return out;
    }

    /** @throws IllegalArgumentException for anything this version does not understand, so that saving can't lose it */
    public static PlayerRecords read(Object tree) {
        Map<?, ?> in = map(tree, "a player's records");
        Object format = in.get("format");
        double version = format instanceof Number number ? number.doubleValue() : 0;
        if (version != 1 && version != FORMAT)
            throw new IllegalArgumentException("Unknown player format " + format);
        // Format 1 kept mastery among the values of owned records
        boolean old = version == 1;
        if (in.size() != (old ? 3 : 4))
            throw new IllegalArgumentException("Not the parts of a player file of format " + format + ": " + in.keySet());

        PlayerRecords records = new PlayerRecords();
        map(in.get("owned"), "owned").forEach((key, values) -> {
            RecordId id = id(key);
            records.add(id);
            map(values, "the values of " + key).forEach((name, value) -> {
                if (old && RecordForm.LEVEL.equals(name))
                    records.setProgress(id, (String) name, RecordCodec.readValue(value));
                else
                    records.set(id, (String) name, RecordCodec.readValue(value));
            });
        });
        if (!old)
            map(in.get("progress"), "progress").forEach((key, values) -> {
                RecordId id = id(key);
                map(values, "the progress of " + key).forEach((name, value) ->
                    records.setProgress(id, (String) name, RecordCodec.readValue(value)));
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
