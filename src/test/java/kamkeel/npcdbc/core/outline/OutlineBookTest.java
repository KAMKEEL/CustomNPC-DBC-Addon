package kamkeel.npcdbc.core.outline;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.player.MemoryPlayerStore;
import kamkeel.npcdbc.core.record.ChildPolicy;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.Embed;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.InheritingResolver;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordStore;
import kamkeel.npcdbc.core.record.SelectableBook;
import kamkeel.npcdbc.core.record.Value;
import org.junit.Test;

import java.util.Collections;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class OutlineBookTest {
    private final RecordStore records = new RecordStore();
    private final SelectableBook<RecordOutline> book =
        new SelectableBook<>(RecordOutline.SHELF, records, new InheritingResolver(records), new MemoryPlayerStore(records));
    private final UUID player = UUID.randomUUID();

    private ContentRecord record(ContentKind kind, String name, RecordId parent, Fields fields) {
        ContentRecord record = new ContentRecord(RecordId.random(), kind, ResourceKey.custom(name), parent, fields);
        records.put(record);
        return record;
    }

    @Test
    public void anOutlineHasTheDefaultsOf121AndKeepsToItsLimits() {
        record(ContentKind.OUTLINE, "plain", null, Fields.EMPTY);
        record(ContentKind.OUTLINE, "wild", null, Fields.builder().set("size", Value.constant(9))
            .set("speed", Value.constant(2.5)).set("innerColor", Value.color(0x123456)).build());

        RecordOutline plain = book.find("plain");
        assertEquals(0x00ffff, plain.innerColor());
        assertEquals(1, plain.size(), 0);
        assertEquals(0.55f, plain.colorInterpolation(), 0);

        RecordOutline wild = book.find("npcdbc:custom/wild");
        assertEquals(5, wild.size(), 0);
        assertEquals(2.5f, wild.speed(), 0);
        assertEquals(0x123456, wild.innerColor());
    }

    @Test
    public void onlyAGivenOutlineCanBeSelected() {
        record(ContentKind.OUTLINE, "red", null, Fields.EMPTY);
        RecordOutline red = book.find("red");

        assertFalse(book.select(player, red));
        assertNull(book.selected(player));
        book.give(player, red);
        assertTrue(book.select(player, red));
        assertEquals(red.id(), book.selected(player).id());

        book.clear(player);
        assertNull(book.selected(player));
        assertTrue(book.has(player, red));
        book.select(player, red);
        assertTrue(book.take(player, red));
        assertNull(book.selected(player));
        assertFalse(book.take(player, red));
    }

    @Test
    public void childrenInheritAndADeletedOutlineIsGone() {
        ContentRecord parent = record(ContentKind.OUTLINE, "parent", null, Fields.builder().set("size", Value.constant(3)).build());
        record(ContentKind.OUTLINE, "child", parent.id(), Fields.EMPTY);
        RecordOutline outline = book.find("parent");
        book.give(player, outline);
        book.select(player, outline);
        assertEquals(3, book.find("child").size(), 0);

        records.delete(parent.id(), ChildPolicy.PROMOTE);

        assertNull(book.selected(player));
        assertEquals(3, book.find("child").size(), 0);
    }

    @Test
    public void theRecordsThatEmbedOneAreFound() {
        ContentRecord outline = record(ContentKind.OUTLINE, "held", null, Fields.EMPTY);
        ContentRecord aura = record(ContentKind.AURA, "holder", null,
            Fields.builder().embed("outline", Embed.of(outline.id(), Fields.EMPTY)).build());

        assertEquals(Collections.singletonList(aura), records.embedding(outline.id()));
        assertTrue(records.embedding(aura.id()).isEmpty());
    }
}
