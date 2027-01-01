package kamkeel.npcdbc.core.form;

/**
 * How a form sizes a player, as in 1.2.1: its own size stands in place of DBC's, or multiplies it where the form keeps
 * the original size and DBC's forms can be on under it.
 */
public record FormSizing(float size, float width, boolean keepOriginalSize, boolean vanillaStackable) {
    public static FormSizing of(RecordForm form) {
        FormAppearance.Body body = form.appearance().body();
        return new FormSizing(body.size(), body.width(), body.keepOriginalSize(), form.stacking().vanilla());
    }

    /** From DBC's width. */
    public float width(float dbc) {
        return keepOriginalSize && vanillaStackable ? dbc * width : width;
    }

    /** From DBC's height. */
    public float height(float dbc) {
        return keepOriginalSize && vanillaStackable ? dbc * size : size;
    }
}
