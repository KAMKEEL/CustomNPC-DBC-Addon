package kamkeel.npcdbc.core.record;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.core.player.PlayerStore;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Records of one kind of which players have some and select one, such as outlines: who has which and which is
 * selected. Saving throws as {@link PlayerStore#save} does.
 */
public final class SelectableBook<T extends Identified> {
    /** The kind of record, the player's selection slot and how a record is read. One constant per kind. */
    public record Shelf<T extends Identified>(ContentKind kind, String slot, RecordType<T> type) {
    }

    private final Shelf<T> shelf;
    private final RecordStore records;
    private final Resolver resolver;
    private final PlayerStore players;

    public SelectableBook(Shelf<T> shelf, RecordStore records, Resolver resolver, PlayerStore players) {
        this.shelf = shelf;
        this.records = records;
        this.resolver = resolver;
        this.players = players;
    }

    /** What a player has selected, on a server or a client. Null without one, or if it is disabled. */
    public static <T extends Identified> T selected(Shelf<T> shelf, PlayerRecords player, Resolver resolver) {
        RecordId id = player.selected(shelf.slot());
        return id == null ? null : read(shelf, resolver, id);
    }

    /** Null if there is no such record of this kind, or it is disabled. */
    public static <T extends Identified> T read(Shelf<T> shelf, Resolver resolver, RecordId id) {
        Resolved resolved = resolver.resolve(id);
        return resolved == null || !resolved.enabled() || resolved.record().kind() != shelf.kind() ? null : resolved.as(shelf.type());
    }

    public List<T> all() {
        List<T> all = new ArrayList<>();
        for (ContentRecord record : records.all()) {
            T object = record.kind() == shelf.kind() ? read(shelf, resolver, record.id()) : null;
            if (object != null)
                all.add(object);
        }
        return all;
    }

    /** By key, or by the name of a custom one. Null if there is none. */
    public T find(String typed) {
        ContentRecord record = records.findTyped(shelf.kind(), typed);
        return record == null ? null : read(shelf, resolver, record.id());
    }

    public boolean has(UUID player, T record) {
        return players.load(player).owns(record.id());
    }

    public T selected(UUID player) {
        return selected(shelf, players.load(player), resolver);
    }

    public void give(UUID player, T record) {
        PlayerRecords owned = players.load(player);
        owned.add(record.id());
        players.save(player, owned);
    }

    /** Also clears it if selected. False if the player didn't have it. */
    public boolean take(UUID player, T record) {
        PlayerRecords owned = players.load(player);
        if (!owned.owns(record.id()))
            return false;
        owned.remove(record.id());
        players.save(player, owned);
        return true;
    }

    /** False if the player doesn't have it. */
    public boolean select(UUID player, T record) {
        PlayerRecords owned = players.load(player);
        if (!owned.owns(record.id()))
            return false;
        owned.select(shelf.slot(), record.id());
        players.save(player, owned);
        return true;
    }

    public void clear(UUID player) {
        PlayerRecords owned = players.load(player);
        owned.select(shelf.slot(), null);
        players.save(player, owned);
    }
}
