package kamkeel.npcdbc.migration;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.Embed;
import kamkeel.npcdbc.core.record.EntryChange;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.InheritingResolver;
import kamkeel.npcdbc.core.record.NumberTable;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.Value;
import kamkeel.npcdbc.storage.FileNumberTable;
import kamkeel.npcdbc.storage.FilePlayerStore;
import kamkeel.npcdbc.storage.FileRecordStore;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;

/**
 * Every field of the 1.2.1 definitions has to have a place in the records: the mapping here is written out apart from
 * the converter's, and a field that it doesn't name fails the test.
 */
public class DefinitionConversionTest {
    private static final String[] PARTS = {"ALL", "Face", "Eyebrows", "EyeWhite", "LeftEye", "RightEye", "Nose", "Mouth",
        "Chest", "Arms", "RightArm", "LeftArm", "Legs", "RightLeg", "LeftLeg"};
    private static final String[] COLORINGS = {"Custom", "Eye", "Hair", "Fur", "BodyCM", "BodyC1", "BodyC2", "BodyC3"};
    private static final String[] FACE_PARTS = {"Eyebrows", "EyeWhite", "LeftEye", "RightEye", "Nose", "Mouth"};

    @Rule
    public final TemporaryFolder temporary = new TemporaryFolder();

    private final List<String> storageReports = new ArrayList<>();
    private FileRecordStore records;
    private NumberTable numbers;
    private File world;

    private Report convert(String... fixtures) throws Exception {
        world = temporary.newFolder();
        for (String fixture : fixtures)
            OldFiles.unpack(fixture, world);
        return run();
    }

    private Report run() {
        File folder = new File(world, "npcdbc");
        records = new FileRecordStore(folder, storageReports::add);
        records.reload();
        FileNumberTable table = new FileNumberTable(folder, NumberTable.Mode.MIGRATED, storageReports::add);
        table.reload();
        numbers = table;
        return Conversion.run(world.toPath(), records, new FilePlayerStore(folder, records, storageReports::add), numbers, false);
    }

    @Test
    public void everyFieldOfAWholeWorldHasItsPlace() throws Exception {
        Report report = convert("base");
        for (Report.Kind kind : new Report.Kind[]{Report.Kind.UNRESOLVED, Report.Kind.SKIPPED, Report.Kind.PASSED_OVER,
            Report.Kind.REPAIRED})
            assertEquals(kind.name(), "[]", report.of(kind).toString());

        List<String> unmapped = new ArrayList<>();
        check(ContentKind.FORM, 7, unmapped);
        check(ContentKind.AURA, 3, unmapped);
        check(ContentKind.OUTLINE, 2, unmapped);
        check(ContentKind.SKILL, 2, unmapped);
        if (!unmapped.isEmpty())
            fail("Fields of 1.2.1 without a place:\n" + String.join("\n", unmapped));
        assertEquals("[]", storageReports.toString());
    }

    @Test
    public void convertedRecordsResolve() throws Exception {
        convert("base");
        InheritingResolver resolver = new InheritingResolver(records);
        for (ContentRecord record : records.all()) {
            for (String problem : resolver.resolve(record.id()).problems()) {
                // 1.2.1 lets an overlay be more than opaque. The record keeps the number and draws it as opaque.
                if (!problem.contains("alpha"))
                    fail(problem);
            }
        }
    }

