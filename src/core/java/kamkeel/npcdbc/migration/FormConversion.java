package kamkeel.npcdbc.migration;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.record.RecordId;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * As 1.2.1's {@code Form} and what it holds. Every value is written, also where it is a new form's, so that a change
 * of a record default can't change a converted form.
 */
final class FormConversion {
    private static final int RACES = 6;
    /** 1.2.1's {@code FormAdvanced} statistics. */
    private static final String[] STATS = {"Melee", "Defense", "Body", "Stamina", "EnergyPower", "EnergyPool", "Speed",
        "RegenRateBody", "RegenRateStamina", "RegenRateEnergy", "FlySpeed"};

    private final Ids ids;
    private final Report report;

    FormConversion(Ids ids, Report report) {
        this.ids = ids;
        this.report = report;
    }

    Out convert(Tag form, RecordId overlay) {
        Out out = new Out().set("menuName", form.text("menuName"))
            .set("race", form.integer("race"))
            .set("timer", form.integer("timer"));

        out.reference("next", form(form, "childID", form.integer("childID")));
        out.reference("previous", form(form, "parentID", form.integer("parentID")));
        out.set("fromParentOnly", form.flag("fromParentOnly"));
        out.set("mindRequirement", form.integer("mindRequirement"));
        requiredStates(out, form);

        Tag attributes = form.compound("attributes");
        out.set("strMulti", attributes.decimal("strMulti")).set("dexMulti", attributes.decimal("dexMulti"))
            .set("willMulti", attributes.decimal("willMulti"));

        mastery(out, form.compound("formMastery"));
        stacking(out, form.compound("stackableForms"));
        customStacks(out, form.compound("stackableCustomForms"));
        stats(out, form.compound("formAdvanced"));
        attributes(out, form);
        magicData(out, form);

        Tag sounds = form.compound("sounds");
        out.set("ascendSound", sounds.text("ascendSound")).set("descendSound", sounds.text("descendSound"));
        appearance(out, form, overlay);
        return out;
    }

    private RecordId form(Tag from, String key, int number) {
        return ids.reference(ContentKind.FORM, number, from.path() + "." + key, report);
    }

    private void requiredStates(Out out, Tag form) {
        for (Tag entry : form.compounds("requiredForm")) {
            int race = entry.integer("Slot");
            int state = (byte) entry.integer("Byte");
            if (race >= 0 && race < RACES)
                out.set("requiredForm." + race, state);
            else
                report.skipped(entry.path(), "the required state " + state + " of race " + race
                    + " has no place: no player has that race, so it did nothing");
        }
    }

    private void mastery(Out out, Tag mastery) {
        for (String name : new String[]{"maxLevel", "instantTransformationUnlockLevel", "kiDrain", "healthRequirement",
            "dodgeChance", "damageNegation", "movementSpeed", "tailCutChance"})
            out.set(name, mastery.decimal(name));
        out.set("kiDrainTimer", mastery.integer("kiDrainTimer")).set("maxHeat", mastery.integer("maxHeat"))
            .set("painTime", mastery.integer("painTime")).set("painThreshold", mastery.integer("painThreshold", 25));

        // The one block that names its limit differently.
        scaling(out, "attributeMulti", mastery.compound("attributeMulti"), "max");
        scaling(out, "kiDrainMulti", mastery.compound("kiDrainMulti"), "minOrMax");
        scaling(out, "heatMulti", mastery.compound("heatMulti"), "minOrMax");
        scaling(out, "painMulti", mastery.compound("painMulti"), "minOrMax");
        scaling(out, "healthRequirementMulti", mastery.compound("healthRequirementMulti"), "minOrMax");
        scaling(out, "dodgeChanceMulti", mastery.compound("dodgeMulti"), "minOrMax");
        scaling(out, "damageNegationMulti", mastery.compound("damageNegationMulti"), "minOrMax");
        scaling(out, "movementSpeedMulti", mastery.compound("movementSpeedMulti"), "minOrMax");
        scaling(out, "tailCutChanceMulti", mastery.compound("tailCutMulti"), "minOrMax");

        for (String[] gain : new String[][]{{"update", "updateGain"}, {"attack", "attackGain"}, {"damaged", "damagedGain"},
            {"fireKi", "fireKiGain"}}) {
            Tag from = mastery.compound(gain[0]);
            for (String value : new String[]{"gain", "multiDivPlus", "flat", "perMind", "max"})
                out.set(gain[1] + "." + value, from.decimal(value));
        }

        racialBonuses(out, mastery);
        destroyer(out, mastery);
        masteryLinks(out, mastery);
    }

