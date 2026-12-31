package kamkeel.npcdbc.core.player;

import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.Value;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * What one player has of the records: which ones, values such as a level for each, and which are selected. Apart from
 * that the player's progress with a record, such as mastery, which stays whether or not they have it.
 */
public final class PlayerRecords {
    /** A selection slot that starts with this is nobody else's business, so it is not sent to other players. */
    public static final String PRIVATE = "own.";

    /** Progress with a form: the ticks its timer had left in 1.2.1, until the server has taken them over. */
    public static final String CARRIED_TIMER = "carriedTimer";

    /** 1.2.1's form heat, until the server has taken it over. 0 for none. */
    private float carriedHeat;
    private final Map<RecordId, Map<String, Value>> owned = new LinkedHashMap<>();
    private final Map<RecordId, Map<String, Value>> progress = new LinkedHashMap<>();
    private final Map<String, RecordId> selected = new LinkedHashMap<>();
    /** Selection slots that hold one of DBC's forms instead of a record, by its number in {@code DBCForm}. */
    private final Map<String, Integer> dbcForms = new LinkedHashMap<>();

    public boolean isEmpty() {
        return owned.isEmpty() && progress.isEmpty() && selected.isEmpty() && dbcForms.isEmpty() && carriedHeat == 0;
    }

    public float carriedHeat() {
        return carriedHeat;
    }

    public void setCarriedHeat(float heat) {
        carriedHeat = heat;
    }

    public boolean owns(RecordId id) {
        return owned.containsKey(id);
    }

    public void add(RecordId id) {
        owned.computeIfAbsent(id, key -> new LinkedHashMap<>());
    }

    /** Forgets its values and selections too, but not the progress. */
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

    /** Null if there is none. */
    public Value progress(RecordId id, String name) {
        Map<String, Value> values = progress.get(id);
        return values == null ? null : values.get(name);
    }

    /** Does not add the record. A null value removes it. */
    public void setProgress(RecordId id, String name, Value value) {
        if (value != null) {
            progress.computeIfAbsent(id, key -> new LinkedHashMap<>()).put(name, value);
            return;
        }
        Map<String, Value> values = progress.get(id);
        if (values != null && values.remove(name) != null && values.isEmpty())
            progress.remove(id);
    }

    public Map<RecordId, Map<String, Value>> progress() {
        return Collections.unmodifiableMap(progress);
    }

    public Map<RecordId, Map<String, Value>> owned() {
        return Collections.unmodifiableMap(owned);
    }

    /** Null if the slot is empty. */
    public RecordId selected(String slot) {
        return selected.get(slot);
    }

    /** A null record empties the slot. A slot holds a record or a DBC form, never both. */
    public void select(String slot, RecordId id) {
        dbcForms.remove(slot);
        if (id == null)
            selected.remove(slot);
        else
            selected.put(slot, id);
    }

    public Map<String, RecordId> selections() {
        return Collections.unmodifiableMap(selected);
    }

    /** The DBC form in a selection slot, or -1. */
    public int dbcForm(String slot) {
        return dbcForms.getOrDefault(slot, -1);
    }

    /** As {@link #select}. A negative form, 1.2.1's -1 for none, takes a DBC form out and leaves a record. */
    public void selectDbcForm(String slot, int form) {
        if (form < 0) {
            dbcForms.remove(slot);
            return;
        }
        selected.remove(slot);
        dbcForms.put(slot, form);
    }

    public Map<String, Integer> dbcForms() {
        return Collections.unmodifiableMap(dbcForms);
    }

    /** For deleted records only. Data of a record that is merely missing stays. */
    public void forget(Predicate<RecordId> deleted) {
        owned.keySet().removeIf(deleted);
        progress.keySet().removeIf(deleted);
        selected.values().removeIf(deleted);
    }

    public PlayerRecords copy() {
        PlayerRecords copy = new PlayerRecords();
        owned.forEach((id, values) -> copy.owned.put(id, new LinkedHashMap<>(values)));
        progress.forEach((id, values) -> copy.progress.put(id, new LinkedHashMap<>(values)));
        copy.selected.putAll(selected);
        copy.dbcForms.putAll(dbcForms);
        copy.carriedHeat = carriedHeat;
        return copy;
    }
}
