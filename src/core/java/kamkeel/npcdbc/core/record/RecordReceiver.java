package kamkeel.npcdbc.core.record;

import java.util.Collection;

/**
 * The far end of sync. A sender gives it {@link #all} on join and then listens to the store for it.
 */
public interface RecordReceiver extends RecordListener {
    /** Replaces everything it held. */
    void all(Collection<ContentRecord> records);
}
