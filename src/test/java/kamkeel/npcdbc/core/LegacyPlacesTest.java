package kamkeel.npcdbc.core;

import kamkeel.npcdbc.core.aura.RecordAura;
import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.outline.RecordOutline;
import kamkeel.npcdbc.core.overlay.LayerScript;
import kamkeel.npcdbc.core.overlay.RecordOverlay;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.EntryChange;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.InheritingResolver;
import kamkeel.npcdbc.core.record.RecordCodec;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordStore;
import kamkeel.npcdbc.core.record.RecordType;
import kamkeel.npcdbc.core.record.Value;
import kamkeel.npcdbc.core.skill.Skill;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The places of 1.2.1's values that nothing reads yet: each must come back from a saved record. */
public class LegacyPlacesTest {
    private static final UUID TAG = UUID.fromString("3f0c6a1e-9b1d-4c53-9d0e-0f4f6a3b2c11");
    private static final UUID OTHER_TAG = UUID.fromString("5b2c8a11-7d3e-4f0a-9c44-1e9a6b2d8f30");

    private final RecordStore records = new RecordStore();
    private final InheritingResolver resolver = new InheritingResolver(records);

    /** Puts what a file of the record would read back as. */
    private RecordId put(ContentKind kind, String name, RecordId parent, Fields fields) {
        ContentRecord record = new ContentRecord(RecordId.random(), kind, ResourceKey.custom(name), parent, fields);
        records.put(RecordCodec.read(RecordCodec.write(record)));
        return record.id();
    }

    private <T> T read(RecordId id, RecordType<T> type) {
        T result = resolver.resolve(id).as(type);
        assertTrue(resolver.resolve(id).problems().toString(), resolver.resolve(id).problems().isEmpty());
        return result;
    }

    private static Value text(Object value) {
        return Value.constant(value);
    }

    private static Fields.Builder filed() {
        return Fields.builder().set("category", text("Gods"))
            .change("tags", EntryChange.add(TAG.toString(), Fields.EMPTY))
            .change("tags", EntryChange.add(OTHER_TAG.toString(), Fields.EMPTY));
    }

    @Test
    public void formsKeepCategoryTagsAndMagicData() {
        RecordId id = put(ContentKind.FORM, "filed", null, filed()
            .change("magicData", EntryChange.add("3", Fields.builder().set("magic", text(3))
                .set("damage", text(1.5)).set("split", text(0.25)).build()))
            .set("magicDataOverride", text(false)).build());
        RecordForm form = read(id, RecordForm.TYPE);
        assertEquals("Gods", form.filing().category());
        assertEquals(new LinkedHashSet<>(Arrays.asList(TAG, OTHER_TAG)), form.filing().tags());
        assertEquals(new RecordForm.MagicData(false,
            Collections.singletonMap(3, new RecordForm.MagicShare(1.5f, 0.25f))), form.magicData());

        RecordId child = put(ContentKind.FORM, "child", id, Fields.builder()
            .change("tags", EntryChange.remove(TAG.toString())).build());
        assertEquals(Collections.singleton(OTHER_TAG), read(child, RecordForm.TYPE).filing().tags());

        RecordForm plain = read(put(ContentKind.FORM, "plain", null, Fields.EMPTY), RecordForm.TYPE);
        assertEquals("", plain.filing().category());
        assertTrue(plain.filing().tags().isEmpty());
        assertEquals(new RecordForm.MagicData(true, Collections.emptyMap()), plain.magicData());
    }

    @Test
    public void aurasAndOutlinesKeepMenuNamesAndFiling() {
        RecordAura aura = read(put(ContentKind.AURA, "aura", null, filed().set("menuName", text("§bAura")).build()),
            RecordAura.TYPE);
        assertEquals("§bAura", aura.menuName());
        assertEquals("Gods", aura.filing().category());
        assertEquals(2, aura.filing().tags().size());

        RecordOutline outline = read(put(ContentKind.OUTLINE, "outline", null, filed().set("menuName", text("§cLine"))
            .set("innerAlpha", text(0.5)).set("outerAlpha", text(3)).build()), RecordOutline.TYPE);
        assertEquals("§cLine", outline.menuName());
        assertEquals("Gods", outline.filing().category());
        assertEquals(0.5f, outline.innerAlpha(), 0);
        assertEquals(3, outline.outerAlpha(), 0);
    }

    @Test
    public void overlaysKeepScripts() {
        Fields layer = Fields.builder().set("script", text("return null;\n// §"))
            .change("externalScripts", EntryChange.add("0", Fields.builder().set("name", text("a.java")).build()))
            .change("externalScripts", EntryChange.add("1", Fields.builder().set("name", text("b, c.java")).build()))
            .change("console", EntryChange.add("0", Fields.builder().set("time", text(1735600000000L))
                .set("text", text("oops\nhere")).build())).build();
        RecordOverlay overlay = read(put(ContentKind.OVERLAY, "scripted", null,
            Fields.builder().change("layers", EntryChange.add("a", layer)).build()), RecordOverlay.TYPE);
        assertEquals(new LayerScript("return null;\n// §", Arrays.asList("a.java", "b, c.java"),
            Collections.singletonList(new LayerScript.Line(1735600000000L, "oops\nhere"))), overlay.layers().get(0).script());
    }

    @Test
    public void skillsKeepTheirScriptName() {
        assertEquals("Fly Skill", read(put(ContentKind.SKILL, "fly_skill", null,
            Fields.builder().set("stringId", text("Fly Skill")).build()), Skill.TYPE).stringId());
        assertNull(read(put(ContentKind.SKILL, "new", null, Fields.EMPTY), Skill.TYPE).stringId());
    }
}
