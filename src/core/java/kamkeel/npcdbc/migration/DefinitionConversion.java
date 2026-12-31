package kamkeel.npcdbc.migration;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.KeyNames;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.legacy.LegacyEntry;
import kamkeel.npcdbc.core.legacy.LegacyKeys;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordStore;

import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Forms, auras, outlines, their overlays and skills, into records. */
final class DefinitionConversion {
    /** Every kind after those it refers to. */
    private static final ContentKind[] KINDS = {ContentKind.OUTLINE, ContentKind.AURA, ContentKind.SKILL, ContentKind.FORM};

    private record Named(Definition definition, RecordId id, ResourceKey key) {
    }

    private final OldWorld world;
    private final RecordStore records;
    private final Ids ids;
    private final Report report;
    private final List<Named> definitions = new ArrayList<>();
    private final List<ContentRecord> converted = new ArrayList<>();

    DefinitionConversion(OldWorld world, RecordStore records, Ids ids, Report report) {
        this.world = world;
        this.records = records;
        this.ids = ids;
        this.report = report;
    }

    /** Reads every definition and gives each its ID, so that references between them can be resolved. */
    void read() {
        for (ContentKind kind : KINDS)
            read(kind);
        convert();
    }

    private void read(ContentKind kind) {
        String folder = "custom" + kind.getName() + "s";
        Map<Integer, String> map = new LinkedHashMap<>();
        boolean current = readMap(kind, folder, map);
        List<Definition> found = files(kind, folder);

        Map<LegacyEntry, Definition> entries = new LinkedHashMap<>();
        for (Definition definition : found) {
            boolean skill = kind == ContentKind.SKILL;
            String idKey = skill ? "id" : "ID";
            Tag tag = definition.tag();
            int saved = skill ? tag.integer(idKey) : tag.has(idKey) ? tag.integer(idKey) : LegacyEntry.NO_ID;
            entries.put(new LegacyEntry(definition.category(), definition.fileName(), tag.text(skill ? "s_id" : "name"), saved), definition);
        }
        LegacyKeys keys = new LegacyKeys(kind, entries.keySet(), map, current);

        entries.forEach((entry, definition) -> {
            ResourceKey key = keys.keyOf(entry);
            Set<Integer> numbers = new LinkedHashSet<>();
            for (int number : keys.knownIds()) {
                if (number >= 0 && key.equals(keys.keyOf(number)))
                    numbers.add(number);
            }
            for (int number : numbers) {
                String name = map.get(number);
                if (name != null && !name.equals(definition.fileName()))
                    report.note(definition.tag().path(), "was named " + name + ", and keeps its number " + number);
            }
            RecordId id = ids.define(kind, numbers,
                derived("1.2.1/" + kind.getName() + "/" + definition.category() + "/" + definition.fileName()));
            if (numbers.isEmpty())
                report.note(definition.tag().path(), "a copy or an unknown file without a number of its own; nothing refers to it");
            definitions.add(new Named(definition, id, key));
        });

        keys.missing().forEach((number, name) -> {
            if (number >= 0) {
                ids.of(kind, number);
                report.unresolved(folder + ".dat", kind.getName() + " " + number + " (" + name + ") has no file");
            }
        });
    }

    /** Fills {@code map} and the last number. False if it came from the older copy. */
    private boolean readMap(ContentKind kind, String folder, Map<Integer, String> map) {
        Path file = world.customNpcs.resolve(folder + ".dat");
        Tag tag = world.binary(file);
        boolean current = tag != null;
        if (tag == null) {
            tag = world.binary(world.customNpcs.resolve(folder + ".dat_old"));
            if (tag != null)
                report.repaired(world.name(file), "not usable, so its .dat_old copy is used");
        }
        if (tag == null)
            return false;
        String plural = Character.toUpperCase(kind.getName().charAt(0)) + kind.getName().substring(1) + "s";
        for (Tag entry : tag.compounds("Custom" + plural))
            map.put(entry.integer("ID"), entry.text("Name"));
        ids.last(kind, tag.integer("lastID"));
        return current;
    }

