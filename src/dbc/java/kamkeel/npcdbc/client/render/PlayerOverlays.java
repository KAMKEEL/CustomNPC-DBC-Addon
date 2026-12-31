package kamkeel.npcdbc.client.render;

import JinRyuu.JRMCore.JRMCoreH;
import JinRyuu.JRMCore.entity.ModelBipedBody;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.overlay.OverlayLayer;
import kamkeel.npcdbc.core.overlay.RecordOverlay;
import kamkeel.npcdbc.core.record.SelectableBook;
import kamkeel.npcdbc.util.DNSColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The overlays of players' records on this client. With CustomNPC+, its overlay loop draws them; without it,
 * {@link #draw} does, and only textures of resource packs and mods.
 */
public final class PlayerOverlays {
    private static final float FULL_BRIGHT = 240;

    /** Whether a texture exists, asked once and not on every frame. */
    private static final Map<ResourceLocation, Boolean> EXISTS = new HashMap<>();

    private static int drawn;

    private PlayerOverlays() {
    }

    /** How many layers {@link #draw} drew since the game started, for tests. */
    public static int drawn() {
        return drawn;
    }

    /** The player's selected overlay record. Null without one. */
    public static RecordOverlay selected(EntityPlayer player) {
        return SelectableBook.selected(RecordOverlay.SHELF, ClientRecords.of(player), Content.CLIENT_RESOLVER);
    }

    /** The overlays on the player, bottom first: the selected one, then the form's. Without the disabled ones. */
    public static List<RecordOverlay> shown(EntityPlayer player) {
        List<RecordOverlay> shown = new ArrayList<>(2);
        RecordOverlay selected = selected(player);
        if (selected != null && selected.enabled())
            shown.add(selected);
        DrawnForm form = DrawnForm.selected(player);
        if (form != null && form.looks().overlay() != null && form.looks().overlay().enabled())
            shown.add(form.looks().overlay());
        return shown;
    }

    /** Draws the player's overlay over the model DBC has just drawn. */
    public static void draw(ModelBipedBody model, EntityPlayer player) {
        List<RecordOverlay> overlays = shown(player);
        if (overlays.isEmpty())
            return;
        ClientDBCLook look = ClientDBCLook.of(player);
        if (look == null)
            return;
        for (RecordOverlay overlay : overlays) {
            for (OverlayLayer layer : overlay.layers()) {
                if (layer.enabled() && bind(layer.texture(), look.dns()))
                    draw(model, layer, look.dns());
            }
        }
        GL11.glColor4f(1, 1, 1, 1);
    }

    private static boolean bind(String path, String dns) {
        if (path.isEmpty())
            return false;
        String filled = RecordOverlay.fillTexture(path, JRMCoreH.dnsBodyT(dns), 0, JRMCoreH.dnsEyes(dns),
            JRMCoreH.dnsFaceN(dns), JRMCoreH.dnsFaceM(dns));
        ResourceLocation texture = new ResourceLocation(filled);
        // Binding one that doesn't exist draws the missing texture over the player.
        if (!EXISTS.computeIfAbsent(texture, PlayerOverlays::exists))
            return false;
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
        return true;
    }

    private static boolean exists(ResourceLocation texture) {
        try {
            Minecraft.getMinecraft().getResourceManager().getResource(texture).getInputStream().close();
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /** Resource packs change which textures there are. */
    public static void watchResources() {
        ((IReloadableResourceManager) Minecraft.getMinecraft().getResourceManager()).registerReloadListener(resources -> EXISTS.clear());
    }

    private static void draw(ModelBipedBody model, OverlayLayer layer, String dns) {
        int color = layer.colorType() == OverlayLayer.Coloring.Custom ? layer.color()
            : DNSColors.of(layer.colorType().name(), dns, 0);

        boolean lit = GL11.glIsEnabled(GL11.GL_LIGHTING);
        float lightX = OpenGlHelper.lastBrightnessX, lightY = OpenGlHelper.lastBrightnessY;
        if (layer.glow()) {
            GL11.glDisable(GL11.GL_LIGHTING);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, FULL_BRIGHT, FULL_BRIGHT);
        }
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.001f);
        GL11.glColor4f((color >> 16 & 0xff) / 255f, (color >> 8 & 0xff) / 255f, (color & 0xff) / 255f, layer.alpha());

        PlayerOverlayParts.draw(model, layer.part());
        drawn++;

        GL11.glDisable(GL11.GL_BLEND);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1f);
        if (layer.glow()) {
            if (lit)
                GL11.glEnable(GL11.GL_LIGHTING);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
        }
    }
}