    private static void scaling(Out out, String name, Tag from, String limit) {
        out.set(name + ".flat", from.decimal("flat")).set(name + ".perLevel", from.decimal("perLevel"))
            .set(name + ".minOrMax", from.decimal(limit));
    }

    /** Without the block, a new form's values stay. */
    private static void racialBonuses(Out out, Tag mastery) {
        if (!mastery.has("racialBonuses")) {
            out.set("absorptionEnabled", false).set("absorptionMulti", 1f).set("powerPointEnabled", false)
                .set("powerPointCost", 100).set("powerPointGrowth", 0).set("powerPointMultiNormal", 1f)
                .set("powerPointMultiBasedOnPoints", -1f).set("powerPointCostMulti.flat", 1f)
                .set("powerPointCostMulti.perLevel", -0.01f).set("powerPointCostMulti.minOrMax", 0f);
            return;
        }
        Tag bonuses = mastery.compound("racialBonuses");
        out.set("absorptionEnabled", bonuses.flag("absorptionEnabled")).set("absorptionMulti", bonuses.decimal("absorptionMulti"))
            .set("powerPointEnabled", bonuses.flag("powerPointEnabled")).set("powerPointCost", bonuses.integer("powerPointCost"))
            .set("powerPointGrowth", bonuses.integer("powerPointGrowth"))
            .set("powerPointMultiNormal", bonuses.decimal("powerPointMultiNormal"))
            .set("powerPointMultiBasedOnPoints", bonuses.decimal("powerPointMultiBasedOnPoints"));
        scaling(out, "powerPointCostMulti", bonuses.compound("powerPointMastery"), "minOrMax");
    }

    private static void destroyer(Out out, Tag mastery) {
        if (!mastery.has("destroyerConfigs")) {
            out.set("destroyerEnabled", false).set("destroyerKiDamage", 0.8f).set("destroyerKiDamageMulti.flat", 1f)
                .set("destroyerKiDamageMulti.perLevel", 0.01f).set("destroyerKiDamageMulti.minOrMax", 1.5f);
            return;
        }
        Tag destroyer = mastery.compound("destroyerConfigs");
        out.set("destroyerEnabled", destroyer.flag("enabled")).set("destroyerKiDamage", destroyer.decimal("damage"));
        scaling(out, "destroyerKiDamageMulti", destroyer, "minOrMax");
    }

    private void masteryLinks(Out out, Tag mastery) {
        Tag links = mastery.compound("masteryLinkData");
        for (int race = 0; race < RACES; race++) {
            if (!links.has(Integer.toString(race)))
                continue;
            Tag link = links.compound(Integer.toString(race));
            int number = link.integer("formID");
            if (link.flag("isCustom"))
                out.reference("masteryLink." + race, form(link, "formID", number));
            else
                out.set("dbcMasteryLink." + race, number);
        }
    }

    private void stacking(Out out, Tag stack) {
        for (String flag : new String[]{"vanillaStackable", "kaiokenStackable", "uiStackable", "godStackable", "mysticStackable"})
            out.set(flag, stack.flag(flag));
        for (String strength : new String[]{"uiStrength", "uiState2Factor", "godStrength", "mysticStrength"})
            out.set(strength, stack.decimal(strength));
        for (String strength : new String[]{"legendaryStrength", "divineStrength", "majinStrength"})
            out.set(strength, stack.decimal(strength, 1));
        for (String config : new String[]{"useLegendaryConfig", "useDivineConfig", "useMajinConfig"})
            out.set(config, stack.flag(config, true));
        for (String[] link : new String[][]{{"legendaryID", "legendary"}, {"divineID", "divine"}, {"majinID", "majin"},
            {"fusionID", "fusion"}})
            out.reference(link[1], form(stack, link[0], stack.integer(link[0], -1)));
        kaioken(out, stack);
    }

