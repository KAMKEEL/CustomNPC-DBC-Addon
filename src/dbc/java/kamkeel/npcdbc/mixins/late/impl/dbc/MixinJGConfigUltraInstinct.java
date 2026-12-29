package kamkeel.npcdbc.mixins.late.impl.dbc;

import JinRyuu.JRMCore.server.config.dbc.JGConfigUltraInstinct;
import kamkeel.npcdbc.hook.Hooks;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = JGConfigUltraInstinct.class, remap = false)
public class MixinJGConfigUltraInstinct {

    @Shadow
    public static byte CONFIG_UI_LEVELS;
    @Shadow
    public static boolean[] CONFIG_UI_HAIR_WHITE;


    @Inject(method = "init_form_ultra_instinct", at = @At("TAIL"))
    private static void disableRendering(Configuration config, CallbackInfo ci) {
        String[] names = new String[CONFIG_UI_LEVELS];

        for (int i = 0; i < CONFIG_UI_LEVELS; ++i) {
            int id = i + 1;
            String name = "Ultra Instinct " + (CONFIG_UI_HAIR_WHITE[i] ? "(Mastered)" : "(Sign)") + " (Level " + id + ")";
            Property property = config.get("Ultra Instinct Level " + id, "Ultra Instinct Level Name", name);
            property.comment = "(CNPC+ DBC Addon) Server Sided! Set this level's name.";

            names[i] = property.getString();
        }
        Hooks.ULTRA_INSTINCT_NAMES.get().setOwn(names);
        Hooks.ULTRA_INSTINCT_NAMES.get().setUsed(names.clone());
    }


}
