package kamkeel.npcdbc.core.record;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

public class FieldTest {
    private static final Field<Integer> SIZE = Field.integer("size", 3, 1, 10);
    private static final Field<String> LABEL = Field.text("label");
    private static final Field<Integer> COLOR = Field.color("color", 0xFFFFFF);
    private static final Field<RecordId> NEXT = Field.reference("next");
    private static final Field<int[]> COST = Field.perLevel("cost", 4, 5);

    private static final class Sample {
        final int size, color;
        final String label;
        final RecordId next;
        final int[] cost;

        Sample(RecordValues values) {
            size = values.get(SIZE);
            label = values.get(LABEL);
            color = values.get(COLOR);
            next = values.get(NEXT);
            cost = values.get(COST);
        }
    }

    private static final RecordType<Sample> TYPE = RecordType.of(Sample::new, SIZE, LABEL, COLOR, NEXT, COST);

    private final RecordStore records = new RecordStore();
    private final Resolver resolver = new InheritingResolver(records);
    private final RecordId id = RecordId.random();

    private Resolved resolve(Fields fields) {
        records.put(new ContentRecord(id, ContentKind.AURA, ResourceKey.custom("sample"), null, fields));
        return resolver.resolve(id);
    }

    @Test
    public void unsetValuesTakeTheDefaults() {
        Resolved resolved = resolve(Fields.EMPTY);
        Sample sample = resolved.as(TYPE);

        assertEquals(3, sample.size);
        assertNull(sample.label);
        assertEquals(0xFFFFFF, sample.color);
        assertNull(sample.next);
        assertArrayEquals(new int[]{5, 5, 5, 5}, sample.cost);
        assertEquals(0, resolved.problems().size());
    }

    @Test
    public void setValuesAreRead() {
        RecordId next = RecordId.random();
        Sample sample = resolve(Fields.builder()
            .set("size", Value.constant(7))
            .set("label", Value.constant("a"))
            .set("color", Value.color(0x102030))
            .set("next", Value.reference(next))
            .set("cost.2", Value.constant(20))
            .set("cost.4", Value.constant(40))
            .build()).as(TYPE);

        assertEquals(7, sample.size);
        assertEquals("a", sample.label);
        assertEquals(0x102030, sample.color);
        assertEquals(next, sample.next);
        assertArrayEquals(new int[]{5, 20, 20, 40}, sample.cost);
    }

    @Test
    public void valuesThatDoNotFitAreReported() {
        Resolved resolved = resolve(Fields.builder()
            .set("size", Value.constant(99))
            .set("label", Value.constant(1))
            .set("color", Value.constant(1))
            .set("next", Value.constant("x"))
            .set("cost.1", Value.constant(-1))
            .set("cost.2", Value.reserved(Value.Kind.FORMULA, "1+1"))
            .build());
        Sample sample = resolved.as(TYPE);

        assertEquals(10, sample.size);
        assertNull(sample.label);
        assertEquals(0xFFFFFF, sample.color);
        assertNull(sample.next);
        assertArrayEquals(new int[]{5, 5, 5, 5}, sample.cost);
        assertEquals(6, resolved.problems().size());
        assertEquals("aura npcdbc:custom/sample: size: 99 is not from 1 to 10", resolved.problems().get(0));
        resolved.as(TYPE);
        assertEquals("read once", 6, resolved.problems().size());
    }

    @Test
    public void theObjectIsKeptUntilARecordChanges() {
        Resolved resolved = resolve(Fields.EMPTY);
        Sample sample = resolved.as(TYPE);
        assertSame(sample, resolver.resolve(id).as(TYPE));

        assertNotSame(sample, resolve(Fields.EMPTY).as(TYPE));
    }

    @Test(expected = IllegalArgumentException.class)
    public void aFieldThatIsNotListedCannotBeRead() {
        resolve(Fields.EMPTY).as(RecordType.of(values -> values.get(SIZE)));
    }
}
