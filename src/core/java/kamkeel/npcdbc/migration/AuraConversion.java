package kamkeel.npcdbc.migration;

import kamkeel.npcdbc.core.key.ContentKind;

/** As 1.2.1's {@code Aura} and {@code AuraDisplay}. */
final class AuraConversion {
    private AuraConversion() {
    }

    static Out convert(Tag aura, Ids ids, Report report) {
        Tag rendering = aura.compound("rendering");
        Out out = new Out().set("menuName", aura.text("menuName"));
        out.reference("secondaryAura", ids.reference(ContentKind.AURA, aura.integer("secondaryAuraID", -1),
            aura.path() + ".secondaryAuraID", report));

        // A missing type is none, and a missing 2D type the default one.
        out.set("type", rendering.text("type"));
        out.set("type2D", rendering.has("type2D") ? rendering.text("type2D") : "default");
        for (String texture : new String[]{"texture1", "texture2", "texture3"})
            out.set(texture, rendering.text(texture));
        out.set("speed", rendering.integer("speed", -1)).set("size", rendering.decimal("size", 1));
        out.set("copyDBCSuperformColors", rendering.flag("copyDBCSuperformColors", true));
        for (String color : new String[]{"color1", "color2", "color3", "lightningColor", "kaiokenColor"})
            out.color(color, rendering.integer(color, -1));
        for (String number : new String[]{"alpha", "lightningAlpha", "lightningSpeed", "lightningIntensity", "kaiokenAlpha"})
            out.set(number, rendering.integer(number, -1));
        out.set("hasLightning", rendering.flag("hasLightning", false));
        out.set("kaiokenSize", rendering.decimal("kaiokenSize", 1));
        out.set("kaiokenOn", rendering.flag("kaiokenOn", true)).set("kaiokenOverrides", rendering.flag("kaiokenOverrides", true));
        for (String flag : new String[]{"overrideDBCAura", "kettleModeCharging", "kettleMode"})
            out.set(flag, rendering.flag(flag, false));
        out.set("auraSound", rendering.has("auraSound") ? rendering.text("auraSound") : "jinryuudragonbc:DBC.aura");
        out.set("kaiokenSound", rendering.text("kaiokenSound"));
        out.embed("outline", ids.reference(ContentKind.OUTLINE, rendering.integer("outlineID", -1),
            rendering.path() + ".outlineID", report));
        out.set("outlineAlwaysOn", rendering.flag("outlineAlwaysOn"));
        return out;
    }
}
