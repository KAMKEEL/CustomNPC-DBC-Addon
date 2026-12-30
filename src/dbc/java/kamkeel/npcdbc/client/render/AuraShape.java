package kamkeel.npcdbc.client.render;

import net.minecraft.client.renderer.Tessellator;
import org.lwjgl.opengl.GL11;

/** What both ways of changing DBC's aura renderer share. */
public final class AuraShape {
    private AuraShape() {
    }

    /** DBC's 2D type, where -10 stands for none. */
    public static byte bol6(byte type) {
        return type == -10 ? -1 : type;
    }

    /** A color or alpha of -1 is unset. */
    public static void lightningColor(Tessellator tessellator, int color, int alpha) {
        int used = color > -1 ? color : 0x25c9cf;
        if (used <= 1000)
            GL11.glDisable(GL11.GL_BLEND);
        tessellator.setColorRGBA_I(used, alpha > -1 ? alpha : 255);
    }

    /** Where DBC puts the aura, moved for its size. */
    public static float offset(float y, double entityY, float size) {
        return size == 1 ? y : (float) (entityY + 3.0F * size);
    }

    public static float rotationBefore(float y, float size) {
        return size == 1 ? y : y + y * (size - 1) * 1.5f * 1.25f;
    }

    public static float rotationAfter(float y, float size) {
        return size == 1 ? y : y + y * (size - 1) * 1.5f * (size > 1 ? 0.625f : 1.25f);
    }
}
