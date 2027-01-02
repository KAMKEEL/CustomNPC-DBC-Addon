package kamkeel.npcdbc.core.form;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.overlay.OverlayLayer;
import kamkeel.npcdbc.core.record.Field;
import kamkeel.npcdbc.core.record.FieldDef;
import kamkeel.npcdbc.core.record.Filing;
import kamkeel.npcdbc.core.record.Value;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static kamkeel.npcdbc.core.form.FormAppearance.*;
import static kamkeel.npcdbc.core.form.RecordForm.*;
import static kamkeel.npcdbc.core.record.FieldDef.*;

/**
 * The rows of a form's editor, under the categories and names of 1.2.1's. A race's look has the rows of
 * {@link #DISPLAY}.
 */
public final class FormDefs {
    public static final String GENERAL = "General", DISPLAY = "Display", MASTERY = "Mastery", STACKABLE = "Stackable",
        ADVANCED = "Advanced", ATTRIBUTES = "Attributes";
    private static final List<String> RACE_LABELS = Arrays.asList("Human", "Saiyan", "Half-Saiyan", "Namekian",
        "Arcosian", "Majin");
    /** 1.2.1's editors' limit for most numbers. */
    private static final double ANY = 10000;

    public static final List<FieldDef> ALL;

    static {
        List<FieldDef> all = new ArrayList<>();
        general(all);
        List<FieldDef> display = display();
        all.addAll(display);
        List<FieldDef> look = new ArrayList<>();
        look.add(races("Races", RACE_NAMES));
        look.addAll(display);
        add(all, DISPLAY, "", list("Race overrides", RACE_LOOKS, look.toArray(new FieldDef[0])));
        mastery(all);
        stackable(all);
        advanced(all);
        add(all, ATTRIBUTES, ATTRIBUTES, list("Attributes", RecordForm.ATTRIBUTES, number("Value", ATTRIBUTE_VALUE)));
        add(all, ATTRIBUTES, "Magic Attributes", list("Magic Attributes", MAGIC,
            text("Attribute", MAGIC_ATTRIBUTE), integer("Magic", MAGIC_ID, 0, Integer.MAX_VALUE),
            number("Value", MAGIC_VALUE)));
        // 1.2.1's own number, its formMagicData and the timer have no editor.
        all.add(hidden(RACE));
        all.add(hidden(TIMER));
        all.add(hidden(MAGIC_OVERRIDE));
        all.add(list("Magic data", MAGIC_DATA, hidden(DATA_ID), hidden(DATA_DAMAGE), hidden(DATA_SPLIT)).hide());
        all.addAll(Filing.DEFS);
        ALL = Collections.unmodifiableList(all);
    }

    private FormDefs() {
    }

    private static void general(List<FieldDef> all) {
        add(all, GENERAL, "",
            // Any race also covers ones added later, so that no races means none.
            flag("Any race", ANY_RACE),
            races("Races", RACE_NAMES),
            text("Name", NAME, 40),
            text("Menu Name", MENU_NAME, 40),
            number("Strength", STRENGTH, -ANY, ANY),
            number("Dexterity", DEXTERITY, -ANY, ANY),
            number("Willpower", WILLPOWER, -ANY, ANY),
            flag("Transform from parent only", FROM_PREVIOUS_ONLY),
            slot("Parent Form", ContentKind.FORM, PREVIOUS),
            slot("Child Form", ContentKind.FORM, NEXT),
            integer("Mind Requirement", MIND, 0, Integer.MAX_VALUE),
            text("Ascend Sound", ASCEND_SOUND),
            text("Descend Sound", DESCEND_SOUND));
        for (int race = 0; race < RACES; race++) {
            add(all, GENERAL, "DBC Parent Forms",
                integer(RACE_LABELS.get(race), REQUIRED_STATE.get(race), -128, 127));
        }
    }

