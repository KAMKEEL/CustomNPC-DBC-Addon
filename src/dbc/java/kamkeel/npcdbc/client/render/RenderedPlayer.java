package kamkeel.npcdbc.client.render;

import kamkeel.npcdbc.hook.Hooks;
import net.minecraft.entity.player.EntityPlayer;

/** The player DBC's model is drawing, which its hair methods aren't told. */
public final class RenderedPlayer {
    private static EntityPlayer player;
    private static int hairColor;

    private RenderedPlayer() {
    }

    public static void set(EntityPlayer rendered) {
        player = rendered;
    }

    public static EntityPlayer get() {
        return player;
    }

    /** DBC's color for the hair of the player being drawn. */
    public static void setHairColor(int color) {
        hairColor = color;
    }

    public static int hairColor() {
        return hairColor;
    }

    /** Null if nobody is being drawn or they are in no form. */
    public static DrawnForm form() {
        return player == null ? null : Hooks.DRAWN_FORM.get().apply(player);
    }
}
