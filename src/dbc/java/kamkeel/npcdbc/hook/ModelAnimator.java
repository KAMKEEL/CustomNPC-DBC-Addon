package kamkeel.npcdbc.hook;

import net.minecraft.client.model.ModelBase;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** CustomNPC+ animations on any living entity's model. */
public interface ModelAnimator {
    ModelAnimator NONE = new ModelAnimator() {
        @Override
        public void rememberOriginal(ModelBase model) {
        }

        @Override
        public void beforeRender(Entity entity, CallbackInfo ci) {
        }
    };

    void rememberOriginal(ModelBase model);

    void beforeRender(Entity entity, CallbackInfo ci);
}
