package kamkeel.npcdbc.mixins.late.impl.dbc;

import JinRyuu.JRMCore.JRMCoreH;
import JinRyuu.JRMCore.p.DBC.DBCPacketHandlerServer;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import kamkeel.npcdbc.core.form.FormUpkeep;
import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.form.PlayerForms;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What a transformation by DBC's own keys does to the record form a player is in. */
@Mixin(value = DBCPacketHandlerServer.class, remap = false)
public class MixinFormAscend {
    @Inject(method = "handleDBCascend", at = @At(value = "INVOKE", target = "LJinRyuu/JRMCore/JRMCoreH;isRaceSaiyan(I)Z", ordinal = 1))
    private void leaveRecordFormForDbcForm(byte ascend, EntityPlayer player, CallbackInfo ci,
                                           @Local(name = "isKaiokenAvailable") LocalBooleanRef kaioken,
                                           @Local(name = "isUIAvailable") LocalBooleanRef ui,
                                           @Local(name = "isGoDAvailable") LocalBooleanRef god,
                                           @Local(name = "isMysticAvailable") LocalBooleanRef mystic) {
        RecordForm form = PlayerForms.active(player);
        if (form != null && !form.stacking().vanilla() && !kaioken.get() && !ui.get() && !god.get() && !mystic.get())
            PlayerForms.drop((EntityPlayerMP) player);
    }

    @WrapOperation(method = "handleDBCascend", at = @At(value = "INVOKE", target = "LJinRyuu/JRMCore/JRMCoreH;setInt(ILnet/minecraft/entity/player/EntityPlayer;Ljava/lang/String;)V", ordinal = 5))
    private void recordFormKaiokenStrain(int strain, EntityPlayer player, String tag, Operation<Void> original,
                                         @Local(name = "strainMulti") float multi,
                                         @Local(name = "kaiokenSkillLevel") int skill) {
        RecordForm form = PlayerForms.active(player);
        if (form != null && form.stacking().kaioken())
            strain = FormUpkeep.kaiokenStrain(JRMCoreH.getInt(player, tag), skill, multi);
        original.call(strain, player, tag);
    }
}