    /** The main folder and, except for skills, one level of categories, as 1.2.1 loads them. */
    private List<Definition> files(ContentKind kind, String folder) {
        List<Definition> found = new ArrayList<>();
        for (Path path : world.list(world.customNpcs.resolve(folder))) {
            if (!Files.isDirectory(path)) {
                add(found, kind, "", path);
                continue;
            }
            String category = path.getFileName().toString();
            for (Path inner : world.list(path)) {
                if (kind == ContentKind.SKILL || Files.isDirectory(inner))
                    report.note(world.name(inner), "1.2.1 never read it");
                else
                    add(found, kind, category, inner);
            }
        }
        return found;
    }

    private void add(List<Definition> found, ContentKind kind, String category, Path file) {
        String name = file.getFileName().toString();
        if (!name.endsWith(".json"))
            return;
        Tag tag = world.json(file);
        if (tag != null)
            found.add(new Definition(kind, category, name.substring(0, name.length() - ".json".length()), tag));
    }

    private void convert() {
        FormConversion forms = new FormConversion(ids, report);
        List<ContentRecord> overlays = new ArrayList<>();
        Set<ResourceKey> overlayKeys = new LinkedHashSet<>();
        for (Named named : definitions) {
            Definition definition = named.definition();
            Tag tag = definition.tag();
            ContentKind kind = definition.kind();
            Out out = switch (kind) {
                case OUTLINE -> OutlineConversion.convert(tag);
                case AURA -> AuraConversion.convert(tag, ids, report);
                case SKILL -> SkillConversion.convert(tag, definition.fileName(), report);
                default -> {
                    RecordId overlay = null;
                    Out chain = OverlayConversion.convert(tag.compound("rendering"), report);
                    if (chain != null) {
                        overlay = derived(named.id() + "/overlay");
                        ResourceKey key = overlayKey(named, overlay, overlayKeys);
                        overlays.add(new ContentRecord(overlay, ContentKind.OVERLAY, key, null,
                            chain.set("name", definition.fileName()).build()));
                    }
                    yield forms.convert(tag, overlay);
                }
            };
            if (kind != ContentKind.SKILL) {
                out.set("name", definition.fileName());
                FormConversion.filing(out, tag, definition.category(), report);
                // The file name wins over the one inside.
                tag.ignore("name");
            }
            converted.add(new ContentRecord(named.id(), kind, named.key(), null, out.build()));
        }
        // Before the forms that hold them.
        int firstForm = 0;
        while (firstForm < converted.size() && converted.get(firstForm).kind() != ContentKind.FORM)
            firstForm++;
        converted.addAll(firstForm, overlays);
        definitions.forEach(named -> named.definition().tag().reportUnread());
    }

    /**
     * The same on each run, for what has no number to be found by: so a converted record is known again, also a
     * deleted one. Never taken from a record with the same key, which may be another one made since.
     */
    private static RecordId derived(String from) {
        return RecordId.parse(UUID.nameUUIDFromBytes(from.getBytes(StandardCharsets.UTF_8)).toString());
    }

    private ResourceKey overlayKey(Named form, RecordId id, Set<ResourceKey> taken) {
        ContentRecord saved = records.get(id);
        ResourceKey key = saved != null ? saved.key() : KeyNames.unique(
            form.key().getPath().substring(ResourceKey.CUSTOM_PREFIX.length()),
            candidate -> taken.contains(candidate) || records.find(ContentKind.OVERLAY, candidate) != null);
        taken.add(key);
        return key;
    }

    /** Saves the records that are not there yet. One that is, or that was deleted since, is left alone. */
    void write() {
        for (ContentRecord record : converted) {
            ContentKind kind = record.kind();
            String what = kind.getName() + "s";
            if (records.get(record.id()) != null || records.isDeleted(record.id())) {
                report.count("already converted", 1);
                continue;
            }
            ContentRecord same = records.find(record.kind(), record.key());
            if (same != null) {
                ResourceKey key = KeyNames.unique(record.key().getPath().substring(ResourceKey.CUSTOM_PREFIX.length()),
                    candidate -> records.find(kind, candidate) != null);
                report.repaired(record.kind().getName() + " " + record.key(), "the key is taken, so it is " + key);
                record = new ContentRecord(record.id(), record.kind(), key, null, record.fields());
            }
            try {
                records.put(record);
                report.count(what, 1);
            } catch (IllegalArgumentException | UncheckedIOException e) {
                report.skipped(record.kind().getName() + " " + record.key(), "not saved: " + e.getMessage());
            }
        }
    }
}
