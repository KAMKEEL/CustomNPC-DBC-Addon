package kamkeel.npcdbc.storage;

import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.record.ChildPolicy;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.NumberTable;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordStore;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class NumberTableTest {
    @Rule
    public final TemporaryFolder temporary = new TemporaryFolder();

    private final List<String> reports = new ArrayList<>();
    private final RecordStore records = new RecordStore();

    private FileNumberTable table(NumberTable.Mode mode) {
        FileNumberTable table = new FileNumberTable(temporary.getRoot(), mode, reports::add);
        table.reload();
        records.listen(table);
        return table;
    }

    private File file() {
        return new File(temporary.getRoot(), "numbers.json");
    }

    private static ContentRecord record(ContentKind kind, String name) {
        return new ContentRecord(RecordId.random(), kind, ResourceKey.custom(name), null, Fields.EMPTY);
    }

    private RecordId put(ContentKind kind, String name) {
        ContentRecord record = record(kind, name);
        records.put(record);
        return record.id();
    }

    @Test
    public void eachKindCountsOnItsOwnAndNeverReuses() {
        NumberTable table = table(NumberTable.Mode.ALWAYS);
        RecordId first = put(ContentKind.FORM, "first"), second = put(ContentKind.FORM, "second");
        RecordId aura = put(ContentKind.AURA, "aura"), overlay = put(ContentKind.OVERLAY, "overlay");
        assertEquals(1, table.number(ContentKind.FORM, first));
        assertEquals(2, table.number(ContentKind.FORM, second));
        assertEquals(1, table.number(ContentKind.AURA, aura));
        assertEquals(-1, table.number(ContentKind.OVERLAY, overlay));

        records.put(records.get(second).withFields(Fields.EMPTY));
        records.delete(second, ChildPolicy.CASCADE);
        NumberTable again = table(NumberTable.Mode.ALWAYS);
        assertEquals(second, again.id(ContentKind.FORM, 2));
        assertEquals(3, again.number(ContentKind.FORM, put(ContentKind.FORM, "second")));
        assertTrue(reports.toString(), reports.isEmpty());
    }

    @Test
    public void theModeDecidesForNewRecords() {
        NumberTable never = table(NumberTable.Mode.NEVER);
        NumberTable unmigrated = table(NumberTable.Mode.MIGRATED);
        RecordId id = put(ContentKind.FORM, "form");
        assertEquals(-1, never.number(ContentKind.FORM, id));
        assertEquals(-1, unmigrated.number(ContentKind.FORM, id));
        assertFalse(file().exists());
        assertEquals(NumberTable.Mode.ALWAYS, NumberTable.Mode.of(" Always "));
        assertEquals(NumberTable.Mode.MIGRATED, NumberTable.Mode.of("yes"));
    }

    @Test
    public void migratedContentKeepsItsNumbersInEveryMode() throws IOException {
        NumberTable table = table(NumberTable.Mode.MIGRATED);
        RecordId old = RecordId.random();
        Map<ContentKind, Map<Integer, RecordId>> numbers =
            Collections.singletonMap(ContentKind.FORM, Collections.singletonMap(4, old));
        table.migrate(numbers, Collections.singletonMap(ContentKind.FORM, 9));
        byte[] written = Files.readAllBytes(file().toPath());
        table.migrate(numbers, Collections.singletonMap(ContentKind.FORM, 9));
        assertArrayEquals(written, Files.readAllBytes(file().toPath()));

        assertThrows(IllegalArgumentException.class, () -> table.migrate(Collections.singletonMap(ContentKind.FORM,
            Collections.singletonMap(4, RecordId.random())), Collections.emptyMap()));
        assertArrayEquals(written, Files.readAllBytes(file().toPath()));

        NumberTable never = table(NumberTable.Mode.NEVER);
        assertTrue(never.migrated());
        assertEquals(old, never.id(ContentKind.FORM, 4));
        NumberTable migrated = table(NumberTable.Mode.MIGRATED);
        assertEquals(10, migrated.number(ContentKind.FORM, put(ContentKind.FORM, "new")));
        assertEquals(1, migrated.number(ContentKind.SKILL, put(ContentKind.SKILL, "skill")));
    }

    @Test
    public void aDamagedOrMissingTableIsLeftAlone() throws IOException {
        NumberTable table = table(NumberTable.Mode.ALWAYS);
        put(ContentKind.FORM, "first");
        put(ContentKind.FORM, "second");
        records.unlisten(table);

        Files.write(file().toPath(), "{".getBytes(StandardCharsets.UTF_8));
        NumberTable damaged = table(NumberTable.Mode.ALWAYS);
        assertFalse(damaged.usable());
        assertEquals(-1, damaged.number(ContentKind.FORM, put(ContentKind.FORM, "third")));
        assertNull(damaged.id(ContentKind.FORM, 1));
        assertThrows(IllegalStateException.class, () -> damaged.migrate(Collections.emptyMap(), Collections.emptyMap()));
        assertEquals("{", new String(Files.readAllBytes(file().toPath()), StandardCharsets.UTF_8));
        records.unlisten(damaged);

        assertTrue(file().delete());
        assertFalse(table(NumberTable.Mode.ALWAYS).usable());
        assertFalse(file().exists());
        assertEquals(2, reports.size());
    }

    @Test
    public void theWorldNumbersItsRecordsAsTheyAreLoaded() {
        try {
            WorldStorage.start(temporary.getRoot(), NumberTable.Mode.ALWAYS, reports::add);
            ContentRecord record = record(ContentKind.FORM, "form");
            Content.records().put(record);
            assertEquals(1, Content.numbers().number(ContentKind.FORM, record.id()));
            WorldStorage.stop();
            assertNull(Content.numbers());

            WorldStorage.start(temporary.getRoot(), NumberTable.Mode.ALWAYS, reports::add);
            WorldStorage.reload();
            assertEquals(1, Content.numbers().number(ContentKind.FORM, record.id()));
            assertEquals(1, Content.numbers().last(ContentKind.FORM));
        } finally {
            WorldStorage.stop();
        }
        assertTrue(reports.toString(), reports.isEmpty());
    }
}
