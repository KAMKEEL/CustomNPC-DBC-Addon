package kamkeel.npcdbc.fixtures;

import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.player.MemoryPlayerStore;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.core.record.ChildPolicy;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.InheritingResolver;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordStore;
import kamkeel.npcdbc.core.record.Value;

import java.util.Collections;
import java.util.UUID;

/** Records for the dedicated server run, which the client must end up with too. */
class SyncedRecords {
    private ContentRecord parent, edited;

    void create() {
        if (Content.records() == null) {
            RecordStore store = new RecordStore();
            Content.start(store, new MemoryPlayerStore(store), new InheritingResolver(store));
        }
        parent = put("fx_parent", null, "parent");
        put("fx_child", parent.id(), "child");
        edited = put("fx_edited", null, "before");
        // Never changed, so only the message at join can bring it, and large enough to be sent in pieces.
        put("fx_large", null, String.join("", Collections.nCopies(3000, "large \u754c ")));
    }

    /** A new record, a changed one, a deleted one whose child changes with it, and something for the player. */
    void change(UUID player) {
        put("fx_added", null, "added");
        Content.records().put(edited.withFields(Fields.builder().set("text", Value.constant(1.5)).build()));
        Content.records().delete(parent.id(), ChildPolicy.PROMOTE);

        PlayerRecords has = Content.players().load(player);
        has.set(edited.id(), "level", Value.constant(3));
        has.select("fixture", edited.id());
        Content.players().save(player, has);
    }

    private ContentRecord put(String name, RecordId parent, String text) {
        ContentRecord record = new ContentRecord(RecordId.random(), ContentKind.AURA, ResourceKey.custom(name), parent,
            Fields.builder().set(name, Value.constant(text)).build());
        Content.records().put(record);
        return record;
    }
}
