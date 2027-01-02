package kamkeel.npcdbc.core.record;

import java.util.Objects;

/** One change to a list. An entry keeps its ID for good. */
public final class EntryChange {
    public enum Type {
        ADD,
        /** Changes or moves an inherited entry. Does nothing if the parent no longer has it. */
        EDIT,
        REMOVE
    }

    private final Type type;
    private final String id;
    private final String after;
    private final boolean first;
    private final Fields fields;

    private EntryChange(Type type, String id, String after, boolean first, Fields fields) {
        this.type = type;
        this.id = Objects.requireNonNull(id);
        this.after = after;
        this.first = first;
        this.fields = Objects.requireNonNull(fields);
    }

    public static EntryChange add(String id, Fields fields) {
        return new EntryChange(Type.ADD, id, null, false, fields);
    }

    public static EntryChange edit(String id, Fields fields) {
        return new EntryChange(Type.EDIT, id, null, false, fields);
    }

    public static EntryChange remove(String id) {
        return new EntryChange(Type.REMOVE, id, null, false, Fields.EMPTY);
    }

    /**
     * Places the entry behind another. If that one is gone, a new entry goes last and an inherited one stays.
     */
    public EntryChange after(String other) {
        return new EntryChange(placed(), id, Objects.requireNonNull(other), false, fields);
    }

    public EntryChange first() {
        return new EntryChange(placed(), id, null, true, fields);
    }

    private Type placed() {
        if (type == Type.REMOVE)
            throw new IllegalStateException("A removed entry has no place");
        return type;
    }

    EntryChange withFields(Fields fields) {
        return new EntryChange(type, id, after, first, fields);
    }

    /** The same change at the place of {@code other}'s. */
    EntryChange placedAs(EntryChange other) {
        return new EntryChange(type, id, other.after, other.first, fields);
    }

    boolean isPlaced() {
        return first || after != null;
    }

    public Type type() {
        return type;
    }

    public String id() {
        return id;
    }

    /** Null unless it was placed behind another. */
    public String afterId() {
        return after;
    }

    public boolean isFirst() {
        return first;
    }

    public Fields fields() {
        return fields;
    }
}
