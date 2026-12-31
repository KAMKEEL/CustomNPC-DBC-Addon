package kamkeel.npcdbc.mixins.late.impl.dbc.client;

import JinRyuu.JRMCore.JRMCoreH;
import kamkeel.npcdbc.network.packets.player.FormHeatPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The heat of record forms on DBC's heat bar. */
@Mixin(value = JRMCoreH.class, remap = false)
public class MixinFormHeat {
    @Inject(method = "getHeatPercentageClient", at = @At("HEAD"), cancellable = true)
    private static void recordFormHeat(CallbackInfoReturnable<Float> cir) {
        if (FormHeatPacket.shown() != FormHeatPacket.NONE)
            cir.setReturnValue(FormHeatPacket.shown());
    }
}
