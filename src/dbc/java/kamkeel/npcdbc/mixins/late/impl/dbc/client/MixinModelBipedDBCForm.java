package kamkeel.npcdbc.mixins.late.impl.dbc.client;

import JinRyuu.JBRA.ModelBipedDBC;
import JinRyuu.JBRA.RenderPlayerJBRA;
import JinRyuu.JRMCore.JRMCoreH;
import JinRyuu.JRMCore.entity.ModelBipedBody;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import kamkeel.npcdbc.NPCDBC;
import kamkeel.npcdbc.client.ClientConstants;
import kamkeel.npcdbc.client.ColorMode;
import kamkeel.npcdbc.client.render.ClientDBCLook;
import kamkeel.npcdbc.client.render.DBCHairCodes;
import kamkeel.npcdbc.client.render.DrawnForm;
import kamkeel.npcdbc.client.render.RenderedPlayer;
import kamkeel.npcdbc.config.ConfigDBCClient;
import kamkeel.npcdbc.constants.DBCRace;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The hair, face and tail of a custom form. After the mixins of the same methods in main, hence the priority. */
@Mixin(value = ModelBipedDBC.class, remap = false, priority = 1001)
public class MixinModelBipedDBCForm extends ModelBipedBody {
    /**
     * After going from ssj2 to ssj1, the hair won't animate into ssj2 again. Fixed for custom forms, it still happens
     * for DBC's.
     */
    @Inject(method = "renderHairsV2(FLjava/lang/String;FIIIILJinRyuu/JBRA/RenderPlayerJBRA;Lnet/minecraft/client/entity/AbstractClientPlayer;)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glPushMatrix()V", ordinal = 0, shift = At.Shift.BEFORE))
    private void npcdbc$fixHairAnimation(float scale, String hair, float length, int state, int rage, int index, int race, RenderPlayerJBRA renderer, AbstractClientPlayer player, CallbackInfo ci, @Local(name = "trTime") LocalIntRef trTime) {
        if (RenderedPlayer.get() == null)
            return;
        String name = JRMCoreH.plyrs[index];
        if (RenderedPlayer.form() != null && renderer.getState(name) != state)
            renderer.setState(state, name);

        // Fixes human and majin hair not going from ssj state "B" to base state "A"
        int hairState = race == 5 ? 0 : state;
        if (!JRMCoreH.HairsT(renderer.getState(name), "A") && JRMCoreH.HairsT(hairState, "A")) {
            if ((!JRMCoreH.HairsT(renderer.getState(name), hairState) || rage == 0) && renderer.getStateChange(name) > 0)
                renderer.setStateChange(renderer.getStateChange(name) - trTime.get(), name);
            if (renderer.getStateChange(name) <= 0) {
                renderer.setStateChange(0, name);
                renderer.setState(hairState, name);
            }
        }
    }

    @Inject(method = "renderHairsV2(FLjava/lang/String;FIIIILJinRyuu/JBRA/RenderPlayerJBRA;Lnet/minecraft/client/entity/AbstractClientPlayer;)V", at = @At("HEAD"), cancellable = true)
    private void npcdbc$formHairStyle(float scale, String h, float length, int s, int rage, int index, int rc, RenderPlayerJBRA renderer, AbstractClientPlayer player, CallbackInfo ci, @Local(ordinal = 0) LocalRef<String> hair, @Local(ordinal = 0) LocalIntRef st, @Local(ordinal = 3) LocalIntRef race) {
        DrawnForm form = RenderedPlayer.form();
        if (form == null)
            return;
        ClientDBCLook look = ClientDBCLook.of(player);
        if (look == null)
            return;
        boolean isSaiyan = rc == 1 || rc == 2;
        // Remove CH for SSJ3 and Oozaru
        if (form.hairType("ssj3") || form.hairType("raditz") || form.hairType("oozaru") && isSaiyan)
            ci.cancel();

        ResourceLocation texture = new ResourceLocation((ConfigDBCClient.EnableHDTextures ? NPCDBC.ID + ":textures/hd/base/" : "jinryuumodscore:gui/") + "normall.png");
        TextureManager textures = Minecraft.getMinecraft().renderEngine;
        textures.bindTexture(texture);

        if (rc == 5 && !form.looks().hair().majinEffect()) {
            if (form.looks().colors().bodyCM() != -1)
                RenderPlayerJBRA.glColor3f(form.looks().colors().bodyCM());
            return;
        }

        if (form.hairType("base")) {
            st.set(0);
            race.set(1);
            textures.bindTexture(texture);
        } else if (form.hairType("ssj")) {
            st.set(4);
            race.set(1);
            textures.bindTexture(texture);
        } else if (form.hairType("ssj2")) {
            st.set(5);
            race.set(1);
            textures.bindTexture(texture);
        } else if (form.hairType("ssj4")) {
            textures.bindTexture(texture);
        } else if (form.hairType("oozaru")) {
            st.set(0);
            race.set(1);
        }

        if (look.race() == DBCRace.NAMEKIAN || form.looks().colors().hair() == -1)
            RenderPlayerJBRA.glColor3f(RenderedPlayer.hairColor());
        else
            RenderPlayerJBRA.glColor3f(form.looks().colors().hair());

        String code = form.looks().hair().code();
        if (form.looks().hair().type().equalsIgnoreCase("bald"))
            hair.set("");
        else if (code.length() > 5)
            hair.set(code);
        else if (code.length() < 5 && form.hairType("ssj4"))
            hair.set(DBCHairCodes.SSJ4);
    }

    @Inject(method = "renderHairs(FLjava/lang/String;Ljava/lang/String;)Ljava/lang/String;", at = @At("HEAD"), cancellable = true)
    private void npcdbc$formHair(float scale, String part, String anim, CallbackInfoReturnable<String> ci, @Local(ordinal = 0) LocalRef<String> hairRef) {
        DrawnForm form = RenderedPlayer.form();
        if (form == null)
            return;
        ClientDBCLook look = ClientDBCLook.of(RenderedPlayer.get());
        if (look == null)
            return;
        String hair = hairRef.get();
        int race = look.race();
        boolean isSaiyan = race == 1 || race == 2;

        if (npcdbc$hidesFacePart(form, hair, JRMCoreH.dnsEyes(look.dns()))) {
            ci.setReturnValue("");
            return;
        }
        // Oozaru forms draw their own eyes
        if (isSaiyan && form.hairType("oozaru") && !ClientConstants.renderingOozaru
            && (hair.contains("FACENOSE") || hair.contains("FACEMOUTH") || hair.contains("EYEBROW")
            || hair.contains("EYEBASE") || hair.contains("EYELEFT") || hair.contains("EYERIGHT"))) {
            ci.setReturnValue("");
            return;
        }

        boolean monkey = form.furred();
        boolean hd = ConfigDBCClient.EnableHDTextures;

        if (hair.contains("EYELEFT") || hair.contains("EYERIGHT")) {
            if (form.looks().face().berserk() && !ClientConstants.renderingMajinSE)
                ci.cancel();
            int eyeColor = form.looks().colors().eye();
            boolean ssj4Face = form.hairType("ssj4") && isSaiyan && hd && form.looks().face().eyebrows();
            if (!ssj4Face && eyeColor != -1)
                RenderPlayerJBRA.glColor3f(eyeColor);
        }

        if (race == 5 && !form.looks().hair().majinEffect())
            return;

        boolean ssj3 = form.hairType("ssj3");
        if ((ssj3 || form.hairType("raditz")) && npcdbc$isHairPreset(hair) && !hair.startsWith("D"))
            hairRef.set(ssj3 ? "D01" : "D");

        // SSJ3 has no eyebrows
        if (hair.contains("EYEBROW") && race != 3 && (ssj3 || !form.looks().face().eyebrows())) {
            int gender = JRMCoreH.dnsGender(look.dns());
            int eyes = JRMCoreH.dnsEyes(look.dns());
            Minecraft.getMinecraft().renderEngine.bindTexture(new ResourceLocation("jinryuumodscore", "cc/ssj3eyebrow/" + (gender == 1 ? "f" : "") + "humw" + eyes + ".png"));
        }

        if (npcdbc$isHairPreset(hair) || hair.contains("EYEBROW")) {
            if (race != DBCRace.NAMEKIAN) {
                if (form.looks().colors().hair() == -1)
                    ColorMode.glColorInt(RenderedPlayer.hairColor(), 1f);
                else
                    RenderPlayerJBRA.glColor3f(form.looks().colors().hair());
            }
        }

        if (npcdbc$isHairPreset(hair)) {
            String old = hairRef.get();
            if (form.hairType("base"))
                hairRef.set(old.replace(old.charAt(0), 'A'));
            else if (form.hairType("ssj"))
                hairRef.set(old.replace(old.charAt(0), 'B'));
            else if (form.hairType("ssj2"))
                hairRef.set(old.replace(old.charAt(0), 'C'));
        }

        if (hair.contains("SJT")) {
            int color = monkey ? form.furColor(look.dns(), JRMCoreH.dnsSkinT(look.dns())) : form.looks().colors().hair();
            if (color != -1) {
                Minecraft.getMinecraft().renderEngine.bindTexture(new ResourceLocation("jinryuudragonbc:gui/allw.png"));
                RenderPlayerJBRA.glColor3f(color);
            }
            if (monkey)
                Minecraft.getMinecraft().renderEngine.bindTexture(new ResourceLocation((hd ? NPCDBC.ID + ":textures/hd/base/" : "jinryuudragonbc:gui/") + "allw.png"));
        }

        if (npcdbc$isHairPreset(hair) && !form.looks().hair().type().equalsIgnoreCase("bald")
            && (form.looks().hair().code().length() > 5 || form.hairType("ssj4"))) {
            RenderPlayerJBRA renderer = (RenderPlayerJBRA) RenderManager.instance.getEntityRenderObject(RenderedPlayer.get());
            renderHairsV2(0.0625F, form.looks().hair().code(), 0.0F, 0, 0, look.index(), race, renderer, (AbstractClientPlayer) RenderedPlayer.get());
            ci.cancel();
        }
    }

    @Unique
    private static boolean npcdbc$hidesFacePart(DrawnForm form, String hair, int eyeType) {
        String[] names = {"EYEBROW", "EYEBASE", "EYELEFT", "EYERIGHT", "FACENOSE", "FACEMOUTH"};
        for (int i = 0; i < names.length; i++) {
            if (names[i].equalsIgnoreCase(hair))
                return form.looks().face().disabled(eyeType).contains(kamkeel.npcdbc.core.form.FormAppearance.FACE_PARTS.get(i));
        }
        return false;
    }

    @Unique
    private static boolean npcdbc$isHairPreset(String hair) {
        return hair.startsWith("A0") || hair.startsWith("A1") || hair.startsWith("B0") || hair.startsWith("C0") || hair.contains("12") || hair.startsWith("D");
    }

    @Shadow
    public void renderHairsV2(float scale, String hair, float length, int state, int rage, int index, int race, RenderPlayerJBRA renderer, AbstractClientPlayer player) {
    }
}
