package kamkeel.npcdbc.mixins.late.impl.dbc.client;

import JinRyuu.JBRA.ModelBipedDBC;
import JinRyuu.JBRA.RenderPlayerJBRA;
import JinRyuu.JRMCore.JRMCoreH;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import kamkeel.npcdbc.NPCDBC;
import kamkeel.npcdbc.client.ClientConstants;
import kamkeel.npcdbc.client.render.ClientDBCLook;
import kamkeel.npcdbc.client.render.DrawnForm;
import kamkeel.npcdbc.client.render.RenderedPlayer;
import kamkeel.npcdbc.config.ConfigDBCClient;
import kamkeel.npcdbc.constants.DBCRace;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The body, arms and fur of a custom form. After the mixins of the same methods in main, hence the priority. */
@Mixin(value = RenderPlayerJBRA.class, remap = false, priority = 1001)
public abstract class MixinRenderPlayerJBRAForm extends RenderPlayer {
    @Shadow
    public ModelBipedDBC modelMain;

    @Inject(method = "renderEquippedItemsJBRA", at = @At("HEAD"))
    private void npcdbc$rememberPlayer(AbstractClientPlayer player, float partialTicks, CallbackInfo ci) {
        RenderedPlayer.set(player);
    }

    @Inject(method = "renderEquippedItemsJBRA", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glPushMatrix()V", ordinal = 0, shift = At.Shift.AFTER))
    private void npcdbc$formBody(AbstractClientPlayer player, float partialTicks, CallbackInfo ci, @Local(name = "race") LocalIntRef race, @Local(name = "st") LocalIntRef st, @Local(name = "bodycm") LocalIntRef bodyCM, @Local(name = "bodyc1") LocalIntRef bodyC1, @Local(name = "bodyc2") LocalIntRef bodyC2, @Local(name = "bodyc3") LocalIntRef bodyC3, @Local(name = "msk") LocalBooleanRef mask) {
        DrawnForm form = RenderedPlayer.form();
        ClientDBCLook look = ClientDBCLook.of(player);
        if (form == null || look == null)
            return;
        npcdbc$bodyColors(form, bodyCM, bodyC1, bodyC2, bodyC3);
        if (look.race() == DBCRace.NAMEKIAN || look.race() == DBCRace.MAJIN)
            RenderedPlayer.setHairColor(bodyCM.get());

        if (race.get() == 4) {
            int state = npcdbc$arcoState(form.looks().body().type(), 6);
            if (state >= 0)
                st.set(state);
            mask.set(form.looks().body().arcoMask());
        } else if ((form.hairType("ssj3") || form.hairType("raditz")) && (race.get() == 0 || race.get() == 5)) {
            npcdbc$longHair(form);
        }
    }

    @Inject(method = "renderEquippedItemsJBRA", at = @At(value = "FIELD", target = "LJinRyuu/JRMCore/JRMCoreConfig;HHWHO:Z", ordinal = 1, shift = At.Shift.BEFORE))
    private void npcdbc$formSaiyan(AbstractClientPlayer player, float partialTicks, CallbackInfo ci, @Local(name = "hc") LocalIntRef hairColor, @Local(name = "pl") LocalIntRef index, @Local(name = "bodycm") LocalIntRef bodyCM, @Local(name = "hairback") LocalIntRef hairback, @Local(name = "race") LocalIntRef race) {
        RenderedPlayer.setHairColor(hairColor.get());
        DrawnForm form = RenderedPlayer.form();
        ClientDBCLook look = ClientDBCLook.of(player);
        if (form == null || look == null || race.get() != 1 && race.get() != 2)
            return;
        if (form.hairType("ssj4")) {
            if (hairback.get() != 12)
                this.modelMain.renderHairsV2(0.0625F, "", 0.0F, 0, 0, index.get(), race.get(), (RenderPlayerJBRA) (Object) this, player);
        } else if (form.hairType("oozaru")) {
            npcdbc$oozaru(bodyCM.get(), form.looks().colors().eye(), form.furColor(look.dns(), JRMCoreH.dnsSkinT(look.dns())));
        } else if (form.hairType("ssj3") || form.hairType("raditz")) {
            npcdbc$longHair(form);
        }
    }

    /** NPCs are drawn with the same hair methods. */
    @Inject(method = "renderEquippedItemsJBRA", at = @At("RETURN"))
    private void npcdbc$forgetPlayer(AbstractClientPlayer player, float partialTicks, CallbackInfo ci) {
        RenderedPlayer.set(null);
    }

    @Inject(method = "renderFirstPersonArm", at = @At("RETURN"), remap = true)
    private void npcdbc$forgetArmPlayer(EntityPlayer player, CallbackInfo ci) {
        RenderedPlayer.set(null);
    }

    @Inject(method = "renderFirstPersonArm", at = @At("HEAD"), remap = true)
    private void npcdbc$rememberArmPlayer(EntityPlayer player, CallbackInfo ci) {
        RenderedPlayer.set(player);
    }

    @Inject(method = "renderFirstPersonArm", at = @At(value = "INVOKE", target = "LJinRyuu/JRMCore/JRMCoreH;DBC()Z", ordinal = 0, shift = At.Shift.AFTER), remap = true)
    private void npcdbc$formArm(EntityPlayer player, CallbackInfo ci, @Local(name = "race") LocalIntRef race, @Local(name = "State") LocalIntRef st, @Local(name = "bodycm") LocalIntRef bodyCM, @Local(name = "bodyc1") LocalIntRef bodyC1, @Local(name = "bodyc2") LocalIntRef bodyC2, @Local(name = "bodyc3") LocalIntRef bodyC3) {
        DrawnForm form = RenderedPlayer.form();
        if (form == null)
            return;
        npcdbc$bodyColors(form, bodyCM, bodyC1, bodyC2, bodyC3);
        if (race.get() == 4) {
            // The arm has no state of its own for golden
            int state = npcdbc$arcoState(form.looks().body().type(), 4);
            if (state >= 0)
                st.set(state);
        }
    }

    @Inject(method = "renderFirstPersonArm", at = @At(value = "INVOKE", target = "LJinRyuu/JRMCore/JRMCoreH;dnsGender(Ljava/lang/String;)I", ordinal = 0, shift = At.Shift.BEFORE, remap = false), remap = true)
    private void npcdbc$noOozaruArm(EntityPlayer player, CallbackInfo ci, @Local(name = "saiOozar") LocalBooleanRef oozaru, @Local(name = "race") int race) {
        DrawnForm form = RenderedPlayer.form();
        if (form != null && (race == 1 || race == 2) && !form.vanillaStackable())
            oozaru.set(false);
    }

    @Inject(method = "renderFirstPersonArm", at = @At(value = "FIELD", target = "LJinRyuu/JRMCore/client/config/jrmc/JGConfigClientSettings;CLIENT_DA19:Z", ordinal = 0, shift = At.Shift.BEFORE, remap = false), remap = true)
    private void npcdbc$furArm(EntityPlayer player, CallbackInfo ci, @Local(name = "race") LocalIntRef race, @Local(name = "id") LocalIntRef id, @Local(name = "bodycm") LocalIntRef bodyCM, @Local(name = "gen") LocalIntRef gender) {
        npcdbc$furredArm(player, race.get(), id.get(), gender.get(), bodyCM.get());
    }

    @Inject(method = "renderFirstPersonArm", at = @At(value = "INVOKE", target = "LJinRyuu/JBRA/RenderPlayerJBRA;func_aam2(Lnet/minecraft/client/model/ModelRenderer;Lnet/minecraft/client/model/ModelRenderer;IZ)V", ordinal = 11, shift = At.Shift.AFTER, remap = false), remap = true)
    private void npcdbc$furLeftArm(EntityPlayer player, CallbackInfo ci, @Local(name = "race") LocalIntRef race, @Local(name = "id") LocalIntRef id, @Local(name = "bodycm") LocalIntRef bodyCM, @Local(name = "gen") LocalIntRef gender) {
        if (id.get() != -1)
            npcdbc$furredArm(player, race.get(), id.get(), gender.get(), bodyCM.get());
    }

    @Unique
    private void npcdbc$furredArm(EntityPlayer player, int race, int id, int gender, int bodyCM) {
        DrawnForm form = RenderedPlayer.form();
        if (form == null || race != 1 && race != 2 || this.renderManager == null || this.renderManager.renderEngine == null)
            return;
        ClientDBCLook look = ClientDBCLook.of(player);
        if (look == null)
            return;
        boolean hd = ConfigDBCClient.EnableHDTextures;
        int skinType = JRMCoreH.dnsSkinT(look.dns());
        if (form.looks().body().fur() || form.hairType("ssj4")) {
            if (skinType != 0) {
                npcdbc$bind((hd ? NPCDBC.ID + ":textures/hd/base/" : "jinryuumodscore:cc/") + (gender == 1 ? "f" : "") + "hum.png", bodyCM);
                npcdbc$arm(id, player);
            }
            String fur = "ss4" + (skinType == 0 ? "a" : "b") + form.looks().body().furType() + ".png";
            npcdbc$bind(NPCDBC.ID + (hd ? ":textures/hd/" : ":textures/sd/") + "ssj4/" + fur, form.furColor(look.dns(), skinType));
            npcdbc$arm(id, player);
        } else if (form.hairType("oozaru")) {
            String folder = hd ? NPCDBC.ID + ":textures/hd/oozaru/" : "jinryuudragonbc:cc/";
            npcdbc$bind(folder + "oozaru1.png", bodyCM);
            npcdbc$arm(id, player);
            npcdbc$bind(folder + "oozaru2.png", form.furColor(look.dns(), skinType));
            npcdbc$arm(id, player);
        }
    }

    @Unique
    private void npcdbc$bind(String texture, int color) {
        this.bindTexture(new ResourceLocation(texture));
        RenderPlayerJBRA.glColor3f(color);
    }

    @Unique
    private void npcdbc$arm(int id, EntityPlayer player) {
        this.modelMain.setRotationAngles(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0625F, player);
        if (id == -1) {
            this.modelMain.RA.render(0.0625F);
        } else {
            this.func_aam(this.modelMain.RA, this.modelMain.LA, id, true);
            this.func_aam2(this.modelMain.RA, this.modelMain.LA, id, true);
        }
    }

    @Unique
    private static void npcdbc$bodyColors(DrawnForm form, LocalIntRef bodyCM, LocalIntRef bodyC1, LocalIntRef bodyC2, LocalIntRef bodyC3) {
        LocalIntRef[] parts = {bodyCM, bodyC1, bodyC2, bodyC3};
        int[] colors = {form.looks().colors().bodyCM(), form.looks().colors().bodyC1(), form.looks().colors().bodyC2(), form.looks().colors().bodyC3()};
        for (int i = 0; i < parts.length; i++) {
            if (colors[i] != -1)
                parts[i].set(colors[i]);
        }
    }

    /** -1 to leave the state alone. */
    @Unique
    private static int npcdbc$arcoState(String bodyType, int golden) {
        return switch (bodyType) {
            case "firstform" -> 0;
            case "secondform" -> 2;
            case "thirdform" -> 3;
            case "finalform" -> 4;
            case "ultimatecooler" -> 5;
            case "golden" -> golden;
            default -> -1;
        };
    }

    /** SSJ3 or Raditz hair. */
    @Unique
    private void npcdbc$longHair(DrawnForm form) {
        String folder = ConfigDBCClient.EnableHDTextures ? NPCDBC.ID + ":textures/hd/base/" : "jinryuumodscore:gui/";
        Minecraft.getMinecraft().renderEngine.bindTexture(new ResourceLocation(folder + "normall.png"));
        this.modelMain.renderHairs(0.0625F, form.hairType("raditz") ? "D" : "D01");
    }

    @Unique
    private void npcdbc$oozaru(int bodyCM, int eyeColor, int furColor) {
        boolean hd = ConfigDBCClient.EnableHDTextures;
        ClientConstants.renderingOozaru = true;
        npcdbc$bind(hd ? NPCDBC.ID + ":textures/hd/oozaru/oozaru1.png" : "jinryuudragonbc:cc/oozaru1.png", bodyCM);
        this.modelMain.renderBody(0.0625F);
        npcdbc$bind(hd ? NPCDBC.ID + ":textures/hd/oozaru/oozaru2.png" : "jinryuudragonbc:cc/oozaru2.png", furColor);
        this.modelMain.renderBody(0.0625F);
        npcdbc$bind(NPCDBC.ID + (hd ? ":textures/hd/" : ":textures/sd/") + "oozaru/oozarueyes.png", eyeColor);
        this.modelMain.renderHairs(0.0625F, "EYEBASE");
        RenderPlayerJBRA.glColor3f(bodyCM);
        this.modelMain.renderHairs(0.0625F, "OOZARU");
        ClientConstants.renderingOozaru = false;
    }

    @Shadow
    private void func_aam(ModelRenderer right, ModelRenderer left, int id, boolean first) {
    }

    @Shadow
    private void func_aam2(ModelRenderer right, ModelRenderer left, int id, boolean first) {
    }
}
