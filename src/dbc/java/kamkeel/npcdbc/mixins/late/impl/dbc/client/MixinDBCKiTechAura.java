package kamkeel.npcdbc.mixins.late.impl.dbc.client;

import JinRyuu.DragonBC.common.DBCKiTech;
import kamkeel.npcdbc.ContentSystem;
import kamkeel.npcdbc.client.render.PlayerAuras;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Without CustomNPC+ only: aura records take the place of DBC's aura. */
@Mixin(value = DBCKiTech.class, remap = false)
public class MixinDBCKiTechAura {
    private static final String CHARGE_PART = "chargePart(Lnet/minecraft/entity/player/EntityPlayer;IIIIIZLjava/lang/String;)V";
    private static final String SPAWN = "Lnet/minecraft/world/World;spawnEntityInWorld(Lnet/minecraft/entity/Entity;)Z";

    @Redirect(method = CHARGE_PART, at = @At(value = "INVOKE", target = SPAWN, ordinal = 0, remap = true), remap = true)
    private static boolean npcdbc$aura(World world, Entity aura, EntityPlayer player, int r, int a, int c, int s, int k, boolean b, String status) {
        if (ContentSystem.usesRecords() && PlayerAuras.replace(world, aura, player, a, c, k, status, false))
            return true;
        return world.spawnEntityInWorld(aura);
    }

    @Redirect(method = CHARGE_PART, at = @At(value = "INVOKE", target = SPAWN, ordinal = 1, remap = true), remap = true)
    private static boolean npcdbc$auraLayer(World world, Entity aura, EntityPlayer player, int r, int a, int c, int s, int k, boolean b, String status) {
        if (ContentSystem.usesRecords() && PlayerAuras.replace(world, aura, player, a, c, k, status, true))
            return true;
        return world.spawnEntityInWorld(aura);
    }
}
