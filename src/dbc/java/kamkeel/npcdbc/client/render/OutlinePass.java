package kamkeel.npcdbc.client.render;

import JinRyuu.JBRA.RenderPlayerJBRA;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import kamkeel.npcdbc.ContentSystem;
import kamkeel.npcdbc.client.ClientConstants;
import kamkeel.npcdbc.client.OptifineHelper;
import kamkeel.npcdbc.client.shader.PostProcessing;
import kamkeel.npcdbc.config.ConfigDBCClient;
import kamkeel.npcdbc.core.outline.RecordOutline;
import kamkeel.npcdbc.mixins.early.IEntityMC;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderLivingEvent;

import static org.lwjgl.opengl.GL11.GL_STENCIL_BUFFER_BIT;
import static org.lwjgl.opengl.GL11.GL_STENCIL_TEST;
import static org.lwjgl.opengl.GL11.glClear;
import static org.lwjgl.opengl.GL11.glDepthMask;
import static org.lwjgl.opengl.GL11.glDisable;
import static org.lwjgl.opengl.GL11.glEnable;

/**
 * The steps around drawing a player with an outline, without CustomNPC+. With it, {@code RenderEventHandler}
 * does this, together with auras and particles.
 */
public final class OutlinePass {
    private static EntityPlayer player;
    private static RecordOutline outline;

    /** The player whose pixels are being marked, or null. */
    public static EntityPlayer player() {
        return player;
    }

    /** Marks the pixels of a player with an outline. False if there is nothing to draw now. */
    public static boolean begin(EntityPlayer entity) {
        player = null;
        if (Minecraft.getMinecraft().theWorld == null || !ConfigDBCClient.EnableOutlines || !ContentSystem.usesRecords())
            return false;
        outline = PlayerOutlines.selected(entity);
        if (outline == null)
            return false;
        // With a shader pack the entity is drawn again later, and only then.
        if (OptifineHelper.shaderPackLoaded && !OptifineHelper.isQueued(entity)) {
            OptifineHelper.enqueue(entity);
            return false;
        }

        player = entity;
        glEnable(GL_STENCIL_TEST);
        glClear(GL_STENCIL_BUFFER_BIT);
        Stencil.enableStencilWriting(entity.getEntityId() % 256);
        Minecraft.getMinecraft().entityRenderer.disableLightmap(0);
        return true;
    }

    public static void draw(RenderPlayerJBRA render, EntityPlayer entity, boolean isArm) {
        if (player != entity)
            return;
        Minecraft.getMinecraft().entityRenderer.disableLightmap(0);
        PlayerOutlines.draw(render, outline, entity, isArm);
        Stencil.postStencilRendering();
        if (ClientConstants.renderingGUI)
            PostProcessing.bloom(1.5f, true);
        Minecraft.getMinecraft().entityRenderer.enableLightmap(0);
    }

    public static void end() {
        if (player == null)
            return;
        player = null;
        glClear(GL_STENCIL_BUFFER_BIT);
        glDisable(GL_STENCIL_TEST);
    }

    @SubscribeEvent
    public void beforeEntity(RenderLivingEvent.Pre event) {
        IEntityMC entity = (IEntityMC) event.entity;
        if (event.entity instanceof EntityPlayer && begin((EntityPlayer) event.entity)) {
            glDepthMask(true);
            entity.setRenderPass(event.entity.isInWater() ? 0 : ClientConstants.MiddleRenderPass);
        } else if (entity.getRenderPassTampered()) {
            entity.setRenderPass(0);
        }
    }

    @SubscribeEvent
    public void afterEntity(RenderLivingEvent.Post event) {
        end();
    }
}
