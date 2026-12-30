package kamkeel.npcdbc.core.player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * What the server has told a client about players: everything about itself, and others' selections. It can still
 * hold a deleted record until the player's next change, so skip what {@code Content.CLIENT} doesn't have.
 */
public final class PlayerMirror {
    private final Map<UUID, PlayerRecords> players = new HashMap<>();

    private UUID self;

    /**
     * The client's own player. On an offline server its UUID here can differ from the one the client has for itself,
     * so don't look it up with {@link #get}.
     */
    public PlayerRecords own() {
        return get(self);
    }

    /** Never null. A copy. */
    public PlayerRecords get(UUID player) {
        PlayerRecords known = players.get(player);
        return known == null ? new PlayerRecords() : known.copy();
    }

    void put(UUID player, PlayerRecords records, boolean own) {
        // The message for everyone reaches the player too, and must not cut down what they have.
        if (!own && player.equals(self))
            return;
        players.put(player, records);
        if (own)
            self = player;
    }

    public void clear() {
        players.clear();
        self = null;
    }
}
