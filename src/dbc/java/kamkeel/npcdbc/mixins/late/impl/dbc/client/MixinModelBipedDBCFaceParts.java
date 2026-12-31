package kamkeel.npcdbc.mixins.late.impl.dbc.client;

import JinRyuu.JBRA.ModelBipedDBC;
import kamkeel.npcdbc.ContentSystem;
import kamkeel.npcdbc.client.render.PlayerOverlays;
import kamkeel.npcdbc.core.overlay.RecordOverlay;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps DBC from drawing the face parts that the player's overlay record hides. */
@Mixin(value = ModelBipedDBC.class, remap = false)
public class MixinModelBipedDBCFaceParts {
    @Inject(method = "renderHairs(FLjava/lang/String;Ljava/lang/String;)Ljava/lang/String;", at = @At("HEAD"), cancellable = true)
    private void npcdbc$hideFacePart(float scale, String hair, String anim, CallbackInfoReturnable<String> ci) {
        if (!ContentSystem.usesRecords())
            return;
        Entity entity = ((ModelBipedDBC) (Object) this).Entity;
        if (!(entity instanceof EntityPlayer))
            return;
        for (RecordOverlay.FacePart part : RecordOverlay.FacePart.values()) {
            if (part.dbcName().equalsIgnoreCase(hair)) {
                for (RecordOverlay overlay : PlayerOverlays.shown((EntityPlayer) entity)) {
                    if (overlay.hidden().contains(part))
                        ci.setReturnValue("");
                }
                return;
            }
        }
    }
}
