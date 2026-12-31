package kamkeel.npcdbc.storage;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.record.NumberTable;
import kamkeel.npcdbc.core.record.RecordId;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.function.Consumer;

/** The number table as {@code numbers.json}. A file it can't use is reported and left as it is. */
public final class FileNumberTable extends NumberTable {
    private static final int FORMAT = 1;

    private final Path file;
    private final Consumer<String> report;

    /** Empty until {@link #reload}. */
    public FileNumberTable(File folder, Mode mode, Consumer<String> report) {
        super(mode, report);
        file = folder.toPath().resolve("numbers.json");
        this.report = report;
    }

    public void reload() {
        try {
            if (!Files.notExists(file)) {
                restore(read(file));
            } else if (Files.exists(JsonFiles.backup(file))) {
                // Starting over would give numbers a second time.
                throw new IOException("The file is missing but its backup is there");
            } else {
                restore(State.EMPTY);
            }
        } catch (IOException | RuntimeException e) {
            restore(null);
            report.accept("No content numbers, the table can't be read: " + file + " (" + e.getMessage()
                + "). The version before it may be in " + JsonFiles.backup(file).getFileName());
        }
    }

    @Override
    protected void save(State state) {
        try {
            if (!Files.notExists(file))
                read(file);
            JsonFiles.write(file, write(state));
        } catch (IOException | IllegalArgumentException e) {
            throw new UncheckedIOException("Can't save the number table: " + e.getMessage(),
                e instanceof IOException ? (IOException) e : new IOException(e));
        }
    }

    private static Map<String, Object> write(State state) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("format", FORMAT);
        out.put("migrated", state.migrated());
        state.kinds().forEach((kind, numbers) -> {
            Map<String, Object> ids = new LinkedHashMap<>();
            numbers.ids().forEach((number, id) -> ids.put(number.toString(), id.toString()));
            Map<String, Object> each = new LinkedHashMap<>();
            each.put("last", numbers.last());
            each.put("numbers", ids);
            out.put(kind.getName(), each);
        });
        return out;
    }

    /** @throws IllegalArgumentException if the file is not a table this version understands */
    private static State read(Path file) throws IOException {
        Map<Object, Object> tree = map(JsonFiles.read(file));
        Object format = tree.remove("format");
        if (!Long.valueOf(FORMAT).equals(format))
            throw new IllegalArgumentException("Unknown number table format " + format);
        Object migrated = tree.remove("migrated");
        if (!(migrated instanceof Boolean))
            throw new IllegalArgumentException("migrated is true or false");
        Map<ContentKind, Numbers> kinds = new EnumMap<>(ContentKind.class);
        for (ContentKind kind : NUMBERED) {
            Object each = tree.remove(kind.getName());
            if (each != null)
                kinds.put(kind, numbers(map(each)));
        }
        if (!tree.isEmpty())
            throw new IllegalArgumentException("Unknown in the number table: " + tree.keySet());
        return new State((Boolean) migrated, kinds);
    }

    private static Numbers numbers(Map<Object, Object> tree) {
        int last = number(tree.remove("last"));
        SortedMap<Integer, RecordId> ids = new TreeMap<>();
        map(tree.remove("numbers")).forEach((key, value) -> {
            int number = Integer.parseInt((String) key);
            RecordId id = value instanceof String ? RecordId.parse((String) value) : null;
            if (number < 0 || number > last || id == null || ids.put(number, id) != null)
                throw new IllegalArgumentException("Bad number " + key + ": " + value);
        });
        if (!tree.isEmpty())
            throw new IllegalArgumentException("Unknown in the number table: " + tree.keySet());
        return new Numbers(last, ids);
    }

    private static int number(Object value) {
        if (!(value instanceof Long) || (Long) value < 0 || (Long) value > Integer.MAX_VALUE)
            throw new IllegalArgumentException("Not a number: " + value);
        return ((Long) value).intValue();
    }

    @SuppressWarnings("unchecked")
    private static Map<Object, Object> map(Object tree) {
        if (!(tree instanceof Map))
            throw new IllegalArgumentException("Not a map: " + tree);
        return new LinkedHashMap<>((Map<Object, Object>) tree);
    }
}
