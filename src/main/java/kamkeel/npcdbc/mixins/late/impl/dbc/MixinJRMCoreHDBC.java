package kamkeel.npcdbc.mixins.late.impl.dbc;

import JinRyuu.JRMCore.JRMCoreHDBC;
import com.llamalad7.mixinextras.sugar.Local;
import kamkeel.npcdbc.constants.DBCRace;
import kamkeel.npcdbc.ContentSystem;
import kamkeel.npcdbc.client.render.DrawnForm;
import kamkeel.npcdbc.core.form.FormAppearance;
import kamkeel.npcdbc.CommonProxy;
import kamkeel.npcdbc.CustomNpcPlusDBC;
import kamkeel.npcdbc.client.ClientCache;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.data.form.Form;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = JRMCoreHDBC.class, remap = false)
public class MixinJRMCoreHDBC {
    @Inject(method = "getPlayerColor", at = @At("HEAD"), cancellable = true)
    private static void onGetPlayerColor(int type, int def, int p, int r, int s, boolean divine, boolean y, boolean ui, boolean ui2, boolean gd, CallbackInfoReturnable<Integer> ci) {
        if (!ClientCache.fromRenderPlayerJBRA) {
            if (ClientCache.isChangePart && CommonProxy.CurrentAuraPlayer != null) {
                Form form = DBCData.get(CommonProxy.CurrentAuraPlayer).getForm();
                if (form != null && form.display.auraColor != -1)
                    ci.setReturnValue(form.display.auraColor);

            } else { //IForm ki bar color
                DBCData data = DBCData.getClient();
                Form form = data.getForm();
                int furColor = 0;
                if (form == null && ContentSystem.usesRecords()) {
                    int color = npcdbc$kiBarColor(DrawnForm.selected(data.player), data);
                    if (color != -1)
                        ci.setReturnValue(color);
                }
                if (form != null) {
                    if (form.display.kiBarColor != -1)
                        ci.setReturnValue(form.display.kiBarColor);
                    else if ((furColor = form.display.getFurColor(DBCData.getClient())) != -1 && (form.display.hairType.equals("ssj4") || form.display.hairType.equals("oozaru")))
                        ci.setReturnValue(furColor);
                    else if (form.display.hasHairCol(data))
                        ci.setReturnValue(form.display.getHairColor(data));
                }
            }
        }
    }

    /** A form record's, chosen as for an old form. -1 to leave DBC's. */
    @Unique
    private static int npcdbc$kiBarColor(DrawnForm form, DBCData data) {
        if (form == null)
            return -1;
        FormAppearance looks = form.looks();
        if (looks.colors().kiBar() != -1)
            return looks.colors().kiBar();
        String hair = looks.hair().type();
        if (hair.equals("ssj4") || hair.equals("oozaru"))
            return form.furColor(data.DNS, data.skinType);
        return data.Race == DBCRace.NAMEKIAN ? -1 : looks.colors().hair();
    }

    @Inject(method = "DBCsizeBasedOnRace(IIZ)F", at = @At(value = "TAIL"), cancellable = true)
    private static void setCustomFormWidth(int race, int state, boolean divine, CallbackInfoReturnable<Float> cir, @Local(name = "f2") float size) {
        if (CommonProxy.getCurrentJRMCTickPlayer() != null) {
            float sz = size;
            Form form = DBCData.get(CommonProxy.getCurrentJRMCTickPlayer()).getForm();

            if (form != null) {
                if (form.display.keepOriginalSize && form.stackable.vanillaStackable) {
                    cir.setReturnValue(sz *= form.display.formWidth);
                } else {
                    cir.setReturnValue(sz = form.display.formWidth);
                }
            }

            if (CustomNpcPlusDBC.proxy.isRenderingGUI()) {
                if (sz > 1.35f)
                    cir.setReturnValue(1.35f);
            }
        }
    }

    @Inject(method = "DBCsizeBasedOnRace2(IIZ)F", at = @At(value = "TAIL"), cancellable = true)
    private static void setCustomFormSize(int race, int state, boolean divine, CallbackInfoReturnable<Float> cir, @Local(name = "f3") float size) {
        if (CommonProxy.getCurrentJRMCTickPlayer() != null) {
            float sz = size;
            Form form = DBCData.get(CommonProxy.getCurrentJRMCTickPlayer()).getForm();

            if (form != null) {
                if (form.display.keepOriginalSize && form.stackable.vanillaStackable) {
                    cir.setReturnValue(sz *= form.display.formSize);
                } else {
                    cir.setReturnValue(sz = form.display.formSize);
                }
            }

            if (CustomNpcPlusDBC.proxy.isRenderingGUI()) {
                if (sz > 1.35f)
                    cir.setReturnValue(1.35f);
            }
        }
    }
}
