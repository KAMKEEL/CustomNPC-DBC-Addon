package kamkeel.npcdbc.mixins.late.impl.dbc;

import JinRyuu.JRMCore.JRMCoreH;
import JinRyuu.JRMCore.JRMCorePacHanS;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import kamkeel.npcdbc.hook.Hooks;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.OptionalInt;

@Mixin(value = JRMCorePacHanS.class, remap = false)
public abstract class MixinJRMCorePacHanS {

    @Inject(method = "handleStats3", at = @At(value = "INVOKE", target = "Ljava/lang/String;substring(II)Ljava/lang/String;", ordinal = 0), cancellable = true, remap = false)
    private void injectSkillUpgradeEvent(byte b, byte b2, byte b3, EntityPlayer p, CallbackInfo ci, @Local(name = "skillLvl") int skillLvl, @Local(name = "tpCost") LocalIntRef tpCost, @Local(name = "currentTP") int currentTP) {
        if (b != 3)
            return;

        pay(Hooks.PLAYER_EVENTS.get().skillUpgraded(p, b2, tpCost.get(), skillLvl), currentTP, tpCost, ci);
    }

    @Inject(method = "handleStats3", at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/NBTTagCompound;setString(Ljava/lang/String;Ljava/lang/String;)V", ordinal = 0, remap = true, shift = At.Shift.BEFORE), cancellable = true, remap = false)
    private void injectSkillLearnEvent(byte b, byte b2, byte b3, EntityPlayer p, CallbackInfo ci, @Local(name = "tpCost") LocalIntRef tpCost, @Local(name = "currentTP") int currentTP) {
        if (b != 1)
            return;

        pay(Hooks.PLAYER_EVENTS.get().skillLearned(p, b2, tpCost.get()), currentTP, tpCost, ci);
    }

    @Unique
    private static void pay(OptionalInt cost, int currentTP, LocalIntRef tpCost, CallbackInfo ci) {
        if (!cost.isPresent() || currentTP < cost.getAsInt())
            ci.cancel();
        else
            tpCost.set(cost.getAsInt());
    }

    @Redirect(method = "handleStats3", at = @At(value = "INVOKE", target = "LJinRyuu/JRMCore/JRMCoreH;canAffordSkill(II)Z"))
    private boolean addAddonMindBonus(int mindAttribute, int haveSkillLvls, @Local(ordinal = 0, argsOnly = true) EntityPlayer player) {
        return JRMCoreH.canAffordSkill(mindAttribute + Hooks.PLAYER_DATA.get().apply(player).calculateMindBonuses(), haveSkillLvls);
    }

    @Inject(method = "handleStats3", at = @At("HEAD"), cancellable = true, remap = false)
    private void injectSkillUnlearnEvent(byte b, byte b2, byte b3, EntityPlayer p, CallbackInfo ci) {
        if (b != 2)
            return;

        if (Hooks.PLAYER_EVENTS.get().unlearnCanceled(p, b2))
            ci.cancel();
    }

}
