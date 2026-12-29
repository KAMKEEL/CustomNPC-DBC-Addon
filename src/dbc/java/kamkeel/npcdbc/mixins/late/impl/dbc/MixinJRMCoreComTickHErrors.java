package kamkeel.npcdbc.mixins.late.impl.dbc;

import JinRyuu.JRMCore.JRMCoreComTickH;
import JinRyuu.JRMCore.server.JGPlayerMP;
import com.llamalad7.mixinextras.sugar.Local;
import kamkeel.npcdbc.NPCDBC;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = JRMCoreComTickH.class, remap = false)
public abstract class MixinJRMCoreComTickHErrors {

    @Redirect(method = "serverTick", at = @At(value = "INVOKE", target = "LJinRyuu/JRMCore/JRMCoreComTickH;updatePlayersData(Lnet/minecraft/server/MinecraftServer;ILnet/minecraft/entity/player/EntityPlayerMP;LJinRyuu/JRMCore/server/JGPlayerMP;Lnet/minecraft/nbt/NBTTagCompound;)V"))
    public void tryCatchPlayerData(JRMCoreComTickH instance, MinecraftServer server, int chunkcoordinates, EntityPlayerMP A, JGPlayerMP divine, NBTTagCompound isp2,
                                   @Local(name = "playerID") int playerID, @Local(name = "player") EntityPlayerMP player, @Local(name = "jgPlayer") JGPlayerMP jgPlayer,
                                   @Local(name = "nbt") NBTTagCompound nbtTagCompound) {
        try {
            this.updatePlayersData(server, playerID, player, jgPlayer, nbtTagCompound);
        } catch (NullPointerException ok) {
            NPCDBC.LOG.error("DBC failed to update a player", ok);
        }
    }

    @Shadow
    public void updatePlayersData(MinecraftServer server, int playerID, EntityPlayerMP player, JGPlayerMP jgPlayer, NBTTagCompound nbt) {
    }
}
