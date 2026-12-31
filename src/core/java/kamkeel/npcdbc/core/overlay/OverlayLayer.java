package kamkeel.npcdbc.core.overlay;

/** One texture of an overlay record. {@code color} is RGB and only drawn with {@link Coloring#Custom}. */
public record OverlayLayer(String id, Part part, Coloring colorType, int color, float alpha, String texture,
                           boolean glow, boolean enabled, LayerScript script) {
    /** What a texture is drawn over, named as {@code IOverlay.Type}. */
    public enum Part {
        ALL, Face, Eyebrows, EyeWhite, LeftEye, RightEye, Nose, Mouth, Chest, Arms, RightArm, LeftArm, Legs, RightLeg,
        LeftLeg
    }

    /** Where the color comes from, named as {@code IOverlay.ColorType}: the record, or the player's own. */
    public enum Coloring {
        Custom, Eye, Hair, Fur, BodyCM, BodyC1, BodyC2, BodyC3
    }
}