    private void check(ContentKind kind, int count, List<String> unmapped) throws Exception {
        String folder = "custom" + kind.getName() + "s";
        List<File> files = new ArrayList<>();
        List<String> categories = new ArrayList<>();
        for (File file : new File(world, "customnpcs/" + folder).listFiles()) {
            if (file.isDirectory()) {
                for (File inner : file.listFiles()) {
                    files.add(inner);
                    categories.add(file.getName());
                }
            } else {
                files.add(file);
                categories.add("");
            }
        }
        assertEquals(folder, count, files.size());
        for (int i = 0; i < files.size(); i++) {
            Map<String, Object> old = OldFiles.read(files.get(i));
            String name = files.get(i).getName().replace(".json", "");
            boolean skill = kind == ContentKind.SKILL;
            int number = (Integer) old.get(skill ? "id" : "ID");
            RecordId id = numbers.id(kind, number);
            assertNotNull(kind.getName() + " " + number, id);
            ContentRecord record = records.get(id);
            assertNotNull(name, record);
            assertEquals("npcdbc:custom/" + name, record.key().toString());

            Expected expected = new Expected(name);
            for (Map.Entry<String, Object> field : old.entrySet())
                expected.map(kind, field.getKey(), field.getValue(), unmapped);
            if (skill) {
                expected.put("stringId", name);
                // 1.2.1 shows the file name for a skill without a name.
                expected.record.putIfAbsent("name", name);
            } else {
                expected.put("name", name);
                expected.put("category", categories.get(i));
            }
            if (kind == ContentKind.FORM)
                expected.newFormDefaults();
            // Nothing on, no layer and no hidden part: such a chain gets no record.
            boolean chain = !expected.overlay.isEmpty()
                && !expected.overlay.equals(Collections.singletonMap("enabled", false));
            Embed embed = record.fields().embeds().get("overlay");
            if (chain) {
                assertNotNull(name, embed);
                expected.put("@overlay", embed.target());
                expected.overlay.put("name", name);
                for (String part : FACE_PARTS)
                    expected.overlay.putIfAbsent("hide" + part, false);
                assertEquals(name, expected.overlay.toString(), flatten(records.get(embed.target()).fields()).toString());
            } else {
                assertNull(name, embed);
            }
            assertEquals(name, expected.record.toString(), flatten(record.fields()).toString());
        }
    }

    private static Map<String, Object> flatten(Fields fields) {
        Map<String, Object> flat = new TreeMap<>();
        flatten(fields, "", flat);
        return flat;
    }

    private static void flatten(Fields fields, String prefix, Map<String, Object> to) {
        fields.values().forEach((name, value) -> to.put(prefix + name,
            value.kind() == Value.Kind.COLOR ? "color " + value.data() : value.data()));
        for (Map.Entry<String, List<EntryChange>> list : fields.lists().entrySet()) {
            for (EntryChange change : list.getValue()) {
                String entry = prefix + list.getKey() + "[" + change.id() + "]";
                to.put(entry, change.type().name());
                flatten(change.fields(), entry + ".", to);
            }
        }
        fields.embeds().forEach((slot, embed) -> to.put(prefix + "@" + slot, embed.target()));
    }

    /** What the records of one old file have to say. */
    private final class Expected {
        final Map<String, Object> record = new TreeMap<>();
        final Map<String, Object> overlay = new TreeMap<>();
        private final String fileName;

        Expected(String fileName) {
            this.fileName = fileName;
        }

        void put(String name, Object value) {
            record.put(name, value);
        }

        /** What 1.2.1 holds for a form whose file, as a new one, lacks these. */
        void newFormDefaults() {
            record.putIfAbsent("disabledOverlayTypes", "");
            for (String stat : new String[]{"Melee", "Defense", "Body", "Stamina", "EnergyPower", "EnergyPool", "Speed",
                "RegenRateBody", "RegenRateStamina", "RegenRateEnergy", "FlySpeed"}) {
                record.putIfAbsent("stat." + stat + ".enabled", false);
                record.putIfAbsent("stat." + stat + ".bonus", 0L);
                record.putIfAbsent("stat." + stat + ".multiplier", 1.0);
            }
        }

        private void number(String name, Object value) {
            record.put(name, value instanceof Float ? (Object) ((Float) value).doubleValue() : (Object) ((Number) value).longValue());
        }

        private void flag(String name, Object value) {
            record.put(name, ((Number) value).intValue() != 0);
        }

        private void color(String name, Object value) {
            record.put(name, "color " + ((Number) value).longValue());
        }

        private void entry(String list, String id) {
            record.put(list + "[" + id + "]", "ADD");
        }

        /** Nothing for -1, and for 0 unless a definition has that number. */
        private void reference(String name, ContentKind kind, Object number) {
            RecordId target = numbers.id(kind, (Integer) number);
            if ((Integer) number > 0)
                put(name, target);
        }

        void map(ContentKind kind, String key, Object value, List<String> unmapped) {
            boolean known = switch (kind) {
                case FORM -> form(key, value, unmapped);
                case AURA -> aura(key, value, unmapped);
                case OUTLINE -> outline(key, value);
                default -> skill(key, value);
            };
            if (!known)
                unmapped.add(kind.getName() + " " + fileName + ": " + key);
        }

        private boolean filing(String key, Object value) {
            switch (key) {
                // Checked through the number table.
                case "ID":
                // The file name wins.
                case "name":
                    return true;
                case "menuName":
                    put(key, value);
                    return true;
                case "TagUUIDs":
                    for (Object tag : (List<?>) value)
                        entry("tags", (String) tag);
                    return true;
                default:
                    return false;
            }
        }

