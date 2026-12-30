package kamkeel.npcdbc.core.record;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import org.junit.Test;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class RecordMessagesTest {
    private static ContentRecord record(String name, Value value) {
        Fields fields = Fields.builder().set("v", value)
            .change("l", EntryChange.add("a", Fields.builder().set("flag", Value.constant(false)).build()).first()).build();
        return new ContentRecord(RecordId.random(), ContentKind.AURA, ResourceKey.custom(name), null, fields);
    }

    private static List<Map<String, Object>> written(RecordSource source) {
        return source.all().stream().map(RecordCodec::write).collect(Collectors.toList());
    }

    @Test
    public void aMirrorEndsUpLikeTheStore() throws IOException {
        RecordStore store = new RecordStore();
        ContentRecord whole = record("whole", Value.constant(Long.MAX_VALUE));
        ContentRecord decimal = record("decimal", Value.constant(2.0));
        store.put(whole);
        store.put(decimal);
        RecordMirror mirror = new RecordMirror();

        RecordMessages.apply(RecordMessages.all(store.all()), mirror);
        assertEquals(written(store), written(mirror));

        char[] text = new char[70000];
        Arrays.fill(text, '界');
        store.put(whole.withFields(Fields.builder().set("v", Value.constant(new String(text))).build()));
        RecordMessages.apply(RecordMessages.changed(store.get(whole.id())), mirror);
        store.delete(decimal.id(), ChildPolicy.CASCADE);
        RecordMessages.apply(RecordMessages.removed(decimal.id()), mirror);

        assertEquals(written(store), written(mirror));
    }

    @Test
    public void aBrokenMessageChangesNothing() {
        RecordMirror mirror = new RecordMirror();
        mirror.changed(record("kept", Value.constant(1)));
        List<Map<String, Object>> before = written(mirror);
        byte[] message = RecordMessages.all(mirror.all());

        assertThrows(IOException.class, () -> RecordMessages.apply(Arrays.copyOf(message, message.length - 1), mirror));
        // A text that claims far more bytes than there are.
        assertThrows(IOException.class, () -> RecordMessages.apply(new byte[]{2, 2, 127, -1, -1, -1}, mirror));
        assertThrows(IOException.class, () -> RecordMessages.apply(new byte[]{9, 5}, mirror));

        assertEquals(before, written(mirror));
    }
}
