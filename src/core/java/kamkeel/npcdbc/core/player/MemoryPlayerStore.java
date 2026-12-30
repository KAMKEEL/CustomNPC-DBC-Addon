package kamkeel.npcdbc.core.player;

import kamkeel.npcdbc.core.record.RecordStore;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class MemoryPlayerStore implements PlayerStore {
    private final Map<UUID, PlayerRecords> players = new HashMap<>();
    private final RecordStore records;

    public MemoryPlayerStore(RecordStore records) {
        this.records = records;
    }

    @Override
    public PlayerRecords load(UUID player) {
        PlayerRecords saved = players.get(player);
        PlayerRecords loaded = saved == null ? new PlayerRecords() : saved.copy();
        loaded.forget(records::isDeleted);
        return loaded;
    }

    @Override
    public void save(UUID player, PlayerRecords data) {
        players.put(player, data.copy());
    }
}
