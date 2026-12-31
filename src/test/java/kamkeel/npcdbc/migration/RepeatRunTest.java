package kamkeel.npcdbc.migration;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.record.ChildPolicy;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.NumberTable;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.storage.FileNumberTable;
import kamkeel.npcdbc.storage.FilePlayerStore;
import kamkeel.npcdbc.storage.FileRecordStore;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/** Runs over data that an earlier run, or 2.0 itself, has written. */
public class RepeatRunTest {
    @Rule
    public final TemporaryFolder temporary = new TemporaryFolder();

    private final List<String> storageReports = new ArrayList<>();
    private FileRecordStore records;
    private NumberTable numbers;
    private File world;

    /** With forms that are copies and have no number of their own. */
    private void unpack() throws IOException {
        world = temporary.newFolder();
        OldFiles.unpack("base", world);
        OldFiles.unpack("duplicate_ids", world);
    }

    private void load() {
        File folder = new File(world, "npcdbc");
        records = new FileRecordStore(folder, storageReports::add);
        records.reload();
        FileNumberTable table = new FileNumberTable(folder, NumberTable.Mode.MIGRATED, storageReports::add);
        table.reload();
        numbers = table;
    }

    private Report run() {
        load();
        return Conversion.run(world.toPath(), records, new FilePlayerStore(new File(world, "npcdbc"), records, storageReports::add), numbers, false);
    }

    private ContentRecord form(String name) {
        return records.find(ContentKind.FORM, ResourceKey.custom(name));
    }

    @Test
    public void aSecondRunChangesNothing() throws Exception {
        unpack();
        run();
        Map<String, String> first = written();
        Report report = run();
        assertEquals(first, written());
        assertEquals(0, report.count("forms"));
        assertEquals("[]", storageReports.toString());
    }

    @Test
    public void aDeletedRecordStaysDeleted() throws Exception {
        unpack();
        run();
        // One with a number, and a copy without.
        for (String name : new String[]{"fx_child", "fx_copy"}) {
            RecordId id = form(name).id();
            records.delete(id, ChildPolicy.CASCADE);
            run();
            assertNull(name, form(name));
            assertNull(name, records.get(id));
        }
    }

    @Test
    public void aRecordOfTheSameKeyIsKeptAndNotTakenForTheOldOne() throws Exception {
        unpack();
        load();
        ContentRecord own = new ContentRecord(RecordId.random(), ContentKind.FORM, ResourceKey.custom("fx_child"), null,
            Fields.EMPTY);
        records.put(own);
        run();

        assertEquals(Fields.EMPTY.values(), records.get(own.id()).fields().values());
        RecordId converted = numbers.id(ContentKind.FORM, 3);
        assertNotEquals(own.id(), converted);
        assertNotNull(records.get(converted));
    }

    private Map<String, String> written() throws IOException {
        Map<String, String> files = new TreeMap<>();
        collect(new File(world, "npcdbc"), files);
        return files;
    }

    private void collect(File folder, Map<String, String> to) throws IOException {
        for (File file : folder.listFiles()) {
            if (file.isDirectory())
                collect(file, to);
            else
                to.put(file.getPath(), new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
        }
    }
}
