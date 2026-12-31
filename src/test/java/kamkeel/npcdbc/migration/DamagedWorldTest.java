package kamkeel.npcdbc.migration;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.NumberTable;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.Value;
import kamkeel.npcdbc.core.skill.SkillBook;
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
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The damaged copies of the 1.2.1 world, each converted twice. */
public class DamagedWorldTest {
    private static final UUID PLAYER = UUID.fromString("55aa1ede-1517-348f-a14e-160da783ec73");

    @Rule
    public final TemporaryFolder temporary = new TemporaryFolder();

    private final List<String> storageReports = new ArrayList<>();
    private FileRecordStore records;
    private NumberTable numbers;
    private FilePlayerStore players;
    private File world;

    /** The whole world, with the customnpcs folder of the damaged copy. */
    private Report convert(String fixture) throws Exception {
        world = temporary.newFolder();
        OldFiles.unpack("base", world);
        if (fixture != null) {
            delete(new File(world, "customnpcs"));
            OldFiles.unpack(fixture, world);
        }
        Report report = run();
        Map<String, String> first = written();
        Report again = run();
        assertEquals("a second run", first, written());
        assertEquals("a second run", "{}", counted(again).toString());
        return report;
    }

    private Report run() {
        File folder = new File(world, "npcdbc");
        records = new FileRecordStore(folder, storageReports::add);
        records.reload();
        FileNumberTable table = new FileNumberTable(folder, NumberTable.Mode.MIGRATED, storageReports::add);
        table.reload();
        numbers = table;
        players = new FilePlayerStore(folder, records, storageReports::add);
        return Conversion.run(world.toPath(), records, players, numbers, false);
    }

    /** What a run says it saved. */
    private static Map<String, Object> counted(Report report) {
        Map<String, Object> counted = new TreeMap<>();
        ((Map<?, ?>) report.tree().get("counts")).forEach((what, count) -> {
            if (!what.toString().contains("already converted"))
                counted.put(what.toString(), count);
        });
        return counted;
    }

    private static void delete(File file) {
        if (file.isDirectory())
            for (File inner : file.listFiles())
                delete(inner);
        assertTrue(file.delete());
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

    private ContentRecord record(ContentKind kind, String name) {
        return records.find(kind, ResourceKey.custom(name));
    }

    private static boolean says(Report report, Report.Kind kind, String... parts) {
        return report.of(kind).stream().anyMatch(line -> {
            for (String part : parts)
                if (!line.toString().contains(part))
                    return false;
            return true;
        });
    }

    private static Object value(ContentRecord record, String name) {
        Value value = record.fields().values().get(name);
        return value == null ? null : value.data();
    }

    @Test
    public void theWholeWorldTwice() throws Exception {
        Report report = convert(null);
        assertEquals("[]", report.of(Report.Kind.UNRESOLVED).toString());
        assertEquals("[]", report.of(Report.Kind.SKIPPED).toString());
    }

    @Test
    public void copiesGetNoNumberAndTheOriginalsKeepTheirs() throws Exception {
        Report report = convert("duplicate_ids");
        assertEquals(record(ContentKind.FORM, "fx_default").id(), numbers.id(ContentKind.FORM, 1));
        assertEquals(record(ContentKind.AURA, "fx_default").id(), numbers.id(ContentKind.AURA, 1));
        for (String copy : new String[]{"fx_copy", "fx_copy_in_category"}) {
            assertNotNull(record(ContentKind.FORM, copy));
            assertTrue(says(report, Report.Kind.NOTE, copy, "number"));
        }
        assertNotNull(record(ContentKind.AURA, "fx_copy"));
        assertEquals("[]", report.of(Report.Kind.SKIPPED).toString());
    }

    @Test
    public void referencesToMissingFilesAreKeptAndReported() throws Exception {
        Report report = convert("missing_files");
        assertNull(record(ContentKind.FORM, "fx_parent"));
        RecordId parent = numbers.id(ContentKind.FORM, 2);
        assertEquals(parent, value(record(ContentKind.FORM, "fx_full"), "previous"));
        assertTrue(players.slots(PLAYER).get(0).owns(parent));
        assertTrue(says(report, Report.Kind.UNRESOLVED, "form 2", "fx_parent"));
        assertTrue(says(report, Report.Kind.UNRESOLVED, "aura 2", "fx_secondary"));
        assertTrue(says(report, Report.Kind.UNRESOLVED, "outline 2", "fx_full"));
    }

    @Test
    public void aRenamedFormKeepsItsNumber() throws Exception {
        Report report = convert("renamed_form");
        assertEquals(record(ContentKind.FORM, "fx_b_target").id(), numbers.id(ContentKind.FORM, 5));
        assertTrue(says(report, Report.Kind.NOTE, "was named fx_a_target"));
        assertEquals("[]", report.of(Report.Kind.UNRESOLVED).toString());
    }

    @Test
    public void brokenMapsAreReplacedByTheirCopies() throws Exception {
        Report report = convert("broken_maps");
        assertTrue(says(report, Report.Kind.REPAIRED, "customforms.dat", ".dat_old"));
        assertEquals(record(ContentKind.FORM, "fx_stacker").id(), numbers.id(ContentKind.FORM, 7));
        assertEquals("[]", report.of(Report.Kind.UNRESOLVED).toString());
    }

    @Test
    public void oneBadValueIsRepairedAndTheRestKept() throws Exception {
        Report report = convert("bad_values");
        assertTrue(says(report, Report.Kind.REPAIRED, "colorType 99"));
        assertTrue(says(report, Report.Kind.REPAIRED, "formSize", "NaN"));
        assertEquals("[]", report.of(Report.Kind.SKIPPED).toString());
        assertEquals("[]", report.of(Report.Kind.UNRESOLVED).toString());
    }

    @Test
    public void overwrittenStacksStayGone() throws Exception {
        Report report = convert("lost_stacks");
        assertEquals("[]", report.of(Report.Kind.UNRESOLVED).toString());
        assertEquals("[]", report.of(Report.Kind.SKIPPED).toString());
    }

    @Test
    public void aLearnedSkillWithoutDefinitionKeepsItsLevel() throws Exception {
        Report report = convert("missing_skill");
        RecordId skill = numbers.id(ContentKind.SKILL, 2);
        assertNull(records.get(skill));
        PlayerRecords player = players.slots(PLAYER).get(0);
        assertEquals(3L, player.get(skill, SkillBook.LEVEL).data());
        assertTrue(says(report, Report.Kind.UNRESOLVED, "skill 2"));
    }
}
