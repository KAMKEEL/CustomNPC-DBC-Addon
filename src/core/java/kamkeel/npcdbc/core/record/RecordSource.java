package kamkeel.npcdbc.core.record;

import java.util.Collection;

public interface RecordSource {
    /** Null if there is none. */
    ContentRecord get(RecordId id);

    Collection<ContentRecord> all();

    /** To know when to drop what was worked out from a record. */
    void listen(RecordListener listener);

    void unlisten(RecordListener listener);
}
