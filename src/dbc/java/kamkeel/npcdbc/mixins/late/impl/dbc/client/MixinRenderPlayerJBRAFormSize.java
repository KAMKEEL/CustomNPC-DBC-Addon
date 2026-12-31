package kamkeel.npcdbc.mixins.late.impl.dbc.client;

import JinRyuu.JBRA.RenderPlayerJBRA;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import kamkeel.npcdbc.client.render.DrawnForm;
import net.minecraft.client.entity.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The size a form record draws a player in. A 1.2.1 form's comes from main, which also sets the hitbox with it. */
@Mixin(value = RenderPlayerJBRA.class, remap = false)
public class MixinRenderPlayerJBRAFormSize {
    private static final String PRE_RENDER = "preRenderCallback(Lnet/minecraft/client/entity/AbstractClientPlayer;F)V";

    @ModifyExpressionValue(method = PRE_RENDER, at = @At(value = "INVOKE", target = "LJinRyuu/JRMCore/JRMCoreHDBC;DBCsizeBasedOnRace(IIZ)F", remap = false), remap = true)
    private float npcdbc$formWidth(float size, @Local(argsOnly = true) AbstractClientPlayer player) {
        DrawnForm form = DrawnForm.selected(player);
        return form == null ? size : form.size(size, form.looks().body().width());
    }

    @ModifyExpressionValue(method = PRE_RENDER, at = @At(value = "INVOKE", target = "LJinRyuu/JRMCore/JRMCoreHDBC;DBCsizeBasedOnRace2(IIZ)F", remap = false), remap = true)
    private float npcdbc$formHeight(float size, @Local(argsOnly = true) AbstractClientPlayer player) {
        DrawnForm form = DrawnForm.selected(player);
        return form == null ? size : form.size(size, form.looks().body().size());
    }
}
