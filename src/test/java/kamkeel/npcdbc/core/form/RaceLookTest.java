package kamkeel.npcdbc.core.form;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.Embed;
import kamkeel.npcdbc.core.record.EntryChange;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.InheritingResolver;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordStore;
import kamkeel.npcdbc.core.record.Resolved;
import kamkeel.npcdbc.core.record.Value;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class RaceLookTest {
    private static final int HUMAN = 0, SAIYAN = 1, HALF_SAIYAN = 2, MAJIN = 5;

    private final RecordStore records = new RecordStore();
    private final InheritingResolver resolver = new InheritingResolver(records);

    private RecordId put(ContentKind kind, String name, RecordId parent, Fields.Builder fields) {
        RecordId id = RecordId.random();
        records.put(new ContentRecord(id, kind, ResourceKey.custom(name), parent, fields.build()));
        return id;
    }

    private RecordForm form(RecordId id) {
        Resolved resolved = resolver.resolve(id);
        RecordForm form = resolved.as(RecordForm.TYPE);
        assertEquals(Collections.emptyList(), resolved.problems());
        return form;
    }

    private static Value constant(Object value) {
        return Value.constant(value);
    }

    @Test
    public void the1_2_1RaceBecomesRaces() {
        assertTrue(form(put(ContentKind.FORM, "any", null, Fields.builder())).races().any());
        FormRaces saiyans = form(put(ContentKind.FORM, "saiyans", null, Fields.builder().set("race", constant(12)))).races();
        assertFalse(saiyans.any());
        assertEquals(new HashSet<>(Arrays.asList("dbc:saiyan", "dbc:half_saiyan")), saiyans.names());
        assertTrue(saiyans.includes(HALF_SAIYAN));
        assertFalse(saiyans.includes(HUMAN));
        FormRaces majin = form(put(ContentKind.FORM, "majin", null, Fields.builder().set("race", constant(5)))).races();
        assertTrue(majin.includes(MAJIN));
        assertFalse(majin.includes(SAIYAN));
        FormRaces nobody = form(put(ContentKind.FORM, "nobody", null, Fields.builder().set("race", constant(9)))).races();
        assertFalse(nobody.any() || nobody.includes(HUMAN) || nobody.includes(9));
    }

    @Test
    public void listedRacesComeBeforeTheOldValue() {
        RecordId base = put(ContentKind.FORM, "base", null, Fields.builder().set("race", constant(1)));
        FormRaces listed = form(put(ContentKind.FORM, "listed", base,
            Fields.builder().set("races", constant("dbc:human")))).races();
        assertEquals(Collections.singleton("dbc:human"), listed.names());
        assertFalse(listed.any());
        assertTrue(form(put(ContentKind.FORM, "open", base, Fields.builder().set("anyRace", constant(true)))).races().any());
        assertFalse(form(put(ContentKind.FORM, "none", null, Fields.builder().set("races", constant(""))))
            .races().includes(HUMAN));
    }

    @Test
    public void aRaceLookLiesOverTheGeneralOne() {
        RecordId aura = put(ContentKind.AURA, "aura", null, Fields.builder());
        Fields saiyan = Fields.builder().set("races", constant("dbc:saiyan,dbc:half_saiyan"))
            .set("hairType", constant("ssj2")).set("bodyCM", Value.color(-1)).embed("aura", Embed.none()).build();
        RecordId base = put(ContentKind.FORM, "base", null, Fields.builder()
            .set("hairType", constant("ssj")).set("bodyCM", Value.color(0x123456)).set("formSize", constant(2))
            .embed("aura", Embed.of(aura, Fields.EMPTY))
            .change("raceLooks", EntryChange.add("s", saiyan)));

        RecordForm form = form(base);
        assertEquals("ssj", form.appearance().hair().type());
        assertEquals("ssj", form.appearance(HUMAN).hair().type());
        assertNotNull(form.appearance().aura());
        FormAppearance look = form.appearance(SAIYAN);
        assertEquals("ssj2", look.hair().type());
        assertEquals("set by the race to none", -1, look.colors().bodyCM());
        assertNull("taken away", look.aura());
        assertEquals("from the general look", 2, look.body().size(), 0);
        assertEquals(look, form.appearance(HALF_SAIYAN));

        // The child's general hair doesn't beat the parent's race hair; its own entry does, over the parent's.
        RecordId child = put(ContentKind.FORM, "child", base, Fields.builder().set("hairType", constant("ssj3"))
            .set("formSize", constant(3))
            .change("raceLooks", EntryChange.add("h", Fields.builder().set("races", constant("dbc:half_saiyan"))
                .set("hairColor", Value.color(0xff0000)).embed("aura", Embed.of(aura, Fields.EMPTY)).build())));
        RecordForm inherited = form(child);
        assertEquals("ssj3", inherited.appearance(HUMAN).hair().type());
        assertEquals("ssj2", inherited.appearance(SAIYAN).hair().type());
        assertEquals("ssj2", inherited.appearance(HALF_SAIYAN).hair().type());
        assertEquals(0xff0000, inherited.appearance(HALF_SAIYAN).colors().hair());
        assertNotNull(inherited.appearance(HALF_SAIYAN).aura());
        assertNull(inherited.appearance(SAIYAN).aura());
        assertEquals(3, inherited.appearance(SAIYAN).body().size(), 0);

        // Reset: without the value in the parent's block, the child's is used again.
        RecordId reset = put(ContentKind.FORM, "reset", base, Fields.builder().set("hairType", constant("ssj3"))
            .change("raceLooks", EntryChange.edit("s", Fields.builder().set("races", constant("dbc:saiyan")).build())));
        assertEquals("ssj2", form(reset).appearance(SAIYAN).hair().type());
        assertEquals("ssj3", form(reset).appearance(HALF_SAIYAN).hair().type());
    }
}
