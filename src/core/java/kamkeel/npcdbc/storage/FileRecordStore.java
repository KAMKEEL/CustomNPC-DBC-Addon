package kamkeel.npcdbc.storage;

import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.record.ChildPolicy;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.Deletion;
import kamkeel.npcdbc.core.record.RecordCodec;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordStore;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/** Records and deletions as files. A file it can't use is reported and left as it is. */
public final class FileRecordStore extends RecordStore {
    private final Path recordFolder;
    private final Path deletionFolder;
    private final Consumer<String> report;
    /** Where each record was read from, which need not be where a new one would go. */
    private final Map<RecordId, Path> files = new HashMap<>();

    /** Holds nothing until {@link #reload}. */
    public FileRecordStore(File folder, Consumer<String> report) {
        recordFolder = folder.toPath().resolve("records");
        deletionFolder = folder.toPath().resolve("deletions");
        this.report = report;
    }

    public void reload() {
        for (ContentRecord record : new ArrayList<>(all()))
            unload(record.id());
        for (Deletion deletion : new ArrayList<>(deletions()))
            unloadDeletion(deletion.id());
        files.clear();
        loadDeletions();
        loadRecords();
    }

    private void loadDeletions() {
        for (Path file : JsonFiles.list(deletionFolder, report)) {
            try {
                restoreDeletion(readDeletion(file));
            } catch (IOException | RuntimeException e) {
                broken(file, e);
            }
        }
    }

    private void loadRecords() {
        Map<Path, ContentRecord> read = new LinkedHashMap<>();
        for (Path file : JsonFiles.list(recordFolder, report)) {
            try {
                read.put(file, readRecord(file));
            } catch (IOException | RuntimeException e) {
                broken(file, e);
            }
        }

        // Of two files with one ID or key, the one in its own place wins over a copy.
        List<Path> order = new ArrayList<>(read.keySet());
        order.sort(Comparator.comparing((Path file) -> !file.equals(home(read.get(file)))).thenComparing(Comparator.naturalOrder()));
        Map<RecordId, Path> found = new LinkedHashMap<>();
        Set<String> keys = new HashSet<>();
        for (Path file : order) {
            ContentRecord record = read.get(file);
            String key = record.kind() + " " + record.key();
            if (isDeleted(record.id()))
                report.accept("Not loaded, its record was deleted: " + file);
            else if (found.containsKey(record.id()) || !keys.add(key))
                report.accept("Not loaded, another file has its ID or key: " + file);
            else
                found.put(record.id(), file);
        }

        // Parents first, so that a child that breaks a rule is refused and not its parent.
        List<RecordId> ids = new ArrayList<>(found.keySet());
        Map<RecordId, Integer> depths = new HashMap<>();
        for (RecordId id : ids) {
            int depth = 0;
            for (RecordId next = id; depth <= ids.size() && found.containsKey(next); next = read.get(found.get(next)).parent())
                depth++;
            depths.put(id, depth);
        }
        ids.sort(Comparator.comparing(depths::get));
        for (RecordId id : ids) {
            Path file = found.get(id);
            try {
                load(read.get(file));
                files.put(id, file);
            } catch (IllegalArgumentException e) {
                report.accept("Not loaded: " + file + ": " + e.getMessage());
            }
        }
    }

    private void broken(Path file, Exception e) {
        report.accept("Not loaded, the file is damaged: " + file + " (" + e.getMessage() + "). The version before it may be in " + file.getFileName() + ".bak");
    }

    private Path home(ContentRecord record) {
        ResourceKey key = record.key();
        return recordFolder.resolve(record.kind().getName()).resolve(key.getNamespace()).resolve(key.getPath() + ".json");
    }

    private Path deletionFile(RecordId id) {
        return deletionFolder.resolve(id + ".json");
    }

    private static ContentRecord readRecord(Path file) throws IOException {
        return RecordCodec.read(JsonFiles.read(file));
    }

    private static Deletion readDeletion(Path file) throws IOException {
        Object tree = JsonFiles.read(file);
        if (!(tree instanceof Map) || ((Map<?, ?>) tree).size() != 2)
            throw new IllegalArgumentException("A deletion has a policy and a record");
        ContentRecord record = RecordCodec.read(((Map<?, ?>) tree).get("record"));
        ChildPolicy policy = ChildPolicy.valueOf(String.valueOf(((Map<?, ?>) tree).get("policy")).toUpperCase(Locale.ROOT));
        return new Deletion(record.id(), record.kind(), record.key(), policy, record.parent(), record.fields());
    }

    @Override
    protected void save(ContentRecord record) {
        Path file = files.get(record.id());
        try {
            if (file == null) {
                file = home(record);
                if (!Files.notExists(file))
                    throw new IOException("Another file is in the way: " + file);
            } else if (!Files.notExists(file) && !readRecord(file).id().equals(record.id())) {
                throw new IOException("The file holds another record now: " + file);
            }
            JsonFiles.write(file, RecordCodec.write(record));
        } catch (IOException e) {
            throw new UncheckedIOException("Can't save " + record.key() + ": " + e.getMessage(), e);
        } catch (InvalidPathException e) {
            throw new UncheckedIOException("Can't save " + record.key() + ": Java can't use the file's name, start it with a UTF-8 locale",
                new IOException(e));
        } catch (IllegalArgumentException e) {
            throw new UncheckedIOException("Can't save " + record.key(), new IOException("Damaged since it was loaded: " + file, e));
        }
        files.put(record.id(), file);
    }

    /** The deletion is saved already and keeps the record from loading, so a failure here is only reported. */
    @Override
    protected void erase(ContentRecord record) {
        Path file = files.remove(record.id());
        if (file == null || !Files.exists(file))
            return;
        try {
            if (!readRecord(file).id().equals(record.id()))
                throw new IOException("it holds another record now");
            JsonFiles.move(file, JsonFiles.backup(file));
        } catch (IOException | RuntimeException e) {
            report.accept("Left the file of a deleted record: " + file + " (" + e.getMessage() + ")");
        }
    }

    @Override
    protected void saveDeletion(Deletion deletion) {
        Path file = deletionFile(deletion.id());
        Map<String, Object> tree = new LinkedHashMap<>();
        tree.put("policy", deletion.policy().name().toLowerCase(Locale.ROOT));
        tree.put("record", RecordCodec.write(new ContentRecord(deletion.id(), deletion.kind(), deletion.key(), deletion.parent(), deletion.fields())));
        try {
            if (!Files.notExists(file))
                readDeletion(file);
            JsonFiles.write(file, tree);
        } catch (IOException | IllegalArgumentException e) {
            throw new UncheckedIOException("Can't save the deletion of " + deletion.key(), e instanceof IOException ? (IOException) e : new IOException(e));
        }
    }
}