    private static List<FieldDef> display() {
        List<FieldDef> rows = new ArrayList<>();
        add(rows, DISPLAY, "",
            number("Form Size", SIZE, -ANY, ANY),
            number("Form Width", WIDTH, -ANY, ANY),
            flag("Keep original size", KEEP_ORIGINAL_SIZE),
            flag("Player customization", CUSTOMIZABLE),
            slot("Aura", ContentKind.AURA, AURA),
            color("Aura color", AURA_COLOR),
            slot("Outline", ContentKind.OUTLINE, FormAppearance.OUTLINE),
            color("Ki Bar", KI_BAR_COLOR),
            color("Eye", EYE_COLOR),
            select("Eye mode", Arrays.asList(
                option("Normal", BERSERK, Value.constant(false), PUPILS, Value.constant(false)),
                option("Berserk", BERSERK, Value.constant(true), PUPILS, Value.constant(false)),
                option("Pupils", BERSERK, Value.constant(false), PUPILS, Value.constant(true))), BERSERK, PUPILS),
            flag("Eyebrows", EYEBROWS),
            color("Body", BODY_CM),
            color("Body C1", BODY_C1),
            color("Body C2", BODY_C2),
            color("Body C3", BODY_C3),
            select("Arcosian Form", BODY_TYPE, "Default", "", "First", "firstform", "Second", "secondform", "Third",
                "thirdform", "Final", "finalform", "Ultimate Cooler", "ultimatecooler", "Golden", "golden"),
            flag("Arcosian Mask", ARCO_MASK),
            color("Fur color", FUR_COLOR),
            select("Fur", Arrays.asList(
                option("None", BODY_FUR, Value.constant(false)),
                option("GT", BODY_FUR, Value.constant(true), FUR_TYPE, Value.constant(0)),
                option("Daima", BODY_FUR, Value.constant(true), FUR_TYPE, Value.constant(1)),
                option("Saviour From Heaven", BODY_FUR, Value.constant(true), FUR_TYPE, Value.constant(2))),
                BODY_FUR, FUR_TYPE),
            color("Hair", HAIR_COLOR),
            select("Hair Type", HAIR_TYPE, "Base", "base", "SSJ", "ssj", "SSJ2", "ssj2", "SSJ3", "ssj3", "SSJ4",
                "ssj4", "Oozaru", "oozaru", "Raditz", "raditz", "Bald", "bald", "None", ""),
            text("Hair Code", HAIR_CODE),
            flag("Majin Hair", MAJIN_HAIR),
            slot("Overlays", ContentKind.OVERLAY, FormAppearance.OVERLAY),
            names("Disabled overlay types", DISABLED_OVERLAY_TYPES, overlayParts()));
        add(rows, DISPLAY, "Face",
            flag("Change face parts", FACE_ENABLED));
        for (int eyeType = 0; eyeType <= EYE_TYPES; eyeType++) {
            String label = eyeType == EYE_TYPES ? "All eye types" : "Eye type " + (eyeType + 1);
            add(rows, DISPLAY, "Face", names(label, FACE_DISABLED.get(eyeType), FACE_PARTS));
        }
        return rows;
    }

    private static List<String> overlayParts() {
        List<String> parts = new ArrayList<>();
        for (OverlayLayer.Part part : OverlayLayer.Part.values())
            parts.add(part.name());
        return parts;
    }

    private static void mastery(List<FieldDef> all) {
        add(all, MASTERY, "",
            number("Max Level", MAX_LEVEL, -ANY, ANY),
            number("Multi Flat", ATTRIBUTE.flat(), -ANY, ANY),
            number("Multi Min/Max", ATTRIBUTE.minOrMax(), -ANY, ANY),
            number("Multi Per Level", ATTRIBUTE.perLevel(), -ANY, ANY),
            number("Instant Transform Lvl", INSTANT_UNLOCK, -ANY, ANY));
        add(all, MASTERY, "Health Requirement Settings", number("Requirement", HEALTH_REQUIREMENT.value(), 0, 100));
        curve(all, "Health Requirement Settings", HEALTH_REQUIREMENT.scaling());
        add(all, MASTERY, "Ki Drain Settings",
            number("Drain Percent", KI_DRAIN.value(), -100, 100),
            integer("Drain Timer", KI_DRAIN_TIMER, 10, 200));
        curve(all, "Ki Drain Settings", KI_DRAIN.scaling());
        add(all, MASTERY, "Power Point Settings",
            flag("Enabled", POWER_POINTS),
            number("Power Point bonus", POWER_POINT_MULTI, 0, ANY),
            number("Bonus at full points", POWER_POINT_PER_POINT, -1, ANY),
            integer("Growth", POWER_POINT_GROWTH, 0, ANY),
            integer("Cost", POWER_POINT_COST, 0, ANY));
        curve(all, "Power Point Settings", POWER_POINT_SCALING);
        add(all, MASTERY, "Absorption Settings",
            flag("Enabled", ABSORPTION),
            number("Absorption Bonus", ABSORPTION_MULTI, 0, ANY));
        add(all, MASTERY, "Destroyer Settings",
            flag("Enabled", DESTROYER),
            number("Ki Damage Multi", DESTROYER_DAMAGE.value(), 0, ANY));
        curve(all, "Destroyer Settings", DESTROYER_DAMAGE.scaling());
        add(all, MASTERY, "Heat Settings", integer("Heat Time", MAX_HEAT, 0, 600));
        curve(all, "Heat Settings", HEAT);
        add(all, MASTERY, "Pain Settings", integer("Pain Time", PAIN_TIME, 0, 600));
        curve(all, "Pain Settings", PAIN);
        add(all, MASTERY, "Pain Settings", integer("Pain Threshold", PAIN_THRESHOLD, 0, 100));
        add(all, MASTERY, "Dodge Settings", number("Dodge Chance", DODGE.value(), 0, 100));
        curve(all, "Dodge Settings", DODGE.scaling(), 0);
        add(all, MASTERY, "Damage Negation Settings", number("Damage Negation", DAMAGE_NEGATION.value(), 0, 100));
        curve(all, "Damage Negation Settings", DAMAGE_NEGATION.scaling(), 0);
        add(all, MASTERY, "Movement Speed Settings", number("Movement Speed", MOVEMENT_SPEED.value(), 0, 100));
        curve(all, "Movement Speed Settings", MOVEMENT_SPEED.scaling(), 0);
        add(all, MASTERY, "Tail Settings", number("Cut Tail on Disk Hit (%)", TAIL_CUT.value(), 0, 100));
        curve(all, "Tail Settings", TAIL_CUT.scaling(), 0);
        gain(all, "Update", UPDATE);
        gain(all, "Attack", ATTACK);
        gain(all, "Damaged", DAMAGED);
        gain(all, "Fire Ki", FIRE_KI);
        for (int race = 0; race < RACES; race++) {
            add(all, MASTERY, "Mastery Links",
                slot(RACE_LABELS.get(race), ContentKind.FORM, MASTERY_LINKS.get(race)),
                integer(RACE_LABELS.get(race) + " DBC form", DBC_MASTERY_LINKS.get(race), -1, Integer.MAX_VALUE));
        }
    }

