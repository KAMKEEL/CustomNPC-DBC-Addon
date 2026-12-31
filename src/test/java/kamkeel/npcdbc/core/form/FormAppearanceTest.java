package kamkeel.npcdbc.core.form;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.Embed;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.InheritingResolver;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordStore;
import kamkeel.npcdbc.core.record.Value;
import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class FormAppearanceTest {
    private final RecordStore records = new RecordStore();
    private final InheritingResolver resolver = new InheritingResolver(records);

    private RecordId record(ContentKind kind, String name, RecordId parent, Fields fields) {
        ContentRecord record = new ContentRecord(RecordId.random(), kind, ResourceKey.custom(name), parent, fields);
        records.put(record);
        return record.id();
    }

    private FormAppearance form(RecordId id) {
        return resolver.resolve(id).as(RecordForm.TYPE).appearance();
    }

    @Test
    public void aFormHasTheLooksOfANewOneIn121() {
        FormAppearance form = form(record(ContentKind.FORM, "plain", null, Fields.EMPTY));

        assertEquals("base", form.hair().type());
        assertEquals(1, form.body().size(), 0);
        assertTrue(form.body().keepOriginalSize());
        assertTrue(form.face().eyebrows());
        assertEquals(-1, form.colors().hair());
        assertEquals("jinryuudragonbc:1610.sss", form.sounds().ascend());
        assertTrue(form.face().disabled(0).isEmpty());
        assertNull(form.aura());
        assertNull(form.overlay());
        assertTrue(!form.needsTail());
    }

    @Test
    public void aCustomizableFormTakesThePlayersColorPartByPart() {
        FormAppearance own = form(record(ContentKind.FORM, "own", null, Fields.builder()
            .set("isCustomizable", Value.constant(true)).set("hairColor", Value.color(0xff0000))
            .set("eyeColor", Value.color(0x0000ff)).build()));
        FormAppearance seen = own.customized(part -> part == FormColor.HAIR || part == FormColor.BODY ? 0 : -1);

        assertEquals(0, seen.colors().hair());
        assertEquals(0, seen.colors().bodyCM());
        assertEquals(0x0000ff, seen.colors().eye());
        assertEquals(-1, seen.colors().fur());
    }

    @Test
    public void aFormThatIsNotCustomizableKeepsItsColors() {
        FormAppearance fixed = form(record(ContentKind.FORM, "fixed", null,
            Fields.builder().set("hairColor", Value.color(0xff0000)).build()));

        assertEquals(0xff0000, fixed.customized(part -> 0).colors().hair());
    }

    @Test
    public void aChildKeepsItsParentsLooksAndEmbeds() {
        RecordId aura = record(ContentKind.AURA, "gold", null, Fields.EMPTY);
        RecordId parent = record(ContentKind.FORM, "parent", null, Fields.builder()
            .set("hairType", Value.constant("ssj4")).set("hairColor", Value.color(0xff0000))
            .embed("aura", Embed.of(aura, Fields.EMPTY)).build());
        RecordId child = record(ContentKind.FORM, "child", parent,
            Fields.builder().set("hairColor", Value.color(0x00ff00)).build());

        assertTrue(form(child).needsTail());
        assertEquals(0x00ff00, form(child).colors().hair());
        assertEquals(aura, form(child).aura().id());
    }

    @Test
    public void faceSettingsCountOnlyWhileTurnedOn() {
        Fields parts = Fields.builder().set("face.all", Value.constant("Nose")).set("face.2", Value.constant("Mouth, LeftEye")).build();
        RecordId off = record(ContentKind.FORM, "off", null, parts);
        RecordId on = record(ContentKind.FORM, "on", off, Fields.builder().set("faceEnabled", Value.constant(true)).build());

        assertTrue(form(off).face().disabled(2).isEmpty());
        assertEquals(new HashSet<>(Arrays.asList("Mouth", "LeftEye")), form(on).face().disabled(2));
        assertEquals(new HashSet<>(Arrays.asList("Nose")), form(on).face().disabled().get(FormAppearance.EYE_TYPES));
        assertTrue(form(on).face().disabled(0).isEmpty());
    }
}
