package kamkeel.npcdbc.core.outline;

import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.core.player.PlayerStore;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordStore;
import kamkeel.npcdbc.core.record.Resolved;
import kamkeel.npcdbc.core.record.Resolver;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Who has which outline and which one is selected. Saving throws as {@link PlayerStore#save} does. */
public final class OutlineBook {
    public static final String SLOT = "outline";

    private final RecordStore records;
    private final Resolver resolver;
    private final PlayerStore players;

    public OutlineBook(RecordStore records, Resolver resolver, PlayerStore players) {
        this.records = records;
        this.resolver = resolver;
        this.players = players;
    }

    /** The running server's outlines. Null while no server runs. */
    public static OutlineBook server() {
        return Content.records() == null ? null : new OutlineBook(Content.records(), Content.resolver(), Content.players());
    }

    /** The outline a player has selected, on a server or a client. Null without one, or if it is disabled. */
    public static RecordOutline selected(PlayerRecords player, Resolver resolver) {
        RecordId id = player.selected(SLOT);
        return id == null ? null : outline(resolver, id);
    }

    private static RecordOutline outline(Resolver resolver, RecordId id) {
        Resolved resolved = resolver.resolve(id);
        return resolved == null || !resolved.enabled() || resolved.record().kind() != ContentKind.OUTLINE ? null : resolved.as(RecordOutline.TYPE);
    }

    public List<RecordOutline> outlines() {
        List<RecordOutline> outlines = new ArrayList<>();
        for (ContentRecord record : records.all()) {
            RecordOutline outline = record.kind() == ContentKind.OUTLINE ? outline(resolver, record.id()) : null;
            if (outline != null)
                outlines.add(outline);
        }
        return outlines;
    }

    /** By key, or by the name of a custom one. Null if there is none. */
    public RecordOutline find(String typed) {
        ContentRecord record = records.findTyped(ContentKind.OUTLINE, typed);
        return record == null ? null : outline(resolver, record.id());
    }

    public boolean has(UUID player, RecordOutline outline) {
        return players.load(player).owns(outline.id());
    }

    public RecordOutline selected(UUID player) {
        return selected(players.load(player), resolver);
    }

    public void give(UUID player, RecordOutline outline) {
        PlayerRecords owned = players.load(player);
        owned.add(outline.id());
        players.save(player, owned);
    }

    /** Also clears it if selected. False if the player didn't have it. */
    public boolean take(UUID player, RecordOutline outline) {
        PlayerRecords owned = players.load(player);
        if (!owned.owns(outline.id()))
            return false;
        owned.remove(outline.id());
        players.save(player, owned);
        return true;
    }

    /** False if the player doesn't have it. */
    public boolean select(UUID player, RecordOutline outline) {
        PlayerRecords owned = players.load(player);
        if (!owned.owns(outline.id()))
            return false;
        owned.select(SLOT, outline.id());
        players.save(player, owned);
        return true;
    }

    public void clear(UUID player) {
        PlayerRecords owned = players.load(player);
        owned.select(SLOT, null);
        players.save(player, owned);
    }
}
