package kamkeel.npcdbc.storage;

import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.record.InheritingResolver;
import kamkeel.npcdbc.core.record.NumberTable;

import java.io.File;
import java.util.function.Consumer;

/** The stores of the running server, in the world's {@code npcdbc/} folder. */
public final class WorldStorage {
    public static final String FOLDER = "npcdbc";

    private static FileRecordStore records;
    private static FilePlayerStore players;
    private static FileNumberTable numbers;

    private WorldStorage() {
    }

    public static void start(File world, Consumer<String> report) {
        start(world, NumberTable.Mode.MIGRATED, report);
    }

    public static void start(File world, NumberTable.Mode numberMode, Consumer<String> report) {
        File folder = new File(world, FOLDER);
        records = new FileRecordStore(folder, report);
        records.reload();
        players = new FilePlayerStore(folder, records, report);
        Content.start(records, players, new InheritingResolver(records));
        numbers = new FileNumberTable(folder, numberMode, report);
        numbers.reload();
        // A conversion of 1.2.1 data goes here, with NumberTable.migrate first: old numbers are taken before new ones are given.
        numbers.assign(records.all());
        // After the resolver, which must hear of a change first.
        records.listen(numbers);
        Content.numbers(numbers);
    }

    /** Reads everything from disk again. Does nothing while no server runs. */
    public static void reload() {
        if (records == null)
            return;
        // Before the records, whose reload gives new ones their numbers.
        numbers.reload();
        records.reload();
        players.reload();
    }

    public static void stop() {
        records = null;
        players = null;
        numbers = null;
        Content.stop();
    }
}
