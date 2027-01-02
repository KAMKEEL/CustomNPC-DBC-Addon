package kamkeel.npcdbc.core.form;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.EntryChange;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.InheritingResolver;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordStore;
import kamkeel.npcdbc.core.record.Value;
import org.junit.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class RecordFormTest {
    private final RecordStore records = new RecordStore();
    private final InheritingResolver resolver = new InheritingResolver(records);

    private RecordId record(String name, RecordId parent, Fields fields) {
        ContentRecord record = new ContentRecord(RecordId.random(), ContentKind.FORM, ResourceKey.custom(name), parent, fields);
        records.put(record);
        return record.id();
    }

    private RecordForm form(RecordId id) {
        return resolver.resolve(id).as(RecordForm.TYPE);
    }

    @Test
    public void aFormHasTheValuesOfANewOneIn121() {
        RecordForm form = form(record("plain", null, Fields.EMPTY));

        assertEquals("§aNEW", form.menuName());
        assertTrue(form.races().any());
        assertEquals(-1, form.timer());
        assertTrue(form.links().fromPreviousOnly());
        assertNull(form.links().previous());
        assertEquals(Integer.valueOf(RecordForm.NO_STATE), form.links().requiredState().get(1));
        assertTrue(form.links().stacks().isEmpty());
        assertEquals(100, form.mastery().maxLevel(), 0);
        assertEquals(1.5f, form.mastery().attribute().minOrMax(), 0);
        assertEquals(0.01f, form.mastery().update().gain(), 0);
        assertEquals(5, form.mastery().fireKi().max(), 0);
        assertEquals(25, form.mastery().painThreshold());
        assertFalse(form.stacking().vanilla());
        assertTrue(form.stacking().kaioken());
        assertEquals(3, form.kaioken().multis(new float[]{1, 1, 1, 1, 1, 1, 3})[5], 0);
        assertFalse(form.stats().get("Melee").enabled());
        assertTrue(form.attributes().isEmpty());
        assertTrue(form.magic().isEmpty());
    }

    private static Fields magic(String attribute, int magic, float value) {
        return Fields.builder().set("attribute", Value.constant(attribute)).set("magic", Value.constant(magic))
            .set("value", Value.constant(value)).build();
    }

    @Test
    public void aChildChangesSingleMagicAttributes() {
        RecordId parent = record("magical", null, Fields.builder()
            .change("magic", EntryChange.add("fire", magic("magic_damage", 1, 5)))
            .change("magic", EntryChange.add("ice", magic("magic_damage", 2, 6)))
            .change("magic", EntryChange.add("ward", magic("magic_defense", 1, 7)))
            .build());
        RecordId child = record("apprentice", parent, Fields.builder()
            .change("magic", EntryChange.edit("fire", Fields.builder().set("value", Value.constant(9)).build()))
            .change("magic", EntryChange.remove("ward"))
            .change("magic", EntryChange.add("unfinished", Fields.EMPTY))
            .build());

        Map<Integer, Float> damage = new HashMap<>();
        damage.put(1, 9f);
        damage.put(2, 6f);
        assertEquals(Collections.singletonMap("magic_damage", damage), form(child).magic());
        assertEquals(Collections.singletonMap(1, 7f), form(parent).magic().get("magic_defense"));
    }

    @Test
    public void valuesOutsideWhatEditorsAllowAreKept() {
        RecordForm form = form(record("odd", null, Fields.builder()
            .set("requiredForm.0", Value.constant(-1))
            .set("kiDrainTimer", Value.constant(-100))
            .set("painThreshold", Value.constant(250))
            .set("kaiokenMultis.0", Value.constant(-1))
            .build()));

        assertEquals(Integer.valueOf(-1), form.links().requiredState().get(0));
        assertEquals(-100, form.mastery().kiDrainTimer());
        assertEquals(250, form.mastery().painThreshold());
        assertEquals(-1, form.kaioken().multis(new float[7])[0], 0);
        assertFalse(FormTransitions.mayAscend(false, -1, 0, false, null, null));
    }

    @Test
    public void aChildChangesOnlyWhatItSets() {
        RecordId other = RecordId.random(), third = RecordId.random();
        RecordId parent = record("base", null, Fields.builder()
            .set("strMulti", Value.constant(2))
            .set("attributeMulti.flat", Value.constant(3))
            .set("requiredForm.1", Value.constant(4))
            .set("next", Value.reference(other))
            .change("stacks", EntryChange.add("super", Fields.builder()
                .set("from", Value.reference(other)).set("to", Value.reference(third)).build()))
            .build());
        RecordId child = record("child", parent, Fields.builder()
            .set("dexMulti", Value.constant(5))
            .set("attributeMulti.perLevel", Value.constant(0.5))
            .build());

        RecordForm form = form(child);

        assertEquals(new RecordForm.Multipliers(2, 5, 1), form.multipliers());
        assertEquals(new RecordForm.Scaling(3, 0.5f, 1.5f), form.mastery().attribute());
        assertEquals(Integer.valueOf(4), form.links().requiredState().get(1));
        assertEquals(other, form.links().next());
        assertEquals(third, FormTransitions.stacked(form.links().stacks(), other));
    }
}
