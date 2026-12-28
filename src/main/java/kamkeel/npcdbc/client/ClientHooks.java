package kamkeel.npcdbc.client;

import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.hook.ModelAnimator;
import kamkeel.npcdbc.hook.ServerValues;
import kamkeel.npcdbc.scripted.DBCPlayerEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.entity.Entity;
import net.minecraftforge.common.MinecraftForge;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;

final class ClientHooks {
    private ClientHooks() {
    }

    static void set() {
        Hooks.HIDES_HELD_ITEM.set(player -> MinecraftForge.EVENT_BUS.post(new DBCPlayerEvent.RenderArmEvent.Item(player, null, Minecraft.getMinecraft().timer.renderPartialTicks)));
        Hooks.MODEL_ANIMATOR.set(new ModelAnimator() {
            @Override
            public void rememberOriginal(ModelBase model) {
                CNPCAnimationHelper.setOriginalValues(model);
            }

            @Override
            public void beforeRender(Entity entity, CallbackInfo ci) {
                CNPCAnimationHelper.playerFullModel_head(entity, ci);
            }
        });
        Hooks.SERVER_VALUES.set(new ServerValues() {
            @Override
            public float divineMulti() {
                return ClientCache.divineMulti;
            }

            @Override
            public HashMap<Integer, HashMap<String, Boolean>> divineApplicableForms() {
                return ClientCache.divineApplicableForms;
            }

            @Override
            public String discordURL() {
                return ClientCache.discordURL;
            }
        });
    }
}
