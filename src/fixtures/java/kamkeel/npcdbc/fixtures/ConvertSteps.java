package kamkeel.npcdbc.fixtures;

import kamkeel.npcdbc.data.form.FormMasteryLinkData;
import kamkeel.npcdbc.data.form.Form;
import kamkeel.npcdbc.controllers.FormController;
import java.util.HashMap;
import JinRyuu.JRMCore.JRMCoreComTickH;
import cpw.mods.fml.relauncher.ReflectionHelper;
import kamkeel.npcdbc.config.ConfigDBCGeneral;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.form.FormBook;
import kamkeel.npcdbc.core.form.FormColor;
import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.core.record.NumberTable;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.Value;
import kamkeel.npcdbc.core.skill.SkillBook;
import kamkeel.npcdbc.data.PlayerDBCInfo;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.data.form.FormDisplay;
import kamkeel.npcdbc.form.PlayerForms;
import kamkeel.npcdbc.migration.Conversion;
import kamkeel.npcdbc.migration.Report;
import kamkeel.npcdbc.storage.FileNumberTable;
import kamkeel.npcdbc.storage.FilePlayerStore;
import kamkeel.npcdbc.storage.FileRecordStore;
import kamkeel.npcdbc.util.DBCUtils;
import kamkeel.npcdbc.util.PlayerDataUtil;
import kamkeel.npcs.controllers.ProfileController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * Plays a copy of the 1.2.1 base world after {@link Conversion}, against what 1.2.1's own classes read from its files.
 * <p>
 * {@code convert} converts and only looks, so the world can be played by hand afterwards. {@code convertplay} puts the
 * player into the timed form with heat first and plays with it. {@code convertold} is the same player under the old
 * system, not converted, to compare both.
 */
class ConvertSteps {
    private static final int TIMED = 4;
    private static final int TIMER = 600;
    private static final float HEAT = 150;

    private static String contentSystem;

    private final EntityPlayerMP player;
    private final List<String> report;
    private final List<FixtureSteps.Step> steps = new ArrayList<>();

    ConvertSteps(EntityPlayerMP player, List<String> report) {
        this.player = player;
        this.report = report;
    }

    static boolean handles(String mode) {
        return mode.startsWith("convert");
    }

