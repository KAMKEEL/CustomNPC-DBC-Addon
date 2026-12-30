package kamkeel.npcdbc.core.record;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;

import java.util.Objects;

/** A form, aura or other piece of content as saved: its own changes over at most one parent. Immutable. */
public final class ContentRecord {
    private final RecordId id;
    private final ContentKind kind;
    private final ResourceKey key;
    private final RecordId parent;
    private final Fields fields;

    public ContentRecord(RecordId id, ContentKind kind, ResourceKey key, RecordId parent, Fields fields) {
        this.id = Objects.requireNonNull(id);
        this.kind = Objects.requireNonNull(kind);
        this.key = Objects.requireNonNull(key);
        this.parent = parent;
        this.fields = Objects.requireNonNull(fields);
    }

    public RecordId id() {
        return id;
    }

    public ContentKind kind() {
        return kind;
    }

    public ResourceKey key() {
        return key;
    }

    /** Null without a parent. */
    public RecordId parent() {
        return parent;
    }

    public Fields fields() {
        return fields;
    }

    public ContentRecord withParent(RecordId parent) {
        return new ContentRecord(id, kind, key, parent, fields);
    }

    public ContentRecord withFields(Fields fields) {
        return new ContentRecord(id, kind, key, parent, fields);
    }
}
