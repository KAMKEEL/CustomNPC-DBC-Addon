package kamkeel.npcdbc.core.player;

import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.Value;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * What one player has of the records: which ones, numbers such as a level for each, and which are selected.
 */
public final class PlayerRecords {
    /** A selection slot that starts with this is nobody else's business, so it is not sent to other players. */
    public static final String PRIVATE = "own.";

    private final Map<RecordId, Map<String, Value>> owned = new LinkedHashMap<>();
    private final Map<String, RecordId> selected = new LinkedHashMap<>();

    public boolean owns(RecordId id) {
        return owned.containsKey(id);
    }

    public void add(RecordId id) {
        owned.computeIfAbsent(id, key -> new LinkedHashMap<>());
    }

    /** Forgets its values and selections too. */
    public void remove(RecordId id) {
        owned.remove(id);
        selected.values().removeIf(id::equals);
    }

    /** Null if the player does not have the record or the value. */
    public Value get(RecordId id, String name) {
        Map<String, Value> values = owned.get(id);
        return values == null ? null : values.get(name);
    }

    /** Also adds the record. */
    public void set(RecordId id, String name, Value value) {
        add(id);
        owned.get(id).put(name, value);
    }

    public Map<RecordId, Map<String, Value>> owned() {
        return Collections.unmodifiableMap(owned);
    }

    /** Null if the slot is empty. */
    public RecordId selected(String slot) {
        return selected.get(slot);
    }

    /** A null record empties the slot. */
    public void select(String slot, RecordId id) {
        if (id == null)
            selected.remove(slot);
        else
            selected.put(slot, id);
    }

    public Map<String, RecordId> selections() {
        return Collections.unmodifiableMap(selected);
    }

    /** For deleted records only. Data of a record that is merely missing stays. */
    public void forget(Predicate<RecordId> deleted) {
        owned.keySet().removeIf(deleted);
        selected.values().removeIf(deleted);
    }

    public PlayerRecords copy() {
        PlayerRecords copy = new PlayerRecords();
        owned.forEach((id, values) -> copy.owned.put(id, new LinkedHashMap<>(values)));
        copy.selected.putAll(selected);
        return copy;
    }
}
