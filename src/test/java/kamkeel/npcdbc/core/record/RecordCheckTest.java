package kamkeel.npcdbc.core.record;

import kamkeel.npcdbc.core.aura.RecordAura;
import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.outline.RecordOutline;
import kamkeel.npcdbc.core.overlay.RecordOverlay;
import kamkeel.npcdbc.core.skill.Skill;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class RecordCheckTest {
    private static final Map<ContentKind, RecordType<?>> TYPES = new java.util.EnumMap<>(ContentKind.class);

    static {
        TYPES.put(ContentKind.FORM, RecordForm.TYPE);
        TYPES.put(ContentKind.AURA, RecordAura.TYPE);
        TYPES.put(ContentKind.OUTLINE, RecordOutline.TYPE);
        TYPES.put(ContentKind.OVERLAY, RecordOverlay.TYPE);
        TYPES.put(ContentKind.SKILL, Skill.TYPE);
    }

    private static ContentRecord record(ContentKind kind, Fields fields) {
        return new ContentRecord(RecordId.random(), kind, ResourceKey.custom("checked"), null, fields);
    }

    private static List<String> problems(ContentKind kind, Fields.Builder fields) {
        return RecordCheck.problems(record(kind, fields.build()));
    }

    /** What reading the record would complain of. */
    private static List<String> readProblems(ContentKind kind, Fields fields) {
        RecordStore store = new RecordStore();
        ContentRecord record = record(kind, fields);
        store.put(record);
        Resolved resolved = new InheritingResolver(store).resolve(record.id());
        resolved.as(TYPES.get(kind));
        return resolved.problems();
    }

    @Test
    public void everyFieldHasOneRow() {
        for (ContentKind kind : ContentKind.values()) {
            List<Field<?>> rows = new ArrayList<>();
            Set<String> names = new HashSet<>();
            for (FieldDef def : RecordCheck.defs(kind)) {
                for (Field<?> field : def.fields()) {
                    rows.add(field);
                    assertTrue(kind + " has two rows for " + field.name(), names.add(field.name()));
                }
            }
            assertEquals(kind.toString(), new HashSet<>(TYPES.get(kind).fields()), new HashSet<>(rows));
        }
    }

    /** A value an editor can offer is one that reads back as it is. */
    @Test
    public void limitsAreWithinWhatReadingKeeps() {
        for (ContentKind kind : ContentKind.values()) {
            for (FieldDef def : RecordCheck.defs(kind)) {
                boolean whole = def.control() == FieldDef.Control.INTEGER;
                if (whole || def.control() == FieldDef.Control.NUMBER) {
                    for (double limit : new double[]{def.min(), def.max()}) {
                        Object value = whole ? (Object) (long) limit : (Object) limit;
                        Fields fields = Fields.builder().set(def.id(), Value.constant(value)).build();
                        assertEquals(def.id(), Collections.emptyList(), readProblems(kind, fields));
                        assertEquals(def.id(), Collections.emptyList(), RecordCheck.problems(record(kind, fields)));
                    }
                }
            }
        }
    }

    @Test
    public void defaultsAndOptionsPass() {
        for (ContentKind kind : ContentKind.values()) {
            for (FieldDef def : RecordCheck.defs(kind)) {
                for (Field<?> field : def.fields()) {
                    if (field.fallback() == null || field.type() == Field.Type.PER_LEVEL)
                        continue;
                    Fields fields = Fields.builder().set(field.name(), field.fallback()).build();
                    assertEquals(field.name(), Collections.emptyList(), RecordCheck.problems(record(kind, fields)));
                }
                for (FieldDef.Option option : def.options()) {
                    Fields.Builder fields = Fields.builder();
                    option.values().forEach(fields::set);
                    assertEquals(def.id() + " " + option.label(), Collections.emptyList(), problems(kind, fields));
                }
            }
        }
    }

    @Test
    public void valuesThatDoNotFitAreFound() {
        assertEquals(Arrays.asList(
                "size: 11.0 is not from 0.05 to 10",
                "alpha: 1.5 is not a whole number",
                "color1: constant 5 is not a color",
                "type: there is no fire",
                "menuName: empty",
                "name: longer than 40 characters",
                "colour: there is no such value",
                "outline: constant x is not a reference"),
            problems(ContentKind.AURA, Fields.builder()
                .set("size", Value.constant(11.0))
                .set("alpha", Value.constant(1.5))
                .set("color1", Value.constant(5))
                .set("type", Value.constant("fire"))
                .set("menuName", Value.constant("§a &b "))
                .set("name", Value.constant("12345678901234567890123456789012345678901"))
                .set("colour", Value.constant(1))
                .set("secondaryAura", Value.constant("x"))).stream()
                .map(problem -> problem.replace("secondaryAura", "outline"))
                .collect(java.util.stream.Collectors.toList()));
        assertEquals(Collections.emptyList(), problems(ContentKind.AURA, Fields.builder()
            .set("size", Value.constant(0.05)).set("speed", Value.constant(-1)).set("color1", Value.color(-1))));
    }

    @Test
    public void listsEmbedsAndLevelsAreChecked() {
        Fields bad = Fields.builder().set("alpha", Value.constant(2)).build();
        assertEquals(Arrays.asList("layers[a].alpha: 2 is not from 0 to 1", "extra: there is no such list"),
            problems(ContentKind.OVERLAY, Fields.builder()
                .change("layers", EntryChange.add("a", bad))
                .change("extra", EntryChange.remove("b"))));
        assertEquals(Arrays.asList("aura.size: 100 is not from 0.05 to 10", "shape: there is no such slot"),
            problems(ContentKind.FORM, Fields.builder()
                .embed("aura", Embed.override(Fields.builder().set("size", Value.constant(100)).build()))
                .embed("shape", Embed.none())));
        assertEquals(Arrays.asList("tpCost.11: there is no such value", "mindCost.2: -1 is not from 0 to 2147483647"),
            problems(ContentKind.SKILL, Fields.builder()
                .set("tpCost.10", Value.constant(5))
                .set("tpCost.11", Value.constant(5))
                .set("mindCost.2", Value.constant(-1))));
    }

    @Test
    public void aRaceHasOneLook() {
        Fields saiyans = Fields.builder().set("races", Value.constant("dbc:saiyan,dbc:half_saiyan")).build();
        assertEquals(Arrays.asList("raceLooks[b].outline: a race's look names the record it uses",
                "raceLooks[c].races: Saiyan is not a race's name",
                "raceLooks: dbc:saiyan is in the entries a and b"),
            problems(ContentKind.FORM, Fields.builder()
                .change("raceLooks", EntryChange.add("a", saiyans))
                .change("raceLooks", EntryChange.add("b", Fields.builder().set("races", Value.constant("dbc:saiyan"))
                    .embed("outline", Embed.override(Fields.EMPTY)).build()))
                .change("raceLooks", EntryChange.add("c", Fields.builder().set("races", Value.constant("Saiyan"))
                    .build()))));
    }
}