    private static void kaioken(Out out, Tag stack) {
        boolean drain = stack.has("kaiokenDrainData");
        Tag from = stack.compound("kaiokenDrainData");
        out.set("kaiokenDrainMulti", drain ? from.decimal("multi") : (Float) 1f);
        out.set("kaiokenMultipliesCurrentFormDrain", !drain || from.flag("multipliesCurrentFormDrain"));
        Tag normal = from.compound("balanceNormal");
        Tag strained = from.compound("balanceStrained");
        for (int level = 0; level < RACES; level++) {
            out.set("kaiokenBalance." + level, drain ? normal.decimal(Integer.toString(level)) : (Float) 1f);
            out.set("kaiokenStrainedBalance." + level, drain ? strained.decimal(Integer.toString(level)) : (Float) 1f);
        }

        boolean multi = stack.has("kaiokenMultiData");
        Tag data = stack.compound("kaiokenMultiData");
        out.set("kaiokenUsingGlobal", !multi || data.flag("isUsingGlobal"));
        out.set("kaiokenAttributeScalar", multi ? data.decimal("attributeScalar") : (Float) 1f);
        // Without the block a form has DBC's own multipliers, which an unset value means.
        if (multi) {
            Tag multis = data.compound("multis");
            for (int level = 0; level < RACES; level++)
                out.set("kaiokenMultis." + level, multis.decimal(Integer.toString(level)));
        }
    }

    private void customStacks(Out out, Tag custom) {
        out.set("customStackable", custom.flag("customStackable"));
        for (int i = 0; i < 4; i++) {
            if (!custom.has("stack" + i))
                continue;
            Tag stack = custom.compound("stack" + i);
            out.entry("stacks", Integer.toString(i), new Out()
                .reference("from", form(stack, "fromFormID", stack.integer("fromFormID", -1)))
                .reference("to", form(stack, "toFormID", stack.integer("toFormID", -1))));
        }
    }

    private static void stats(Out out, Tag advanced) {
        for (String name : STATS) {
            Tag stat = advanced.compound(name);
            boolean enabled = advanced.has(name) && stat.flag("enabled");
            // 1.2.1 loads nothing of a statistic that is off.
            stat.ignore("enabled", "bonus", "multiplier");
            out.set("stat." + name + ".enabled", enabled)
                .set("stat." + name + ".bonus", enabled ? stat.integer("bonus", 0) : 0)
                .set("stat." + name + ".multiplier", enabled ? stat.decimal("multiplier", 1) : (Float) 1f);
        }
    }

    private void attributes(Out out, Tag form) {
        Tag attributes = form.compound("formAttributes");
        for (String key : attributes.keys()) {
            Float value = attributes.decimal(key);
            if (value != null)
                out.entry("attributes", key, new Out().set("value", value));
        }
        Tag magic = form.compound("formMagicAttributes");
        for (String attribute : magic.keys()) {
            Tag byMagic = magic.compound(attribute);
            for (String key : byMagic.keys()) {
                Integer id = magicId(byMagic, key);
                Float value = byMagic.decimal(key);
                if (id != null && value != null)
                    out.entry("magic", attribute + "/" + id, new Out().set("attribute", attribute).set("magic", id).set("value", value));
            }
        }
    }

    /** Null, and reported, for a key that is not a magic of CustomNPC+. */
    private Integer magicId(Tag from, String key) {
        try {
            int id = Integer.parseInt(key);
            if (id >= 0)
                return id;
        } catch (NumberFormatException e) {
            // 1.2.1 skips it too.
        }
        from.ignore(key);
        report.skipped(from.path() + "." + key, "not the ID of a magic");
        return null;
    }

