package kamkeel.npcdbc.mixins.late.impl.dbc.client;

import JinRyuu.JBRA.RenderPlayerJBRA;
import kamkeel.npcdbc.client.render.OutlinePass;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws outlines without CustomNPC+. With it, {@code MixinRenderPlayerJBRA} posts events instead. */
@Mixin(value = RenderPlayerJBRA.class, remap = false)
public class MixinRenderPlayerJBRAOutline {
    @Inject(method = "renderEquippedItemsJBRA", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glPopMatrix()V", ordinal = 1, shift = At.Shift.AFTER))
    private void npcdbc$outline(AbstractClientPlayer player, float partialTicks, CallbackInfo ci) {
        OutlinePass.draw((RenderPlayerJBRA) (Object) this, player, false);
    }

    @Inject(method = "renderFirstPersonArm", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glPushMatrix()V", ordinal = 0, shift = At.Shift.BEFORE))
    private void npcdbc$beforeArm(EntityPlayer player, CallbackInfo ci) {
        OutlinePass.begin(player);
    }

    @Inject(method = "renderFirstPersonArm", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glPopMatrix()V", ordinal = 11, shift = At.Shift.AFTER))
    private void npcdbc$armOutline(EntityPlayer player, CallbackInfo ci) {
        OutlinePass.draw((RenderPlayerJBRA) (Object) this, player, true);
        OutlinePass.end();
    }
}
