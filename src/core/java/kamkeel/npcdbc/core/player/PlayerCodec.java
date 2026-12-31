package kamkeel.npcdbc.core.player;

import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.core.record.RecordCodec;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.Value;

import java.util.Arrays;
import java.util.List;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;

/** A player's records as a tree, as {@link RecordCodec} does for a record. */
public final class PlayerCodec {
    public static final int FORMAT = 2;

    private PlayerCodec() {
    }

    /** The records of one slot, which is what a client is told. */
    public static Map<String, Object> write(PlayerRecords records) {
        Map<String, Object> selected = new LinkedHashMap<>();
        records.selections().forEach((slot, id) -> selected.put(slot, id.toString()));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("owned", writeValues(records.owned()));
        out.put("progress", writeValues(records.progress()));
        out.put("selected", selected);
        if (!records.dbcForms().isEmpty())
            out.put("dbcForms", new LinkedHashMap<>(records.dbcForms()));
        if (records.carriedHeat() != 0)
            out.put("carriedHeat", (double) records.carriedHeat());
        return out;
    }

    /** A player's file. */
    public static Map<String, Object> writeFile(PlayerSlots player) {
        Map<String, Object> slots = new LinkedHashMap<>();
        for (int slot : player.known())
            slots.put(Integer.toString(slot), write(player.get(slot)));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("format", FORMAT);
        if (player.bound())
            out.put("active", player.active());
        out.put("slots", slots);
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
        List<String> expected = new ArrayList<>(Arrays.asList("owned", "progress", "selected"));
        for (String optional : new String[]{"dbcForms", "carriedHeat"})
            if (in.containsKey(optional))
                expected.add(optional);
        keys(in, expected.toArray(new String[0]));
        PlayerRecords records = new PlayerRecords();
        if (in.containsKey("carriedHeat")) {
            if (!(in.get("carriedHeat") instanceof Number heat) || !Float.isFinite(heat.floatValue()))
                throw new IllegalArgumentException("Not an amount of heat: " + in.get("carriedHeat"));
            records.setCarriedHeat(heat.floatValue());
        }
        readOwned(records, in, false);
        if (in.containsKey("dbcForms"))
            map(in.get("dbcForms"), "dbcForms").forEach((slot, form) -> {
                if (!(form instanceof Number number) || number.doubleValue() != number.intValue() || number.intValue() < 0
                    || records.selections().containsKey(slot))
                    throw new IllegalArgumentException("Not a DBC form for " + slot + ": " + form);
                records.selectDbcForm((String) slot, number.intValue());
            });
        map(in.get("progress"), "progress").forEach((key, values) -> {
            RecordId id = id(key);
            map(values, "the progress of " + key).forEach((name, value) ->
                records.setProgress(id, (String) name, RecordCodec.readValue(value)));
        });
        return records;
    }

    /** As {@link #read}. A file of format 1 has no slots. */
    public static PlayerSlots readFile(Object tree) {
        Map<?, ?> in = map(tree, "a player file");
        Object format = in.get("format");
        double version = format instanceof Number number ? number.doubleValue() : 0;
        PlayerSlots player = new PlayerSlots();
        if (version == 1) {
            keys(in, "format", "owned", "selected");
            PlayerRecords records = new PlayerRecords();
            readOwned(records, in, true);
            player.put(0, records);
            return player;
        }
        if (version != FORMAT)
            throw new IllegalArgumentException("Unknown player format " + format);
        if (in.containsKey("active")) {
            keys(in, "format", "active", "slots");
            player.activate(slot(in.get("active")));
        } else {
            keys(in, "format", "slots");
        }
        map(in.get("slots"), "slots").forEach((key, records) -> {
            int slot = slot(key);
            if (!player.bound() && slot != 0)
                throw new IllegalArgumentException("A file without an active slot has only slot 0, not " + slot);
            player.put(slot, read(records));
        });
        return player;
    }

    private static void readOwned(PlayerRecords records, Map<?, ?> in, boolean old) {
        map(in.get("owned"), "owned").forEach((key, values) -> {
            RecordId id = id(key);
            records.add(id);
            map(values, "the values of " + key).forEach((name, value) -> {
                // Format 1 kept mastery among the values of owned records
                if (old && RecordForm.LEVEL.equals(name))
                    records.setProgress(id, (String) name, RecordCodec.readValue(value));
                else
                    records.set(id, (String) name, RecordCodec.readValue(value));
            });
        });
        map(in.get("selected"), "selected").forEach((slot, id) -> records.select((String) slot, id(id)));
    }

    private static void keys(Map<?, ?> in, String... keys) {
        if (!in.keySet().equals(new HashSet<>(Arrays.asList(keys))))
            throw new IllegalArgumentException("Expected " + String.join(", ", keys) + ", not " + in.keySet());
    }

    private static int slot(Object number) {
        try {
            // Written one way only, so that two keys can't name one slot
            if (number instanceof String text && Integer.toString(Integer.parseInt(text)).equals(text))
                return Integer.parseInt(text);
            if (number instanceof Number value && value.doubleValue() == value.intValue())
                return value.intValue();
        } catch (NumberFormatException e) {
            // Falls through to the report below
        }
        throw new IllegalArgumentException("Not a profile slot: " + number);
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