    private void magicData(Out out, Tag form) {
        if (!form.has("formMagicData")) {
            out.set("magicDataOverride", true);
            return;
        }
        Tag magic = form.compound("formMagicData");
        out.set("magicDataOverride", magic.flag("Override"));
        Tag data = magic.compound("Data");
        for (String key : data.keys()) {
            Integer id = magicId(data, key);
            Tag entry = data.compound(key);
            if (id != null) {
                out.entry("magicData", id.toString(), new Out().set("magic", id).set("damage", entry.decimal("Dmg"))
                    .set("split", entry.decimal("Split")));
            }
        }
    }

    private void appearance(Out out, Tag form, RecordId overlay) {
        Tag rendering = form.compound("rendering");
        for (String color : new String[]{"auraColor", "kiBarColor", "eyeColor", "hairColor", "furColor", "bodyCM", "bodyC1",
            "bodyC2", "bodyC3"})
            out.color(color, rendering.integer(color));
        out.set("furType", rendering.integer("furType"));
        out.set("hairCode", rendering.text("hairCode"));
        String hairType = rendering.text("hairType");
        out.set("hairType", hairType.isEmpty() ? "base" : hairType);
        out.set("bodyType", rendering.text("bodyType"));
        for (String flag : new String[]{"hasArcoMask", "effectMajinHair", "hasBodyFur", "isBerserk", "hasPupils",
            "keepOriginalSize", "isCustomizable"})
            out.set(flag, rendering.flag(flag));
        out.set("hasEyebrows", rendering.flag("hasEyebrows", true));
        out.set("formSize", rendering.decimal("formSize"));
        // Only taken from a float.
        out.set("formWidth", rendering.isFloat("formWidth") ? rendering.decimal("formWidth") : (Float) 1f);

        face(out, rendering);
        disabledOverlayTypes(out, form);
        out.embed("aura", ids.reference(ContentKind.AURA, rendering.integer("auraID", -1), rendering.path() + ".auraID", report));
        out.embed("outline", ids.reference(ContentKind.OUTLINE, rendering.integer("outlineID", -1),
            rendering.path() + ".outlineID", report));
        out.embed("overlay", overlay);
    }

    private static void face(Out out, Tag rendering) {
        out.set("faceEnabled", rendering.flag("enabled"));
        Tag faces = rendering.compound("faceData");
        for (int i = 0; i <= RACES; i++) {
            String old = "face" + (i == RACES ? "All" : Integer.toString(i));
            List<String> hidden = new ArrayList<>();
            if (faces.has(old)) {
                Tag face = faces.compound(old);
                for (String part : OverlayConversion.FACE_PARTS) {
                    if (face.flag(part))
                        hidden.add(part);
                }
            }
            out.set(i == RACES ? "face.all" : "face." + i, String.join(",", hidden));
        }
    }

    private void disabledOverlayTypes(Out out, Tag form) {
        List<String> types = new ArrayList<>();
        List<Integer> ordinals = new ArrayList<>(form.numbers("overlayTypes"));
        Collections.sort(ordinals);
        for (int ordinal : ordinals) {
            if (ordinal >= 0 && ordinal < OverlayConversion.PARTS.length && !types.contains(OverlayConversion.PARTS[ordinal]))
                types.add(OverlayConversion.PARTS[ordinal]);
        }
        out.set("disabledOverlayTypes", String.join(",", types));
    }

    /** The tags of a form, aura or outline, and its category. */
    static void filing(Out out, Tag definition, String category, Report report) {
        out.set("category", category);
        for (String tag : definition.texts("TagUUIDs")) {
            try {
                String id = UUID.fromString(tag).toString();
                out.entry("tags", id, new Out());
            } catch (IllegalArgumentException e) {
                report.skipped(definition.path() + ".TagUUIDs", "not a tag: " + tag);
            }
        }
    }
}
