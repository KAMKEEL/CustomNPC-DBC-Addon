package kamkeel.npcdbc.fixtures.editor;

import com.crystalgraphics.mc.entity.CgEntityHook;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;
import JinRyuu.JBRA.RenderPlayerJBRA;
import kamkeel.npcdbc.client.ClientConstants;
import kamkeel.npcdbc.client.render.AuraRenderer;
import kamkeel.npcdbc.client.render.DrawnForm;
import kamkeel.npcdbc.client.render.PlayerOutlines;
import kamkeel.npcdbc.client.render.Stencil;
import kamkeel.npcdbc.config.ConfigDBCClient;
import kamkeel.npcdbc.constants.enums.EnumAuraTypes3D;
import kamkeel.npcdbc.core.form.FormAppearance;
import kamkeel.npcdbc.core.form.FormSizing;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.outline.OutlineLook;
import kamkeel.npcdbc.core.overlay.LayerScript;
import kamkeel.npcdbc.core.overlay.OverlayLayer;
import kamkeel.npcdbc.core.overlay.RecordOverlay;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.data.aura.Aura;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.data.overlay.OverlayChain;
import kamkeel.npcdbc.entity.EntityAura;
import kamkeel.npcdbc.hook.Hook;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.scripted.DBCPlayerEvent;
import kamkeel.npcdbc.util.PlayerDataUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/**
 * Draws the player in a draft form, aura, outline and overlay that exist nowhere, only while the preview draws them.
 *
 * <p>The page's thread publishes the draft; the render thread reads it. Everything answers with the draft only for the
 * object the preview is drawing, so the world, the server's player of single-player and other screens keep what is
 * real. The drawing itself is the game's and this mod's own.</p>
 *
 * <p>Outlines and auras are cut out with the stencil buffer, which Crystal's picture has none of, so the player is drawn
 * into a buffer of the trial's own that has one. Bloom, which draws into the main screen, is off meanwhile.</p>
 *
 * <p>Only for a game whose content isn't in records yet: with records the overlay loop reads them past the hooks, so a
 * draft overlay isn't drawn. A form the player is really in also still lends the preview its overlays and aura color.</p>
 */
final class DraftPreview {
    /** Names of {@code EnumAuraTypes3D} as the old editor lists them, in the enum's order. */
    static final List<String> AURA_TYPES = List.of("None", "Base", "SS God", "SS Blue", "SS Blue Evo", "SS Rose",
        "SS Rose Evo", "Golden Arco", "UI", "GoD");

    record Form(String hair, int hairColor, int eyeColor, int bodyColor, int bodyC1, int bodyC2, int bodyC3,
                int furColor, float size, float width, boolean eyebrows, boolean pupils, boolean berserk, boolean fur,
                int furType) {
    }

    record AuraDraft(String type, int color1, int color2, int color3, int alpha, int speed, float size,
                     boolean lightning, int lightningColor, int lightningAlpha) {
    }

    record OutlineDraft(int innerColor, int outerColor, float size, float speed, float noiseSize,
                        float colorSmoothness, float colorInterpolation, float pulsingSpeed) implements OutlineLook {
    }

    record OverlayDraft(String texture, String part, String colorType, int color, float alpha, boolean glow) {
    }

    /** What is not null is drawn. Without {@code character} only the aura is. Colors are ARGB, 0 unset. */
    record Shown(Form form, AuraDraft aura, OutlineDraft outline, OverlayDraft overlay, boolean character) {
        static final Shown PLAIN = new Shown(null, null, null, null, true);
    }

    private static volatile Shown shown = Shown.PLAIN;
    /** The draw's offset in the view's units, down positive. */
    static volatile float panY;
    /** How many auras and outlines the preview has drawn, for the test. */
    static volatile int auras, outlines;
    private static volatile Object drawing;
    private static boolean installed;

    static final CgEntityHook HOOK = new CgEntityHook() {
        @Override
        public void before(Object entity, float partialTick) {
            drawing = entity;
            begin((EntityPlayer) entity);
            GL11.glPushMatrix();
            GL11.glTranslatef(0, panY, 0);
        }

        @Override
        public void after(Object entity) {
            GL11.glPopMatrix();
            end();
            drawing = null;
        }
    };

    private DraftPreview() {
    }

    /** Any thread. */
    static void publish(Shown draft) {
        shown = draft;
    }

