package kamkeel.npcdbc.mixins.late.impl.dbc.client;

import JinRyuu.JBRA.RenderPlayerJBRA;
import kamkeel.npcdbc.ContentSystem;
import kamkeel.npcdbc.client.render.PlayerOverlays;
import net.minecraft.client.entity.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws overlay records without CustomNPC+. With it, {@code MixinRenderPlayerJBRA} draws every overlay. */
@Mixin(value = RenderPlayerJBRA.class, remap = false)
public class MixinRenderPlayerJBRAOverlay {
    @Shadow
    private JinRyuu.JBRA.ModelBipedDBC modelMain;

    @Inject(method = "renderEquippedItemsJBRA", at = @At(value = "FIELD", target = "LJinRyuu/JRMCore/client/config/jrmc/JGConfigClientSettings;CLIENT_DA19:Z", shift = At.Shift.BEFORE))
    private void npcdbc$overlays(AbstractClientPlayer player, float partialTicks, CallbackInfo ci) {
        if (ContentSystem.usesRecords())
            PlayerOverlays.draw(modelMain, player);
    }
}