        private boolean outline(String key, Object value) {
            switch (key) {
                case "innerColor", "outerColor" -> color(key, value);
                case "innerAlpha", "outerAlpha", "size", "speed", "noiseSize", "colorSmoothness", "colorInterpolation",
                     "pulsingSpeed" -> number(key, value);
                default -> {
                    return filing(key, value);
                }
            }
            return true;
        }

        private boolean skill(String key, Object value) {
            switch (key) {
                // The number table, and the file name.
                case "id", "s_id" -> {
                }
                case "name", "description" -> put(key, value);
                case "maxLevel" -> number(key, value);
                case "tpCosts", "mindCosts" -> {
                    List<?> costs = (List<?>) value;
                    for (int i = 0; i < costs.size(); i++)
                        number(key.substring(0, key.length() - 1) + "." + (i + 1), costs.get(i));
                }
                default -> {
                    return false;
                }
            }
            return true;
        }

        private boolean aura(String key, Object value, List<String> unmapped) {
            if (key.equals("secondaryAuraID")) {
                reference("secondaryAura", ContentKind.AURA, value);
                return true;
            }
            if (!key.equals("rendering"))
                return filing(key, value);
            each(value, (name, inner) -> {
                switch (name) {
                    case "type", "type2D", "texture1", "texture2", "texture3", "auraSound", "kaiokenSound" -> put(name, inner);
                    case "speed", "size", "alpha", "lightningAlpha", "lightningSpeed", "lightningIntensity", "kaiokenAlpha",
                         "kaiokenSize" -> number(name, inner);
                    case "color1", "color2", "color3", "lightningColor", "kaiokenColor" -> color(name, inner);
                    case "copyDBCSuperformColors", "hasLightning", "kaiokenOn", "kaiokenOverrides", "overrideDBCAura",
                         "kettleModeCharging", "kettleMode", "outlineAlwaysOn" -> flag(name, inner);
                    case "outlineID" -> reference("@outline", ContentKind.OUTLINE, inner);
                    default -> unmapped.add("aura " + fileName + ": rendering." + name);
                }
            });
            return true;
        }

        private boolean form(String key, Object value, List<String> unmapped) {
            switch (key) {
                case "race", "timer", "mindRequirement" -> number(key, value);
                case "fromParentOnly" -> flag(key, value);
                case "childID" -> reference("next", ContentKind.FORM, value);
                case "parentID" -> reference("previous", ContentKind.FORM, value);
                case "requiredForm" -> {
                    for (Object each : (List<?>) value) {
                        Map<?, ?> state = (Map<?, ?>) each;
                        number("requiredForm." + state.get("Slot"), state.get("Byte"));
                    }
                }
                case "attributes" -> each(value, this::number);
                case "formMastery" -> each(value, (name, inner) -> mastery(name, inner, unmapped));
                case "stackableForms" -> each(value, (name, inner) -> stacking(name, inner, unmapped));
                case "stackableCustomForms" -> each(value, (name, inner) -> {
                    if (name.equals("customStackable")) {
                        flag(name, inner);
                        return;
                    }
                    String id = name.substring("stack".length());
                    entry("stacks", id);
                    reference("stacks[" + id + "].from", ContentKind.FORM, ((Map<?, ?>) inner).get("fromFormID"));
                    reference("stacks[" + id + "].to", ContentKind.FORM, ((Map<?, ?>) inner).get("toFormID"));
                });
                case "formAdvanced" -> each(value, (stat, inner) -> {
                    Map<?, ?> bonus = (Map<?, ?>) inner;
                    boolean enabled = ((Number) bonus.get("enabled")).intValue() != 0;
                    put("stat." + stat + ".enabled", enabled);
                    number("stat." + stat + ".bonus", enabled ? bonus.get("bonus") : (Object) 0);
                    number("stat." + stat + ".multiplier", enabled ? bonus.get("multiplier") : (Object) 1f);
                });
                case "formAttributes" -> each(value, (attribute, inner) -> {
                    entry("attributes", attribute);
                    number("attributes[" + attribute + "].value", inner);
                });
                case "formMagicAttributes" -> each(value, (attribute, byMagic) -> each(byMagic, (magic, inner) -> {
                    String id = attribute + "/" + magic;
                    entry("magic", id);
                    put("magic[" + id + "].attribute", attribute);
                    put("magic[" + id + "].magic", Long.parseLong(magic));
                    number("magic[" + id + "].value", inner);
                }));
                case "formMagicData" -> each(value, (name, inner) -> {
                    if (name.equals("Override")) {
                        flag("magicDataOverride", inner);
                        return;
                    }
                    each(inner, (magic, data) -> {
                        entry("magicData", magic);
                        put("magicData[" + magic + "].magic", Long.parseLong(magic));
                        number("magicData[" + magic + "].damage", ((Map<?, ?>) data).get("Dmg"));
                        number("magicData[" + magic + "].split", ((Map<?, ?>) data).get("Split"));
                    });
                });
                case "sounds" -> each(value, this::put);
                case "rendering" -> each(value, (name, inner) -> rendering(name, inner, unmapped));
                case "overlayTypes" -> {
                    List<String> names = new ArrayList<>();
                    for (Object ordinal : (List<?>) value)
                        names.add(PARTS[((Number) ordinal).intValue()]);
                    put("disabledOverlayTypes", String.join(",", names));
                }
                default -> {
                    return filing(key, value);
                }
            }
            return true;
        }

