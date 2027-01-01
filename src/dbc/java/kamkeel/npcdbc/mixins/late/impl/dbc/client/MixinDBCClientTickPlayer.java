package kamkeel.npcdbc.mixins.late.impl.dbc.client;

import JinRyuu.JRMCore.JRMCoreCliTicH;
import JinRyuu.JRMCore.JRMCoreH;
import com.llamalad7.mixinextras.sugar.Local;
import kamkeel.npcdbc.CommonProxy;
import kamkeel.npcdbc.core.form.FormSizing;
import kamkeel.npcdbc.hook.Hooks;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * As {@code MixinDBCServerTickPlayer}, for DBC's client tick, which sets each player's hitbox; and as on the server, its
 * Oozaru sizes don't apply under a form that replaces DBC's.
 */
@Mixin(value = JRMCoreCliTicH.class, remap = false)
public class MixinDBCClientTickPlayer {
    @Inject(method = "onTickInGame", at = @At(value = "FIELD", target = "LJinRyuu/JRMCore/JRMCoreH;data1:[Ljava/lang/String;", ordinal = 0, shift = At.Shift.BEFORE))
    public void setCurrentTickPlayerClientMain(CallbackInfo ci, @Local(name = "plyr") EntityPlayer plyr) {
        CommonProxy.setCurrentJRMCTickPlayer(plyr);
    }

    @Inject(method = "onTickInGame", at = @At(value = "INVOKE", target = "LJinRyuu/JRMCore/JRMCoreH;data(Ljava/lang/String;ILjava/lang/String;)Ljava/lang/String;", ordinal = 0, shift = At.Shift.BEFORE))
    public void setCurrentTickPlayerClientOthers(CallbackInfo ci, @Local(name = "plyr1") EntityPlayer plyr1) {
        CommonProxy.setCurrentJRMCTickPlayer(plyr1);
    }

    @Redirect(method = "onTickInGame", at = @At(value = "INVOKE", target = "LJinRyuu/JRMCore/JRMCoreH;rSai(I)Z"))
    public boolean fixOozaruCustomFormSize(int r) {
        if (!JRMCoreH.rSai(r))
            return false;
        EntityPlayer player = CommonProxy.getCurrentJRMCTickPlayer();
        FormSizing form = player == null ? null : Hooks.FORM_SIZING.get().apply(player);
        return form == null || form.vanillaStackable();
    }
}
