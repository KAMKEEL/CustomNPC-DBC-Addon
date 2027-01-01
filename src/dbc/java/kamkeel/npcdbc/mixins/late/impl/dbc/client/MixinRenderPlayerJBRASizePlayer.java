package kamkeel.npcdbc.mixins.late.impl.dbc.client;

import JinRyuu.JBRA.RenderPlayerJBRA;
import kamkeel.npcdbc.CommonProxy;
import net.minecraft.client.entity.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Notes whom the renderer asks DBC's size for, so a custom form's is used. */
@Mixin(value = RenderPlayerJBRA.class, remap = false)
public class MixinRenderPlayerJBRASizePlayer {
    @Inject(method = "preRenderCallback(Lnet/minecraft/client/entity/AbstractClientPlayer;F)V", at = @At(value = "INVOKE", target = "LJinRyuu/JRMCore/JRMCoreHDBC;DBCsizeBasedOnRace(IIZ)F", shift = At.Shift.BEFORE, remap = false), remap = true)
    public void setCurrentlyRenderedJRMCTickPlayer(AbstractClientPlayer player, float partialTicks, CallbackInfo ci) {
        CommonProxy.setCurrentJRMCTickPlayer(player);
    }
}
