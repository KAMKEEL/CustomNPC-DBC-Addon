package kamkeel.npcdbc.core.player;

import kamkeel.npcdbc.core.form.FormBook;
import kamkeel.npcdbc.core.form.FormColor;
import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordStore;
import kamkeel.npcdbc.core.record.Value;
import org.junit.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class PlayerSharingTest {
    private final PlayerStore store = new MemoryPlayerStore(new RecordStore());
    private final Set<UUID> online = new LinkedHashSet<>();
    private final Map<UUID, PlayerMirror> clients = new HashMap<>();
    private final PlayerSharing sharing = new PlayerSharing(store, () -> online, new PlayerSharing.Outbox() {
        @Override
        public void toAll(byte[] message) {
            online.forEach(player -> to(player, message));
        }

        @Override
        public void to(UUID player, byte[] message) {
            try {
                PlayerMessages.apply(message, clients.get(player));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    });

    private UUID join(UUID player) {
        online.add(player);
        clients.put(player, new PlayerMirror());
        sharing.join(player);
        return player;
    }

    private static PlayerRecords having(RecordId record) {
        PlayerRecords records = new PlayerRecords();
        records.add(record);
        records.select("outline", record);
        return records;
    }

    @Test
    public void privateSlotsReachOnlyTheirOwner() {
        UUID first = join(UUID.randomUUID());
        UUID other = join(UUID.randomUUID());
        RecordId record = RecordId.random();
        PlayerRecords records = having(record);
        records.select(PlayerRecords.PRIVATE + "wheel", record);
        store.save(first, records);

        assertEquals(record, clients.get(first).own().selected(PlayerRecords.PRIVATE + "wheel"));
        assertNull(clients.get(other).get(first).selected(PlayerRecords.PRIVATE + "wheel"));
        assertEquals(record, clients.get(other).get(first).selected("outline"));
    }

    @Test
    public void ownersGetEverythingAndOthersTheSelections() {
        UUID first = join(UUID.randomUUID());
        RecordId record = RecordId.random();
        store.save(first, having(record));
        UUID later = join(UUID.randomUUID());

        assertTrue(clients.get(first).own().owns(record));
        assertTrue(clients.get(later).own().owned().isEmpty());
        assertEquals(record, clients.get(later).get(first).selected("outline"));
        assertTrue(clients.get(later).get(first).owned().isEmpty());

        store.save(later, having(record));
        assertEquals(record, clients.get(first).get(later).selected("outline"));
        assertTrue(clients.get(later).get(later).owns(record));
    }

    @Test
    public void othersSeeThePlayersColorsOfTheFormTheyAreInAndNothingElseOfIt() {
        UUID first = join(UUID.randomUUID());
        UUID other = join(UUID.randomUUID());
        RecordId in = RecordId.random(), notIn = RecordId.random();
        PlayerRecords records = new PlayerRecords();
        FormBook.setColor(records, in, FormColor.HAIR, 0x123456);
        FormBook.setColor(records, notIn, FormColor.HAIR, 0x654321);
        records.setProgress(in, RecordForm.LEVEL, Value.constant(5));
        records.select(FormBook.ACTIVE, in);
        store.save(first, records);

        PlayerRecords seen = clients.get(other).get(first);
        assertEquals(0x123456, FormBook.color(seen, in, FormColor.HAIR).getAsInt());
        assertNull(seen.progress(in, RecordForm.LEVEL));
        assertTrue(!FormBook.color(seen, notIn, FormColor.HAIR).isPresent());

        records.select(FormBook.ACTIVE, null);
        store.save(first, records);
        assertTrue(clients.get(other).get(first).progress().isEmpty());
    }

    @Test
    public void aNewcomerSeesWhatOthersAlreadySelectedAndLaterDeselections() {
        UUID first = join(UUID.randomUUID());
        RecordId record = RecordId.random();
        store.save(first, having(record));

        UUID later = join(UUID.randomUUID());
        assertEquals(record, clients.get(later).get(first).selected("outline"));

        PlayerRecords deselected = store.load(first);
        deselected.select("outline", null);
        store.save(first, deselected);
        assertNull(clients.get(later).get(first).selected("outline"));
        assertTrue(clients.get(first).own().owns(record));
    }

    @Test
    public void theMessageForEveryoneDoesNotCutDownOnesOwn() throws IOException {
        PlayerMirror client = new PlayerMirror();
        UUID self = UUID.randomUUID();
        RecordId record = RecordId.random();
        PlayerMessages.apply(PlayerMessages.own(self, having(record)), client);
        PlayerMessages.apply(PlayerMessages.visible(self, having(record)), client);
        assertTrue(client.own().owns(record));
    }

    @Test(expected = IOException.class)
    public void aBadMessageIsRefused() throws IOException {
        PlayerMessages.apply(new byte[]{2, 0, 0, 0, 0}, new PlayerMirror());
    }

    @Test
    public void nothingIsSentAboutPlayersWhoAreOffline() {
        UUID player = join(UUID.randomUUID());
        UUID offline = UUID.randomUUID();
        store.save(offline, having(RecordId.random()));
        assertNull(clients.get(player).get(offline).selected("outline"));
    }
}
