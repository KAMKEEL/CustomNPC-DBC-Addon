package kamkeel.npcdbc.mixins.late.impl.dbc;

import JinRyuu.JRMCore.JRMCoreCliTicH;
import JinRyuu.JRMCore.JRMCoreClient;
import JinRyuu.JRMCore.JRMCoreH;
import kamkeel.npcdbc.ContentSystem;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.data.npc.DBCStats;
import kamkeel.npcdbc.mixins.late.INPCStats;
import net.minecraft.entity.EntityLivingBase;
import noppes.npcs.entity.EntityNPCInterface;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = JRMCoreCliTicH.class, remap = false)
public class MixinJRMCoreCliTickH {

    @Shadow
    public static EntityLivingBase lockOn;

    @Inject(method = "onRenderTick()V", at = @At(value = "FIELD", target = "LJinRyuu/JRMCore/JRMCoreH;cura:I", ordinal = 0, shift = At.Shift.BEFORE))
    private void renderCustomHeat(CallbackInfo ci) {
        // The saved heat is the old system's
        if (ContentSystem.usesRecords())
            return;
        DBCData dbcData = DBCData.getClient();
        if (dbcData == null)
            return;
        if (dbcData.addonCurrentHeat > 0) //renders heat bar
            JRMCoreClient.bars.rendera();

    }

    @Inject(method = "onRenderTick()V", at = @At("HEAD"))
    private void updateLockOn(CallbackInfo ci) {
        if (lockOn instanceof EntityNPCInterface) {
            DBCStats stats = ((INPCStats) ((EntityNPCInterface) lockOn).stats).getDBCStats();
            if (!stats.canBeLockedOn())
                lockOn = null;
        }
    }

}
