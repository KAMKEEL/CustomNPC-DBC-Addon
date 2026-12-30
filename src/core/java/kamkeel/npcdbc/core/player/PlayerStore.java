package kamkeel.npcdbc.core.player;

import java.util.UUID;

/** Where players' records are kept. */
public interface PlayerStore {
    /**
     * Never null. The caller gets its own copy, without deleted records, and saves it after changing it.
     */
    PlayerRecords load(UUID player);

    /** Throws an unchecked exception if it can't be kept, such as while the player's file is damaged. */
    void save(UUID player, PlayerRecords records);
}
