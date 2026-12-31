package kamkeel.npcdbc.migration;

import kamkeel.npcdbc.core.form.FormBook;
import kamkeel.npcdbc.core.form.FormColor;
import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.player.PlayerCodec;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.core.player.PlayerSlots;
import kamkeel.npcdbc.core.record.NumberTable;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.Value;
import kamkeel.npcdbc.core.skill.SkillBook;
import kamkeel.npcdbc.form.CarriedState;
import kamkeel.npcdbc.storage.FileNumberTable;
import kamkeel.npcdbc.storage.FilePlayerStore;
import kamkeel.npcdbc.storage.FileRecordStore;
import net.minecraft.nbt.NBTTagCompound;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class PlayerConversionTest {
    private static final UUID PLAYER = UUID.fromString("55aa1ede-1517-348f-a14e-160da783ec73");

    @Rule
    public final TemporaryFolder temporary = new TemporaryFolder();

    private final List<String> storageReports = new ArrayList<>();
    private NumberTable numbers;
    private FilePlayerStore players;
    private File world;
    private boolean datPlayerFiles;

    private Report run() {
        File folder = new File(world, "npcdbc");
        FileRecordStore records = new FileRecordStore(folder, storageReports::add);
        records.reload();
        FileNumberTable table = new FileNumberTable(folder, NumberTable.Mode.MIGRATED, storageReports::add);
        table.reload();
        numbers = table;
        players = new FilePlayerStore(folder, records, storageReports::add);
        return Conversion.run(world.toPath(), records, players, numbers, datPlayerFiles);
    }

    private Report convert(String... fixtures) throws Exception {
        world = temporary.newFolder();
        for (String fixture : fixtures)
            OldFiles.unpack(fixture, world);
        return run();
    }

    private RecordId form(int number) {
        return numbers.id(ContentKind.FORM, number);
    }

    private RecordId aura(int number) {
        return numbers.id(ContentKind.AURA, number);
    }

    /** Both profile slots of the fixture, value by value: what 1.2.1 held for the player in each. */
    @Test
    public void everyProfileSlotIsConverted() throws Exception {
        Report report = convert("base");
        assertEquals("[]", report.of(Report.Kind.PASSED_OVER).toString());
        assertEquals("[]", report.of(Report.Kind.UNRESOLVED).toString());
        assertEquals("[]", report.of(Report.Kind.SKIPPED).toString());

        PlayerSlots slots = players.slots(PLAYER);
        assertTrue(slots.bound());
        assertEquals(0, slots.active());
        assertEquals("[0, 1]", slots.known().toString());

        PlayerRecords first = new PlayerRecords();
        for (int number = 1; number <= 4; number++)
            first.add(form(number));
        mastery(first, 1, 10.536269f);
        mastery(first, 2, 11.5f);
        mastery(first, 3, 12.5f);
        mastery(first, 4, 13.5f);
        first.setProgress(form(4), PlayerRecords.CARRIED_TIMER, Value.constant(600));
        colors(first, 4, 0x100000);
        first.select(FormBook.ACTIVE, form(1));
        first.select(FormBook.STACKED_FROM, form(1));
        first.select("form", form(4));
        // Chosen as well, but 1.2.1 transforms into the custom form.
        first.selectDbcForm("own.selectedDbcForm", 1);
        for (int i = 0; i < 4; i++)
            FormBook.putWheel(first, i, form(i + 1));
        FormBook.setWheelDbc(first, 5, 1);
        shared(first, 3);
        assertEquals(tree(first), tree(slots.get(0)));

        PlayerRecords second = new PlayerRecords();
        second.add(form(1));
        second.add(form(7));
        mastery(second, 1, 11.5f);
        mastery(second, 7, 12.5f);
        second.setProgress(form(7), PlayerRecords.CARRIED_TIMER, Value.constant(601));
        colors(second, 7, 0x200000);
        second.select(FormBook.ACTIVE, form(1));
        second.select(FormBook.STACKED_FROM, form(1));
        second.select("form", form(7));
        FormBook.putWheel(second, 0, form(1));
        FormBook.putWheel(second, 1, form(7));
        FormBook.setWheelDbc(second, 5, 1);
        shared(second, 4);
        assertEquals(tree(second), tree(slots.get(1)));
        assertEquals("[]", storageReports.toString());
    }

    private void mastery(PlayerRecords records, int form, float level) {
        records.setProgress(form(form), "mastery", Value.constant(level));
    }

    /** Hair, body, three more body parts, eyes and fur, counting up as the fixture gave them. */
    private void colors(PlayerRecords records, int form, int first) {
        FormColor[] parts = {FormColor.HAIR, FormColor.EYE, FormColor.BODY, FormColor.BODY_1, FormColor.BODY_2,
            FormColor.BODY_3, FormColor.FUR};
        for (int i = 0; i < parts.length; i++)
            FormBook.setColor(records, form(form), parts[i], first + i);
    }

    /** Auras, outline and skill, the same in both slots but the skill's level. */
    private void shared(PlayerRecords records, int skillLevel) {
        records.add(aura(1));
        records.add(aura(3));
        records.select("aura", aura(1));
        records.select("own.selectedAura", aura(3));
        RecordId outline = numbers.id(ContentKind.OUTLINE, 2);
        records.add(outline);
        records.select("outline", outline);
        records.set(numbers.id(ContentKind.SKILL, 2), SkillBook.LEVEL, Value.constant(skillLevel));
    }

    /** As the file has it, whatever order it was filled in. */
    private static String tree(PlayerRecords records) {
        return sorted(PlayerCodec.write(records)).toString();
    }

    private static Object sorted(Object tree) {
        if (!(tree instanceof Map))
            return tree;
        Map<String, Object> sorted = new TreeMap<>();
        ((Map<?, ?>) tree).forEach((key, value) -> sorted.put((String) key, sorted(value)));
        return sorted;
    }

    @Test
    public void aPlayerInATimedFormKeepsTheTimeLeft() throws Exception {
        convert("base");
        PlayerRecords records = players.slots(PLAYER).get(1);
        records.setCarriedHeat(12.5f);
        NBTTagCompound persisted = new NBTTagCompound();
        String id = form(7).toString();

        assertTrue(CarriedState.move(records, persisted));
        assertEquals(601, persisted.getCompoundTag("npcdbcFormTimers").getInteger(id));
        assertEquals(12.5f, persisted.getFloat("npcdbcFormHeat"), 0);
        assertNull(records.progress(form(7), PlayerRecords.CARRIED_TIMER));
        assertEquals(0, records.carriedHeat(), 0);
        assertFalse(CarriedState.move(records, persisted));
    }

    @Test
    public void whatTheTagsHoldAlreadyWins() throws Exception {
        convert("base");
        PlayerRecords records = players.slots(PLAYER).get(1);
        records.setCarriedHeat(12.5f);
        NBTTagCompound timers = new NBTTagCompound();
        timers.setInteger(form(7).toString(), 5);
        NBTTagCompound persisted = new NBTTagCompound();
        persisted.setTag("npcdbcFormTimers", timers);
        persisted.setFloat("npcdbcFormHeat", 3);

        assertTrue(CarriedState.move(records, persisted));
        assertEquals(5, persisted.getCompoundTag("npcdbcFormTimers").getInteger(form(7).toString()));
        assertEquals(3, persisted.getFloat("npcdbcFormHeat"), 0);
    }

    @Test
    public void carriedHeatIsSaved() {
        PlayerRecords records = new PlayerRecords();
        records.setCarriedHeat(7.5f);
        assertFalse(records.isEmpty());
        assertEquals(7.5f, PlayerCodec.read(PlayerCodec.write(records)).carriedHeat(), 0);
    }

    /** The .dat fixture's player file, under the whole world's other files without their profile. */
    private Report convertDat(boolean datSetting) throws Exception {
        world = temporary.newFolder();
        OldFiles.unpack("base", world);
        File json = new File(world, "customnpcs/playerdata/" + PLAYER + ".json");
        byte[] left = Files.readAllBytes(json.toPath());
        OldFiles.unpack("dat_player", world);
        // Without the profile, so that only the player files speak.
        Files.delete(new File(world, "customnpcs/profiles/" + PLAYER + ".dat").toPath());
        Files.write(json.toPath(), left);
        datPlayerFiles = datSetting;
        return run();
    }

    @Test
    public void theFormatCustomNpcsIsSetToIsRead() throws Exception {
        Report report = convertDat(true);
        assertTrue(report.of(Report.Kind.NOTE).toString().contains(PLAYER + ".json"));
        PlayerSlots slots = players.slots(PLAYER);
        assertFalse(slots.bound());
        assertFalse(slots.get(0).owned().isEmpty());

        report = convertDat(false);
        assertTrue(report.of(Report.Kind.NOTE).toString().contains(PLAYER + ".dat"));
    }

    @Test
    public void aConvertedPlayerWhoseDataIsGoneIsNotConvertedAgain() throws Exception {
        world = temporary.newFolder();
        OldFiles.unpack("base", world);
        Files.delete(new File(world, "customnpcs/profiles/" + PLAYER + ".dat").toPath());
        run();
        PlayerSlots empty = new PlayerSlots();
        players.write(PLAYER, empty);
        run();
        assertTrue(players.slots(PLAYER).get(0).isEmpty());
    }

    @Test
    public void oldFilesAreLeftAlone() throws Exception {
        world = temporary.newFolder();
        OldFiles.unpack("base", world);
        Map<String, String> before = files();
        run();
        assertEquals(before, files());
    }

    private Map<String, String> files() throws IOException {
        Map<String, String> files = new TreeMap<>();
        for (String folder : new String[]{"customnpcs", "playerdata"})
            collect(new File(world, folder), files);
        return files;
    }

    private void collect(File folder, Map<String, String> to) throws IOException {
        for (File file : folder.listFiles()) {
            if (file.isDirectory())
                collect(file, to);
            else
                to.put(file.getPath(), Arrays.toString(Files.readAllBytes(file.toPath())));
        }
    }
}
