package kamkeel.npcdbc.mixins.late.impl.dbc;

import JinRyuu.JRMCore.JRMCorePacHanS;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import kamkeel.npcdbc.data.ability.toggle.DBCToggle;
import kamkeel.npcdbc.hook.Hooks;
import net.minecraft.entity.player.EntityPlayer;
import noppes.npcs.controllers.data.PlayerData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.OptionalInt;

@Mixin(value = JRMCorePacHanS.class, remap = false)
public abstract class MixinJRMCorePacHanS {

    /**
     * Sync DBC menu setting changes to the ability toggle system.
     * Injects at the end of handleTri so DBC has already applied the setting.
     * Uses setToggleEntryDirect to avoid re-triggering onToggle/applyState.
     */
    @Inject(method = "handleTri", at = @At("TAIL"), remap = false)
    private void syncDBCSettingToAbilityToggle(byte b, byte b2, byte b3, EntityPlayer p, CallbackInfo ci) {
        if (b != 6 && b != 8) return;
        if (p.worldObj.isRemote) return;

        DBCToggle toggle = DBCToggle.fromSettingId(b2);
        if (toggle == null) return;

        PlayerData playerData = PlayerData.get(p);
        if (playerData == null || playerData.abilityData == null) return;

        String abilityKey = toggle.getAbilityKey();

        if (b == 6) {
            // b3 == 0 → ON, b3 == 1 → OFF
            // Use setToggleState so ToggleEvent fires for scripts.
            // Exclusivity is handled by DBCToggleAbility.onToggle().
            int state = (b3 == 0) ? 1 : 0;
            playerData.abilityData.setToggleState(abilityKey, state);
            playerData.abilityData.syncToClient();
        } else if (b == 8) {
            // Setting set to specific value (e.g., Ki Weapon mode)
            // b3 = the value; treat as state (1-indexed for ability toggles)
            playerData.abilityData.setToggleState(abilityKey, b3 + 1);
            playerData.abilityData.syncToClient();
        }
    }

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

    @Inject(method = "handleStats3", at = @At("HEAD"), cancellable = true, remap = false)
    private void injectSkillUnlearnEvent(byte b, byte b2, byte b3, EntityPlayer p, CallbackInfo ci) {
        if (b != 2)
            return;

        if (Hooks.PLAYER_EVENTS.get().unlearnCanceled(p, b2))
            ci.cancel();
    }

}
