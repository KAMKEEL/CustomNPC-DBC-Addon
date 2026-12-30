package kamkeel.npcdbc.core.record;

public interface Resolver {
    /** Null if there is no such record. */
    Resolved resolve(RecordId id);
}
