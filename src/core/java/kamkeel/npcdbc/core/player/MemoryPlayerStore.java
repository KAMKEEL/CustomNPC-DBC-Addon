package kamkeel.npcdbc.core.player;

import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordStore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

public final class MemoryPlayerStore implements PlayerStore {
    private final Map<UUID, PlayerSlots> players = new HashMap<>();
    private final List<Consumer<UUID>> listeners = new ArrayList<>();
    private final RecordStore records;

    public MemoryPlayerStore(RecordStore records) {
        this.records = records;
    }

    @Override
    public PlayerSlots slots(UUID player) {
        PlayerSlots saved = players.get(player);
        return saved == null ? new PlayerSlots() : saved.copy();
    }

    @Override
    public void write(UUID player, PlayerSlots slots) {
        players.put(player, slots.copy());
        listeners.forEach(listener -> listener.accept(player));
    }

    @Override
    public boolean isDeleted(RecordId id) {
        return records.isDeleted(id);
    }

    @Override
    public void listen(Consumer<UUID> listener) {
        listeners.add(listener);
    }
}
