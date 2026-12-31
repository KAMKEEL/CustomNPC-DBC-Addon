package kamkeel.npcdbc.migration;

/** As 1.2.1's {@code Outline.readFromNBT}. */
final class OutlineConversion {
    private OutlineConversion() {
    }

    static Out convert(Tag outline) {
        Out out = new Out().set("menuName", outline.text("menuName"))
            .color("innerColor", outline.integer("innerColor"))
            .set("innerAlpha", outline.decimal("innerAlpha"))
            .color("outerColor", outline.integer("outerColor"))
            .set("outerAlpha", outline.decimal("outerAlpha"));
        for (String name : new String[]{"size", "speed", "noiseSize", "colorSmoothness", "colorInterpolation", "pulsingSpeed"})
            out.set(name, outline.decimal(name));
        return out;
    }
}
