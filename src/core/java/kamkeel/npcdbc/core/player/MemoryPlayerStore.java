package kamkeel.npcdbc.core.player;

import kamkeel.npcdbc.core.record.RecordStore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

public final class MemoryPlayerStore implements PlayerStore {
    private final Map<UUID, PlayerRecords> players = new HashMap<>();
    private final List<Consumer<UUID>> listeners = new ArrayList<>();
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
        listeners.forEach(listener -> listener.accept(player));
    }

    @Override
    public void listen(Consumer<UUID> listener) {
        listeners.add(listener);
    }
}
