package kamkeel.npcdbc.core.player;

import java.util.UUID;

/** Where players' records are kept. */
public interface PlayerStore {
    /**
     * Never null. The caller gets its own copy, without deleted records, and saves it after changing it.
     */
    PlayerRecords load(UUID player);

    void save(UUID player, PlayerRecords records);
}
