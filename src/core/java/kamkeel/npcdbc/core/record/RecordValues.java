package kamkeel.npcdbc.core.record;

import kamkeel.npcdbc.core.key.ResourceKey;

import java.util.ArrayList;
import java.util.List;

/** What a {@link RecordType} builds its object from. */
public final class RecordValues {
    private final ContentRecord record;
    private final Resolved.Node node;
    private final RecordType<?> type;
    private final List<String> problems;

    RecordValues(ContentRecord record, Resolved.Node node, RecordType<?> type, List<String> problems) {
        this.record = record;
        this.node = node;
        this.type = type;
        this.problems = problems;
    }

    public RecordId id() {
        return record.id();
    }

    public ResourceKey key() {
        return record.key();
    }

    /** Only for a field the type lists, so that the list stays complete. */
    public <T> T get(Field<T> field) {
        if (!type.fields().contains(field))
            throw new IllegalArgumentException(field.name() + " is not a field of this record type");
        List<String> found = new ArrayList<>();
        T value = field.read(node, found);
        for (String problem : found)
            problems.add(record.kind().getName() + " " + record.key() + ": " + problem);
        return value;
    }
}