    /** The three numbers most mastery settings scale by. */
    private static void curve(List<FieldDef> all, String group, ScalingFields fields) {
        curve(all, group, fields, -ANY);
    }

    /** @param leastMinOrMax 1.2.1's editor takes no negative one for some */
    private static void curve(List<FieldDef> all, String group, ScalingFields fields, double leastMinOrMax) {
        add(all, MASTERY, group,
            number("Flat Multi", fields.flat(), -ANY, ANY),
            number("Per Level", fields.perLevel(), -ANY, ANY),
            number("Min Max", fields.minOrMax(), leastMinOrMax, ANY));
    }

    private static void gain(List<FieldDef> all, String name, GainFields fields) {
        add(all, MASTERY, name + " Gain Settings",
            number(name + " Gain", fields.gain(), 0, ANY),
            number("Flat Mind", fields.flat(), 0, ANY),
            number("Per Mind", fields.perMind(), 0, ANY),
            number("Max Mind", fields.max(), 0, ANY),
            number("Multi Div Plus", fields.multiDivPlus(), 0, ANY));
    }

    private static void stackable(List<FieldDef> all) {
        add(all, STACKABLE, "",
            flag("Vanilla Stackable", VANILLA_STACKABLE),
            flag("Kaioken Stackable", KAIOKEN_STACKABLE),
            flag("UI Stackable", UI_STACKABLE),
            number("UI Multiplier", UI_STRENGTH, -ANY, ANY),
            number("UI Level Ratio", UI_STATE2_FACTOR, -ANY, ANY),
            flag("GoD Stackable", GOD_STACKABLE),
            number("GoD Multiplier", GOD_STRENGTH, -ANY, ANY),
            flag("Mystic Stackable", MYSTIC_STACKABLE),
            number("Mystic Multiplier", MYSTIC_STRENGTH, -ANY, ANY),
            flag("Custom Stackable", CUSTOM_STACKABLE),
            list("Form Stacks", STACKS, slot("From", ContentKind.FORM, STACK_FROM), slot("To", ContentKind.FORM, STACK_TO)),
            slot("Fusion", ContentKind.FORM, FUSION),
            slot("Legendary", ContentKind.FORM, LEGENDARY),
            flag("Use Legendary config multiplier", USE_LEGENDARY_CONFIG),
            number("Legendary Multiplier", LEGENDARY_STRENGTH, -ANY, ANY),
            slot("Divine", ContentKind.FORM, DIVINE),
            flag("Use Divine config multiplier", USE_DIVINE_CONFIG),
            number("Divine Multiplier", DIVINE_STRENGTH, -ANY, ANY),
            slot("Majin", ContentKind.FORM, MAJIN),
            flag("Use Majin config multiplier", USE_MAJIN_CONFIG),
            number("Majin Multiplier", MAJIN_STRENGTH, -ANY, ANY));
        add(all, STACKABLE, "Kaioken",
            number("Drain Multiplier", KAIOKEN_DRAIN, -50, 50),
            flag("Multiplies the form's drain", KAIOKEN_MULTIPLIES_DRAIN),
            flag("Use DBC's multipliers", KAIOKEN_USE_DBC),
            number("Attribute Scalar", KAIOKEN_SCALAR, 0, 50));
        levels(all, "Balance", KAIOKEN_BALANCE, -50);
        levels(all, "Strained Balance", KAIOKEN_STRAINED_BALANCE, -50);
        levels(all, "Multiplier", KAIOKEN_MULTIS, 0);
    }

    /** One row for each Kaioken level. */
    private static void levels(List<FieldDef> all, String label, List<Field<Float>> fields, double min) {
        for (int level = 0; level < fields.size(); level++)
            add(all, STACKABLE, "Kaioken", number(label + " " + (level + 1), fields.get(level), min, 50));
    }

    private static void advanced(List<FieldDef> all) {
        for (String stat : STATS) {
            StatFields fields = STAT_FIELDS.get(stat);
            add(all, ADVANCED, stat,
                flag(stat, fields.enabled()),
                integer("Bonus", fields.bonus(), 0, 9999999),
                number("Multi", fields.multiplier(), 0, ANY));
        }
    }
}
