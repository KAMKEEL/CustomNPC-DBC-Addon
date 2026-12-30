package kamkeel.npcdbc.client.render;

import JinRyuu.JBRA.RenderPlayerJBRA;
import kamkeel.npcdbc.client.ClientConstants;
import kamkeel.npcdbc.client.shader.PostProcessing;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.outline.OutlineLook;
import kamkeel.npcdbc.core.outline.RecordOutline;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.core.record.SelectableBook;
import net.minecraft.client.Minecraft;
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

    /** The player's selected outline record. Null without one. */
    public static RecordOutline selected(EntityPlayer player) {
        PlayerRecords records = player == Minecraft.getMinecraft().thePlayer
            ? Content.CLIENT_PLAYERS.own() : Content.CLIENT_PLAYERS.get(player.getUniqueID());
        return SelectableBook.selected(RecordOutline.SHELF, records, Content.CLIENT_RESOLVER);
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
