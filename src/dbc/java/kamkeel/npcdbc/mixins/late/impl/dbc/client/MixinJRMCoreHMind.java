package kamkeel.npcdbc.mixins.late.impl.dbc.client;

import JinRyuu.JRMCore.JRMCoreH;
import kamkeel.npcdbc.CustomNpcPlusDBC;
import kamkeel.npcdbc.hook.Hooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = JRMCoreH.class, remap = false)
public class MixinJRMCoreHMind {

    @Inject(method = "skillSlot_MindUsed", at = @At("RETURN"), cancellable = true)
    private static void applyMindFromBonuses(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(cir.getReturnValue() - Hooks.PLAYER_DATA.get().apply(CustomNpcPlusDBC.proxy.getClientPlayer()).calculateMindBonuses());
    }
}
