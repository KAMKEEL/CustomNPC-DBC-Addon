package kamkeel.npcdbc.mixins.late.impl.dbc.client;

import JinRyuu.JBRA.ModelBipedDBC;
import kamkeel.npcdbc.client.ClientConstants;
import kamkeel.npcdbc.client.render.OutlinePass;
import kamkeel.npcdbc.client.render.Stencil;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Marks tail and ears apart from the body without CustomNPC+. With it, {@code MixinModelBipedDBC} does. */
@Mixin(value = ModelBipedDBC.class, remap = false)
public class MixinModelBipedDBCOutline {
    @Inject(method = "renderHairs(FLjava/lang/String;Ljava/lang/String;)Ljava/lang/String;", at = @At("HEAD"))
    private void npcdbc$markTail(float scale, String hair, String anim, CallbackInfoReturnable<String> ci) {
        npcdbc$mark(hair, Stencil.TAIL_STENCIL_ID);
    }

    @Inject(method = "renderHairs(FLjava/lang/String;Ljava/lang/String;)Ljava/lang/String;", at = @At("TAIL"))
    private void npcdbc$markBodyAgain(float scale, String hair, String anim, CallbackInfoReturnable<String> ci) {
        npcdbc$mark(hair, 0);
    }

    @Unique
    private static void npcdbc$mark(String hair, int offset) {
        EntityPlayer player = OutlinePass.player();
        if (player != null && !ClientConstants.renderingOutline && Stencil.isTailOrEars(hair))
            Stencil.enableStencilWriting((player.getEntityId() + offset) % 256);
    }
}
