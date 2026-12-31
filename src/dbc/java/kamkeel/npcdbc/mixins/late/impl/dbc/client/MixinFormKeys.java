package kamkeel.npcdbc.mixins.late.impl.dbc.client;

import JinRyuu.DragonBC.common.DBCKiTech;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import kamkeel.npcdbc.client.FormKeys;
import net.minecraft.client.settings.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** DBC's transform keys while record forms are the content. */
@Mixin(value = DBCKiTech.class, remap = false)
public class MixinFormKeys {
    @Inject(method = "Ascend", at = @At("HEAD"), cancellable = true)
    private static void keepForRecordForms(KeyBinding key, CallbackInfo ci) {
        if (key.getIsKeyPressed() && FormKeys.keepsDbcFromAscending())
            ci.cancel();
    }

    /** Looking straight up, DBC takes the key for turning into an Oozaru; 1.2.1 forms that don't stack rule it out. */
    @ModifyExpressionValue(method = "Ascend", at = @At(value = "FIELD", target = "Lnet/minecraft/client/entity/EntityClientPlayerMP;rotationPitch:F", remap = true, ordinal = 0))
    private static float noOozaruInRecordForm(float pitch) {
        return FormKeys.rulesOutOozaru() ? 0 : pitch;
    }

    @Inject(method = "Descend", at = @At(value = "FIELD", target = "LJinRyuu/JRMCore/JRMCoreH;kiInSuper:I", shift = At.Shift.AFTER), cancellable = true)
    private static void leaveRecordForm(KeyBinding key, CallbackInfo ci) {
        if (FormKeys.descend())
            ci.cancel();
    }

    @Inject(method = "triForce", at = @At("HEAD"), cancellable = true)
    private static void noRageWhileCharging(int i, int j, int k, CallbackInfo ci) {
        if (i == 1 && j == 1 && k == 100 && FormKeys.charging())
            ci.cancel();
    }
}
