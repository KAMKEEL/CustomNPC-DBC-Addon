package kamkeel.npcdbc.migration;

import kamkeel.npcdbc.core.record.NumberTable;
import kamkeel.npcdbc.core.record.RecordStore;
import kamkeel.npcdbc.storage.FilePlayerStore;

import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Turns a 1.2.1 world into records and 2.0 player data. 1.2.1's files are only read. Whatever is converted already is
 * left as it is, so a second run changes nothing and a stopped one can be run again. Nothing calls it yet: the rollout
 * decides when.
 */
public final class Conversion {
    private Conversion() {
    }

    /**
     * @param world the world's folder, with {@code customnpcs/} and {@code playerdata/}
     * @param records loaded already, deletions included
     * @param datPlayerFiles CustomNPC+'s {@code DatFormat} setting: which of its player files it reads
     */
    public static Report run(Path world, RecordStore records, FilePlayerStore players, NumberTable numbers,
                             boolean datPlayerFiles) {
        Report report = new Report();
        OldWorld old = new OldWorld(world, report);
        if (!Files.isDirectory(old.customNpcs))
            return report;
        if (!numbers.usable()) {
            report.skipped("numbers.json", "nothing is converted while the number table can't be read");
            return report;
        }
        Ids ids = new Ids(numbers);
        DefinitionConversion definitions = new DefinitionConversion(old, records, ids, report);
        definitions.read();
        PlayerConversion holders = new PlayerConversion(old, ids, players, datPlayerFiles, report);
        holders.read();
        try {
            // Also the numbers that only players refer to.
            ids.save();
        } catch (IllegalArgumentException | IllegalStateException | UncheckedIOException e) {
            report.skipped("numbers.json", "nothing is converted, the old numbers can't be taken over: " + e.getMessage());
            return report;
        }
        definitions.write();
        holders.write();
        return report;
    }
}
