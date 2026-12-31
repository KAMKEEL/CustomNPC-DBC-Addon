package kamkeel.npcdbc.migration;

import kamkeel.npcdbc.core.form.FormBook;
import kamkeel.npcdbc.core.form.FormColor;
import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.player.PlayerCodec;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.core.player.PlayerSlots;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.Value;
import kamkeel.npcdbc.core.skill.SkillBook;
import kamkeel.npcdbc.storage.FilePlayerStore;

import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/**
 * What players hold: 1.2.1's {@code DBCInfo}, in CustomNPC+'s player file, and the addon's tags of
 * {@code PlayerPersisted}, in the vanilla one. CustomNPC+'s profile file repeats both for every profile slot; for the
 * active slot the two player files are newer than its copy.
 */
final class PlayerConversion {
    private static final String PERSISTED = "PlayerPersisted";

    /** The two places a player's values are in, either of which may be missing. */
    private record Sources(Tag info, Tag persisted) {
    }

    private final OldWorld world;
    private final Ids ids;
    private final FilePlayerStore players;
    private final boolean datPlayerFiles;
    private final Report report;
    private final Map<UUID, PlayerSlots> converted = new LinkedHashMap<>();

    PlayerConversion(OldWorld world, Ids ids, FilePlayerStore players, boolean datPlayerFiles, Report report) {
        this.world = world;
        this.ids = ids;
        this.players = players;
        this.datPlayerFiles = datPlayerFiles;
        this.report = report;
    }

    /** Reads every player, online or not, and gives each old number they refer to its ID. */
    void read() {
        Set<UUID> found = new TreeSet<>();
        find(found, world.customNpcs.resolve("playerdata"), ".json", ".dat");
        find(found, world.customNpcs.resolve("profiles"), ".dat");
        find(found, world.folder.resolve("playerdata"), ".dat");
        for (UUID player : found) {
            // A player with 2.0 data already is left as they are.
            if (players.saved(player)) {
                report.count("players already converted", 1);
                continue;
            }
            PlayerSlots slots = read(player);
            if (slots != null)
                converted.put(player, slots);
        }
    }

    private void find(Set<UUID> found, Path folder, String... endings) {
        for (Path file : world.list(folder)) {
            String name = file.getFileName().toString();
            for (String ending : endings) {
                if (!name.endsWith(ending) || Files.isDirectory(file))
                    continue;
                UUID player = uuid(name.substring(0, name.length() - ending.length()));
                if (player != null)
                    found.add(player);
                else
                    report.note(world.name(file), "not named by a player's UUID, so it is not converted");
            }
        }
    }

