package kamkeel.npcdbc.core.player;

import java.util.Collection;
import java.util.UUID;
import java.util.function.Supplier;

/** Who gets told what about the players who are online. Listens to the store from its creation. */
public final class PlayerSharing {
    public interface Outbox {
        void toAll(byte[] message);

        void to(UUID player, byte[] message);
    }

    private final PlayerStore players;
    private final Supplier<Collection<UUID>> online;
    private final Outbox outbox;

    public PlayerSharing(PlayerStore players, Supplier<Collection<UUID>> online, Outbox outbox) {
        this.players = players;
        this.online = online;
        this.outbox = outbox;
        players.listen(this::changed);
    }

    /** Sends the newcomer everyone's selections, and everyone the newcomer's. */
    public void join(UUID newcomer) {
        for (UUID other : online.get())
            if (!other.equals(newcomer))
                outbox.to(newcomer, PlayerMessages.visible(other, players.load(other)));
        changed(newcomer);
    }

    private void changed(UUID player) {
        if (!online.get().contains(player))
            return;
        PlayerRecords records = players.load(player);
        outbox.toAll(PlayerMessages.visible(player, records));
        // After the one for everyone, which the player gets too.
        outbox.to(player, PlayerMessages.own(player, records));
    }
}
