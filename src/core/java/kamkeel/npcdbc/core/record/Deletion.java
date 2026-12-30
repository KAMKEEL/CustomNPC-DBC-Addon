package kamkeel.npcdbc.core.record;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;

/** Kept for good, so that data loaded later can drop its references and orphaned children can be repaired. */
public final class Deletion {
    private final RecordId id;
    private final ContentKind kind;
    private final ResourceKey key;
    private final ChildPolicy policy;
    private final RecordId parent;
    private final Fields fields;

    public Deletion(RecordId id, ContentKind kind, ResourceKey key, ChildPolicy policy, RecordId parent, Fields fields) {
        this.id = id;
        this.kind = kind;
        this.key = key;
        this.policy = policy;
        this.parent = parent;
        this.fields = fields;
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

    public ChildPolicy policy() {
        return policy;
    }

    /** The parent a child that stays gets. Null for none. */
    public RecordId parent() {
        return parent;
    }

    /** What a child that stays takes over. */
    public Fields fields() {
        return fields;
    }
}
