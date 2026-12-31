package kamkeel.npcdbc.mixins.late.impl.dbc.client;

import JinRyuu.DragonBC.common.DBCKiTech;
import JinRyuu.DragonBC.common.Npcs.EntityAura2;
import com.llamalad7.mixinextras.sugar.Local;
import kamkeel.npcdbc.client.render.DrawnForm;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gives DBC's own aura the color of the player's form record. */
@Mixin(value = DBCKiTech.class, remap = false)
public class MixinDBCKiTechFormAura {
    private static final String CHARGE_PART = "chargePart(Lnet/minecraft/entity/player/EntityPlayer;IIIIIZLjava/lang/String;)V";

    @Inject(method = CHARGE_PART, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;spawnEntityInWorld(Lnet/minecraft/entity/Entity;)Z", remap = true), remap = true)
    private static void npcdbc$formColor(EntityPlayer player, int r, int a, int c, int s, int k, boolean b, String status, CallbackInfo ci, @Local(name = "aura") Entity aura) {
        DrawnForm form = DrawnForm.selected(player);
        if (form != null && form.looks().colors().aura() != -1 && aura instanceof EntityAura2 dbcAura)
            dbcAura.setCol(form.looks().colors().aura());
    }
}