        private void mastery(String name, Object value, List<String> unmapped) {
            Map<String, String> gains = new LinkedHashMap<>();
            gains.put("update", "updateGain");
            gains.put("attack", "attackGain");
            gains.put("damaged", "damagedGain");
            gains.put("fireKi", "fireKiGain");
            Map<String, String> scalings = new LinkedHashMap<>();
            for (String same : new String[]{"attributeMulti", "kiDrainMulti", "heatMulti", "painMulti", "healthRequirementMulti",
                "damageNegationMulti", "movementSpeedMulti"})
                scalings.put(same, same);
            scalings.put("dodgeMulti", "dodgeChanceMulti");
            scalings.put("tailCutMulti", "tailCutChanceMulti");

            if (gains.containsKey(name)) {
                each(value, (part, inner) -> number(gains.get(name) + "." + part, inner));
            } else if (scalings.containsKey(name)) {
                each(value, (part, inner) -> number(scalings.get(name) + "." + (part.equals("max") ? "minOrMax" : part), inner));
            } else if (name.equals("masteryLinkData")) {
                each(value, (race, inner) -> {
                    Map<?, ?> link = (Map<?, ?>) inner;
                    if (((Number) link.get("isCustom")).intValue() != 0)
                        reference("masteryLink." + race, ContentKind.FORM, link.get("formID"));
                    else
                        number("dbcMasteryLink." + race, link.get("formID"));
                });
            } else if (name.equals("racialBonuses")) {
                each(value, (part, inner) -> {
                    switch (part) {
                        case "absorptionEnabled", "powerPointEnabled" -> flag(part, inner);
                        case "absorptionMulti", "powerPointCost", "powerPointGrowth", "powerPointMultiNormal",
                             "powerPointMultiBasedOnPoints" -> number(part, inner);
                        case "powerPointMastery" -> each(inner,
                            (scale, number) -> number("powerPointCostMulti." + scale, number));
                        default -> unmapped.add("form " + fileName + ": formMastery.racialBonuses." + part);
                    }
                });
            } else if (name.equals("destroyerConfigs")) {
                each(value, (part, inner) -> {
                    switch (part) {
                        case "enabled" -> flag("destroyerEnabled", inner);
                        case "damage" -> number("destroyerKiDamage", inner);
                        case "flat", "perLevel", "minOrMax" -> number("destroyerKiDamageMulti." + part, inner);
                        default -> unmapped.add("form " + fileName + ": formMastery.destroyerConfigs." + part);
                    }
                });
            } else if (Arrays.asList("maxLevel", "instantTransformationUnlockLevel", "kiDrain", "healthRequirement",
                "dodgeChance", "damageNegation", "movementSpeed", "tailCutChance", "kiDrainTimer", "maxHeat", "painTime",
                "painThreshold").contains(name)) {
                number(name, value);
            } else {
                unmapped.add("form " + fileName + ": formMastery." + name);
            }
        }

