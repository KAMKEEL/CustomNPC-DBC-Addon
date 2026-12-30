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

    /** The outline record to draw: the selected aura's while it is on or always, else the selected one. */
    public static RecordOutline selected(EntityPlayer player, boolean auraOn) {
        RecordAura aura = PlayerAuras.selected(player);
        if (aura != null && aura.outline() != null && (auraOn || aura.outlineAlwaysOn()))
            return aura.outline();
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