    static int rgb(int argb) {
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
            player == drawing && current.form != null ? drawnForm(current.form) : looks.apply(player));
        Function<EntityPlayer, FormSizing> sizes = Hooks.FORM_SIZING.get();
        wrap(Hooks.FORM_SIZING, (Function<EntityPlayer, FormSizing>) player -> {
            return player == drawing && current.form != null
                ? new FormSizing(current.form.size, current.form.width, false, false) : sizes.apply(player);
        });
        MinecraftForge.EVENT_BUS.register(new Layers());
    }

    private static <T> void wrap(Hook<T> hook, T wrapper) {
        ReflectionHelper.setPrivateValue(Hook.class, hook, wrapper, "target");
    }

    private static DrawnForm drawnForm(Form form) {
        var body = new FormAppearance.Body(form.size, form.width, false, "", form.fur, form.furType, false);
        var face = new FormAppearance.Face(form.eyebrows, form.pupils, form.berserk,
            Collections.nCopies(FormAppearance.EYE_TYPES + 1, Collections.<String>emptySet()));
        var colors = new FormAppearance.Colors(rgb(form.bodyColor), rgb(form.bodyC1), rgb(form.bodyC2),
            rgb(form.bodyC3), rgb(form.hairColor), rgb(form.eyeColor), rgb(form.furColor), -1, -1);
        return new DrawnForm(new FormAppearance(body, new FormAppearance.Hair(form.hair, "", false), face, colors,
            new FormAppearance.Sounds("", ""), false, Collections.<String>emptySet(), null, null, null), false);
    }

    private static OverlayDraft chainOf;
    private static OverlayChain chain, added;

    /** The same chain for the same draft, because each new one is given a script handler. */
    private static OverlayChain chain(OverlayDraft draft) {
        if (!draft.equals(chainOf)) {
            chainOf = draft;
            var layer = new OverlayLayer("preview", OverlayLayer.Part.valueOf(draft.part),
                OverlayLayer.Coloring.valueOf(draft.colorType), draft.color & 0xFFFFFF, draft.alpha, draft.texture,
                draft.glow, true, new LayerScript("", List.of(), List.of()));
            chain = OverlayChain.of(new RecordOverlay(RecordId.random(),
                ResourceKey.of(ResourceKey.NAMESPACE, "custom/preview"), "Preview", true, List.of(layer),
                Collections.emptySet()));
        }
        return chain;
    }

    /* Everything below runs on the render thread, during one draw of the preview. */

    private static final IntBuffer VIEWPORT = BufferUtils.createIntBuffer(16);
    private static int buffer, colors, depthStencil, bufferWidth, bufferHeight;
    private static int target;
    private static Shown current;
    private static boolean bloom, inGui;
    private static int view;

    private static void begin(EntityPlayer player) {
        var game = Minecraft.getMinecraft();
        current = shown;
        bloom = ConfigDBCClient.EnableBloom;
        ConfigDBCClient.EnableBloom = false;
        inGui = ClientConstants.renderingGUI;
        ClientConstants.renderingGUI = true;
        // The aura of the player's own first person view is drawn faint.
        view = game.gameSettings.thirdPersonView;
        game.gameSettings.thirdPersonView = 1;

        added = null;
        if (current.overlay != null) {
            added = chain(current.overlay);
            PlayerDataUtil.getClientDBCInfo().overlayManager.chains.add(added);
        }

        target = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        VIEWPORT.clear();
        GL11.glGetInteger(GL11.GL_VIEWPORT, VIEWPORT);
        int width = VIEWPORT.get(0) + VIEWPORT.get(2), height = VIEWPORT.get(1) + VIEWPORT.get(3);
        if (width > bufferWidth || height > bufferHeight)
            allocate(Math.max(width, bufferWidth), Math.max(height, bufferHeight));
        copy(target, buffer);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, buffer);
        clearDepthAndStencil();
    }

    private static void end() {
        GL11.glDisable(GL11.GL_STENCIL_TEST);
        copy(buffer, target);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, target);
        if (added != null)
            PlayerDataUtil.getClientDBCInfo().overlayManager.chains.remove(added);
        Minecraft.getMinecraft().gameSettings.thirdPersonView = view;
        ClientConstants.renderingGUI = inGui;
        ConfigDBCClient.EnableBloom = bloom;
    }

    private static void allocate(int width, int height) {
        if (buffer != 0) {
            GL30.glDeleteFramebuffers(buffer);
            GL30.glDeleteRenderbuffers(depthStencil);
            GL11.glDeleteTextures(colors);
        }
        bufferWidth = width;
        bufferHeight = height;
        int texture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        colors = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, colors);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, width, height, 0, GL11.GL_RGBA,
            GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        depthStencil = GL30.glGenRenderbuffers();
        GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, depthStencil);
        GL30.glRenderbufferStorage(GL30.GL_RENDERBUFFER, GL30.GL_DEPTH24_STENCIL8, width, height);
        GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, 0);
        buffer = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, buffer);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, colors, 0);
        GL30.glFramebufferRenderbuffer(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_STENCIL_ATTACHMENT, GL30.GL_RENDERBUFFER,
            depthStencil);
    }

    /** The picture's own rectangle, as it is. */
    private static void copy(int from, int to) {
        int x = VIEWPORT.get(0), y = VIEWPORT.get(1), right = x + VIEWPORT.get(2), top = y + VIEWPORT.get(3);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, from);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, to);
        GL30.glBlitFramebuffer(x, y, right, top, x, y, right, top, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
    }

    private static void clearDepthAndStencil() {
        GL11.glDepthMask(true);
        GL11.glStencilMask(0xFF);
        GL11.glClearStencil(0);
        GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_STENCIL_BUFFER_BIT);
    }

    private static EntityAura aura;
    private static AuraDraft auraOf;
    private static EntityPlayer auraOn;

    /** The old aura entity, made for the draft and never added to the world. */
    private static EntityAura aura(EntityPlayer player, AuraDraft draft) {
        if (draft.equals(auraOf) && player == auraOn && aura.worldObj == player.worldObj)
            return aura;
        var record = new Aura(-1000, "Preview");
        var display = record.display;
        display.type = EnumAuraTypes3D.values()[AURA_TYPES.indexOf(draft.type)];
        display.color1 = rgb(draft.color1);
        display.color2 = rgb(draft.color2);
        display.color3 = rgb(draft.color3);
        display.alpha = draft.alpha;
        display.speed = draft.speed;
        display.size = draft.size;
        display.hasLightning = draft.lightning;
        display.lightningColor = rgb(draft.lightningColor);
        display.lightningAlpha = draft.lightningAlpha;

        var data = DBCData.get(player);
        EntityAura real = data.auraEntity;
        int color = data.activeAuraColor;
        aura = new EntityAura(player, record).load(true);
        data.auraEntity = real;
        data.activeAuraColor = color;
        aura.alpha = aura.maxAlpha;
        auraOf = draft;
        auraOn = player;
        return aura;
    }

    /** Registered once; does nothing for any draw but the preview's. */
    public static final class Layers {
        /** After the mod's own, which sets the stencil only for a player who really has an aura or outline. */
        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void stencil(RenderLivingEvent.Pre event) {
            if (event.entity != drawing)
                return;
            GL11.glEnable(GL11.GL_STENCIL_TEST);
            Stencil.enableStencilWriting(event.entity.getEntityId() % 256);
            GL11.glDepthMask(true);
        }

        /** Before the mod's own, which then leaves out the player's real outline and aura. */
        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void outline(DBCPlayerEvent.RenderEvent.Post event) {
            if (event.entityPlayer != drawing)
                return;
            if (current.outline != null && current.character) {
                int before = PlayerOutlines.drawn();
                PlayerOutlines.draw((RenderPlayerJBRA) event.renderer, current.outline, event.entityPlayer, false);
                outlines += PlayerOutlines.drawn() - before;
            }
            Stencil.postStencilRendering();
            DBCData.get(event.entityPlayer).useStencilBuffer = false;
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void auraAfter(RenderLivingEvent.Post event) {
            if (event.entity != drawing)
                return;
            var player = (EntityPlayer) event.entity;
            if (!current.character) {
                // Takes the player out again, leaving the picture as it was before.
                copy(target, buffer);
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, buffer);
                clearDepthAndStencil();
            }
            if (current.aura == null || AuraRenderer.Instance == null)
                return;
            EntityAura drawn = aura(player, current.aura);
            drawn.ticksExisted = player.ticksExisted;
            var renderer = Minecraft.getMinecraft().entityRenderer;
            renderer.disableLightmap(0);
            GL11.glEnable(GL11.GL_STENCIL_TEST);
            GL11.glPushMatrix();
            // The renderer asks the player's data which aura entity they have.
            var data = DBCData.get(player);
            EntityAura real = data.auraEntity;
            data.auraEntity = drawn;
            try {
                AuraRenderer.Instance.renderAura(drawn, 1);
            } finally {
                data.auraEntity = real;
                GL11.glPopMatrix();
            }
            Stencil.postStencilRendering();
            auras++;
        }
    }
}