        private void stacking(String name, Object value, List<String> unmapped) {
            switch (name) {
                case "vanillaStackable", "kaiokenStackable", "uiStackable", "godStackable", "mysticStackable",
                     "useLegendaryConfig", "useDivineConfig", "useMajinConfig" -> flag(name, value);
                case "uiStrength", "uiState2Factor", "godStrength", "mysticStrength", "legendaryStrength", "divineStrength",
                     "majinStrength" -> number(name, value);
                case "legendaryID", "divineID", "majinID", "fusionID" ->
                    reference(name.substring(0, name.length() - 2), ContentKind.FORM, value);
                case "kaiokenDrainData" -> each(value, (part, inner) -> {
                    switch (part) {
                        case "multi" -> number("kaiokenDrainMulti", inner);
                        case "multipliesCurrentFormDrain" -> flag("kaiokenMultipliesCurrentFormDrain", inner);
                        case "balanceNormal" -> each(inner, (level, number) -> number("kaiokenBalance." + level, number));
                        case "balanceStrained" -> each(inner,
                            (level, number) -> number("kaiokenStrainedBalance." + level, number));
                        default -> unmapped.add("form " + fileName + ": kaiokenDrainData." + part);
                    }
                });
                case "kaiokenMultiData" -> each(value, (part, inner) -> {
                    switch (part) {
                        case "isUsingGlobal" -> flag("kaiokenUsingGlobal", inner);
                        case "attributeScalar" -> number("kaiokenAttributeScalar", inner);
                        case "multis" -> each(inner, (level, number) -> number("kaiokenMultis." + level, number));
                        default -> unmapped.add("form " + fileName + ": kaiokenMultiData." + part);
                    }
                });
                default -> unmapped.add("form " + fileName + ": stackableForms." + name);
            }
        }

        private void rendering(String name, Object value, List<String> unmapped) {
            switch (name) {
                case "auraColor", "kiBarColor", "eyeColor", "hairColor", "furColor", "bodyCM", "bodyC1", "bodyC2", "bodyC3" ->
                    color(name, value);
                case "furType", "formSize", "formWidth" -> number(name, value);
                case "hairCode", "bodyType" -> put(name, value);
                case "hairType" -> put(name, ((String) value).isEmpty() ? "base" : value);
                case "hasArcoMask", "effectMajinHair", "hasBodyFur", "isBerserk", "hasPupils", "keepOriginalSize",
                     "isCustomizable", "hasEyebrows" -> flag(name, value);
                case "enabled" -> flag("faceEnabled", value);
                case "faceData" -> {
                    for (String face : new String[]{"0", "1", "2", "3", "4", "5", "All"}) {
                        Map<?, ?> parts = (Map<?, ?>) ((Map<?, ?>) value).get("face" + face);
                        List<String> hidden = new ArrayList<>();
                        for (String part : FACE_PARTS) {
                            if (parts != null && ((Number) parts.get(part)).intValue() != 0)
                                hidden.add(part);
                        }
                        put("face." + face.toLowerCase(java.util.Locale.ROOT), String.join(",", hidden));
                    }
                }
                case "auraID" -> reference("@aura", ContentKind.AURA, value);
                case "outlineID" -> reference("@outline", ContentKind.OUTLINE, value);
                case "hasOverlays" -> overlay.put("enabled", ((Number) value).intValue() != 0);
                case "disabledParts" -> {
                    // The parts that are not hidden are filled in when the overlay is compared.
                    for (Object part : (List<?>) value)
                        overlay.put("hide" + FACE_PARTS[((Number) part).intValue()], true);
                }
                case "overlayData" -> each(value, (layer, inner) -> layer(layer.substring("overlay".length()), inner, unmapped));
                default -> unmapped.add("form " + fileName + ": rendering." + name);
            }
        }

        private void layer(String id, Object value, List<String> unmapped) {
            String entry = "layers[" + id + "]";
            overlay.put(entry, "ADD");
            Map<?, ?> layer = (Map<?, ?>) value;
            each(value, (name, inner) -> {
                switch (name) {
                    case "type" -> overlay.put(entry + ".part", PARTS[((Number) inner).intValue()]);
                    case "colorType" -> overlay.put(entry + ".colorType", COLORINGS[((Number) inner).intValue()]);
                    case "texture" -> overlay.put(entry + ".texture", inner);
                    case "alpha" -> overlay.put(entry + ".alpha", ((Float) inner).doubleValue());
                    case "glow", "enabled" -> overlay.put(entry + "." + name, ((Number) inner).intValue() != 0);
                    // Only the custom type has a color of its own.
                    case "color" -> overlay.put(entry + ".color", "color "
                        + (((Number) layer.get("colorType")).intValue() == 0 ? ((Number) inner).longValue() : 0xffffffL));
                    default -> unmapped.add("form " + fileName + ": overlayData.overlay" + id + "." + name);
                }
            });
        }
    }

    private interface Member {
        void accept(String name, Object value);
    }

    private static void each(Object compound, Member member) {
        ((Map<?, ?>) compound).forEach((name, value) -> member.accept((String) name, value));
    }
}
