package kamkeel.npcdbc.mixins.late.impl.dbc.client;

import JinRyuu.JRMCore.JRMCoreClient;
import JinRyuu.JRMCore.JRMCoreGuiScreen;
import JinRyuu.JRMCore.JRMCoreH;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import kamkeel.npcdbc.client.StatusScreenText;
import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.form.PlayerForms;
import kamkeel.npcdbc.util.Utility;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.text.DecimalFormat;

/**
 * A record form on DBC's status screen: name, mastery and colors. The priority puts this before {@code main}'s mixin,
 * which draws the line itself and cancels.
 */
@Mixin(value = JRMCoreGuiScreen.class, remap = false, priority = 900)
public class MixinFormDetails {
    @Inject(method = "drawDetails", at = @At("HEAD"))
    private static void recordForm(CallbackInfo ci, @Local(argsOnly = true, ordinal = 0) LocalRef<String> line,
                                   @Local(argsOnly = true, ordinal = 1) LocalRef<String> tooltip) {
        String text = line.get();
        boolean title = text.contains(JRMCoreH.trl("jrmc", "TRState") + ":");
        boolean attribute = StatusScreenText.isAttribute(text);
        boolean constitution = text.contains("CON:");
        boolean statistic = StatusScreenText.isStatistic(text);
        if (!title && !attribute && !constitution && !statistic)
            return;
        EntityPlayer player = JRMCoreClient.mc.thePlayer;
        RecordForm active = PlayerForms.active(player);
        if (active == null)
            return;

        String name = PlayerForms.counting(player).menuName();
        String color = name.length() > 1 && name.charAt(0) == '§' ? name.substring(0, 2) : "";
        if (title) {
            line.set(JRMCoreH.trl("jrmc", "TRState") + ": " + name);
            tooltip.set(mastery(player, active, tooltip.get()));
        } else if (attribute) {
            String plain = Utility.removeBoldColorCode(color);
            text = StatusScreenText.recolor(text, plain);
            line.set(text);
            tooltip.set(StatusScreenText.attributeTooltip(text, tooltip.get(), plain, id -> attribute(player, id)));
        } else if (constitution) {
            float multi = (float) attribute(player, 0) / JRMCoreH.PlyrAttrbts[0];
            line.set(StatusScreenText.withMultiplier(text, multi, color));
        } else {
            line.set(StatusScreenText.recolor(text, color));
        }
    }

    @Unique
    private static String mastery(EntityPlayer player, RecordForm active, String tooltip) {
        DecimalFormat format = new DecimalFormat("#.##");
        float level = PlayerForms.level(player, PlayerForms.records(player), active.id());
        String text = Utility.removeBoldColorCode(active.menuName()) + " §8Mastery Lvl: §4" + format.format(level);
        if (!tooltip.contains(JRMCoreH.trl("jrmc", "Base")))
            return text + "\n§8" + tooltip;
        if (!JRMCoreH.StusEfctsMe(5))
            return text;
        double kaioken = JRMCoreH.getFormMasteryValue(player, JRMCoreH.getFormID("Kaioken", JRMCoreH.Race));
        return text + "\n" + JRMCoreH.cldgy + "§cKaioken §8Mastery Lvl: " + JRMCoreH.cldr + format.format(kaioken);
    }

    /** The attribute as DBC's screen works it out, which a client without CustomNPC+ can do too. */
    @Unique
    private static int attribute(EntityPlayer player, int attribute) {
        return JRMCoreH.getPlayerAttribute(player, JRMCoreH.PlyrAttrbts, attribute, JRMCoreH.State, JRMCoreH.State2,
            JRMCoreH.Race, JRMCoreH.PlyrSkillX, JRMCoreH.curRelease, JRMCoreH.getArcRsrv(), JRMCoreH.StusEfctsMe(14),
            JRMCoreH.StusEfctsMe(12), JRMCoreH.StusEfctsMe(5), JRMCoreH.StusEfctsMe(13), JRMCoreH.StusEfctsMe(19),
            JRMCoreH.StusEfctsMe(20), JRMCoreH.Pwrtyp, JRMCoreH.PlyrSkills,
            JRMCoreH.StusEfctsMe(10) || JRMCoreH.StusEfctsMe(11), JRMCoreH.getMajinAbsorption());
    }
}
