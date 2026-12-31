package kamkeel.npcdbc.core.player;

import kamkeel.npcdbc.core.form.FormBook;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.TreeBytes;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** What the server tells a {@link PlayerMirror} about one player, as bytes. */
public final class PlayerMessages {
    private PlayerMessages() {
    }

    /** For the player themself. */
    public static byte[] own(UUID player, PlayerRecords records) {
        return message(player, records, true);
    }

    private static byte[] message(UUID player, PlayerRecords records, boolean own) {
        Map<String, Object> tree = new LinkedHashMap<>();
        tree.put("own", own);
        tree.put("player", player.toString());
        tree.put("records", PlayerCodec.write(records));
        return TreeBytes.bytes(tree);
    }

    /**
     * For everyone: only what others can see, which is what is selected, without the private slots, and the player's
     * colours of the form they are in.
     */
    public static byte[] visible(UUID player, PlayerRecords records) {
        PlayerRecords selected = new PlayerRecords();
        records.selections().forEach((slot, id) -> {
            if (!slot.startsWith(PlayerRecords.PRIVATE))
                selected.select(slot, id);
        });
        RecordId form = records.selected(FormBook.ACTIVE);
        if (form != null)
            FormBook.copyColors(records, selected, form);
        return message(player, selected, false);
    }

    /** @throws IOException if the message can't be read; the mirror is then untouched */
    public static void apply(byte[] message, PlayerMirror to) throws IOException {
        Object tree = TreeBytes.read(new DataInputStream(new ByteArrayInputStream(message)));
        try {
            Map<?, ?> map = (Map<?, ?>) tree;
            to.put(UUID.fromString((String) map.get("player")), PlayerCodec.read(map.get("records")), Boolean.TRUE.equals(map.get("own")));
        } catch (IllegalArgumentException | ClassCastException | NullPointerException e) {
            throw new IOException("Bad player message", e);
        }
    }
}
