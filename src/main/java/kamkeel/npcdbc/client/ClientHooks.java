package kamkeel.npcdbc.client;

import kamkeel.npcdbc.ContentSystem;
import kamkeel.npcdbc.client.render.DrawnForm;
import kamkeel.npcdbc.data.form.DrawnForms;
import kamkeel.npcdbc.constants.DBCClass;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.hook.ModelAnimator;
import kamkeel.npcdbc.hook.ServerValues;
import kamkeel.npcdbc.network.packets.player.LoginInfo;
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
        Hooks.DRAWN_FORM.set(player -> ContentSystem.usesRecords() ? DrawnForm.selected(player) : DrawnForms.of(player));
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
        Hooks.STAT_SHEET_FORMS.set(OldStatSheetForm::of);
        Hooks.SERVER_VALUES.set(new ServerValues() {
            @Override
            public void received(LoginInfo values) {
                ClientCache.hasChargingDex = values.chargeDex;
                ClientCache.chargingDexValues.put(DBCClass.MartialArtist, values.martialArtistCharge);
                ClientCache.chargingDexValues.put(DBCClass.Spiritualist, values.spiritualistCharge);
                ClientCache.chargingDexValues.put(DBCClass.Warrior, values.warriorCharge);
                ClientCache.allowTransformBypass = values.transformBypass;
                ClientCache.kiRevamp = values.kiRevamp;
                ClientCache.divineMulti = values.divineMulti;
                ClientCache.divineApplicableForms.clear();
                ClientCache.divineApplicableForms.putAll(values.divineApplicableForms);
                ClientCache.maxAbsorptionLevel = values.maxAbsorptionLevel;
                ClientCache.enhancedMovement = values.enhancedMovement;
                ClientCache.allowSpeedModifierTurboFlight = values.allowSpeedModifierTurboFlight;
                ClientCache.speedModifierTurboFlight = values.speedModifierTurboFlight;
                ClientCache.flightVerticalDamping = values.flightVerticalDamping;
                ClientCache.discordURL = values.discordURL;
            }

            @Override
            public boolean transformBypass() {
                return ClientCache.allowTransformBypass;
            }

            @Override
            public boolean hasChargingDex() {
                return ClientCache.hasChargingDex;
            }

            @Override
            public float chargingDex(int dbcClass) {
                return ClientCache.chargingDexValues.get(dbcClass);
            }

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
