package kamkeel.npcdbc.mixins.late.impl.dbc;

import JinRyuu.JRMCore.JRMCorePacHanS;
import kamkeel.npcdbc.data.ability.toggle.DBCToggle;
import net.minecraft.entity.player.EntityPlayer;
import noppes.npcs.controllers.data.PlayerData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = JRMCorePacHanS.class, remap = false)
public abstract class MixinJRMCorePacHanSToggle {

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
}
