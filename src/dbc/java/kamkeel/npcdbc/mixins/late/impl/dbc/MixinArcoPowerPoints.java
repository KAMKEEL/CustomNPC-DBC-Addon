package kamkeel.npcdbc.mixins.late.impl.dbc;

import JinRyuu.JRMCore.JRMCoreComTickH;
import JinRyuu.JRMCore.JRMCoreConfig;
import JinRyuu.JRMCore.JRMCoreH;
import com.llamalad7.mixinextras.sugar.Local;
import kamkeel.npcdbc.core.form.FormUpkeep;
import kamkeel.npcdbc.data.dbcdata.DBCPlayerData;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.hook.PowerPointForm;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.lib.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Arcosian power points in a form that has its own cost or growth of them, or doesn't stack with DBC's. */
@Mixin(value = JRMCoreComTickH.class, remap = false)
public abstract class MixinArcoPowerPoints {

    @Shadow
    public static boolean start;

    @Unique
    private static int[] npcdbc$noGrowth;
    @Unique
    private static int[] npcdbc$noCost;

    @Inject(method = "serverStart", at = @At("HEAD"))
    private void npcdbc$emptyArrays(MinecraftServer server, CallbackInfo ci) {
        if (start) {
            npcdbc$noGrowth = new int[JRMCoreConfig.ArcosianPPGrowth.length];
            npcdbc$noCost = new int[JRMCoreConfig.ArcosianPPCost.length];
        }
    }

    @Redirect(method = "serverTick", at = @At(value = "FIELD", target = "LJinRyuu/JRMCore/JRMCoreConfig;ArcosianPPGrowth:[I", ordinal = 0, opcode = Opcodes.GETSTATIC))
    private int[] npcdbc$stopDbcGrowth(@Local(name = "player") EntityPlayerMP player) {
        PowerPointForm form = Hooks.POWER_POINTS.get().apply(player);
        return form != null && FormUpkeep.replacesPowerPoints(form.enabled(), form.growth(), form.vanillaStackable())
            ? npcdbc$noGrowth : JRMCoreConfig.ArcosianPPGrowth;
    }

    @Redirect(method = "serverTick", at = @At(value = "FIELD", target = "LJinRyuu/JRMCore/JRMCoreConfig;ArcosianPPCost:[I", ordinal = 0, opcode = Opcodes.GETSTATIC))
    private int[] npcdbc$stopDbcCost(@Local(name = "player") EntityPlayerMP player) {
        PowerPointForm form = Hooks.POWER_POINTS.get().apply(player);
        return form != null && FormUpkeep.replacesPowerPoints(form.enabled(), form.cost(), form.vanillaStackable())
            ? npcdbc$noCost : JRMCoreConfig.ArcosianPPCost;
    }

    @Inject(method = "serverTick", at = @At(value = "INVOKE", target = "LJinRyuu/JRMCore/JRMCoreH;getArcosianFormID(IZZZ)I", shift = At.Shift.AFTER))
    private void npcdbc$formPowerPoints(MinecraftServer server, CallbackInfo ci, @Local(name = "player") EntityPlayerMP player) {
        PowerPointForm form = Hooks.POWER_POINTS.get().apply(player);
        if (form == null || !form.enabled())
            return;

        DBCPlayerData data = Hooks.PLAYER_DATA.get().apply(player);
        int skill = Math.max(0, JRMCoreH.SklLvlX(1, data.RacialSkills) - 1);
        int max = JRMCoreConfig.ArcosianPPMax[skill];
        int points;
        if (form.cost() > 0 && data.Release >= 100)
            points = FormUpkeep.powerPointsSpent(data.ArcReserve, form.cost(), form.costMulti(), max);
        else if (form.growth() > 0 && data.Release < 50)
            points = Math.min(data.ArcReserve + (int) (form.growth() * JRMCoreConfig.appm), max);
        else
            return;
        data.ArcReserve = points;
        JRMCoreH.setInt(points, player, "jrmcArcRsrv");
    }
}
