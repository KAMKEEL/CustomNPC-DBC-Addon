package kamkeel.npcdbc.mixins.late.impl.dbc;

import JinRyuu.JRMCore.p.DBC.DBCPacketHandlerServer;
import kamkeel.npcdbc.CommonProxy;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Notes whom DBC is working for in calls that don't say, such as {@code KaiKFBal} and the ki regeneration. */
@Mixin(value = DBCPacketHandlerServer.class, remap = false)
public class MixinDBCTickPlayer {
    @Inject(method = "handleDBCenergy", at = @At("HEAD"))
    public void startEnergy(byte b, byte p, EntityPlayer player, CallbackInfo ci) {
        CommonProxy.setCurrentJRMCTickPlayer(player);
    }

    @Inject(method = "handleDBCenergy", at = @At("TAIL"))
    public void endEnergy(byte b, byte p, EntityPlayer player, CallbackInfo ci) {
        CommonProxy.setCurrentJRMCTickPlayer(null);
    }

    @Inject(method = "handleDBCascend", at = @At("HEAD"))
    public void startAscend(byte ascend, EntityPlayer player, CallbackInfo ci) {
        CommonProxy.setCurrentJRMCTickPlayer(player);
    }

    @Inject(method = "handleDBCascend", at = @At("TAIL"))
    public void endAscend(byte ascend, EntityPlayer player, CallbackInfo ci) {
        CommonProxy.setCurrentJRMCTickPlayer(null);
    }
}
