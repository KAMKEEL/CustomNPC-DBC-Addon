package kamkeel.npcdbc.mixins.late.impl.dbc;

import JinRyuu.JRMCore.JRMCoreH;
import kamkeel.npcdbc.core.form.FormUpkeep;
import kamkeel.npcdbc.hook.Hooks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What a form does to the damage its player takes. */
@Mixin(value = JRMCoreH.class, remap = false)
public class MixinFormDamage {
    @ModifyVariable(method = "jrmcDam(Lnet/minecraft/entity/Entity;ILnet/minecraft/util/DamageSource;)I", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static int negateDamage(int damage, Entity entity, int original, DamageSource source) {
        if (entity.worldObj.isRemote || !(entity instanceof EntityPlayer))
            return damage;
        float percent = Hooks.DBC_DAMAGE_NEGATION.get().apply((EntityPlayer) entity);
        return percent == 0 ? damage : (int) FormUpkeep.negated(damage, percent);
    }

    @Inject(method = "jrmcDam(Lnet/minecraft/entity/Entity;ILnet/minecraft/util/DamageSource;B)I", at = @At("HEAD"), cancellable = true)
    private static void cutTail(Entity entity, int damage, DamageSource source, byte type, CallbackInfoReturnable<Integer> cir) {
        if (entity.worldObj.isRemote || !(entity instanceof EntityPlayer) || type != 2)
            return;
        EntityPlayer player = (EntityPlayer) entity;
        Float chance = Hooks.TAIL_CUT.get().apply(player);
        if (chance == null)
            return;
        if (chance / 100 >= Math.random()) {
            entity.worldObj.playSoundAtEntity(entity, "jinryuudragonbc:DBC4.disckill", 1.0F, 1.0F);
            JRMCoreH.setByte(4, player, "jrmcTlmd");
            int state = JRMCoreH.getByte(player, "jrmcState");
            if (state == 7 || state == 8 || state == 14)
                JRMCoreH.setByte(0, player, "jrmcState");
        }
        cir.setReturnValue(JRMCoreH.jrmcDam(entity, damage, source));
    }
}
