package kamkeel.npcdbc.mixins.late.impl.dbc;

import JinRyuu.JRMCore.JRMCoreH;
import JinRyuu.JRMCore.server.config.dbc.JGConfigUltraInstinct;
import com.llamalad7.mixinextras.sugar.Local;
import cpw.mods.fml.common.network.ByteBufUtils;
import io.netty.buffer.ByteBuf;
import kamkeel.npcdbc.hook.Hooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link MixinJRMCorePacHanC} reads what this adds to DBC's config packet. */
@Mixin(value = JRMCoreH.class, remap = false)
public class MixinJRMCoreHConfigToClient {

    @Inject(method = "configToClient(Lio/netty/buffer/ByteBuf;)V", at = @At(value = "FIELD", target = "LJinRyuu/JRMCore/server/config/dbc/JGConfigUltraInstinct;cCONFIG_UI_HEAT_DURATION:[I", shift = At.Shift.BEFORE))
    private static void configPacket(ByteBuf b, CallbackInfo ci, @Local(name = "i") int i) {
        ByteBufUtils.writeUTF8String(b, Hooks.ULTRA_INSTINCT_NAMES.get().own()[i]);
        b.writeBoolean(JGConfigUltraInstinct.cCONFIG_UI_SKIP[i]);
    }
}
