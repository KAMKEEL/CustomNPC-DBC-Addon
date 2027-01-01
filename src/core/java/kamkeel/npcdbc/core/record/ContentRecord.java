package kamkeel.npcdbc.core.record;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;

import java.util.Objects;

/**
 * A form, aura or other piece of content as saved: its own changes over at most one parent. Immutable.
 *
 * @param parent null without one
 */
public record ContentRecord(RecordId id, ContentKind kind, ResourceKey key, RecordId parent, Fields fields) {
    public ContentRecord {
        Objects.requireNonNull(id);
        Objects.requireNonNull(kind);
        Objects.requireNonNull(key);
        Objects.requireNonNull(fields);
    }

    public ContentRecord withParent(RecordId parent) {
        return new ContentRecord(id, kind, key, parent, fields);
    }

    public ContentRecord withFields(Fields fields) {
        return new ContentRecord(id, kind, key, parent, fields);
    }
}
