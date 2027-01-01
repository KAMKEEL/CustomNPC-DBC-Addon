package kamkeel.npcdbc.core.record;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;

/**
 * Kept for good, so that data loaded later can drop its references and orphaned children can be repaired.
 *
 * @param parent the parent a child that stays gets, null for none
 * @param fields what a child that stays takes over
 */
public record Deletion(RecordId id, ContentKind kind, ResourceKey key, ChildPolicy policy, RecordId parent,
                       Fields fields) {
}
