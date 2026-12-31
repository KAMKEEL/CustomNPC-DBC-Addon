package kamkeel.npcdbc.mixins.late.impl.dbc.client;

import JinRyuu.JRMCore.JRMCoreCliTicH;
import JinRyuu.JRMCore.JRMCoreClient;
import kamkeel.npcdbc.network.packets.player.FormHeatPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws DBC's heat bar while a record form has left heat. */
@Mixin(value = JRMCoreCliTicH.class, remap = false)
public class MixinFormHeatBar {
    @Inject(method = "onRenderTick()V", at = @At(value = "FIELD", target = "LJinRyuu/JRMCore/JRMCoreH;cura:I", ordinal = 0, shift = At.Shift.BEFORE))
    private void renderRecordFormHeat(CallbackInfo ci) {
        if (FormHeatPacket.shown() > 0)
            JRMCoreClient.bars.rendera();
    }
}
