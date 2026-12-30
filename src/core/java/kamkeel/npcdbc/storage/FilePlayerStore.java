package kamkeel.npcdbc.storage;

import kamkeel.npcdbc.core.player.PlayerCodec;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.core.player.PlayerStore;
import kamkeel.npcdbc.core.record.RecordStore;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * One file per player, written on each save. A damaged file reads as a player without records and can't be
 * saved over, until a load succeeds or after {@link #reload}. Server thread only.
 */
public final class FilePlayerStore implements PlayerStore {
    private final Path folder;
    private final RecordStore records;
    private final Consumer<String> report;
    private final Map<UUID, PlayerRecords> cache = new HashMap<>();
    private final Set<UUID> reported = new HashSet<>();

    private final List<Consumer<UUID>> listeners = new ArrayList<>();

    public FilePlayerStore(File folder, RecordStore records, Consumer<String> report) {
        this.folder = folder.toPath().resolve("players");
        this.records = records;
        this.report = report;
    }

    /** Reads the files again when they are next asked for. */
    public void reload() {
        Set<UUID> known = new HashSet<>(cache.keySet());
        known.addAll(reported);
        cache.clear();
        reported.clear();
        known.forEach(this::changed);
    }

    @Override
    public void listen(Consumer<UUID> listener) {
        listeners.add(listener);
    }

    private void changed(UUID player) {
        listeners.forEach(listener -> listener.accept(player));
    }

    private Path file(UUID player) {
        return folder.resolve(player + ".json");
    }

    @Override
    public PlayerRecords load(UUID player) {
        PlayerRecords saved = cache.get(player);
        if (saved == null) {
            Path file = file(player);
            try {
                saved = Files.notExists(file) ? new PlayerRecords() : PlayerCodec.read(JsonFiles.read(file));
                cache.put(player, saved);
                reported.remove(player);
            } catch (IOException | RuntimeException e) {
                if (reported.add(player))
                    report.accept("Damaged player file, left as it is: " + file + " (" + e.getMessage() + "). The version before it may be in " + JsonFiles.backup(file).getFileName());
                saved = new PlayerRecords();
            }
        }
        PlayerRecords loaded = saved.copy();
        loaded.forget(records::isDeleted);
        return loaded;
    }

    @Override
    public void save(UUID player, PlayerRecords data) {
        Path file = file(player);
        try {
            // What the caller holds may come from the failed load, and would replace a file that is fine again.
            if (reported.contains(player))
                throw new IOException("It could not be read when it was last asked for");
            if (!Files.notExists(file))
                PlayerCodec.read(JsonFiles.read(file));
            JsonFiles.write(file, PlayerCodec.write(data));
        } catch (IOException e) {
            throw new UncheckedIOException("Can't save " + file, e);
        } catch (IllegalArgumentException e) {
            throw new UncheckedIOException("Can't save " + file, new IOException("It is damaged: " + e.getMessage(), e));
        }
        cache.put(player, data.copy());
        changed(player);
    }
}
