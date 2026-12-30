package kamkeel.npcdbc.storage;

import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.record.InheritingResolver;

import java.io.File;
import java.util.function.Consumer;

/** The stores of the running server, in the world's {@code npcdbc/} folder. */
public final class WorldStorage {
    public static final String FOLDER = "npcdbc";

    private static FileRecordStore records;
    private static FilePlayerStore players;

    private WorldStorage() {
    }

    public static void start(File world, Consumer<String> report) {
        File folder = new File(world, FOLDER);
        records = new FileRecordStore(folder, report);
        records.reload();
        players = new FilePlayerStore(folder, records, report);
        Content.start(records, players, new InheritingResolver(records));
    }

    /** Reads everything from disk again. Does nothing while no server runs. */
    public static void reload() {
        if (records == null)
            return;
        records.reload();
        players.reload();
    }

    public static void stop() {
        records = null;
        players = null;
        Content.stop();
    }
}
