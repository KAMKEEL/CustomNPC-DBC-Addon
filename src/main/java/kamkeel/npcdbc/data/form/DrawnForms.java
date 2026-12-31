package kamkeel.npcdbc.data.form;

import kamkeel.npcdbc.client.render.DrawnForm;
import kamkeel.npcdbc.core.form.FormAppearance;
import kamkeel.npcdbc.core.form.FormColor;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.data.overlay.Overlay;
import net.minecraft.entity.player.EntityPlayer;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** 1.2.1 forms as what drawing reads. */
public final class DrawnForms {
    private DrawnForms() {
    }

    /** Null if the player is in no custom form. */
    public static DrawnForm of(EntityPlayer player) {
        Form form = DBCData.getForm(player);
        return form == null ? null : of(form, DBCData.get(player).currentCustomizedColors);
    }

    /** With the colors a player customized, if any. */
    public static DrawnForm of(Form form, FormDisplay.BodyColor own) {
        FormDisplay display = form.display;
        FormDisplay.BodyColor mine = own == null ? new FormDisplay.BodyColor() : own;
        FormDisplay.BodyColor base = display.bodyColors;

        List<Set<String>> disabled = new ArrayList<>();
        for (int eyeType = 0; eyeType <= FormAppearance.EYE_TYPES; eyeType++) {
            Set<String> parts = new LinkedHashSet<>();
            if (display.faceData.enabled)
                for (FacePartData.Part part : display.faceData.getDisabledParts(eyeType))
                    parts.add(part.name());
            disabled.add(parts);
        }
        Set<String> overlayTypes = new LinkedHashSet<>();
        for (Overlay.Type type : display.disabledOverlayTypes)
            overlayTypes.add(type.name());

        return new DrawnForm(new FormAppearance(
            new FormAppearance.Body(display.formSize, display.formWidth, display.keepOriginalSize, display.bodyType,
                display.hasBodyFur, display.furType, display.hasArcoMask),
            new FormAppearance.Hair(display.hairType, display.hairCode, display.effectMajinHair),
            new FormAppearance.Face(display.hasEyebrows, display.hasPupils, display.isBerserk, disabled),
            new FormAppearance.Colors(base.bodyCM, base.bodyC1, base.bodyC2, base.bodyC3, base.hairColor, base.eyeColor,
                base.furColor, display.auraColor, display.kiBarColor),
            new FormAppearance.Sounds(form.ascendSound, form.descendSound), display.isCustomizable, overlayTypes,
            null, null, null).customized(part -> mine.getColor(name(part))), form.stackable.vanillaStackable);
    }

    /** As {@link FormDisplay.BodyColor} names the parts. */
    private static String name(FormColor part) {
        return switch (part) {
            case BODY -> "bodycm";
            case BODY_1 -> "bodyc1";
            case BODY_2 -> "bodyc2";
            case BODY_3 -> "bodyc3";
            case FUR -> "fur";
            case HAIR -> "hair";
            default -> "eye";
        };
    }
}
