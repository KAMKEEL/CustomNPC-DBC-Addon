package kamkeel.npcdbc.core.form;

import kamkeel.npcdbc.core.aura.RecordAura;
import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.outline.RecordOutline;
import kamkeel.npcdbc.core.overlay.RecordOverlay;
import kamkeel.npcdbc.core.record.Field;
import kamkeel.npcdbc.core.record.RecordValues;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.ToIntFunction;

/**
 * How a form looks and sounds, with the values of a new form in 1.2.1 and under its names: {@link RecordForm#appearance}.
 * The embedded ones are null without one.
 */
public record FormAppearance(Body body, Hair hair, Face face, Colors colors, Sounds sounds,
                             boolean customizable, Set<String> disabledOverlayTypes, RecordAura aura,
                             RecordOutline outline, RecordOverlay overlay) {
    /** DBC's eye types. {@link Face#disabled} also has what is off for all of them. */
    public static final int EYE_TYPES = 6;
    public static final List<String> FACE_PARTS = Collections.unmodifiableList(Arrays.asList("Eyebrows", "EyeWhite",
        "LeftEye", "RightEye", "Nose", "Mouth"));

    public record Body(float size, float width, boolean keepOriginalSize, String type, boolean fur, int furType,
                       boolean arcoMask) {
    }

    /** {@code type} is base, ssj, ssj2, ssj3, ssj4, oozaru, raditz, bald or empty; other text draws as empty. */
    public record Hair(String type, String code, boolean majinEffect) {
    }

    /** {@code disabled} has the parts of each eye type in order, then those of all of them. */
    public record Face(boolean eyebrows, boolean pupils, boolean berserk, List<Set<String>> disabled) {
        /** What DBC's normal face leaves out. As in 1.2.1, that ignores what is off for all eye types. */
        public Set<String> disabled(int eyeType) {
            return eyeType >= 0 && eyeType < EYE_TYPES ? disabled.get(eyeType) : Collections.<String>emptySet();
        }
    }

    /** Each is -1 where the form leaves the color alone. */
    public record Colors(int bodyCM, int bodyC1, int bodyC2, int bodyC3, int hair, int eye, int fur, int aura, int kiBar) {
    }

    /**
     * As a player with their own colours of the form sees it: as in 1.2.1, only a customizable form takes them, each
     * part they set in place of the form's.
     *
     * @param own the player's colour of a part, -1 where they set none
     */
    public FormAppearance customized(ToIntFunction<FormColor> own) {
        if (!customizable)
            return this;
        Colors mine = new Colors(pick(own, FormColor.BODY, colors.bodyCM), pick(own, FormColor.BODY_1, colors.bodyC1),
            pick(own, FormColor.BODY_2, colors.bodyC2), pick(own, FormColor.BODY_3, colors.bodyC3),
            pick(own, FormColor.HAIR, colors.hair), pick(own, FormColor.EYE, colors.eye),
            pick(own, FormColor.FUR, colors.fur), colors.aura, colors.kiBar);
        return new FormAppearance(body, hair, face, mine, sounds, customizable, disabledOverlayTypes, aura, outline,
            overlay);
    }

    private static int pick(ToIntFunction<FormColor> own, FormColor part, int form) {
        int color = own.applyAsInt(part);
        return color != -1 ? color : form;
    }

    public record Sounds(String ascend, String descend) {
    }

    /** As in 1.2.1: these hair types need a tail, and it can't be cut in them. */
    public boolean needsTail() {
        return hair.type().equals("ssj4") || hair.type().equals("oozaru");
    }

    static final Field<Float> SIZE = Field.decimal("formSize", 1, -Float.MAX_VALUE, Float.MAX_VALUE);
    static final Field<Float> WIDTH = Field.decimal("formWidth", 1, -Float.MAX_VALUE, Float.MAX_VALUE);
    static final Field<Boolean> KEEP_ORIGINAL_SIZE = Field.flag("keepOriginalSize", true);
    static final Field<String> BODY_TYPE = Field.text("bodyType", "");
    static final Field<Boolean> BODY_FUR = Field.flag("hasBodyFur", false);
    static final Field<Integer> FUR_TYPE = Field.integer("furType", 0, 0, 2);
    static final Field<Boolean> ARCO_MASK = Field.flag("hasArcoMask", false);
    static final Field<String> HAIR_TYPE = Field.text("hairType", "base");
    static final Field<String> HAIR_CODE = Field.text("hairCode", "");
    static final Field<Boolean> MAJIN_HAIR = Field.flag("effectMajinHair", false);
    static final Field<Boolean> EYEBROWS = Field.flag("hasEyebrows", true);
    static final Field<Boolean> PUPILS = Field.flag("hasPupils", false);
    static final Field<Boolean> BERSERK = Field.flag("isBerserk", false);
    static final Field<Boolean> FACE_ENABLED = Field.flag("faceEnabled", false);
    static final List<Field<String>> FACE_DISABLED = faceFields();
    static final Field<Integer> BODY_CM = Field.color("bodyCM", -1);
    static final Field<Integer> BODY_C1 = Field.color("bodyC1", -1);
    static final Field<Integer> BODY_C2 = Field.color("bodyC2", -1);
    static final Field<Integer> BODY_C3 = Field.color("bodyC3", -1);
    static final Field<Integer> HAIR_COLOR = Field.color("hairColor", -1);
    static final Field<Integer> EYE_COLOR = Field.color("eyeColor", -1);
    static final Field<Integer> FUR_COLOR = Field.color("furColor", -1);
    static final Field<Integer> AURA_COLOR = Field.color("auraColor", -1);
    static final Field<Integer> KI_BAR_COLOR = Field.color("kiBarColor", -1);
    static final Field<String> ASCEND_SOUND = Field.text("ascendSound", "jinryuudragonbc:1610.sss");
    static final Field<String> DESCEND_SOUND = Field.text("descendSound", "npcdbc:transformationSounds.GodDescend");
    static final Field<Boolean> CUSTOMIZABLE = Field.flag("isCustomizable", false);
    static final Field<String> DISABLED_OVERLAY_TYPES = Field.text("disabledOverlayTypes", "");
    static final Field<RecordAura> AURA = Field.embed("aura", ContentKind.AURA, RecordAura.TYPE);
    static final Field<RecordOutline> OUTLINE = Field.embed("outline", ContentKind.OUTLINE, RecordOutline.TYPE);
    static final Field<RecordOverlay> OVERLAY = Field.embed("overlay", ContentKind.OVERLAY, RecordOverlay.TYPE);

    static FormAppearance read(RecordValues values) {
        return new FormAppearance(
            new Body(values.get(SIZE), values.get(WIDTH), values.get(KEEP_ORIGINAL_SIZE), values.get(BODY_TYPE),
                values.get(BODY_FUR), values.get(FUR_TYPE), values.get(ARCO_MASK)),
            new Hair(values.get(HAIR_TYPE), values.get(HAIR_CODE), values.get(MAJIN_HAIR)),
            new Face(values.get(EYEBROWS), values.get(PUPILS), values.get(BERSERK), disabledParts(values)),
            new Colors(values.get(BODY_CM), values.get(BODY_C1), values.get(BODY_C2), values.get(BODY_C3),
                values.get(HAIR_COLOR), values.get(EYE_COLOR), values.get(FUR_COLOR), values.get(AURA_COLOR),
                values.get(KI_BAR_COLOR)),
            new Sounds(values.get(ASCEND_SOUND), values.get(DESCEND_SOUND)), values.get(CUSTOMIZABLE),
            names(values.get(DISABLED_OVERLAY_TYPES)), values.get(AURA), values.get(OUTLINE), values.get(OVERLAY));
    }

    /** Empty while the record doesn't turn its face settings on. */
    private static List<Set<String>> disabledParts(RecordValues values) {
        boolean enabled = values.get(FACE_ENABLED);
        List<Set<String>> parts = new ArrayList<>();
        for (Field<String> field : FACE_DISABLED)
            parts.add(enabled ? names(values.get(field)) : Collections.<String>emptySet());
        return Collections.unmodifiableList(parts);
    }

    /** Names separated by commas. */
    private static Set<String> names(String text) {
        Set<String> names = new LinkedHashSet<>();
        for (String name : text.split(",")) {
            if (!name.trim().isEmpty())
                names.add(name.trim());
        }
        return Collections.unmodifiableSet(names);
    }

    private static List<Field<String>> faceFields() {
        List<Field<String>> fields = new ArrayList<>();
        for (int eyeType = 0; eyeType < EYE_TYPES; eyeType++)
            fields.add(Field.text("face." + eyeType, ""));
        fields.add(Field.text("face.all", ""));
        return fields;
    }

    static List<Field<?>> fields() {
        List<Field<?>> fields = new ArrayList<>(Arrays.asList(SIZE, WIDTH, KEEP_ORIGINAL_SIZE, BODY_TYPE, BODY_FUR, FUR_TYPE,
            ARCO_MASK, HAIR_TYPE, HAIR_CODE, MAJIN_HAIR, EYEBROWS, PUPILS, BERSERK, FACE_ENABLED, BODY_CM, BODY_C1,
            BODY_C2, BODY_C3, HAIR_COLOR, EYE_COLOR, FUR_COLOR, AURA_COLOR, KI_BAR_COLOR, ASCEND_SOUND, DESCEND_SOUND,
            CUSTOMIZABLE, DISABLED_OVERLAY_TYPES, AURA, OUTLINE, OVERLAY));
        fields.addAll(FACE_DISABLED);
        return fields;
    }
}