    /** Before the world is opened: what the mode changes in the copy, and the conversion. */
    static void prepare(File world, String mode, List<String> report) {
        if (contentSystem == null)
            contentSystem = ConfigDBCGeneral.CONTENT_SYSTEM;
        ConfigDBCGeneral.CONTENT_SYSTEM = !handles(mode) ? contentSystem : mode.equals("convertold") ? "old" : "new";
        if (!handles(mode))
            return;
        // DBC counts the ticks for its passive mastery across worlds, so after another world a gain, which also raises
        // the linked form, could land before the mastery is compared
        ReflectionHelper.setPrivateValue(JRMCoreComTickH.class, null, 0, "tick");
        try {
            if (!mode.equals("convert"))
                intoTheTimedForm(world);
            if (mode.equals("convertold"))
                return;
            File folder = new File(world, "npcdbc");
            if (folder.exists())
                throw new IllegalStateException("the copy has 2.0 data already: " + folder);
            FileRecordStore records = new FileRecordStore(folder, line -> report.add("ERROR storage: " + line));
            records.reload();
            FileNumberTable numbers = new FileNumberTable(folder, NumberTable.Mode.MIGRATED,
                line -> report.add("ERROR storage: " + line));
            numbers.reload();
            Report result = Conversion.run(world.toPath(), records,
                new FilePlayerStore(folder, records, line -> report.add("ERROR storage: " + line)), numbers, false);
            result.tree().forEach((key, value) -> report.add("      conversion " + key + ": " + value));
            // The base world is sound, so nothing in it may be left out, mended or unfound
            for (Report.Kind kind : new Report.Kind[]{Report.Kind.SKIPPED, Report.Kind.REPAIRED, Report.Kind.UNRESOLVED})
                result.of(kind).forEach(line -> report.add("ERROR " + line));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void intoTheTimedForm(File world) throws IOException {
        File[] files = new File(world, "customnpcs/playerdata").listFiles((folder, name) -> name.endsWith(".json"));
        File json = files[0];
        String text = new String(Files.readAllBytes(json.toPath()), StandardCharsets.UTF_8);
        String changed = text.replace("\"CurrentForm\": 1,", "\"CurrentForm\": " + TIMED + ",");
        if (changed.equals(text))
            throw new IllegalStateException("the player of the base world is not in form 1: " + json);
        Files.write(json.toPath(), changed.getBytes(StandardCharsets.UTF_8));

        // A single-player world reads its player from level.dat, the conversion the player's own file
        String uuid = json.getName().substring(0, json.getName().length() - ".json".length());
        for (File file : new File[]{new File(world, "playerdata/" + uuid + ".dat"), new File(world, "level.dat")}) {
            NBTTagCompound nbt = read(file);
            NBTTagCompound player = file.getName().equals("level.dat")
                ? nbt.getCompoundTag("Data").getCompoundTag("Player") : nbt;
            NBTTagCompound persisted = player.getCompoundTag("ForgeData").getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
            persisted.setFloat("addonCurrentHeat", HEAT);
            // With a skin of DBC's own, or a form's hair and body colors don't show
            String dna = persisted.getString("jrmcDNS");
            persisted.setString("jrmcDNS", dna.substring(0, 13) + "1" + dna.substring(14));
            try (OutputStream out = Files.newOutputStream(file.toPath())) {
                CompressedStreamTools.writeCompressed(nbt, out);
            }
        }
    }

    private static NBTTagCompound read(File file) throws IOException {
        try (InputStream in = Files.newInputStream(file.toPath())) {
            return CompressedStreamTools.readCompressed(in);
        }
    }

    List<FixtureSteps.Step> forMode(String mode) {
        if (mode.equals("convert")) {
            step("data arrives", this::arrived);
            step("client", () -> LooksSteps.client(this::arrivedOnTheClient));
            return steps;
        }
        boolean old = mode.equals("convertold");
        if (!old) {
            step("data arrives", this::arrived);
            step("client", () -> LooksSteps.client(this::arrivedOnTheClient));
        }
        step("timed form", () -> state(old));
        step("front", () -> LooksSteps.client(() -> LooksSteps.camera(2, true)));
        step("back", () -> LooksSteps.client(() -> {
            LooksSteps.save(mode + "_front.png");
            LooksSteps.camera(1, true);
        }));
        step("view done", () -> LooksSteps.client(() -> {
            LooksSteps.save(mode + "_back.png");
            LooksSteps.camera(0, false);
        }));
        step("timed form later", () -> state(old));
        if (old)
            return steps;
        step("leave", () -> leave(TIMED));
        step("base", () -> measure(false));
        step("enter", () -> enter(TIMED));
        step("in it again", () -> state(false));
        step("leave again", () -> leave(TIMED));
        step("select form 1", () -> select(1));
        step("enter form 1", () -> enter(1));
        step("leave form 1", () -> leave(1));
        step("slot 1", () -> slot(1));
        step("slot 1 arrives", this::arrived);
        step("slot 1 client", () -> LooksSteps.client(this::arrivedOnTheClient));
        step("slot 0", () -> slot(0));
        step("slot 0 size", () -> measure(false));
        step("levels made apart", this::madeApart);
        step("away to slot 1", () -> slot(1));
        step("linked on a profile change", this::loadedLinked);
        step("slot 0 again", () -> {
            check("back in slot 0, with its forms", records().owns(id(ContentKind.FORM, TIMED)));
            report.add("      timer of form " + TIMED + ": " + timer(TIMED));
        });
        return steps;
    }

    /** The server's records against what 1.2.1's classes read from the old files of the slot being played. */
    private void arrived() {
        PlayerDBCInfo info = PlayerDataUtil.getDBCInfo(player);
        PlayerRecords records = records();
        report.add("      profile slot " + ProfileController.Instance.getProfile(player).currentSlotId);

        same("forms", ids(ContentKind.FORM, info.unlockedForms), owned(ContentKind.FORM, records));
        same("auras", ids(ContentKind.AURA, info.unlockedAuras), owned(ContentKind.AURA, records));
        linked(info).forEach((number, level) -> {
            float now = FormBook.level(records, id(ContentKind.FORM, number));
            // The active form may have gained a little since it was loaded
            check("mastery of form " + number + ": " + level + " then, " + now + " now", Math.abs(now - level) < 0.1f);
        });
        info.configuredFormColors.forEach((number, colors) -> {
            int[] then = {colors.bodyCM, colors.bodyC1, colors.bodyC2, colors.bodyC3, colors.furColor, colors.hairColor,
                colors.eyeColor};
            FormColor[] parts = {FormColor.BODY, FormColor.BODY_1, FormColor.BODY_2, FormColor.BODY_3, FormColor.FUR,
                FormColor.HAIR, FormColor.EYE};
            for (int i = 0; i < parts.length; i++)
                same("form " + number + " color " + parts[i], then[i],
                    FormBook.color(records, id(ContentKind.FORM, number), parts[i]).orElse(-1));
        });
        same("active form", id(ContentKind.FORM, info.currentForm), records.selected(FormBook.ACTIVE));
        same("selected form", id(ContentKind.FORM, info.selectedForm), records.selected(FormBook.SHELF.slot()));
        same("aura", id(ContentKind.AURA, info.currentAura), records.selected("aura"));
        same("outline", id(ContentKind.OUTLINE, DBCData.get(player).outlineID), records.selected("outline"));
        for (int i = 0; i < info.formWheel.length; i++) {
            if (info.formWheel[i].isDBC)
                same("wheel " + i + " (DBC)", info.formWheel[i].formID, FormBook.wheelDbc(records, i));
            else
                same("wheel " + i, id(ContentKind.FORM, info.formWheel[i].formID), FormBook.wheel(records, i));
        }
        DBCData.get(player).customSkills.forEach((number, skill) -> {
            Map<String, Value> owned = records.owned().get(id(ContentKind.SKILL, number));
            Object level = owned == null || owned.get(SkillBook.LEVEL) == null ? null : owned.get(SkillBook.LEVEL).data();
            check("skill " + number + " level " + skill.getLevel() + " then, " + level + " now",
                level instanceof Number now && now.intValue() == skill.getLevel());
        });

        info.formTimers.forEach((number, ticks) -> {
            // The timer of the form the player is in runs, one tick for each of theirs
            boolean running = id(ContentKind.FORM, number).equals(records.selected(FormBook.ACTIVE));
            int left = timer(number);
            check("timer of form " + number + ": " + ticks + " then, " + left + " now" + (running ? ", running" : ""),
                running ? left <= ticks && ticks - left <= player.ticksExisted + 2 : left == ticks);
        });
        check("nothing is left to move", records.carriedHeat() == 0
            && records.progress().values().stream().noneMatch(values -> values.containsKey(PlayerRecords.CARRIED_TIMER)));
        float heat = heat();
        report.add("      heat " + heat + ", was " + persisted().getFloat("addonCurrentHeat"));
        check("the heat is carried over", persisted().getFloat("addonCurrentHeat") <= 0 || heat >= HEAT);
    }

    /** 1.2.1's levels, with the form the player is in and what it links to at the higher of both, as on a load. */
    private Map<Integer, Float> linked(PlayerDBCInfo info) {
        Map<Integer, Float> levels = new HashMap<>(info.formLevels);
        Form form = info.currentForm < 0 ? null : (Form) FormController.getInstance().get(info.currentForm);
        int race = DBCData.get(player).Race;
        FormMasteryLinkData.LinkData link = form == null ? null : form.mastery.masteryLink.masteryLinks.get(race);
        if (link == null || !link.isCustomLink || FormController.getInstance().get(link.formID) == null)
            return levels;
        float higher = Math.max(levels.getOrDefault(form.id, 0f), levels.getOrDefault(link.formID, 0f));
        levels.put(form.id, higher);
        levels.put(link.formID, higher);
        return levels;
    }

    /** Levels made apart without linking them, then another slot and back, in the form. */
    private void madeApart() {
        enter(TIMED);
        PlayerRecords records = records();
        records.setProgress(id(ContentKind.FORM, 1), RecordForm.LEVEL, Value.constant(1f));
        PlayerForms.save(player, records);
    }

    /** At once, before any gain could link them. */
    private void loadedLinked() {
        slot(0);
        float one = FormBook.level(records(), id(ContentKind.FORM, 1));
        float timed = FormBook.level(records(), id(ContentKind.FORM, TIMED));
        check("linked again on loading the slot: " + one + " and " + timed, one == timed && one > 1);
    }

    private void arrivedOnTheClient() {
        PlayerRecords server = records();
        PlayerRecords client = Content.CLIENT_PLAYERS.own();
        check("the client has the same forms and auras", client.owned().keySet().equals(server.owned().keySet()));
        same("the client's active form", server.selected(FormBook.ACTIVE), client.selected(FormBook.ACTIVE));
        same("the client's selected form", server.selected(FormBook.SHELF.slot()), client.selected(FormBook.SHELF.slot()));
        for (RecordId id : server.owned().keySet())
            check("the client knows " + id, Content.records().get(id) != null);
    }

    /** What the player in the timed form is and has, to compare between the old system and the converted world. */
    private void state(boolean old) {
        NBTTagCompound persisted = persisted();
        if (old) {
            PlayerDBCInfo info = PlayerDataUtil.getDBCInfo(player);
            check("in form " + TIMED + " (" + DBCData.get(player).addonFormID + ")", DBCData.get(player).addonFormID == TIMED);
            report.add("      mastery of forms 1 and " + TIMED + ": " + info.formLevels.get(1) + ", " + info.formLevels.get(TIMED));
            report.add("STATE tick " + player.ticksExisted + " timer " + info.formTimers.get(TIMED) + " heat "
                + persisted.getFloat("addonCurrentHeat"));
        } else {
            RecordForm active = PlayerForms.active(player);
            check("in the converted form " + TIMED + ": " + (active == null ? null : active.menuName()),
                active != null && active.id().equals(id(ContentKind.FORM, TIMED)));
            report.add("STATE tick " + player.ticksExisted + " timer " + timer(TIMED) + " heat " + heat());
        }
        measure(old);
    }

    private void measure(boolean old) {
        GameClient.whileClientWaits(() -> {
            Map<String, Object> measured = FormPlayMeasure.of(player);
            // The old upkeep leaves bonuses out of what it takes its ki drain from, and only its own call does that
            if (old)
                measured.put("might", DBCUtils.calculateKiDrainMight(DBCData.get(player), player));
            report.add("MEASURE " + measured);
            report.add("SIZE server " + size(player) + ", client " + OnTheClient.size());
        });
    }

    private static String size(EntityPlayer player) {
        return player.width + " x " + player.height + " eyes " + player.getEyeHeight();
    }

    /** Apart, because a dedicated server loads the steps but can't load the client's classes. */
    private static final class OnTheClient {
        static String size() {
            return ConvertSteps.size(Minecraft.getMinecraft().thePlayer);
        }
    }

    private void select(int number) {
        PlayerRecords records = records();
        records.select(FormBook.SHELF.slot(), id(ContentKind.FORM, number));
        PlayerForms.save(player, records);
        FormPlay.refill(player);
    }

    private void enter(int number) {
        FormPlay.refill(player);
        RecordForm form = PlayerForms.book(player).form(id(ContentKind.FORM, number));
        FormBook.Ascent ascent = PlayerForms.transform(player, form);
        RecordForm active = PlayerForms.active(player);
        check("entered form " + number + ": " + ascent, active != null && active.id().equals(form.id()));
    }

    private void leave(int number) {
        PlayerForms.descend(player, true, false);
        RecordForm active = PlayerForms.active(player);
        check("left form " + number + ", now in " + (active == null ? "none" : active.menuName()), active == null);
    }

    private void slot(int slot) {
        report.add("      " + ProfileController.Instance.changeSlot(player, slot).getMessage());
        check("in profile slot " + slot, ProfileController.Instance.getProfile(player).currentSlotId == slot);
    }

    private PlayerRecords records() {
        return PlayerForms.records(player);
    }

    private NBTTagCompound persisted() {
        return player.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }

    private int timer(int number) {
        NBTTagCompound timers = persisted().getCompoundTag("npcdbcFormTimers");
        String id = id(ContentKind.FORM, number).toString();
        return timers.hasKey(id) ? timers.getInteger(id) : -1;
    }

    private float heat() {
        return persisted().getFloat("npcdbcFormHeat");
    }

    /** The record that took an old number, or null for none. */
    private static RecordId id(ContentKind kind, int number) {
        return number < 0 ? null : Content.numbers().id(kind, number);
    }

    private static Set<String> ids(ContentKind kind, Set<Integer> numbers) {
        Set<String> ids = new TreeSet<>();
        numbers.forEach(number -> ids.add(String.valueOf(id(kind, number))));
        return ids;
    }

    /** What the player has of this kind. */
    private static Set<String> owned(ContentKind kind, PlayerRecords records) {
        Set<String> owned = new TreeSet<>();
        for (RecordId id : records.owned().keySet()) {
            if (Content.records().get(id) != null && Content.records().get(id).kind() == kind)
                owned.add(id.toString());
        }
        return owned;
    }

    private void same(String what, Object then, Object now) {
        boolean same = Objects.equals(then, now);
        check(same ? what + ": " + then : what + ": " + then + " then, " + now + " now", same);
    }

    private void check(String what, boolean right) {
        report.add((right ? "      " : "ERROR ") + what);
    }

    private void step(String name, Runnable action) {
        steps.add(new FixtureSteps.Step(name, action));
    }
}
