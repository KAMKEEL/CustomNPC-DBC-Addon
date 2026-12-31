package kamkeel.npcdbc.mixins.late.impl.dbc;

import net.minecraft.world.World;
import net.minecraft.entity.Entity;
import kamkeel.npcdbc.CommonProxy;
import JinRyuu.JRMCore.server.config.dbc.JGConfigDBCGoD;
import JinRyuu.JRMCore.entity.EntityEnergyAtt;
import JinRyuu.JRMCore.p.DBC.DBCPacketHandlerServer;
import com.llamalad7.mixinextras.sugar.Local;
import kamkeel.npcdbc.config.ConfigDBCEffects;
import kamkeel.npcdbc.config.ConfigDBCGameplay;
import kamkeel.npcdbc.constants.DBCRace;
import kamkeel.npcdbc.constants.Effects;
import kamkeel.npcdbc.data.dbcdata.DBCPlayerData;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.hook.PlayerEffects;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = DBCPacketHandlerServer.class, remap = false)
public class MixinDBCPacketHandlerEvents {

    @Redirect(method = "handleDBCenergy", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;spawnEntityInWorld(Lnet/minecraft/entity/Entity;)Z", ordinal = 2, remap = true))
    public boolean addDestroyerToAttack(World world, Entity entity) {
        Float damage = Hooks.DESTROYER.get().apply(CommonProxy.getCurrentJRMCTickPlayer());
        if (damage != null && JGConfigDBCGoD.CONFIG_GOD_ENERGY_ENABLED && JGConfigDBCGoD.CONFIG_GOD_ENABLED) {
            EntityEnergyAtt attack = (EntityEnergyAtt) entity;
            attack.destroyer = true;
            attack.DAMAGE_REDUCTION = damage;
        }
        return world.spawnEntityInWorld(entity);
    }

    @Inject(method = "handleDBCwish", at = @At(value = "INVOKE", target = "LJinRyuu/JRMCore/JRMCoreHDBC;DBCgetConfigDeadInv()Z", shift = At.Shift.BEFORE))
    public void injectReviveEvent(int id, String s, EntityPlayer p, CallbackInfo ci) {
        Hooks.PLAYER_EVENTS.get().revived(p);

        DBCPlayerData dbcData = Hooks.PLAYER_DATA.get().apply(p);
        PlayerEffects effects = Hooks.PLAYER_EFFECTS.get().get();

        if (effects.hasEffect(p, Effects.EXHAUSTED))
            return;

        if ((ConfigDBCGameplay.SaiyanZenkai && dbcData.Race == DBCRace.SAIYAN) || (ConfigDBCGameplay.HalfSaiyanZenkai && dbcData.Race == DBCRace.HALFSAIYAN)) {
            if (ConfigDBCEffects.EXHAUST_ZENKAI && effects.hasEffect(p, Effects.EXHAUSTED)) {
                return;
            }

            if (dbcData.Race == DBCRace.SAIYAN) {
                effects.applyEffect(p, Effects.ZENKAI, ConfigDBCEffects.ZenkaiSaiyanLength);
            } else {
                effects.applyEffect(p, Effects.ZENKAI);
            }
        }
    }

    @Redirect(method = "handleDBCdescend", at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/NBTTagCompound;setByte(Ljava/lang/String;B)V", remap = true), remap = false)
    public void DBCTransformEventDescend(NBTTagCompound instance, String key, byte value, @Local(argsOnly = true) EntityPlayer player) {
        if (key.equals("jrmcState")) {
            if (Hooks.PLAYER_EVENTS.get().formChangeCanceled(player, value))
                return;
        }

        instance.setByte(key, value);

        Hooks.RECALCULATE_ATTRIBUTES.get().accept(player);
    }
}
