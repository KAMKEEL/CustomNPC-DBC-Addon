package kamkeel.npcdbc.fixtures.editor;

import com.crystalgraphics.mc.entity.CgEntityHook;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;
import JinRyuu.DragonBC.common.Npcs.EntityAura2;
import JinRyuu.JBRA.RenderPlayerJBRA;
import JinRyuu.JRMCore.JRMCoreH;
import kamkeel.npcdbc.client.gui.global.auras.SubGuiAuraDisplay;
import kamkeel.npcdbc.client.ClientConstants;
import kamkeel.npcdbc.client.render.AuraPresets;
import kamkeel.npcdbc.client.render.AuraRenderer;
import kamkeel.npcdbc.client.render.ClientDBCLook;
import kamkeel.npcdbc.client.render.DrawnForm;
import kamkeel.npcdbc.client.render.PlayerOutlines;
import kamkeel.npcdbc.client.render.Stencil;
import kamkeel.npcdbc.client.shader.PostProcessing;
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
import kamkeel.npcdbc.mixins.late.IEntityAura;
import kamkeel.npcdbc.mixins.late.IRenderEntityAura2;
import kamkeel.npcdbc.scripted.DBCPlayerEvent;
import kamkeel.npcdbc.util.PlayerDataUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;

import java.lang.reflect.Field;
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
 * into a buffer of the trial's own that has one. Bloom is made for the main screen, so for the draw it is pointed at
 * that buffer instead.</p>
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

    /**
     * The preview's character. A null race and colors 0 are the player's own; with a race chosen, a color 0 is what a
     * new character of that race has.
     */
    record Base(Races.Race race, int hair, int eye, int body, int bodyC1, int bodyC2, int bodyC3) {
        static final Base OWN = new Base(null, 0, 0, 0, 0, 0, 0);

        Base race(Races.Race race) {
            return new Base(race, hair, eye, body, bodyC1, bodyC2, bodyC3);
        }

        int color(int part) {
            return parts()[part];
        }

        private int[] parts() {
            return new int[]{hair, eye, body, bodyC1, bodyC2, bodyC3};
        }

        Base color(int part, int value) {
            int[] parts = parts();
            parts[part] = value;
            return new Base(race, parts[0], parts[1], parts[2], parts[3], parts[4], parts[5]);
        }
    }

    static volatile Base base = Base.OWN;
    static volatile boolean dbcAura;
    private static volatile Shown shown = Shown.PLAIN;
    /** The draw's offset in the view's units, down positive. */
    static volatile float panY;
    /** How many auras and outlines the preview has drawn, for the test. */
    static volatile int auras, outlines, blooms;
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
        // A chosen base look shows without a draft form too, over the form the player is really in.
        wrap(Hooks.DRAWN_FORM, (Function<EntityPlayer, DrawnForm>) player ->
            player == drawing && (current.form != null || !looked.equals(Base.OWN)) ? drawnForm(current.form)
                : looks.apply(player));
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

    /** {@code form} is null where no form is shown, and then only the character's own look is drawn. */
    private static DrawnForm drawnForm(Form drawn) {
        Form form = drawn != null ? drawn : new Form("base", 0, 0, 0, 0, 0, 0, 0, 1, 1, true, false, false, false, 0);
        var body = new FormAppearance.Body(form.size, form.width, false, "", form.fur, form.furType, false);
        var face = new FormAppearance.Face(form.eyebrows, form.pupils, form.berserk,
            Collections.nCopies(FormAppearance.EYE_TYPES + 1, Collections.<String>emptySet()));
        var colors = new FormAppearance.Colors(color(form.bodyColor, looked.body, 2), color(form.bodyC1, looked.bodyC1, 3),
            color(form.bodyC2, looked.bodyC2, 4), color(form.bodyC3, looked.bodyC3, 5),
            color(form.hairColor, looked.hair, 0), color(form.eyeColor, looked.eye, 1), rgb(form.furColor), -1, -1);
        return new DrawnForm(new FormAppearance(body, new FormAppearance.Hair(form.hair, "", false), face, colors,
            new FormAppearance.Sounds("", ""), false, Collections.<String>emptySet(), null, null, null), false);
    }

    /** The form's, else the character's, else the chosen race's. */
    private static int color(int form, int own, int part) {
        if (form != 0)
            return rgb(form);
        if (own != 0)
            return rgb(own);
        return looked.race == null || looked.race.dbc() < 0 ? -1 : raceColor(looked.race.dbc(), part);
    }

    /** DBC's colors for a new character, in the order hair, eye, body, C1, C2, C3; -1 where the race has none. */
    private static int raceColor(int race, int part) {
        int[] body = JRMCoreH.defbodycols[0][race];
        if (part == 0)
            // A Majin's "hair" is skin.
            return race == 5 ? body[0] : 0;
        if (part == 1)
            return JRMCoreH.defeyecols[0][race];
        return part - 2 < body.length ? body[part - 2] : -1;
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
    private static Base looked = Base.OWN;
    private static int raceAt = -1;
    private static String raceWas;
    private static byte dataRace;
    private static boolean inGui, scissor;
    private static int view;

    private static void begin(EntityPlayer player) {
        var game = Minecraft.getMinecraft();
        current = shown;
        inGui = ClientConstants.renderingGUI;
        ClientConstants.renderingGUI = true;
        // The aura of the player's own first person view is drawn faint.
        view = game.gameSettings.thirdPersonView;
        game.gameSettings.thirdPersonView = 1;

        looked = base;

        added = null;
        if (current.overlay != null) {
            added = chain(current.overlay);
            PlayerDataUtil.getClientDBCInfo().overlayManager.chains.add(added);
        }

        target = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        VIEWPORT.clear();
        GL11.glGetInteger(GL11.GL_VIEWPORT, VIEWPORT);
        // Crystal's picture can be a page bigger than the screen, and bloom works on the screen's size from the
        // corner. So the picture is drawn at the corner of a buffer of that size.
        int width = Math.max(VIEWPORT.get(2), game.displayWidth), height = Math.max(VIEWPORT.get(3), game.displayHeight);
        if (width != bufferWidth || height != bufferHeight)
            allocate(width, height);
        scissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        // A new one clears itself, which moves the viewport.
        if (stand == null)
            stand = new net.minecraft.client.shader.Framebuffer(1, 1, false);
        takeIn();
        GL11.glViewport(0, 0, VIEWPORT.get(2), VIEWPORT.get(3));
        aimBloom();
        // Last, so that nothing that fails above leaves the race swapped.
        swapRace(player);
    }

    private static void swapRace(EntityPlayer player) {
        raceAt = -1;
        int race = looked.race == null ? -1 : looked.race.dbc();
        ClientDBCLook look = race < 0 ? null : ClientDBCLook.of(player);
        if (look == null || look.race() == race || !mayFakeRace(player))
            return;
        raceAt = look.index();
        raceWas = JRMCoreH.data1[raceAt];
        String[] parts = raceWas.split(";", -1);
        parts[0] = String.valueOf(race);
        parts[1] = fitted(parts[1], race);
        JRMCoreH.data1[raceAt] = String.join(";", parts);
        var data = DBCData.get(player);
        dataRace = data.Race;
        data.Race = (byte) race;
    }

    /**
     * The character's choices that the race doesn't have are its first ones, or DBC asks for textures that don't
     * exist. The numbers stand at fixed places in the DNS.
     */
    private static String fitted(String dns, int race) {
        // A preset skin has none of these, and a color where a custom one has its body type.
        if (JRMCoreH.dnsSkinT(dns) == 0)
            return dns;
        int[] has = JRMCoreH.customSknLimits[race];
        dns = first(dns, 14, JRMCoreH.dnsBodyT(dns), has[0]);
        dns = first(dns, 36, JRMCoreH.dnsFaceN(dns), has[2]);
        dns = first(dns, 38, JRMCoreH.dnsFaceM(dns), has[3]);
        return first(dns, 40, JRMCoreH.dnsEyes(dns), has[4]);
    }

    private static String first(String dns, int at, int choice, int choices) {
        return choice < choices ? dns : dns.substring(0, at) + "00" + dns.substring(at + 2);
    }

    /**
     * The race is faked in what the server of a single player's game reads too, so not in a world open to others.
     * Nor in a DBC form, which another race may not have.
     */
    private static boolean mayFakeRace(EntityPlayer player) {
        return !(MinecraftServer.getServer() instanceof IntegratedServer server && server.getPublic())
            && DBCData.get(player).State == 0;
    }

    private static void restoreRace(EntityPlayer player) {
        if (raceAt < 0)
            return;
        JRMCoreH.data1[raceAt] = raceWas;
        DBCData.get(player).Race = dataRace;
        raceAt = -1;
    }

    private static net.minecraft.client.shader.Framebuffer screen, stand;
    private static int bloomBuffer, bloomTexture, realBloomBuffer, realBloomTexture, previousBuffer;
    private static boolean aimed, pending;

    /** Points bloom at the preview's buffer, so that a glow lands in the picture and not on the screen. */
    private static void aimBloom() {
        aimed = PostProcessing.hasInitialized && PostProcessing.bloomSupported && ConfigDBCClient.EnableBloom
            && bufferWidth == Minecraft.getMinecraft().displayWidth
            && bufferHeight == Minecraft.getMinecraft().displayHeight;
        if (!aimed) {
            bloomWas = ConfigDBCClient.EnableBloom;
            ConfigDBCClient.EnableBloom = false;
            return;
        }
        screen = PostProcessing.MAIN;
        realBloomBuffer = PostProcessing.MAIN_BLOOM_BUFFER;
        realBloomTexture = PostProcessing.MAIN_BLOOM_TEXTURE;
        previousBuffer = PostProcessing.PREVIOUS_BUFFER;
        pending = PostProcessing.processBloom;
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, buffer);
        stand.framebufferObject = buffer;
        stand.framebufferTexture = colors;
        PostProcessing.MAIN = stand;
        PostProcessing.MAIN_BLOOM_BUFFER = bloomBuffer;
        PostProcessing.MAIN_BLOOM_TEXTURE = bloomTexture;
        PostProcessing.processBloom = false;
    }

    private static boolean bloomWas;

    /** After everything that glows is drawn, as the mod does for a player in a GUI. */
    private static void bloom() {
        if (!aimed || !PostProcessing.processBloom)
            return;
        GL11.glDisable(GL11.GL_STENCIL_TEST);
        GL11.glViewport(0, 0, bufferWidth, bufferHeight);
        PostProcessing.bloom(1.5f, true);
        GL11.glViewport(0, 0, VIEWPORT.get(2), VIEWPORT.get(3));
        blooms++;
    }

    private static void restoreBloom() {
        if (!aimed) {
            ConfigDBCClient.EnableBloom = bloomWas;
            return;
        }
        PostProcessing.MAIN = screen;
        PostProcessing.MAIN_BLOOM_BUFFER = realBloomBuffer;
        PostProcessing.MAIN_BLOOM_TEXTURE = realBloomTexture;
        PostProcessing.PREVIOUS_BUFFER = previousBuffer;
        PostProcessing.processBloom = pending;
    }

    private static void end() {
        GL11.glDisable(GL11.GL_STENCIL_TEST);
        copy(buffer, 0, 0, target, VIEWPORT.get(0), VIEWPORT.get(1));
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, target);
        GL11.glViewport(VIEWPORT.get(0), VIEWPORT.get(1), VIEWPORT.get(2), VIEWPORT.get(3));
        if (scissor)
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
        restoreBloom();
        restoreRace((EntityPlayer) drawing);
        if (added != null)
            PlayerDataUtil.getClientDBCInfo().overlayManager.chains.remove(added);
        Minecraft.getMinecraft().gameSettings.thirdPersonView = view;
        ClientConstants.renderingGUI = inGui;
    }

    private static void allocate(int width, int height) {
        if (buffer != 0) {
            GL30.glDeleteFramebuffers(buffer);
            GL30.glDeleteRenderbuffers(depthStencil);
            GL11.glDeleteTextures(colors);
            GL30.glDeleteFramebuffers(bloomBuffer);
            GL11.glDeleteTextures(bloomTexture);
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

        bloomTexture = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, bloomTexture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RGBA16F, width, height, 0, GL11.GL_RGBA,
            GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        bloomBuffer = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, bloomBuffer);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, colors, 0);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT2, GL11.GL_TEXTURE_2D, bloomTexture, 0);
        GL30.glFramebufferRenderbuffer(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_STENCIL_ATTACHMENT, GL30.GL_RENDERBUFFER,
            depthStencil);
    }

    /** The picture as it is before the player, with depth and stencil empty. */
    private static void takeIn() {
        copy(target, VIEWPORT.get(0), VIEWPORT.get(1), buffer, 0, 0);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, buffer);
        clearDepthAndStencil();
    }

    /** A rectangle of the picture's size. */
    private static void copy(int from, int fromX, int fromY, int to, int toX, int toY) {
        int width = VIEWPORT.get(2), height = VIEWPORT.get(3);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, from);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, to);
        GL30.glBlitFramebuffer(fromX, fromY, fromX + width, fromY + height, toX, toY, toX + width, toY + height,
            GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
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

    /** The old record the renderers read, filled from the draft. */
    private static Aura record(AuraDraft draft) {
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
        return record;
    }

    /** The revamp renderer's entity, made for the draft and never added to the world. */
    private static EntityAura aura(EntityPlayer player, AuraDraft draft) {
        if (draft.equals(auraOf) && player == auraOn && aura.worldObj == player.worldObj)
            return aura;
        var data = DBCData.get(player);
        EntityAura real = data.auraEntity;
        int color = data.activeAuraColor;
        aura = new EntityAura(player, record(draft)).load(true);
        data.auraEntity = real;
        data.activeAuraColor = color;
        aura.alpha = aura.maxAlpha;
        auraOf = draft;
        auraOn = player;
        return aura;
    }

    private static final Field AGE = age();

    private static Field age() {
        try {
            Field age = EntityAura2.class.getDeclaredField("Age");
            age.setAccessible(true);
            return age;
        } catch (NoSuchFieldException e) {
            throw new IllegalStateException(e);
        }
    }

    /** DBC's renderer's entity, set up as the mod spawns one, but never added to the world. */
    private static EntityAura2 dbcAura(EntityPlayer player, AuraDraft draft) {
        var display = record(draft).display;
        var data = DBCData.get(player);
        var made = new EntityAura2(player.worldObj, player.getCommandSenderName(), 0, data.State, data.State2, 5, false);
        var extra = (IEntityAura) made;
        extra.setAuraData(data);
        extra.setEntity(player);
        made.setAlp(0.2F);
        if (display.hasSize())
            extra.setSize(extra.getSize() * display.size);
        extra.setHasLightning(display.hasLightning);
        extra.setLightningColor(display.lightningColor);
        extra.setLightningAlpha(display.lightningAlpha);
        int color = data.AuraColor > 0 ? data.AuraColor : JRMCoreH.Algnmnt_rc(data.Alignment);
        int typeColor = EnumAuraTypes3D.getManualAuraColor(display.type, false);
        if (typeColor != -1)
            color = typeColor;
        AuraPresets.apply(made, display.type.getName(), display.type2D.getName());
        extra.setType2D(display.type2D);
        if (display.type == EnumAuraTypes3D.None)
            made.setRendPass(-1);
        made.setCol(display.hasColor("color1") ? display.color1 : color);
        if (display.hasColor("color2"))
            made.setColL2(display.color2);
        if (display.hasColor("color3"))
            made.setColL3(display.color3);
        if (display.hasAlpha("aura"))
            made.setAlp(display.alpha / 255f);
        if (display.hasSpeed())
            made.setSpd(display.speed);
        made.setPosition(0, 0, 0);
        made.lastTickPosX = made.lastTickPosY = made.lastTickPosZ = 0;
        made.ticksExisted = player.ticksExisted;
        return made;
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
                takeIn();
            }
            if (current.aura != null) {
                if (dbcAura)
                    drawDbcAura(player, event.y);
                else if (AuraRenderer.Instance != null)
                    drawAura(player);
            }
            bloom();
        }

        private static void drawDbcAura(EntityPlayer player, double feet) {
            var made = dbcAura(player, current.aura);
            // Drawn as the old editor draws it: the mod's GUI flag, at full release and not as a first person's
            // own aura, which DBC all but hides.
            var data = DBCData.get(player);
            var settings = Minecraft.getMinecraft().gameSettings;
            byte release = data.Release;
            int view = settings.thirdPersonView;
            boolean guiAura = SubGuiAuraDisplay.useGUIAura;
            Minecraft.getMinecraft().entityRenderer.disableLightmap(0);
            GL11.glEnable(GL11.GL_STENCIL_TEST);
            GL11.glStencilFunc(GL11.GL_GREATER, player.getEntityId() % 256, 0xFF);
            GL11.glStencilMask(0x0);
            GL11.glPushMatrix();
            // The draw's origin is at the player's eyes, and DBC's aura is drawn from the feet.
            GL11.glTranslated(0, feet, 0);
            try {
                SubGuiAuraDisplay.useGUIAura = true;
                data.Release = 100;
                settings.thirdPersonView = 1;
                var renderer = (IRenderEntityAura2) RenderManager.instance.getEntityRenderObject(made);
                // One of these lives as many ticks as its speed and the mod spawns one every five, so what is seen is
                // several of different ages. None is in the world to age, so each age is drawn in turn.
                for (int age = player.ticksExisted % 5; age < made.getSpd(); age += 5) {
                    AGE.setInt(made, age);
                    GL11.glPushMatrix();
                    try {
                        renderer.renderParticle(made, 1);
                    } finally {
                        GL11.glPopMatrix();
                    }
                }
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            } finally {
                SubGuiAuraDisplay.useGUIAura = guiAura;
                data.Release = release;
                settings.thirdPersonView = view;
                GL11.glPopMatrix();
            }
            Stencil.postStencilRendering();
            auras++;
        }

        private static void drawAura(EntityPlayer player) {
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
