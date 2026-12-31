package kamkeel.npcdbc.client.render;

import JinRyuu.JBRA.RenderPlayerJBRA;
import kamkeel.npcdbc.client.ClientConstants;
import kamkeel.npcdbc.client.shader.PostProcessing;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.aura.RecordAura;
import kamkeel.npcdbc.core.outline.OutlineLook;
import kamkeel.npcdbc.core.outline.RecordOutline;
import kamkeel.npcdbc.core.record.SelectableBook;
import net.minecraft.entity.player.EntityPlayer;

import static org.lwjgl.opengl.GL11.GL_GREATER;
import static org.lwjgl.opengl.GL11.glStencilFunc;
import static org.lwjgl.opengl.GL11.glStencilMask;

/** The outlines of players' records on this client. */
public final class PlayerOutlines {
    private static int drawn;

    private PlayerOutlines() {
    }

    /** How many outlines were drawn since the game started, for tests. */
    public static int drawn() {
        return drawn;
    }

    /** Without CustomNPC+, where this mod knows whether the aura is on. */
    public static RecordOutline selected(EntityPlayer player) {
        return selected(player, PlayerAuras.isOn(player));
    }

    /**
     * The outline record to draw, as in 1.2.1: the aura's while it is on, else the form's, else the aura's if it is
     * always on, else the selected one.
     */
    public static RecordOutline selected(EntityPlayer player, boolean auraOn) {
        RecordAura aura = PlayerAuras.selected(player);
        RecordOutline fromAura = aura == null ? null : aura.outline();
        if (fromAura != null && auraOn)
            return fromAura;
        DrawnForm form = DrawnForm.selected(player);
        if (form != null && form.looks().outline() != null)
            return form.looks().outline();
        if (fromAura != null && aura.outlineAlwaysOn())
            return fromAura;
        return SelectableBook.selected(RecordOutline.SHELF, ClientRecords.of(player), Content.CLIENT_RESOLVER);
    }

    /** Draws it, after the player and only where the stencil buffer doesn't hold them. */
    public static void draw(RenderPlayerJBRA render, OutlineLook outline, EntityPlayer player, boolean isArm) {
        PostProcessing.startBlooming(ClientConstants.renderingGUI);
        glStencilFunc(GL_GREATER, player.getEntityId() % 256, 0xFF);
        glStencilMask(0xff);
        boolean rendered = PlayerOutlineRenderer.render(render, outline, player, isArm);
        PostProcessing.endBlooming();
        if (rendered)
            drawn++;
    }
}
