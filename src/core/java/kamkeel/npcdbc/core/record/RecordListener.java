package kamkeel.npcdbc.core.record;

public interface RecordListener {
    /** A record was added or replaced. */
    void changed(ContentRecord record);

    void removed(RecordId id);
}
