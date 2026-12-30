package kamkeel.npcdbc.core.record;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

public class RecordCodecTest {
    private static ContentRecord full() {
        Fields overlay = Fields.builder().set("color", Value.color(-1)).build();
        Fields fields = Fields.builder()
            .set("name", Value.constant("§4Super"))
            .set("str", Value.constant(1.5f))
            .set("level", Value.constant(3))
            .set("hidden", Value.constant(true))
            .set("next", Value.reference(RecordId.random()))
            .set("dex", Value.reserved(Value.Kind.FORMULA, "str * 2"))
            .change("overlays", EntryChange.add("a", overlay))
            .change("overlays", EntryChange.add("b", overlay).after("a"))
            .change("overlays", EntryChange.edit("c", overlay).first())
            .change("overlays", EntryChange.remove("d"))
            .embed("aura", Embed.of(RecordId.random(), overlay))
            .embed("outline", Embed.override(overlay))
            .embed("sound", Embed.none())
            .build();
        return new ContentRecord(RecordId.random(), ContentKind.FORM, ResourceKey.custom("super"), RecordId.random(), fields);
    }

    @Test
    public void everythingSurvivesWritingAndReading() {
        Map<String, Object> written = RecordCodec.write(full());
        ContentRecord read = RecordCodec.read(written);
        assertEquals(written, RecordCodec.write(read));
        assertEquals(Value.constant(3L), read.fields().values().get("level"));
        assertEquals(Value.constant(1.5), read.fields().values().get("str"));
        assertEquals("a", read.fields().lists().get("overlays").get(1).afterId());
    }

    @Test
    public void whatItDoesNotUnderstandIsRefused() {
        Map<String, Object> newer = RecordCodec.write(full());
        newer.put("format", 2);
        assertThrows(IllegalArgumentException.class, () -> RecordCodec.read(newer));
        Map<String, Object> extra = RecordCodec.write(full());
        extra.put("glow", true);
        assertThrows(IllegalArgumentException.class, () -> RecordCodec.read(extra));
        Map<String, Object> bare = new LinkedHashMap<>(RecordCodec.write(full()));
        bare.put("fields", map("values", map("str", 1.5)));
        assertThrows(IllegalArgumentException.class, () -> RecordCodec.read(bare));
        bare.put("fields", map("values", map("str", map("constant", Double.NaN))));
        assertThrows(IllegalArgumentException.class, () -> RecordCodec.read(bare));
        assertThrows(IllegalArgumentException.class, () -> RecordCodec.read("text"));
    }

    @Test
    public void builtInIdsAreFixed() {
        RecordId ssj = RecordId.builtIn(ContentKind.FORM, ResourceKey.parse("npcdbc:ssj"));
        assertEquals(ssj, RecordId.builtIn(ContentKind.FORM, ResourceKey.parse("npcdbc:ssj")));
        assertNotEquals(ssj, RecordId.builtIn(ContentKind.AURA, ResourceKey.parse("npcdbc:ssj")));
        assertEquals(ssj, RecordId.parse(ssj.toString()));
        assertNull(RecordId.parse("1-2-3-4-5"));
    }

    private static Map<String, Object> map(String key, Object value) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(key, value);
        return map;
    }
}
