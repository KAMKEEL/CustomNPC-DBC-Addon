package kamkeel.npcdbc.core.player;

import kamkeel.npcdbc.core.record.RecordId;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * Where players' records are kept, a set per profile slot. {@link #load} and {@link #save} are about the active slot,
 * which is all that most code knows of. Saving of any kind throws an unchecked exception if it can't be kept, such as
 * while the player's file is damaged.
 */
public interface PlayerStore {
    /** Every slot. Never null, the caller's own copy, with deleted records still in it. */
    PlayerSlots slots(UUID player);

    void write(UUID player, PlayerSlots slots);

    /** Whether a record was deleted, so that nothing of it is handed out. */
    boolean isDeleted(RecordId id);

    /** Told after each write, and about each player a reload may have changed. */
    void listen(Consumer<UUID> listener);

    /**
     * Never null. The caller gets its own copy, without deleted records, and saves it after changing it.
     */
    default PlayerRecords load(UUID player) {
        PlayerSlots slots = slots(player);
        PlayerRecords records = slots.get(slots.active());
        records.forget(this::isDeleted);
        return records;
    }

    default void save(UUID player, PlayerRecords records) {
        PlayerSlots slots = slots(player);
        slots.put(slots.active(), records);
        write(player, slots);
    }

    /** See {@link PlayerSlots#activate}. */
    default boolean activate(UUID player, int slot) {
        PlayerSlots slots = slots(player);
        if (!slots.activate(slot))
            return false;
        write(player, slots);
        return true;
    }

    /** See {@link PlayerSlots#copy(int, int)}. */
    default boolean copySlot(UUID player, int from, int to) {
        PlayerSlots slots = slots(player);
        if (!slots.copy(from, to))
            return false;
        write(player, slots);
        return true;
    }

    /** See {@link PlayerSlots#delete}. */
    default boolean deleteSlot(UUID player, int slot) {
        PlayerSlots slots = slots(player);
        if (!slots.delete(slot))
            return false;
        write(player, slots);
        return true;
    }
}
