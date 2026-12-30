package kamkeel.npcdbc.core.record;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * The server's records. In memory as it is; storage extends it, overrides {@link #save}, {@link #erase}
 * and {@link #saveDeletion}, and reads with {@link #load} and {@link #restoreDeletion}. Not thread safe.
 */
public class RecordStore implements RecordSource {
    private final Map<RecordId, ContentRecord> records = new LinkedHashMap<>();
    private final Map<RecordId, Deletion> deletions = new LinkedHashMap<>();
    private final List<RecordListener> listeners = new ArrayList<>();

    @Override
    public ContentRecord get(RecordId id) {
        return records.get(id);
    }

    @Override
    public Collection<ContentRecord> all() {
        return Collections.unmodifiableCollection(records.values());
    }

    public ContentRecord find(ContentKind kind, ResourceKey key) {
        for (ContentRecord record : records.values()) {
            if (record.kind() == kind && record.key().equals(key))
                return record;
        }
        return null;
    }

    /** By key, or by the name of a custom one. Null if there is none. */
    public ContentRecord findTyped(ContentKind kind, String typed) {
        ResourceKey key = ResourceKey.parse(typed);
        if (key == null)
            key = ResourceKey.parse(ResourceKey.NAMESPACE + ":" + ResourceKey.CUSTOM_PREFIX + typed);
        return key == null ? null : find(kind, key);
    }

    /** The records that embed this one, also inside their lists and overrides. */
    public List<ContentRecord> embedding(RecordId id) {
        List<ContentRecord> embedding = new ArrayList<>();
        List<RecordId> held = new ArrayList<>();
        for (ContentRecord record : records.values()) {
            held.clear();
            record.fields().addEmbedded(held);
            if (held.contains(id))
                embedding.add(record);
        }
        return embedding;
    }

    /**
     * Adds or replaces a record. A missing parent is allowed, because files load in any order.
     *
     * @throws IllegalArgumentException if the record breaks a rule; nothing changes then
     */
    public void put(ContentRecord record) {
        check(record);
        save(record);
        add(record);
    }

    /**
     * Takes a record that is saved already, without saving it. If its parent was deleted meanwhile, it takes
     * over what that parent left, so load all deletions first.
     *
     * @throws IllegalArgumentException as {@link #put}, and if the ID is loaded already or the record was
     *                                  deleted with its parent
     */
    protected void load(ContentRecord record) {
        if (records.containsKey(record.id()))
            throw refuse(record, "another record has its ID");
        for (Deletion deletion; (deletion = deletions.get(record.parent())) != null; ) {
            if (deletion.policy() == ChildPolicy.CASCADE)
                throw refuse(record, "it was deleted with its parent");
            record = adopt(record, deletion);
        }
        check(record);
        add(record);
    }

    /** Drops a record without deleting it: its file is gone or about to be read again. */
    protected void unload(RecordId id) {
        if (records.remove(id) != null)
            listeners.forEach(listener -> listener.removed(id));
    }

    private void add(ContentRecord record) {
        records.put(record.id(), record);
        listeners.forEach(listener -> listener.changed(record));
    }

    private void check(ContentRecord record) {
        if (deletions.containsKey(record.id()))
            throw refuse(record, "its ID belonged to a deleted record");
        if (deletions.containsKey(record.parent()))
            throw refuse(record, "its parent was deleted");
        ContentRecord old = records.get(record.id());
        if (old != null && (old.kind() != record.kind() || !old.key().equals(record.key())))
            throw refuse(record, "a record's kind and key never change");
        ContentRecord sameKey = find(record.kind(), record.key());
        if (sameKey != null && !sameKey.id().equals(record.id()))
            throw refuse(record, "another record has its key");

        ContentRecord parent = records.get(record.parent());
        if (parent != null && parent.kind() != record.kind())
            throw refuse(record, "its parent is of another kind");
        if (holdsItself(record))
            throw refuse(record, "it would inherit from or contain itself");
        for (ContentRecord child : children(record.id())) {
            if (child.kind() != record.kind())
                throw refuse(record, "a child of it is of another kind");
        }
    }

    private boolean holdsItself(ContentRecord record) {
        Deque<RecordId> next = new ArrayDeque<>();
        Set<RecordId> seen = new HashSet<>();
        addHeld(record, next);
        while (!next.isEmpty()) {
            RecordId id = next.pop();
            if (id.equals(record.id()))
                return true;
            ContentRecord held = seen.add(id) ? records.get(id) : null;
            if (held != null)
                addHeld(held, next);
        }
        return false;
    }

    /** What resolving the record reads: its parent and everything it embeds. */
    private static void addHeld(ContentRecord record, Collection<RecordId> to) {
        if (record.parent() != null)
            to.add(record.parent());
        record.fields().addEmbedded(to);
    }

    private static IllegalArgumentException refuse(ContentRecord record, String why) {
        return new IllegalArgumentException(record.kind().getName() + " " + record.key() + ": " + why);
    }

    /**
     * Whoever calls this for a user has them confirm first ({@code docs/plan/record-rules.md}).
     * <p>
     * Does nothing if there is no such record. If saving throws part of the way, load the records again: that
     * finishes a deletion that keeps the children. A cascade leaves the upper part of the tree, to delete again.
     */
    public void delete(RecordId id, ChildPolicy policy) {
        Objects.requireNonNull(policy);
        ContentRecord deleted = records.get(id);
        if (deleted == null)
            return;
        if (policy == ChildPolicy.CASCADE) {
            // Deepest first, so that stopping part of the way leaves no child without its parent.
            for (ContentRecord child : children(id))
                delete(child.id(), policy);
        }
        Deletion deletion = leftBy(deleted, policy);
        saveDeletion(deletion);
        for (ContentRecord child : children(id))
            put(adopt(child, deletion));
        erase(deleted);
        deletions.put(id, deletion);
        unload(id);
    }

    public List<ContentRecord> children(RecordId id) {
        List<ContentRecord> children = new ArrayList<>();
        for (ContentRecord record : records.values()) {
            if (id.equals(record.parent()))
                children.add(record);
        }
        return children;
    }

    private Deletion leftBy(ContentRecord deleted, ChildPolicy policy) {
        Fields fields = Fields.EMPTY;
        RecordId parent = null;
        if (policy != ChildPolicy.CASCADE) {
            fields = deleted.fields();
            parent = deleted.parent();
        }
        if (policy == ChildPolicy.PROMOTE) {
            // A missing ancestor stays the parent, so the child stays disabled.
            for (ContentRecord next; parent != null && (next = records.get(parent)) != null; parent = next.parent())
                fields = next.fields().then(fields);
        }
        return new Deletion(deleted.id(), deleted.kind(), deleted.key(), policy, parent, fields);
    }

    private static ContentRecord adopt(ContentRecord child, Deletion parent) {
        return new ContentRecord(child.id(), child.kind(), child.key(), parent.parent(), parent.fields().then(child.fields()));
    }

    public boolean isDeleted(RecordId id) {
        return deletions.containsKey(id);
    }

    public Collection<Deletion> deletions() {
        return Collections.unmodifiableCollection(deletions.values());
    }

    /** For storage, before it loads again. */
    protected void unloadDeletion(RecordId id) {
        deletions.remove(id);
    }

    /** For storage, when it loads. */
    protected void restoreDeletion(Deletion deletion) {
        deletions.put(deletion.id(), deletion);
    }

    /** Called before the change is made, so throwing leaves the store as it was. */
    protected void save(ContentRecord record) {
    }

    protected void erase(ContentRecord record) {
    }

    protected void saveDeletion(Deletion deletion) {
    }

    @Override
    public void listen(RecordListener listener) {
        listeners.add(listener);
    }

    @Override
    public void unlisten(RecordListener listener) {
        listeners.remove(listener);
    }
}
