package kamkeel.npcdbc.storage;

import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.core.record.ChildPolicy;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.Embed;
import kamkeel.npcdbc.core.record.EntryChange;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.RecordCodec;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.Value;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Collections;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class StorageTest {
    @Rule
    public final TemporaryFolder temporary = new TemporaryFolder();

    private final List<String> reports = new ArrayList<>();
    private final UUID player = UUID.randomUUID();

    private FileRecordStore records() {
        FileRecordStore store = new FileRecordStore(temporary.getRoot(), reports::add);
        store.reload();
        return store;
    }

    private FilePlayerStore players(FileRecordStore records) {
        return new FilePlayerStore(temporary.getRoot(), records, reports::add);
    }

    private File file(String path) {
        return new File(temporary.getRoot(), path);
    }

    private File formFile(String name) {
        return file("records/form/npcdbc/custom/" + name + ".json");
    }

    private File playerFile() {
        return file("players/" + player + ".json");
    }

    private static ContentRecord record(String name, RecordId parent) {
        Fields fields = Fields.builder().set("name", Value.constant(name)).build();
        return new ContentRecord(RecordId.random(), ContentKind.FORM, ResourceKey.custom(name), parent, fields);
    }

    private static void write(File file, String text) throws IOException {
        file.getParentFile().mkdirs();
        Files.write(file.toPath(), text.getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] read(File file) throws IOException {
        return Files.readAllBytes(file.toPath());
    }

    private static byte[] truncate(File file) throws IOException {
        byte[] whole = read(file);
        byte[] half = Arrays.copyOf(whole, whole.length / 2);
        Files.write(file.toPath(), half);
        return half;
    }

    @Test
    public void everyKindOfValueSurvivesARestart() {
        RecordId other = RecordId.random();
        Fields color = Fields.builder().set("color", Value.color(0xff00ff)).build();
        Fields fields = Fields.builder()
            .set("whole", Value.constant(3))
            .set("round", Value.constant(3.0))
            .set("large", Value.constant(Long.MAX_VALUE))
            .set("small", Value.constant(1.0e-9))
            .set("flag", Value.constant(true))
            .set("text", Value.constant("Kä <\"\\>"))
            .set("link", Value.reference(other))
            .set("formula", Value.reserved(Value.Kind.FORMULA, "a+1"))
            .change("layers", EntryChange.add("a", color))
            .change("layers", EntryChange.edit("b", color).first())
            .change("layers", EntryChange.add("c", color).after("a"))
            .change("layers", EntryChange.remove("d"))
            .embed("aura", Embed.of(other, color))
            .embed("outline", Embed.none())
            .build();
        ContentRecord record = new ContentRecord(RecordId.random(), ContentKind.FORM, ResourceKey.custom("a/b"), other, fields);
        records().put(record);

        ContentRecord loaded = records().get(record.id());

        assertEquals(RecordCodec.write(record), RecordCodec.write(loaded));
        assertEquals(fields.values(), loaded.fields().values());
        assertTrue(formFile("a/b").isFile());
        assertTrue(reports.isEmpty());
    }

    @Test
    public void playerDataSurvivesARestart() {
        FileRecordStore records = records();
        ContentRecord form = record("ssj", null);
        records.put(form);
        RecordId missing = RecordId.random();
        PlayerRecords data = new PlayerRecords();
        data.set(form.id(), "level", Value.constant(2));
        data.setProgress(form.id(), "mastery", Value.constant(2.5));
        data.setProgress(missing, "color.hair", Value.color(0x00ff00));
        data.add(missing);
        data.select("form", missing);
        data.selectDbcForm("own.formWheel3", 7);
        players(records).save(player, data);

        PlayerRecords loaded = players(records()).load(player);

        assertEquals(Value.constant(2), loaded.get(form.id(), "level"));
        assertEquals(data.progress(), loaded.progress());
        assertTrue(loaded.owns(missing));
        assertEquals(missing, loaded.selected("form"));
        assertEquals(7, loaded.dbcForm("own.formWheel3"));
        assertTrue(reports.isEmpty());
    }

    @Test
    public void deletedRecordsLeaveThePlayerAndStayDeleted() throws IOException {
        FileRecordStore records = records();
        ContentRecord root = record("root", null);
        ContentRecord child = record("child", root.id());
        records.put(root);
        records.put(child);
        PlayerRecords data = new PlayerRecords();
        data.add(root.id());
        players(records).save(player, data);
        byte[] rootFile = read(formFile("root"));

        records.delete(root.id(), ChildPolicy.PROMOTE);

        FileRecordStore restarted = records();
        assertNull(restarted.get(root.id()));
        assertTrue(restarted.isDeleted(root.id()));
        assertNull(restarted.get(child.id()).parent());
        assertFalse(players(restarted).load(player).owns(root.id()));
        assertArrayEquals(rootFile, read(formFile("root.json").getParentFile().toPath().resolve("root.json.bak").toFile()));
        assertTrue(reports.isEmpty());

        // The file comes back, say from a copy: it stays deleted and is left alone.
        write(formFile("root"), new String(rootFile, StandardCharsets.UTF_8));
        assertNull(records().get(root.id()));
        assertArrayEquals(rootFile, read(formFile("root")));
        assertEquals(1, reports.size());
    }

    @Test
    public void theOldContentIsKept() throws IOException {
        FileRecordStore records = records();
        ContentRecord record = record("ssj", null);
        records.put(record);
        byte[] first = read(formFile("ssj"));

        records.put(record.withFields(Fields.EMPTY));

        assertArrayEquals(first, read(new File(formFile("ssj").getPath() + ".bak")));
    }

    @Test
    public void aDamagedRecordCostsNothingElseAndIsNeverWrittenOver() throws IOException {
        FileRecordStore records = records();
        ContentRecord bad = record("bad", null);
        ContentRecord good = record("good", null);
        records.put(bad);
        records.put(good);
        byte[] half = truncate(formFile("bad"));

        FileRecordStore restarted = records();

        assertNull(restarted.get(bad.id()));
        assertNotNull(restarted.get(good.id()));
        assertEquals(1, reports.size());
        assertThrows(UncheckedIOException.class, () -> restarted.put(record("bad", null)));
        assertThrows(UncheckedIOException.class, () -> restarted.put(bad));
        assertArrayEquals(half, read(formFile("bad")));
    }

    @Test
    public void aRecordDamagedAfterLoadingIsNotWrittenOver() throws IOException {
        FileRecordStore records = records();
        ContentRecord record = record("ssj", null);
        records.put(record);
        byte[] half = truncate(formFile("ssj"));

        assertThrows(UncheckedIOException.class, () -> records.put(record.withFields(Fields.EMPTY)));
        assertEquals(record.fields().values(), records.get(record.id()).fields().values());
        records.delete(record.id(), ChildPolicy.CASCADE);
        assertArrayEquals(half, read(formFile("ssj")));
    }

    @Test
    public void allSortsOfBrokenFilesAreReported() throws IOException {
        String id = RecordId.random().toString();
        String start = "{\"format\":1,\"id\":\"" + id + "\",\"kind\":\"form\",\"key\":\"npcdbc:custom/x\",";
        String[] broken = {
            "", "[]", "null", "{}", start + "\"fields\":{}} {}", start + "\"fields\":{},\"new\":1}",
            start + "\"fields\":{},\"fields\":{}}", start + "\"fields\":{\"values\":{\"a\":{\"constant\":null}}}}",
            start + "\"fields\":{\"values\":{\"a\":{\"constant\":NaN}}}}",
            start + "\"fields\":{\"values\":{\"a\":{\"constant\":99999999999999999999}}}}",
            String.join("", java.util.Collections.nCopies(100000, "["))
        };
        for (int i = 0; i < broken.length; i++)
            write(formFile("broken" + i), broken[i]);
        Files.createDirectories(file("records/form").toPath());
        Files.write(formFile("latin").toPath(), new byte[]{'{', '"', (byte) 0xe9, '"', ':', '1', '}'});

        assertTrue(records().all().isEmpty());
        assertEquals(broken.length + 1, reports.size());
    }

    @Test
    public void aHandMadeFileKeepsItsPlace() throws IOException {
        ContentRecord record = record("ssj", null);
        records().put(record);
        String text = new String(read(formFile("ssj")), StandardCharsets.UTF_8);
        assertTrue(formFile("ssj").delete());
        File mine = file("records/my forms/Goku.json");
        // With the byte order mark some Windows editors add.
        write(mine, "\uFEFF" + text);

        FileRecordStore restarted = records();
        restarted.put(record.withFields(Fields.EMPTY));

        assertFalse(formFile("ssj").exists());
        assertTrue(records().get(record.id()).fields().values().isEmpty());
        restarted.delete(record.id(), ChildPolicy.CASCADE);
        assertFalse(mine.exists());
        assertTrue(reports.isEmpty());
    }

    @Test
    public void theFileInItsOwnPlaceWinsOverACopy() throws IOException {
        ContentRecord record = record("ssj", null);
        records().put(record);
        File copy = formFile("a copy of ssj");
        Files.copy(formFile("ssj").toPath(), copy.toPath());
        byte[] untouched = read(copy);

        FileRecordStore restarted = records();
        restarted.put(record.withFields(Fields.EMPTY));

        assertEquals(1, restarted.all().size());
        assertEquals(1, reports.size());
        assertArrayEquals(untouched, read(copy));
        assertTrue(records().get(record.id()).fields().values().isEmpty());
    }

    @Test
    public void aWrongChildIsRefusedAndNotItsParent() throws IOException {
        ContentRecord parent = record("z", null);
        records().put(parent);
        ContentRecord child = new ContentRecord(RecordId.random(), ContentKind.AURA, ResourceKey.custom("a"), parent.id(), Fields.EMPTY);
        write(file("records/aura/npcdbc/custom/a.json"), "{\"format\":1,\"id\":\"" + child.id()
            + "\",\"kind\":\"aura\",\"key\":\"npcdbc:custom/a\",\"parent\":\"" + parent.id() + "\",\"fields\":{}}");

        FileRecordStore restarted = records();

        assertNotNull(restarted.get(parent.id()));
        assertNull(restarted.get(child.id()));
        assertEquals(1, reports.size());
    }

    @Test
    public void reloadReadsTheDiskAgain() {
        FileRecordStore records = records();
        ContentRecord record = record("ssj", null);
        records.put(record);
        records.delete(record.id(), ChildPolicy.CASCADE);
        assertTrue(file("deletions/" + record.id() + ".json").delete());
        assertTrue(new File(formFile("ssj").getPath() + ".bak").renameTo(formFile("ssj")));

        records.reload();

        assertNotNull(records.get(record.id()));
        assertFalse(records.isDeleted(record.id()));
    }

    @Test
    public void savesAndReloadsAreToldToListeners() {
        FilePlayerStore players = players(records());
        List<UUID> told = new ArrayList<>();
        players.listen(told::add);
        UUID other = UUID.randomUUID();
        players.load(other);

        players.save(player, new PlayerRecords());
        assertEquals(Collections.singletonList(player), told);

        told.clear();
        players.reload();
        assertEquals(new HashSet<>(Arrays.asList(player, other)), new HashSet<>(told));
    }

    @Test
    public void aDamagedPlayerFileIsNeverWrittenOver() throws IOException {
        FileRecordStore records = records();
        PlayerRecords data = new PlayerRecords();
        data.add(RecordId.random());
        players(records).save(player, data);
        byte[] half = truncate(playerFile());
        UUID other = UUID.randomUUID();

        FilePlayerStore players = players(records);

        assertTrue(players.load(player).owned().isEmpty());
        players.load(player);
        assertEquals(1, reports.size());
        assertThrows(UncheckedIOException.class, () -> players.save(player, new PlayerRecords()));
        assertArrayEquals(half, read(playerFile()));
        players.save(other, data);
        assertEquals(data.owned(), players.load(other).owned());
    }

    @Test
    public void aFormat1PlayerFileKeepsItsMastery() throws IOException {
        RecordId form = RecordId.random();
        write(playerFile(), "{\"format\":1,\"owned\":{\"" + form
            + "\":{\"mastery\":{\"constant\":7.5},\"level\":{\"constant\":2}}},\"selected\":{}}");

        PlayerRecords loaded = players(records()).load(player);

        assertEquals(Value.constant(7.5), loaded.progress(form, "mastery"));
        assertNull(loaded.get(form, "mastery"));
        assertEquals(Value.constant(2), loaded.get(form, "level"));
    }

    @Test
    public void everyProfileSlotSurvivesARestart() {
        FileRecordStore records = records();
        RecordId form = RecordId.random(), other = RecordId.random();
        FilePlayerStore players = players(records);
        PlayerRecords first = new PlayerRecords();
        first.add(form);
        first.setProgress(form, "mastery", Value.constant(3));
        players.save(player, first);
        players.activate(player, 2);
        players.activate(player, 1);
        PlayerRecords second = new PlayerRecords();
        second.add(other);
        players.save(player, second);
        players.copySlot(player, 2, 5);

        FilePlayerStore restarted = players(records);

        assertEquals(1, restarted.slots(player).active());
        assertEquals(second.owned(), restarted.load(player).owned());
        assertEquals(first.progress(), restarted.slots(player).get(2).progress());
        assertEquals(first.owned(), restarted.slots(player).get(5).owned());
        assertTrue(restarted.deleteSlot(player, 5));
        assertFalse(restarted.deleteSlot(player, 1));
        assertEquals(new HashSet<>(Arrays.asList(1, 2)), players(records).slots(player).known());
    }

    @Test
    public void dataFromBeforeSlotsGoesToTheFirstActiveOne() throws IOException {
        RecordId form = RecordId.random();
        write(playerFile(), "{\"format\":1,\"owned\":{\"" + form + "\":{}},\"selected\":{}}");
        FilePlayerStore players = players(records());

        assertTrue(players.load(player).owns(form));
        assertFalse(players.slots(player).bound());
        // Nothing to copy from or to before there are slots, and a file with two of them couldn't be read
        assertFalse(players.copySlot(player, 0, 5));
        players.activate(player, 3);

        assertTrue(players.load(player).owns(form));
        assertEquals(Collections.singleton(3), players(records()).slots(player).known());
        players.activate(player, 0);
        assertTrue(players.load(player).isEmpty());
        assertTrue(players.slots(player).get(3).owns(form));
    }

    @Test
    public void aPlayerFileFromANewerVersionIsNeverWrittenOver() throws IOException {
        String newer = "{\"format\":9,\"owned\":{},\"selected\":{}}";
        write(playerFile(), newer);
        FilePlayerStore players = players(records());

        players.load(player);

        assertThrows(UncheckedIOException.class, () -> players.save(player, new PlayerRecords()));
        assertEquals(newer, new String(read(playerFile()), StandardCharsets.UTF_8));
    }

    @Test
    public void aFailedLoadBlocksSavingEvenOnceTheFileIsFineAgain() throws IOException {
        FileRecordStore records = records();
        PlayerRecords data = new PlayerRecords();
        data.add(RecordId.random());
        players(records).save(player, data);
        byte[] whole = read(playerFile());
        truncate(playerFile());
        FilePlayerStore players = players(records);
        PlayerRecords empty = players.load(player);
        Files.write(playerFile().toPath(), whole);

        assertThrows(UncheckedIOException.class, () -> players.save(player, empty));
        assertArrayEquals(whole, read(playerFile()));

        assertEquals(data.owned(), players.load(player).owned());
        players.save(player, data);
    }

    @Test
    public void aBrokenDeletionCostsNothingElse() throws IOException {
        FileRecordStore records = records();
        ContentRecord bad = record("bad", null);
        ContentRecord gone = record("gone", null);
        ContentRecord kept = record("kept", null);
        records.put(bad);
        records.put(gone);
        records.put(kept);
        PlayerRecords data = new PlayerRecords();
        data.add(bad.id());
        data.add(gone.id());
        players(records).save(player, data);
        records.delete(bad.id(), ChildPolicy.CASCADE);
        records.delete(gone.id(), ChildPolicy.CASCADE);
        File deletion = file("deletions/" + bad.id() + ".json");
        byte[] half = truncate(deletion);

        FileRecordStore restarted = records();
        PlayerRecords loaded = players(restarted).load(player);

        assertTrue(restarted.isDeleted(gone.id()));
        assertNotNull(restarted.get(kept.id()));
        assertTrue(loaded.owns(bad.id()));
        assertFalse(loaded.owns(gone.id()));
        assertArrayEquals(half, read(deletion));
        assertEquals(1, reports.size());
    }

    @Test
    public void textThatCannotBeWrittenAsItIsIsRefused() {
        FileRecordStore records = records();
        ContentRecord record = record("ssj", null);
        Fields half = Fields.builder().set("name", Value.constant("\uD83D")).build();

        assertThrows(UncheckedIOException.class, () -> records.put(record.withFields(half)));
        assertNull(records.get(record.id()));
        assertFalse(formFile("ssj").exists());
    }

    @Test
    public void aServerStartsAndStops() {
        WorldStorage.start(temporary.getRoot(), reports::add);
        ContentRecord record = record("ssj", null);
        Content.records().put(record);
        WorldStorage.stop();
        assertNull(Content.records());

        WorldStorage.start(temporary.getRoot(), reports::add);
        WorldStorage.reload();
        assertNotNull(Content.records().get(record.id()));
        assertTrue(file("npcdbc/records/form/npcdbc/custom/ssj.json").isFile());
        assertNotNull(Content.resolver().resolve(record.id()));
        WorldStorage.stop();
    }

    @Test
    public void nothingIsCreatedUntilSomethingIsSaved() {
        WorldStorage.start(temporary.getRoot(), reports::add);
        Content.players().load(player);
        WorldStorage.stop();

        assertEquals(0, temporary.getRoot().list().length);
    }
}
