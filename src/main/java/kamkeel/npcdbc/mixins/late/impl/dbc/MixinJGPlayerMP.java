package kamkeel.npcdbc.mixins.late.impl.dbc;

import JinRyuu.JRMCore.server.JGPlayerMP;
import kamkeel.npcdbc.hook.Hooks;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = JGPlayerMP.class, remap = false)
public class MixinJGPlayerMP {

    @Shadow
    public EntityPlayer player;


    @Inject(method = "setState", at = @At("HEAD"), remap = false, cancellable = true)
    public void setState(int value, CallbackInfo ci) {
        if (Hooks.PLAYER_EVENTS.get().formChangeCanceled(player, Hooks.PLAYER_DATA.get().apply(player).State, value))
            ci.cancel();
    }

    @Inject(method = "setState", at = @At("TAIL"), remap = false)
    public void setStateTail(int value, CallbackInfo ci) {
        if (player != null && !player.worldObj.isRemote)
            Hooks.RECALCULATE_ATTRIBUTES.get().accept(player);
    }

    @Inject(method = "setState2", at = @At("HEAD"), remap = false, cancellable = true)
    public void setState2(int value, CallbackInfo ci) {
        if (Hooks.PLAYER_EVENTS.get().formChangeCanceled(player, Hooks.PLAYER_DATA.get().apply(player).State, value))
            ci.cancel();
    }

    @Inject(method = "setState2", at = @At("TAIL"), remap = false)
    public void setState2Tail(int value, CallbackInfo ci) {
        if (player != null && !player.worldObj.isRemote)
            Hooks.RECALCULATE_ATTRIBUTES.get().accept(player);
    }
}
