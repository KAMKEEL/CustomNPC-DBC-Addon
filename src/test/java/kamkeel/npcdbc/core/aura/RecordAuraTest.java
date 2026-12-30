package kamkeel.npcdbc.core.aura;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.Embed;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.InheritingResolver;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordStore;
import kamkeel.npcdbc.core.record.SelectableBook;
import kamkeel.npcdbc.core.record.Value;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class RecordAuraTest {
    private final RecordStore records = new RecordStore();
    private final InheritingResolver resolver = new InheritingResolver(records);

    private RecordId record(ContentKind kind, String name, RecordId parent, Fields fields) {
        ContentRecord record = new ContentRecord(RecordId.random(), kind, ResourceKey.custom(name), parent, fields);
        records.put(record);
        return record.id();
    }

    private RecordAura aura(RecordId id) {
        return SelectableBook.read(RecordAura.SHELF, resolver, id);
    }

    @Test
    public void anAuraHasTheValuesOfANewOneIn121() {
        RecordAura aura = aura(record(ContentKind.AURA, "plain", null, Fields.EMPTY));

        assertEquals("default", aura.shape().type());
        assertEquals(-1, aura.shape().color1());
        assertFalse(aura.shape().copyDBCSuperformColors());
        assertTrue(aura.kaioken().enabled());
        assertEquals("jinryuudragonbc:DBC.aura", aura.sound().aura());
        assertNull(aura.outline());
        assertNull(aura.secondaryAura());
    }

    @Test
    public void aRecordOfAnotherKindIsNotTakenAsTheOutline() {
        RecordId other = record(ContentKind.AURA, "other", null, Fields.EMPTY);
        RecordId id = record(ContentKind.AURA, "wrong", null,
            Fields.builder().embed("outline", Embed.of(other, Fields.EMPTY)).build());

        assertNull(aura(id).outline());
        assertFalse(resolver.resolve(id).problems().isEmpty());
    }

    @Test
    public void theEmbeddedOutlineTakesTheOverridesOfTheAuraAndItsParent() {
        RecordId outline = record(ContentKind.OUTLINE, "red", null,
            Fields.builder().set("size", Value.constant(2)).set("speed", Value.constant(3)).build());
        RecordId parent = record(ContentKind.AURA, "parent", null, Fields.builder()
            .embed("outline", Embed.of(outline, Fields.builder().set("speed", Value.constant(4)).build())).build());
        RecordId child = record(ContentKind.AURA, "child", parent, Fields.builder()
            .embed("outline", Embed.override(Fields.builder().set("noiseSize", Value.constant(5)).build())).build());

        assertEquals(outline, aura(child).outline().id());
        assertEquals(2, aura(child).outline().size(), 0);
        assertEquals(4, aura(child).outline().speed(), 0);
        assertEquals(5, aura(child).outline().noiseSize(), 0);
        assertEquals(1, aura(parent).outline().noiseSize(), 0);
    }
}
