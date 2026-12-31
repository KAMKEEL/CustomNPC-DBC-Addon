package kamkeel.npcdbc.migration;

import java.util.ArrayList;
import java.util.List;

/** The overlay chain of a form, as 1.2.1's {@code OverlayChain} and {@code Overlay}. Only forms have one. */
final class OverlayConversion {
    /** 1.2.1's {@code IOverlay.Type} and {@code IOverlay.ColorType}, by ordinal. */
    static final String[] PARTS = {"ALL", "Face", "Eyebrows", "EyeWhite", "LeftEye", "RightEye", "Nose", "Mouth", "Chest",
        "Arms", "RightArm", "LeftArm", "Legs", "RightLeg", "LeftLeg"};
    static final String[] COLORINGS = {"Custom", "Eye", "Hair", "Fur", "BodyCM", "BodyC1", "BodyC2", "BodyC3"};
    /** 1.2.1's {@code FacePartData.Part}, by ordinal. */
    static final String[] FACE_PARTS = {"Eyebrows", "EyeWhite", "LeftEye", "RightEye", "Nose", "Mouth"};

    private OverlayConversion() {
    }

    /** Null if the form has no overlay chain worth a record. */
    static Out convert(Tag rendering, Report report) {
        boolean enabled = rendering.flag("hasOverlays");
        Tag data = rendering.compound("overlayData");
        List<Out> layers = new ArrayList<>();
        // 1.2.1 stops at the first gap.
        for (int i = 0; data.has("overlay" + i); i++)
            layers.add(layer(data.compound("overlay" + i), report));
        List<Integer> hidden = rendering.numbers("disabledParts");
        if (!enabled && layers.isEmpty() && hidden.isEmpty())
            return null;

        Out out = new Out().set("enabled", enabled);
        for (int part = 0; part < FACE_PARTS.length; part++)
            out.set("hide" + FACE_PARTS[part], hidden.contains(part));
        for (int i = 0; i < layers.size(); i++)
            out.entry("layers", Integer.toString(i), layers.get(i));
        return out;
    }

    private static Out layer(Tag layer, Report report) {
        boolean enabled = layer.flag("enabled");
        int type = layer.integer("type");
        int colorType = layer.integer("colorType");
        boolean known = type >= 0 && type < PARTS.length && colorType >= 0 && colorType < COLORINGS.length;
        if (!known) {
            report.repaired(layer.path(), "type " + type + " and colorType " + colorType
                + " don't both exist, so 1.2.1 could not load this form; the layer is kept, turned off");
        }
        Out out = new Out()
            .set("part", type >= 0 && type < PARTS.length ? PARTS[type] : PARTS[0])
            .set("colorType", colorType >= 0 && colorType < COLORINGS.length ? COLORINGS[colorType] : COLORINGS[0])
            .set("texture", layer.text("texture"))
            .set("alpha", layer.has("alpha") ? layer.decimal("alpha") : (Float) 1f)
            .set("glow", layer.flag("glow", false))
            .set("enabled", enabled && known);
        // 1.2.1 draws a color only of the custom type, and loads white otherwise.
        int color = layer.integer("color", 0xffffff);
        out.color("color", colorType == 0 ? color : 0xffffff);
        if (layer.has("Script"))
            script(out, layer.compound("Script"));
        return out;
    }

    private static void script(Out out, Tag script) {
        out.set("script", script.text("script"));
        // The marker of the script's type, which is always Janino.
        script.ignore("ScriptUnitType");
        List<Tag> files = script.compounds("externalScripts");
        for (int i = 0; i < files.size(); i++)
            out.entry("externalScripts", Integer.toString(i), new Out().set("name", files.get(i).text("Line")));
        List<Tag> console = script.compounds("console");
        for (int i = 0; i < console.size(); i++) {
            out.entry("console", Integer.toString(i),
                new Out().set("time", console.get(i).whole("Long")).set("text", console.get(i).text("String")));
        }
    }
}
