package kamkeel.npcdbc.mixins.late.impl.dbc;

import JinRyuu.JRMCore.JRMCoreH;
import JinRyuu.JRMCore.JRMCoreComTickH;
import kamkeel.npcdbc.CommonProxy;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** As {@link MixinDBCTickPlayer}, for DBC's server tick. */
@Mixin(value = JRMCoreComTickH.class, remap = false)
public class MixinDBCServerTickPlayer {
    @Redirect(method = "serverTick", at = @At(value = "INVOKE", target = "LJinRyuu/JRMCore/JRMCoreH;getPlayerForUsername(Lnet/minecraft/server/MinecraftServer;Ljava/lang/String;)Lnet/minecraft/entity/player/EntityPlayerMP;"))
    public EntityPlayerMP startPlayer(MinecraftServer server, String name) {
        EntityPlayerMP player = JRMCoreH.getPlayerForUsername(server, name);
        CommonProxy.setCurrentJRMCTickPlayer(player);
        return player;
    }

    @Inject(method = "serverTick", at = @At("RETURN"))
    public void endTick(MinecraftServer server, CallbackInfo ci) {
        CommonProxy.setCurrentJRMCTickPlayer(null);
    }
}
