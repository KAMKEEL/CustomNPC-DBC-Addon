package kamkeel.npcdbc.mixins.late.impl.dbc.client;

import JinRyuu.DragonBC.common.DBCKiTech;
import kamkeel.npcdbc.form.PlayerForms;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import static net.minecraft.client.Minecraft.getMinecraft;

/** A record form's speed without CustomNPC+. With it, {@code MixinDBCKiTech} takes the speed from {@code DBCData}. */
@Mixin(value = DBCKiTech.class, remap = false)
public abstract class MixinFormSpeed {
    @Shadow
    public static void mv(float strafe, float forward, EntityPlayer player, float add) {
    }

    @Shadow
    public static void setThrowableHeading(Entity entity, double x, double y, double z, float speed, float spread) {
    }

    @Redirect(method = "DashKi", at = @At(value = "INVOKE", target = "LJinRyuu/DragonBC/common/DBCKiTech;mv(FFLnet/minecraft/entity/player/EntityPlayer;F)V"))
    private static void sprint(float strafe, float forward, EntityPlayer player, float add) {
        mv(strafe, forward, player, add * PlayerForms.speed(player, "Speed"));
    }

    @Redirect(method = "FloatKi", at = @At(value = "INVOKE", target = "LJinRyuu/DragonBC/common/DBCKiTech;mv(FFLnet/minecraft/entity/player/EntityPlayer;F)V"))
    private static void fly(float strafe, float forward, EntityPlayer player, float add) {
        mv(strafe, forward, player, add * PlayerForms.speed(player, "FlySpeed"));
    }

    @Redirect(method = "FloatKi", at = @At(value = "INVOKE", target = "LJinRyuu/DragonBC/common/DBCKiTech;setThrowableHeading(Lnet/minecraft/entity/Entity;DDDFF)V"))
    private static void flyFast(Entity entity, double x, double y, double z, float speed, float spread) {
        setThrowableHeading(entity, x, y, z, speed * PlayerForms.speed(getMinecraft().thePlayer, "FlySpeed"), spread);
    }
}
