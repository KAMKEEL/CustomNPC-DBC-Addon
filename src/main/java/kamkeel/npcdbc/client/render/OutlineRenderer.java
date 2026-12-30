package kamkeel.npcdbc.client.render;

import kamkeel.npcdbc.client.ClientConstants;
import kamkeel.npcdbc.data.npc.DBCDisplay;
import kamkeel.npcdbc.data.outline.Outline;
import net.minecraft.item.ItemStack;
import noppes.npcs.client.model.ModelMPM;
import noppes.npcs.entity.EntityCustomNpc;
import org.lwjgl.opengl.GL11;

import static kamkeel.npcdbc.client.shader.ShaderHelper.releaseShader;
import static org.lwjgl.opengl.GL11.GL_BLEND;
import static org.lwjgl.opengl.GL11.GL_LIGHTING;
import static org.lwjgl.opengl.GL11.GL_ONE_MINUS_SRC_ALPHA;
import static org.lwjgl.opengl.GL11.GL_SRC_ALPHA;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_2D;
import static org.lwjgl.opengl.GL11.glBlendFunc;
import static org.lwjgl.opengl.GL11.glDisable;
import static org.lwjgl.opengl.GL11.glEnable;
import static org.lwjgl.opengl.GL11.glPopMatrix;
import static org.lwjgl.opengl.GL11.glPushMatrix;
import static org.lwjgl.opengl.GL11.glScaled;
import static org.lwjgl.opengl.GL11.glScalef;
import static org.lwjgl.opengl.GL11.glTranslatef;

/** NPC outlines. Players' are drawn by {@link PlayerOutlineRenderer}. */
public class OutlineRenderer {
    public static void renderOutlineNPC(ModelMPM model, Outline outline, EntityCustomNpc npc, DBCDisplay display, float partialTicks) {

        ClientConstants.renderingOutline = true;
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glDisable(GL_LIGHTING);
        glDisable(GL_TEXTURE_2D);
        glPushMatrix();

        PlayerOutlineRenderer.useOutlineShader(outline);
        ///////////////////////////////////
        ///////////////////////////////////
        //Outer
        float scale = 1.025f, yScale = 1.025f, outlineSize = outline.size;
        ItemStack chestPlate = npc.getEquipmentInSlot(3);
        if (chestPlate != null) {
            scale = yScale = 1.035f;
        }

        float size = scale * yScale * outlineSize;
        glScalef(size, size, size);

        glPushMatrix();
        glScaled(1.03, 1.03, 1.03);
        model.renderBody(npc, 0.0625f);
        glPopMatrix();

        glPushMatrix();
        float size2 = 1.03f;
        glScalef(size2, size2, size2);
        glTranslatef(0, -0.09f, 0);
        model.renderLegs(npc, 0.0625f);
        glPopMatrix();

        //Left
        if (npc.modelData.hideArms != 1) {
            glPushMatrix();
            glTranslatef(0, -0.0275f, 0);
            glScaled(1.05, 1.03, 1.05);
            model.renderArms(npc, 0.0625f, false);
            glPopMatrix();
        }

        boolean hideHeadWear = model.bipedHeadwear.isHidden;
        model.bipedHeadwear.isHidden = true;
        glPushMatrix();
        model.renderHead(npc, 0.0625f);
        glPopMatrix();
        model.bipedHeadwear.isHidden = hideHeadWear;


        ///////////////////////////////////
        ///////////////////////////////////
        glPopMatrix();
        releaseShader();
        GL11.glEnable(GL_LIGHTING);
        GL11.glDisable(GL_BLEND);
        GL11.glEnable(GL_TEXTURE_2D);
        ClientConstants.renderingOutline = false;
    }
}
