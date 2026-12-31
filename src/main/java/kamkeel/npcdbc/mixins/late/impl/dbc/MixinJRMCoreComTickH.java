package kamkeel.npcdbc.mixins.late.impl.dbc;

import JinRyuu.JRMCore.JRMCoreComTickH;
import JinRyuu.JRMCore.JRMCoreH;
import JinRyuu.JRMCore.server.JGPlayerMP;
import com.llamalad7.mixinextras.sugar.Local;
import kamkeel.npcdbc.CommonProxy;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.data.form.Form;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = JRMCoreComTickH.class, remap = false)
public abstract class MixinJRMCoreComTickH {

    @Shadow
    private boolean dbc;
    @Shadow
    private boolean charge;
    @Shadow
    public static MinecraftServer server;
    @Shadow
    public static boolean start;

    @Redirect(method = "updatePlayersData", at = @At(value = "INVOKE", target = "LJinRyuu/JRMCore/JRMCoreH;rSai(I)Z"))
    public boolean fixOozaruCustomFormSize(int r) {
        boolean isSaiyan = JRMCoreH.rSai(r);

        // if isn't saiyan, skip useless routine
        if (!isSaiyan)
            return false;

        // isSaiyan is now confirmed to be true
        // If there isn't a JRMCTickPlayer stored, just return isSaiyan (true)
        if (CommonProxy.getCurrentJRMCTickPlayer() == null) {
            return true;
        }

        Form form = DBCData.getForm(CommonProxy.getCurrentJRMCTickPlayer());
        if (form == null)
            return true;

        return form.stackable.vanillaStackable;
    }

//    @Inject(method = "updatePlayersData", at = @At(value = "INVOKE", target = "LJinRyuu/JRMCore/JRMCoreHDBC;DBCsizeBasedOnRace(IIZ)F", shift = At.Shift.BEFORE))
//    public void setCurrentTickPlayerServer(MinecraftServer server, int playerID, EntityPlayerMP player, JGPlayerMP jgPlayer, NBTTagCompound nbt, CallbackInfo ci) {
//        CommonProxy.CurrentJRMCTickPlayer = player;
//    }
}
