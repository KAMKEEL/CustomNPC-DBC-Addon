package kamkeel.npcdbc.mixins.late.impl.dbc;

import kamkeel.npcdbc.config.ConfigDBCGeneral;
import JinRyuu.JRMCore.JRMCoreH;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import kamkeel.npcdbc.CommonProxy;
import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.form.PlayerForms;
import kamkeel.npcdbc.form.RecordFormStats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What a record form changes in DBC. Old forms are {@code MixinJRMCoreH}'s, in {@code main}. */
@Mixin(value = JRMCoreH.class, remap = false)
public class MixinFormRecords {
    @Inject(method = "getPlayerAttribute(Lnet/minecraft/entity/player/EntityPlayer;[IIIIILjava/lang/String;IIZZZZZZI[Ljava/lang/String;ZLjava/lang/String;)I", at = @At("HEAD"), cancellable = true)
    private static void recordFormAttribute(EntityPlayer player, int[] currAttributes, int attribute, int st, int st2, int race, String SklX, int currRelease, int arcRel, boolean legendOn, boolean majinOn, boolean kaiokenOn, boolean mysticOn, boolean uiOn, boolean GoDOn, int powerType, String[] Skls, boolean isFused, String majinAbs, CallbackInfoReturnable<Integer> cir) {
        Integer value = RecordFormStats.attribute(player, currAttributes, attribute, st, st2, race, SklX, currRelease, arcRel,
            legendOn, majinOn, kaiokenOn, mysticOn, uiOn, GoDOn, powerType, Skls, isFused, majinAbs);
        if (value != null)
            cir.setReturnValue(value);
    }

    @Inject(method = "stat(Lnet/minecraft/entity/Entity;IIIIIIF)I", at = @At(value = "FIELD", target = "LJinRyuu/JRMCore/JRMCoreConfig;JRMCABonusOn:Z", shift = At.Shift.BEFORE))
    private static void recordFormStatistic(Entity player, int attributeID, int powerType, int stat, int attribute, int race, int classID, float skillBonus, CallbackInfoReturnable<Integer> cir, @Local(name = "value") LocalIntRef value, @Local(name = "bs") double bs) {
        if (player instanceof EntityPlayer && powerType == 1)
            value.set(RecordFormStats.statistic((EntityPlayer) player, value.get(), bs, powerType, race, classID, stat, skillBonus));
    }

    @Inject(method = "KaiKFBal", at = @At("HEAD"), cancellable = true)
    private static void recordFormKaiokenBalance(int rc, int st, int st2, int skl, int strn, CallbackInfoReturnable<Float> cir) {
        EntityPlayer player = CommonProxy.getCurrentJRMCTickPlayer();
        if (player == null)
            return;
        RecordForm form = PlayerForms.counting(player);
        if (form != null && !form.kaioken().multipliesFormDrain())
            cir.setReturnValue(RecordFormStats.kaiokenBalance(form, st2, strn > 1));
    }

    @Inject(method = {"getKiRegenHuman", "getKiRegenSaiyan", "getKiRegenHalfSaiyan", "getKiRegenNamekian",
        "getKiRegenArcosian", "getKiRegenMajin"}, at = @At("HEAD"), cancellable = true)
    private static void recordFormDbcDrain(int[] curAtr, double r, int st, String SklX, int cr, int resrv, boolean ultraInstinct, boolean godOfDestruction, CallbackInfoReturnable<Double> cir) {
        EntityPlayer player = CommonProxy.getCurrentJRMCTickPlayer();
        RecordForm form = player == null ? null : PlayerForms.active(player);
        // A form that replaces DBC's doesn't pay for DBC's
        if (form != null && !form.stacking().vanilla())
            cir.setReturnValue(0.0);
    }

    @Inject(method = "resetChar(Lnet/minecraft/entity/player/EntityPlayer;ZZZF)V", at = @At("TAIL"))
    private static void recordFormReset(EntityPlayer player, boolean keepSkills, boolean keepTechs, boolean keepMasteries, float perc, CallbackInfo ci) {
        PlayerForms.reset(player, !keepSkills && ConfigDBCGeneral.FORMS_CLEAR_ON_RESET,
            !keepMasteries && ConfigDBCGeneral.FORM_MASTERIES_CLEAR_ON_RESET);
    }

    @Inject(method = "addToFormMasteriesValue(Lnet/minecraft/entity/player/EntityPlayer;DDIIIZZZZI)V", at = @At("HEAD"))
    private static void recordFormMastery(EntityPlayer player, double value, double valueKK, int race, int state, int state2, boolean isKaiokenOn, boolean isMysticOn, boolean isUltraInstinctOn, boolean isGoDOn, int gainMultiID, CallbackInfo ci) {
        PlayerForms.gain(player, gainMultiID);
    }
}
