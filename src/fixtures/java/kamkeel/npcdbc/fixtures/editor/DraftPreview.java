package kamkeel.npcdbc.fixtures.editor;

import com.crystalgraphics.mc.entity.CgEntityHook;
import cpw.mods.fml.relauncher.ReflectionHelper;
import kamkeel.npcdbc.client.render.DrawnForm;
import kamkeel.npcdbc.core.form.FormAppearance;
import kamkeel.npcdbc.core.form.FormSizing;
import kamkeel.npcdbc.hook.Hook;
import kamkeel.npcdbc.hook.Hooks;
import net.minecraft.entity.player.EntityPlayer;
import org.lwjgl.opengl.GL11;

import java.util.Collections;
import java.util.function.Function;

/**
 * Draws the player in a form that exists nowhere, only while the preview draws them.
 *
 * <p>The page's thread publishes the draft; the render thread reads it. The two hooks that choose what a player is drawn
 * as answer with the draft only for the object the preview is drawing, so the world, the server's player of
 * single-player and other screens keep the real form.</p>
 */
final class DraftPreview {
    private static volatile DrawnForm draft;
    /** The draw's offset in the view's units, down positive. */
    static volatile float panY;
    private static volatile Object drawing;
    private static boolean installed;

    static final CgEntityHook HOOK = new CgEntityHook() {
        @Override
        public void before(Object entity, float partialTick) {
            drawing = entity;
            GL11.glPushMatrix();
            GL11.glTranslatef(0, panY, 0);
        }

        @Override
        public void after(Object entity) {
            GL11.glPopMatrix();
            drawing = null;
        }
    };

    private DraftPreview() {
    }

    /** Any thread. A color of 0 leaves the player's own. */
    static void publish(String hair, int hairColor, int eyeColor, int bodyColor, int furColor, float size, float width,
                        boolean berserk) {
        var body = new FormAppearance.Body(size, width, false, "", false, 0, false);
        var face = new FormAppearance.Face(true, false, berserk,
            Collections.nCopies(FormAppearance.EYE_TYPES + 1, Collections.<String>emptySet()));
        var colors = new FormAppearance.Colors(rgb(bodyColor), -1, -1, -1, rgb(hairColor), rgb(eyeColor), rgb(furColor),
            -1, -1);
        draft = new DrawnForm(new FormAppearance(body, new FormAppearance.Hair(hair, "", false), face, colors,
            new FormAppearance.Sounds("", ""), false, Collections.<String>emptySet(), null, null, null), false);
    }

    /** The player as they are. */
    static void clear() {
        draft = null;
    }

    private static int rgb(int argb) {
        return argb == 0 ? -1 : argb & 0xFFFFFF;
    }

    /**
     * A hook can be set once, and CustomNPC+'s side has set these, so the trial wraps what is there by reflection.
     * The real editor needs a hook of its own for this. Client thread, once.
     */
    static void install() {
        if (installed)
            return;
        installed = true;
        Function<EntityPlayer, DrawnForm> looks = Hooks.DRAWN_FORM.get();
        wrap(Hooks.DRAWN_FORM, (Function<EntityPlayer, DrawnForm>) player ->
            player == drawing && draft != null ? draft : looks.apply(player));
        Function<EntityPlayer, FormSizing> sizes = Hooks.FORM_SIZING.get();
        wrap(Hooks.FORM_SIZING, (Function<EntityPlayer, FormSizing>) player -> {
            DrawnForm shown = draft;
            if (player != drawing || shown == null)
                return sizes.apply(player);
            var body = shown.looks().body();
            return new FormSizing(body.size(), body.width(), false, false);
        });
    }

    private static <T> void wrap(Hook<T> hook, T wrapper) {
        ReflectionHelper.setPrivateValue(Hook.class, hook, wrapper, "target");
    }
}
