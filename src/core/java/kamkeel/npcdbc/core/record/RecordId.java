package kamkeel.npcdbc.core.record;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** What saved data points to. A new record gets a new one, also under an old key. */
public final class RecordId {
    private final UUID uuid;

    private RecordId(UUID uuid) {
        this.uuid = uuid;
    }

    public static RecordId random() {
        return new RecordId(UUID.randomUUID());
    }

    /** The same on every server and in every version. */
    public static RecordId builtIn(ContentKind kind, ResourceKey key) {
        return new RecordId(UUID.nameUUIDFromBytes((kind.getName() + "/" + key).getBytes(StandardCharsets.UTF_8)));
    }

    /** Null for bad text. */
    public static RecordId parse(String text) {
        if (text == null || text.length() != 36)
            return null;
        try {
            UUID uuid = UUID.fromString(text);
            return uuid.toString().equals(text) ? new RecordId(uuid) : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof RecordId && uuid.equals(((RecordId) other).uuid);
    }

    @Override
    public int hashCode() {
        return uuid.hashCode();
    }

    @Override
    public String toString() {
        return uuid.toString();
    }
}
