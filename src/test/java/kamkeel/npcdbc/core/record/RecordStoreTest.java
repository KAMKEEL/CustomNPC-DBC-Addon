package kamkeel.npcdbc.core.record;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class RecordStoreTest {
    private final RecordStore store = new RecordStore();

    private static ContentRecord record(String name, RecordId parent, Fields fields) {
        return new ContentRecord(RecordId.random(), ContentKind.FORM, ResourceKey.custom(name), parent, fields);
    }

    private ContentRecord put(String name, RecordId parent, String field) {
        ContentRecord record = record(name, parent, Fields.builder().set(field, Value.constant(name)).build());
        store.put(record);
        return record;
    }

    @Test
    public void rulesAreKept() {
        ContentRecord base = put("base", null, "a");
        ContentRecord child = put("child", base.id(), "b");

        assertThrows(IllegalArgumentException.class, () -> store.put(base.withParent(child.id())));
        assertThrows(IllegalArgumentException.class, () -> store.put(base.withParent(base.id())));
        assertThrows(IllegalArgumentException.class, () -> store.put(record("base", null, Fields.EMPTY)));
        assertThrows(IllegalArgumentException.class, () -> store.put(
            new ContentRecord(base.id(), ContentKind.FORM, ResourceKey.custom("renamed"), null, Fields.EMPTY)));
        assertThrows(IllegalArgumentException.class, () -> store.put(
            new ContentRecord(RecordId.random(), ContentKind.AURA, ResourceKey.custom("glow"), base.id(), Fields.EMPTY)));
        assertNull(store.get(base.id()).parent());

        store.put(new ContentRecord(RecordId.random(), ContentKind.AURA, ResourceKey.custom("base"), null, Fields.EMPTY));
    }

    @Test
    public void aParentAddedLaterIsChecked() {
        RecordId later = RecordId.random();
        ContentRecord child = put("child", later, "a");
        assertThrows(IllegalArgumentException.class, () -> store.put(
            new ContentRecord(later, ContentKind.FORM, ResourceKey.custom("parent"), child.id(), Fields.EMPTY)));
        assertThrows(IllegalArgumentException.class, () -> store.put(
            new ContentRecord(later, ContentKind.AURA, ResourceKey.custom("parent"), null, Fields.EMPTY)));
    }

    @Test
    public void promotedChildrenKeepWhatTheyInherited() {
        ContentRecord root = put("root", null, "a");
        ContentRecord middle = put("middle", root.id(), "b");
        ContentRecord child = put("child", middle.id(), "c");

        store.delete(middle.id(), ChildPolicy.PROMOTE);

        ContentRecord kept = store.get(child.id());
        assertNull(kept.parent());
        assertEquals(Arrays.asList("a", "b", "c"), new ArrayList<>(kept.fields().values().keySet()));
        assertTrue(store.isDeleted(middle.id()));
        assertNotNull(store.get(root.id()));
    }

    @Test
    public void childrenMovedToTheGrandparentKeepTheDeletedChanges() {
        ContentRecord root = put("root", null, "a");
        ContentRecord middle = put("middle", root.id(), "b");
        ContentRecord child = put("child", middle.id(), "c");

        store.delete(middle.id(), ChildPolicy.TO_GRANDPARENT);

        ContentRecord kept = store.get(child.id());
        assertEquals(root.id(), kept.parent());
        assertEquals(Arrays.asList("b", "c"), new ArrayList<>(kept.fields().values().keySet()));
    }

    @Test
    public void cascadeDeletesAllBelow() {
        ContentRecord root = put("root", null, "a");
        ContentRecord middle = put("middle", root.id(), "b");
        put("child", middle.id(), "c");

        store.delete(root.id(), ChildPolicy.CASCADE);

        assertTrue(store.all().isEmpty());
        assertEquals(3, store.deletions().size());
    }

    @Test
    public void aDeletedIdStaysDeletedButItsKeyIsFree() {
        ContentRecord old = put("ssj", null, "a");
        store.delete(old.id(), ChildPolicy.CASCADE);

        assertThrows(IllegalArgumentException.class, () -> store.put(old));
        put("ssj", null, "a");
    }

    @Test
    public void aMirrorFollowsTheStore() {
        ContentRecord root = put("root", null, "a");
        RecordMirror mirror = new RecordMirror();
        mirror.all(store.all());
        store.listen(mirror);

        ContentRecord child = put("child", root.id(), "b");
        store.delete(root.id(), ChildPolicy.PROMOTE);

        assertNull(mirror.get(root.id()));
        assertNull(mirror.get(child.id()).parent());
        assertEquals(1, mirror.all().size());

        mirror.all(new ArrayList<>());
        assertTrue(mirror.all().isEmpty());
    }

    @Test
    public void aFailedSaveChangesNothing() {
        RecordStore broken = new RecordStore() {
            @Override
            protected void save(ContentRecord record) {
                throw new IllegalStateException("disk full");
            }
        };
        ContentRecord record = record("x", null, Fields.EMPTY);
        assertThrows(IllegalStateException.class, () -> broken.put(record));
        assertNull(broken.get(record.id()));
    }

    private static final class Loading extends RecordStore {
        int saves;

        @Override
        protected void save(ContentRecord record) {
            saves++;
        }
    }

    @Test
    public void loadingSavesNothingAndRefusesACopy() {
        Loading loading = new Loading();
        ContentRecord record = record("x", null, Fields.EMPTY);
        loading.load(record);

        assertThrows(IllegalArgumentException.class, () -> loading.load(record));
        assertEquals(0, loading.saves);

        RecordMirror mirror = new RecordMirror();
        mirror.all(loading.all());
        loading.listen(mirror);
        loading.unload(record.id());
        assertNull(mirror.get(record.id()));
        assertTrue(loading.deletions().isEmpty());
        loading.load(record);
        assertNotNull(mirror.get(record.id()));
    }

    @Test
    public void aChildLoadedAfterItsParentWasDeletedIsRepaired() {
        ContentRecord root = put("root", null, "a");
        ContentRecord middle = put("middle", root.id(), "b");
        ContentRecord child = record("child", middle.id(), Fields.builder().set("c", Value.constant(1)).build());
        store.delete(middle.id(), ChildPolicy.PROMOTE);
        assertThrows(IllegalArgumentException.class, () -> store.put(child));

        Loading later = new Loading();
        store.deletions().forEach(later::restoreDeletion);
        later.load(child);

        ContentRecord repaired = later.get(child.id());
        assertNull(repaired.parent());
        assertEquals(Arrays.asList("a", "b", "c"), new ArrayList<>(repaired.fields().values().keySet()));
        assertThrows(IllegalArgumentException.class, () -> later.load(middle));
    }

    @Test
    public void aChildLoadedAfterItWasDeletedWithItsParentIsRefused() {
        ContentRecord root = put("root", null, "a");
        store.delete(root.id(), ChildPolicy.CASCADE);

        assertThrows(IllegalArgumentException.class, () -> store.load(record("child", root.id(), Fields.EMPTY)));
    }

    @Test
    public void aCascadeThatStopsLeavesNoOrphans() {
        RecordStore broken = new RecordStore() {
            private int saved;

            @Override
            protected void saveDeletion(Deletion deletion) {
                if (++saved == 3)
                    throw new IllegalStateException("disk full");
            }
        };
        ContentRecord root = record("root", null, Fields.EMPTY);
        ContentRecord middle = record("middle", root.id(), Fields.EMPTY);
        ContentRecord child = record("child", middle.id(), Fields.EMPTY);
        Arrays.asList(root, middle, child).forEach(broken::put);

        assertThrows(IllegalStateException.class, () -> broken.delete(root.id(), ChildPolicy.CASCADE));

        assertEquals(1, broken.all().size());
        assertNotNull(broken.get(root.id()));
        assertEquals(2, broken.deletions().size());
    }

    @Test
    public void laterChangesWinWhenCombined() {
        RecordId aura = RecordId.random();
        Fields one = Fields.builder().set("color", Value.color(1)).build();
        Fields two = Fields.builder().set("color", Value.color(2)).build();
        Fields base = Fields.builder().set("color", Value.color(1)).change("l", EntryChange.add("a", one)).embed("aura", Embed.of(aura, one)).build();

        Fields merged = base.then(Fields.builder().set("color", Value.color(2))
            .change("l", EntryChange.edit("a", two)).embed("aura", Embed.override(two)).build());

        assertEquals(Value.color(2), merged.values().get("color"));
        assertEquals(2, merged.lists().get("l").size());
        assertEquals(aura, merged.embeds().get("aura").target());
        assertEquals(Value.color(2), merged.embeds().get("aura").overrides().values().get("color"));
        assertTrue(base.then(Fields.builder().embed("aura", Embed.none()).build()).embeds().get("aura").isNone());
        assertEquals(1, base.lists().get("l").size());
    }

    @Test
    public void theTestResolverReadsOwnFieldsOnly() {
        ContentRecord base = put("base", null, "a");
        ContentRecord child = record("child", base.id(), Fields.builder().set("b", Value.constant(1))
            .change("l", EntryChange.add("e", Fields.builder().set("c", Value.constant(2)).build())).build());
        store.put(child);

        Resolved resolved = new OwnFieldsResolver(store).resolve(child.id());

        assertNull(resolved.root().get("a"));
        assertEquals(Value.constant(1), resolved.root().get("b"));
        assertEquals(Value.constant(2), resolved.root().lists().get("l").get(0).node().get("c"));
        assertEquals(child.id(), resolved.root().values().get("b").from());
        assertNull(new OwnFieldsResolver(store).resolve(RecordId.random()));
    }
}
