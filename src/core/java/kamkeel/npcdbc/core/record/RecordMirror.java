package kamkeel.npcdbc.core.record;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A client's copy. It checks nothing, so changes may arrive in any order. */
public final class RecordMirror implements RecordSource, RecordReceiver {
    private final Map<RecordId, ContentRecord> records = new LinkedHashMap<>();
    private final List<RecordListener> listeners = new ArrayList<>();

    @Override
    public ContentRecord get(RecordId id) {
        return records.get(id);
    }

    @Override
    public Collection<ContentRecord> all() {
        return Collections.unmodifiableCollection(records.values());
    }

    @Override
    public void all(Collection<ContentRecord> records) {
        for (RecordId id : new ArrayList<>(this.records.keySet()))
            removed(id);
        records.forEach(this::changed);
    }

    @Override
    public void changed(ContentRecord record) {
        records.put(record.id(), record);
        listeners.forEach(listener -> listener.changed(record));
    }

    @Override
    public void removed(RecordId id) {
        if (records.remove(id) != null)
            listeners.forEach(listener -> listener.removed(id));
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
