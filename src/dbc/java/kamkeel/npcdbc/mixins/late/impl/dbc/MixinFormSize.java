package kamkeel.npcdbc.mixins.late.impl.dbc;

import JinRyuu.JRMCore.JRMCoreHDBC;
import com.llamalad7.mixinextras.sugar.Local;
import kamkeel.npcdbc.CommonProxy;
import kamkeel.npcdbc.CustomNpcPlusDBC;
import kamkeel.npcdbc.core.form.FormSizing;
import kamkeel.npcdbc.hook.Hooks;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The size of a player in a custom form. DBC sets the hitbox and eye height from these on both sides and draws the
 * player with them. Whom they are for is noted by the mixins of its ticks and of the renderer.
 */
@Mixin(value = JRMCoreHDBC.class, remap = false)
public class MixinFormSize {
    @Inject(method = "DBCsizeBasedOnRace(IIZ)F", at = @At("TAIL"), cancellable = true)
    private static void formWidth(int race, int state, boolean divine, CallbackInfoReturnable<Float> cir, @Local(name = "f2") float size) {
        FormSizing form = npcdbc$sizing();
        if (form != null)
            cir.setReturnValue(form.width(size));
        npcdbc$fitGui(form, cir);
    }

    @Inject(method = "DBCsizeBasedOnRace2(IIZ)F", at = @At("TAIL"), cancellable = true)
    private static void formHeight(int race, int state, boolean divine, CallbackInfoReturnable<Float> cir, @Local(name = "f3") float size) {
        FormSizing form = npcdbc$sizing();
        if (form != null)
            cir.setReturnValue(form.height(size));
        npcdbc$fitGui(form, cir);
    }

    @Unique
    private static FormSizing npcdbc$sizing() {
        EntityPlayer player = CommonProxy.getCurrentJRMCTickPlayer();
        return player == null ? null : Hooks.FORM_SIZING.get().apply(player);
    }

    /** As in 1.2.1: a screen shows no player larger than this. Without CustomNPC+ DBC's own sizes stay. */
    @Unique
    private static void npcdbc$fitGui(FormSizing form, CallbackInfoReturnable<Float> cir) {
        if (CommonProxy.getCurrentJRMCTickPlayer() != null && (form != null || CustomNpcPlusDBC.hasCustomNpcs())
            && CustomNpcPlusDBC.proxy.isRenderingGUI() && cir.getReturnValueF() > 1.35f)
            cir.setReturnValue(1.35f);
    }
}