    private static UUID uuid(String name) {
        try {
            UUID uuid = UUID.fromString(name);
            return uuid.toString().equals(name) ? uuid : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Null if there is nothing, or if something is damaged and nothing replaces it: then a later run converts them. */
    private PlayerSlots read(UUID player) {
        Path profileFile = world.customNpcs.resolve("profiles").resolve(player + ".dat");
        Tag profile = null;
        if (Files.exists(profileFile)) {
            profile = world.binary(profileFile);
            if (profile == null) {
                report.skipped(world.name(profileFile), "the player is not converted: their other profile slots are only here");
                return null;
            }
        }

        Path npcFile = npcFile(player);
        Tag npc = npcFile == null ? null : datPlayerFiles ? world.binary(npcFile) : world.json(npcFile);
        Path vanillaFile = world.folder.resolve("playerdata").resolve(player + ".dat");
        Tag vanilla = world.binary(vanillaFile);
        boolean npcLost = npcFile != null && npc == null;
        boolean vanillaLost = Files.exists(vanillaFile) && vanilla == null;
        Sources live = new Sources(npc == null ? null : npc.compound("DBCInfo"),
            vanilla == null ? null : vanilla.compound("ForgeData").compound(PERSISTED));

        PlayerSlots slots = new PlayerSlots();
        int active = profile == null ? 0 : profile.integer("CurrentSlotId");
        Sources copy = new Sources(null, null);
        if (profile != null) {
            slots.activate(active);
            Tag all = profile.compound("Slots");
            for (String key : all.keys()) {
                int slot;
                try {
                    slot = Integer.parseInt(key);
                } catch (NumberFormatException e) {
                    report.skipped(all.path() + "." + key, "not a profile slot");
                    continue;
                }
                Tag components = all.compound(key).compound("Components");
                Sources sources = new Sources(
                    components.has("CNPC+") ? components.compound("CNPC+").compound("DBCInfo") : null,
                    components.has("DBC") ? components.compound("DBC") : null);
                if (slot == active)
                    copy = sources;
                else
                    slots.put(slot, records(sources));
            }
        }

        if (npcLost && copy.info() == null || vanillaLost && copy.persisted() == null) {
            report.skipped("player " + player, "not converted: a player file is damaged and no profile copy replaces it");
            return null;
        }
        if (npcLost || vanillaLost)
            report.repaired("player " + player, "a damaged player file is replaced by the copy in the profile, which may be older");
        slots.put(active, records(new Sources(live.info() != null ? live.info() : copy.info(),
            live.persisted() != null ? live.persisted() : copy.persisted())));
        return slots.known().stream().allMatch(slot -> slots.get(slot).isEmpty()) ? null : slots;
    }

    /**
     * The file CustomNPC+ reads, which its setting picks; null without one. A file in the other format is left over
     * from before a change of the setting: 1.2.1 didn't read it, so nothing of it is merged.
     */
    private Path npcFile(UUID player) {
        Path folder = world.customNpcs.resolve("playerdata");
        Path used = folder.resolve(player + (datPlayerFiles ? ".dat" : ".json"));
        Path other = folder.resolve(player + (datPlayerFiles ? ".json" : ".dat"));
        if (Files.exists(other))
            report.note(world.name(other), "not in the player format CustomNPC+ is set to, so nothing reads it");
        return Files.exists(used) ? used : null;
    }

    private PlayerRecords records(Sources sources) {
        PlayerRecords records = new PlayerRecords();
        if (sources.info() != null)
            info(records, sources.info());
        if (sources.persisted() != null)
            persisted(records, sources.persisted());
        return records;
    }

    private void info(PlayerRecords records, Tag info) {
        for (int number : info.numbers("UnlockedForms", "Integer")) {
            RecordId form = form(info, "UnlockedForms", number);
            if (form != null)
                records.add(form);
        }
        for (Tag entry : info.compounds("FormMastery")) {
            RecordId form = form(info, "FormMastery", entry.integer("Slot"));
            Float level = entry.decimal("Float");
            if (form != null && level != null)
                records.setProgress(form, RecordForm.LEVEL, Value.constant(level));
        }
        for (Tag entry : info.compounds("FormTimers")) {
            RecordId form = form(info, "FormTimers", entry.integer("Slot"));
            int left = entry.integer("Integer");
            if (form != null)
                records.setProgress(form, PlayerRecords.CARRIED_TIMER, Value.constant(left));
        }
        for (Tag entry : info.compounds("ConfigurableFormColors"))
            colors(records, info, entry);

        records.select(FormBook.ACTIVE, form(info, "CurrentForm", info.integer("CurrentForm")));
        records.select(FormBook.STACKED_FROM, form(info, "LastFormBeforeStack", info.integer("LastFormBeforeStack", -1)));
        // With a custom form selected 1.2.1 transforms into that and DBC's own ascend is off, so the DBC one only takes
        // the selection without it.
        RecordId selected = form(info, "SelectedForm", info.integer("SelectedForm", -1));
        records.select(FormBook.SHELF.slot(), selected);
        int dbc = info.integer("SelectedDBCForm", -1);
        records.selectDbcForm(selected == null ? FormBook.SHELF.slot() : PlayerRecords.PRIVATE + "selectedDbcForm", dbc);
        wheel(records, info);
        auras(records, info);
        // Bonuses stay in DBCInfo, which 2.0 still reads. 1.2.1 writes OverlayManager empty.
        info.ignore("addonBonus", "OverlayManager");
        info.reportUnread();
    }

    private RecordId form(Tag from, String key, int number) {
        return ids.reference(ContentKind.FORM, number, from.path() + "." + key, report);
    }

    private void colors(PlayerRecords records, Tag info, Tag entry) {
        RecordId form = form(info, "ConfigurableFormColors", entry.integer("Slot"));
        Tag content = entry.compound("Content");
        String[] old = {"bodyCM", "bodyC1", "bodyC2", "bodyC3", "furColor", "hairColor", "eyeColor"};
        FormColor[] parts = {FormColor.BODY, FormColor.BODY_1, FormColor.BODY_2, FormColor.BODY_3, FormColor.FUR,
            FormColor.HAIR, FormColor.EYE};
        for (int i = 0; i < old.length; i++) {
            int color = content.integer(old[i], -1);
            if (form != null && color >= 0)
                FormBook.setColor(records, form, parts[i], color);
        }
    }

    private void wheel(PlayerRecords records, Tag info) {
        for (int i = 0; i < FormBook.WHEEL_SLOTS; i++) {
            Tag slot = info.compound("FormWheel" + i);
            // The key repeats it.
            slot.ignore("slot");
            int number = slot.integer("formID", -1);
            if (slot.flag("isDBC"))
                FormBook.setWheelDbc(records, i, number);
            else if (slot.has("formID"))
                FormBook.putWheel(records, i, form(slot, "formID", number));
        }
    }

    private void auras(PlayerRecords records, Tag info) {
        for (int number : info.numbers("UnlockedAuras", "Integer")) {
            RecordId aura = aura(info, "UnlockedAuras", number);
            if (aura != null)
                records.add(aura);
        }
        // 1.2.1 shows the current aura. The selected one it only keeps.
        records.select("aura", aura(info, "CurrentAura", info.integer("CurrentAura")));
        records.select(PlayerRecords.PRIVATE + "selectedAura", aura(info, "SelectedAura", info.integer("SelectedAura")));
    }

    private RecordId aura(Tag from, String key, int number) {
        return ids.reference(ContentKind.AURA, number, from.path() + "." + key, report);
    }

    private void persisted(PlayerRecords records, Tag persisted) {
        RecordId outline = ids.reference(ContentKind.OUTLINE, persisted.integer("outlineID", -1),
            persisted.path() + ".outlineID", report);
        if (outline != null) {
            // 1.2.1 has no unlocking of outlines; 2.0 expects a player to have what they selected.
            records.add(outline);
            records.select("outline", outline);
        }
        for (Tag entry : persisted.compounds("customSkills")) {
            Tag content = entry.compound("Content");
            int number = content.has("id") ? content.integer("id") : entry.integer("Slot");
            RecordId skill = ids.reference(ContentKind.SKILL, number, persisted.path() + ".customSkills", report);
            if (skill != null)
                records.set(skill, SkillBook.LEVEL, Value.constant(content.integer("lvl")));
        }
        Float heat = persisted.decimal("addonCurrentHeat");
        if (heat != null && heat > 0)
            records.setCarriedHeat(heat);
    }

    /** Saves what was read, then reads the files back and checks them against it. */
    void write() {
        Map<UUID, PlayerSlots> written = new LinkedHashMap<>();
        converted.forEach((player, slots) -> {
            try {
                players.write(player, slots);
                written.put(player, slots);
            } catch (UncheckedIOException e) {
                report.skipped("player " + player, "not saved: " + e.getMessage());
            }
        });
        // From the files, not from what the store remembers of writing them.
        players.reload();
        written.forEach((player, slots) -> {
            PlayerSlots saved = players.slots(player);
            if (saved.active() != slots.active() || saved.bound() != slots.bound() || !saved.known().equals(slots.known()))
                report.skipped("player " + player, "the saved profile slots differ from what was read");
            report.count("players", 1);
            for (int slot : slots.known()) {
                PlayerRecords records = slots.get(slot);
                if (!PlayerCodec.write(records).equals(PlayerCodec.write(saved.get(slot))))
                    report.skipped("player " + player + " slot " + slot, "what was saved differs from what was read");
                if (records.isEmpty())
                    continue;
                report.count("profile slots", 1);
                report.count("things owned", records.owned().size());
                report.count("forms with progress", records.progress().size());
            }
        });
    }
}
