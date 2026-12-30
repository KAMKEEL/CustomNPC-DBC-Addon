package kamkeel.npcdbc.core.record;

import kamkeel.npcdbc.core.key.ResourceKey;

/** What the typed object of every record says about which record it is. */
public interface Identified {
    RecordId id();

    ResourceKey key();

    String name();
}
