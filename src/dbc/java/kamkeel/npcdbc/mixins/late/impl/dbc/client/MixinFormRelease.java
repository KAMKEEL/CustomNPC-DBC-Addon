package kamkeel.npcdbc.mixins.late.impl.dbc.client;

import JinRyuu.JRMCore.JRMCoreH;
import kamkeel.npcdbc.CustomNpcPlusDBC;
import kamkeel.npcdbc.form.PlayerForms;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** DBC takes a player in a record form to be in its base form, and descending there drops release to 0. */
@Mixin(value = JRMCoreH.class, remap = false)
public class MixinFormRelease {
    @Inject(method = "Rls", at = @At("HEAD"), cancellable = true)
    private static void keepReleaseInRecordForm(byte change, CallbackInfo ci) {
        EntityPlayer player = CustomNpcPlusDBC.proxy.getClientPlayer();
        if (change == 0 && player != null && PlayerForms.active(player) != null)
            ci.cancel();
    }
}
