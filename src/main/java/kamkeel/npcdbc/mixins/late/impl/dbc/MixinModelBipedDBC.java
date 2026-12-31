package kamkeel.npcdbc.mixins.late.impl.dbc;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import JinRyuu.JBRA.RenderPlayerJBRA;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.Minecraft;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.CustomNpcPlusDBC;
import kamkeel.npcdbc.config.ConfigDBCClient;
import kamkeel.npcdbc.controllers.TransformController;
import kamkeel.npcdbc.client.render.RenderEventHandler;
import JinRyuu.JBRA.ModelBipedDBC;
import JinRyuu.JRMCore.entity.ModelBipedBody;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import kamkeel.npcdbc.client.ClientConstants;
import kamkeel.npcdbc.client.render.Stencil;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.data.form.FacePartData.Part;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import net.minecraft.client.model.ModelRenderer;
import noppes.npcs.client.ClientEventHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

@Mixin(value = ModelBipedDBC.class, remap = false)
public class MixinModelBipedDBC extends ModelBipedBody {
    @Shadow
    public ModelRenderer SaiT1;
    @Shadow
    public ModelRenderer FroB;
    @Shadow
    public ModelRenderer hairc71;

    @Redirect(method = "renderHairs(FLjava/lang/String;Ljava/lang/String;)Ljava/lang/String;", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/ModelRenderer;render(F)V", ordinal = 10, remap = true))
    public void fixTailAnimNotSyncingSai(ModelRenderer instance, float i) {
    }

    @Inject(method = "renderHairs(FLjava/lang/String;Ljava/lang/String;)Ljava/lang/String;", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glPopMatrix()V", ordinal = 3))
    public void fixTailAnimNotSyncingSai2(float par1, String hair, String anim, CallbackInfoReturnable<String> ci) {
        SaiT1.render(par1);
    }

    @Redirect(method = "renderHairs(FLjava/lang/String;Ljava/lang/String;)Ljava/lang/String;", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/ModelRenderer;render(F)V", ordinal = 6, remap = true))
    public void fixTailAnimNotSyncingArco(ModelRenderer instance, float i) {

    }

    @Inject(method = "renderHairs(FLjava/lang/String;Ljava/lang/String;)Ljava/lang/String;", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glPopMatrix()V", ordinal = 2))
    public void fixTailAnimNotSyncingArco2(float par1, String hair, String anim, CallbackInfoReturnable<String> ci) {
        FroB.render(par1);
    }

    @Inject(method = "renderHairsV2(FLjava/lang/String;FIIIILJinRyuu/JBRA/RenderPlayerJBRA;Lnet/minecraft/client/entity/AbstractClientPlayer;)V", at = @At(value = "INVOKE_ASSIGN", target = "LJinRyuu/JRMCore/JRMCoreH;StusEfctsClient(II)Z", ordinal = 3, shift = At.Shift.AFTER), cancellable = true)
    private void disableHairAnimGUI(float par1, String h, float hl, int s, int rg, int pl, int rc, RenderPlayerJBRA rp, AbstractClientPlayer abstractClientPlayer, CallbackInfo ci, @Local(name = "playerName") LocalRef<String> playerName, @Local(name = "aura") LocalBooleanRef aura, @Local(name = "trbo") LocalBooleanRef trbo, @Local(name = "kken") LocalBooleanRef kken, @Local(name = "trty") LocalBooleanRef trty) {
        if (RenderEventHandler.renderingPlayerInGUI) {
            playerName.set("HUDFormWheelPlayer");
            aura.set(false);
            trbo.set(false);
            kken.set(false);
            trty.set(false);
        }
    }

    /** The texture of custom hair for every race but Saiyans, animated while ascending. A form's hair is in dbc. */
    @Inject(method = "renderHairsV2(FLjava/lang/String;FIIIILJinRyuu/JBRA/RenderPlayerJBRA;Lnet/minecraft/client/entity/AbstractClientPlayer;)V", at = @At("HEAD"))
    private void nonSaiyanHair(float par1, String h, float hl, int s, int rg, int pl, int rc, RenderPlayerJBRA rp, AbstractClientPlayer abstractClientPlayer, CallbackInfo ci, @Local(ordinal = 3) LocalIntRef race) {
        if (ClientEventHandler.renderingPlayer == null || rc == 1 || rc == 2)
            return;
        race.set(TransformController.ascending && !TransformController.transformed ? 1 : rc);
        String path = ConfigDBCClient.EnableHDTextures ? CustomNpcPlusDBC.ID + ":textures/hd/base/" : "jinryuumodscore:gui/";
        Minecraft.getMinecraft().renderEngine.bindTexture(new ResourceLocation(path + "normall.png"));
    }

    @Inject(method = "renderHairs(FLjava/lang/String;Ljava/lang/String;)Ljava/lang/String;", at = @At("TAIL"), cancellable = true)
    public void tailStencil(float par1, String hair, String anim, CallbackInfoReturnable<String> ci) {
        if (!ClientConstants.renderingOutline && Stencil.isTailOrEars(hair))
            Stencil.enableStencilWriting(ClientEventHandler.renderingPlayer.getEntityId() % 256);
    }

    @Inject(method = "renderHairs(FLjava/lang/String;Ljava/lang/String;)Ljava/lang/String;", at = @At("HEAD"), cancellable = true)
    public void formRendering(float par1, String hair, String anim, CallbackInfoReturnable<String> ci, @Local(ordinal = 0) LocalRef<String> Hair) {
        if (!ClientConstants.renderingOutline && Stencil.isTailOrEars(hair))
            Stencil.enableStencilWriting((ClientEventHandler.renderingPlayer.getEntityId() + Stencil.TAIL_STENCIL_ID) % 256);


        if (ClientEventHandler.renderingPlayer != null) {
            if (Hooks.DRAWN_FORM.get().apply(ClientEventHandler.renderingPlayer) != null) {
                hair = Hair.get();
                DBCData dbcData = DBCData.get(ClientEventHandler.renderingPlayer);

                Set<Part> disabledParts = dbcData.getDisabledFaceParts();
                if (disabledParts.contains(Part.fromPartId(hair))) {
                    ci.setReturnValue("");
                    return;
                }

            }
        }
    }

    @Unique
    public void disableFacePart(String faceType, String facePart, CallbackInfoReturnable<String> ci) {
        if (
            facePart.equals("EYES") &&
                (faceType.contains(Part.RightEye.getPartId()) ||
                    faceType.contains(Part.LeftEye.getPartId()))
        ) {
            ci.setReturnValue("");
        } else if (
            facePart.equals("FULLEYES") &&
                (faceType.contains(Part.RightEye.getPartId()) ||
                    faceType.contains(Part.LeftEye.getPartId()) ||
                    faceType.contains(Part.Eyebrows.getPartId()) ||
                    faceType.contains(Part.EyeWhite.getPartId()))
        ) {
            ci.setReturnValue("");
        } else if (faceType.contains(facePart)) {
            ci.setReturnValue("");
        }
    }

}

