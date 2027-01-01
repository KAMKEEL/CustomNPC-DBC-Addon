package kamkeel.npcdbc.mixins.late.impl.dbc;

import JinRyuu.JRMCore.JRMCoreComTickH;
import JinRyuu.JRMCore.JRMCoreH;
import kamkeel.npcdbc.CommonProxy;
import kamkeel.npcdbc.core.form.FormSizing;
import kamkeel.npcdbc.hook.Hooks;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** DBC's Oozaru sizes don't apply under a form that replaces DBC's. */
@Mixin(value = JRMCoreComTickH.class, remap = false)
public abstract class MixinJRMCoreComTickH {
    @Redirect(method = "updatePlayersData", at = @At(value = "INVOKE", target = "LJinRyuu/JRMCore/JRMCoreH;rSai(I)Z"))
    public boolean fixOozaruCustomFormSize(int r) {
        if (!JRMCoreH.rSai(r))
            return false;
        EntityPlayer player = CommonProxy.getCurrentJRMCTickPlayer();
        FormSizing form = player == null ? null : Hooks.FORM_SIZING.get().apply(player);
        return form == null || form.vanillaStackable();
    }
}
