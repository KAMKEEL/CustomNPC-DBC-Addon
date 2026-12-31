package kamkeel.npcdbc.core.player;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * A player's records for each profile slot, and which slot is active. DBC keeps them all; whoever manages profiles
 * says which is active. Until someone has, the data belongs to no slot and goes to the first one named active.
 */
public final class PlayerSlots {
    private final Map<Integer, PlayerRecords> slots = new TreeMap<>();
    private int active;
    private boolean bound;

    /** The number of the active slot, 0 until one was named. */
    public int active() {
        return active;
    }

    /** Whether a slot was ever named active. */
    public boolean bound() {
        return bound;
    }

    /** The slots with data, and the active one. */
    public Set<Integer> known() {
        Set<Integer> known = new TreeSet<>(slots.keySet());
        known.add(active);
        return Collections.unmodifiableSet(known);
    }

    /** Never null. A copy. */
    public PlayerRecords get(int slot) {
        PlayerRecords records = slots.get(slot);
        return records == null ? new PlayerRecords() : records.copy();
    }

    public void put(int slot, PlayerRecords records) {
        if (records.isEmpty())
            slots.remove(slot);
        else
            slots.put(slot, records.copy());
    }

    /** False if nothing changes. */
    public boolean activate(int slot) {
        if (bound && slot == active)
            return false;
        if (!bound) {
            PlayerRecords unbound = slots.remove(active);
            if (unbound != null)
                slots.put(slot, unbound);
            bound = true;
        }
        active = slot;
        return true;
    }

    /**
     * Replaces what {@code to} has. False, changing nothing, onto the active slot or itself, or while the data belongs
     * to no slot yet.
     */
    public boolean copy(int from, int to) {
        if (!bound || to == active || from == to)
            return false;
        put(to, get(from));
        return true;
    }

    /** False if there is nothing to delete; the active slot is never deleted. */
    public boolean delete(int slot) {
        return slot != active && slots.remove(slot) != null;
    }

    public PlayerSlots copy() {
        PlayerSlots copy = new PlayerSlots();
        slots.forEach((slot, records) -> copy.slots.put(slot, records.copy()));
        copy.active = active;
        copy.bound = bound;
        return copy;
    }
}
