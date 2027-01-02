package kamkeel.npcdbc.core.record;

import kamkeel.npcdbc.core.key.ResourceKey;

import java.util.ArrayList;
import java.util.Collections;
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
        for (String problem : found) {
            String text = record.kind().getName() + " " + record.key() + ": " + problem;
            // A value shared by several variants is reported once.
            if (!problems.contains(text))
                problems.add(text);
        }
        return value;
    }

    /** Whether the record or one it inherits from sets the field. */
    public boolean isSet(Field<?> field) {
        return node.get(field.name()) != null;
    }

    /** A list's entries in order, for a type that reads {@link #over} them. */
    public List<Resolved.Entry> entries(String list) {
        return node.lists().getOrDefault(list, Collections.<Resolved.Entry>emptyList());
    }

    /** This record with the entries laid over its values, one after the other: a variant of it. */
    public RecordValues over(List<Resolved.Entry> entries) {
        Resolved.Node merged = node;
        for (Resolved.Entry entry : entries)
            merged = merged.under(entry.node());
        return new RecordValues(record, merged, type, problems);
    }
}
