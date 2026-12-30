package kamkeel.npcdbc.mixins.late.impl.dbc.client;

import JinRyuu.DragonBC.common.Npcs.EntityAura2;
import JinRyuu.DragonBC.common.Npcs.RenderAura2;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import kamkeel.npcdbc.client.render.AuraShape;
import kamkeel.npcdbc.client.render.StyledAura;
import kamkeel.npcdbc.core.aura.RecordAura;
import net.minecraft.client.renderer.Tessellator;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Without CustomNPC+ only: the size and lightning of aura records, and "no 2D aura". */
@Mixin(value = RenderAura2.class, remap = false)
public class MixinRenderAura2Style {
    private static final String BODY = "func_tad(LJinRyuu/DragonBC/common/Npcs/EntityAura2;DDDFF)V";
    private static final String TRANSLATE = "Lorg/lwjgl/opengl/GL11;glTranslatef(FFF)V";

    @Shadow
    private int lightVertN;

    @Shadow
    private void lightning(EntityAura2 e, double x, double y, double z, float par9, float var20, float var13, boolean rot) {
    }

    @Inject(method = "renderAura", at = @At("HEAD"), cancellable = true)
    private void npcdbc$noBody(EntityAura2 aura, double x, double y, double z, float par8, float par9, CallbackInfo ci) {
        StyledAura styled = (StyledAura) aura;
        if (styled.npcdbc$renderPass() != -1)
            return;
        if (styled.npcdbc$lightning() != null)
            lightning(aura, x, y, z, par9, 1.0F, aura.getAge(), aura.getRot());
        ci.cancel();
    }

    @Redirect(method = "renderAura", at = @At(value = "INVOKE", target = "LJinRyuu/DragonBC/common/Npcs/EntityAura2;getBol6()B"))
    private byte npcdbc$no2D(EntityAura2 aura) {
        return AuraShape.bol6(aura.getBol6());
    }

    @Redirect(method = BODY, at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glScalef(FFF)V", ordinal = 0))
    private void npcdbc$scale(float x, float y, float z, @Local(ordinal = 0, argsOnly = true) EntityAura2 aura) {
        float size = ((StyledAura) aura).npcdbc$size();
        GL11.glScalef(x * size, y * size, z * size);
    }

    @Redirect(method = BODY, at = @At(value = "INVOKE", target = TRANSLATE, ordinal = 0))
    private void npcdbc$offset(float x, float y, float z, @Local(ordinal = 0) EntityAura2 aura, @Local(ordinal = 1) double entityY) {
        GL11.glTranslatef(x, AuraShape.offset(y, entityY, ((StyledAura) aura).npcdbc$size()), z);
    }

    @Redirect(method = BODY, at = @At(value = "INVOKE", target = TRANSLATE, ordinal = 1))
    private void npcdbc$rotationBefore(float x, float y, float z, @Local(ordinal = 0) EntityAura2 aura) {
        GL11.glTranslatef(x, AuraShape.rotationBefore(y, ((StyledAura) aura).npcdbc$size()), z);
    }

    @Redirect(method = BODY, at = @At(value = "INVOKE", target = TRANSLATE, ordinal = 2))
    private void npcdbc$rotationAfter(float x, float y, float z, @Local(ordinal = 0) EntityAura2 aura) {
        GL11.glTranslatef(x, AuraShape.rotationAfter(y, ((StyledAura) aura).npcdbc$size()), z);
    }

    @Redirect(method = "lightning", at = @At(value = "INVOKE", target = "LJinRyuu/DragonBC/common/Npcs/EntityAura2;getState()F"))
    private float npcdbc$hasLightning(EntityAura2 aura) {
        return ((StyledAura) aura).npcdbc$lightning() != null ? 5 : aura.getState();
    }

    @Redirect(method = "lightning", at = @At(value = "INVOKE", target = "LJinRyuu/DragonBC/common/Npcs/EntityAura2;getLightLivingTime()I"))
    private int npcdbc$lightningSpeed(EntityAura2 aura) {
        RecordAura.Lightning lightning = ((StyledAura) aura).npcdbc$lightning();
        return lightning != null && lightning.speed() != -1 ? lightning.speed() : aura.getLightLivingTime();
    }

    @Inject(method = "lightning", at = @At(value = "FIELD", target = "LJinRyuu/DragonBC/common/Npcs/RenderAura2;lightVertN:I", ordinal = 0, shift = At.Shift.AFTER))
    private void npcdbc$lightningIntensity(EntityAura2 aura, double x, double y, double z, float par9, float var20, float var13, boolean rot, CallbackInfo ci, @Local(name = "nu2") LocalIntRef count) {
        RecordAura.Lightning lightning = ((StyledAura) aura).npcdbc$lightning();
        if (lightning != null && lightning.intensity() > -1) {
            lightVertN = lightning.intensity();
            count.set(lightning.intensity());
        }
    }

    @Inject(method = "lightning", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/Tessellator;setColorRGBA_F(FFFF)V", ordinal = -1, shift = At.Shift.AFTER, remap = true))
    private void npcdbc$lightningColor(EntityAura2 aura, double x, double y, double z, float par9, float var20, float var13, boolean rot, CallbackInfo ci, @Local(name = "tessellator2") LocalRef<Tessellator> tessellator) {
        RecordAura.Lightning lightning = ((StyledAura) aura).npcdbc$lightning();
        if (lightning != null)
            AuraShape.lightningColor(tessellator.get(), lightning.color(), lightning.alpha());
    }
}
