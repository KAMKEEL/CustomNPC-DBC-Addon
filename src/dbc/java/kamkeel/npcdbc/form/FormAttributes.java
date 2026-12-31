package kamkeel.npcdbc.form;

import JinRyuu.JRMCore.JRMCoreConfig;
import JinRyuu.JRMCore.JRMCoreH;
import JinRyuu.JRMCore.server.config.dbc.JGConfigDBCFormMastery;
import JinRyuu.JRMCore.server.config.dbc.JGConfigRaces;
import JinRyuu.JRMCore.server.config.dbc.JGConfigUltraInstinct;
import kamkeel.npcdbc.config.ConfigDBCEffects;
import kamkeel.npcdbc.constants.DBCRace;
import kamkeel.npcdbc.core.form.FormStats;
import net.minecraft.entity.player.EntityPlayer;

/**
 * An attribute of a player in a custom form, without player bonuses. Old forms and record forms both come through
 * here, each describing itself with {@link Form}.
 */
public final class FormAttributes {
    private FormAttributes() {
    }

    /** What {@code getPlayerAttribute} was called with. */
    public record Call(EntityPlayer player, int[] attributes, int attribute, int st, int st2, int race, String skillX,
                       int release, int arcReserve, boolean legend, boolean majin, boolean kaioken, boolean mystic,
                       boolean ui, boolean god, int powerType, String[] skills, boolean fused, String majinAbsorption) {
    }

    /** What the player has on, as the caller knows it. */
    public record States(boolean kaioken, boolean ui, boolean god, boolean mystic, boolean divine, int state2) {
    }

    /** A form's numbers at the player's mastery level. {@code multis} are strength, dexterity and willpower. */
    public interface Form {
        boolean vanillaStackable();

        float powerPointMulti();

        float powerPointMultiPerPoint();

        boolean absorptionEnabled();

        float absorptionMulti();

        /** What the DBC state that is on multiplies with, 1 if none is. */
        float stateStrength(States states);

        float uiState2Factor();

        float kaiokenMulti(int level);

        float majinStrength();

        float legendaryStrength();

        float divineStrength();

        boolean useMajinConfig();

        boolean useLegendaryConfig();

        boolean useDivineConfig();

        float masteryMulti();

        float[] multis();
    }

    /**
     * @param divine whether the divine status counts for this call
     * @param maxAbsorption the most a Majin can have absorbed
     */
    public static int of(Call call, Form form, States states, boolean divine, int maxAbsorption) {
        int race = call.race();
        int result = base(call, form.vanillaStackable());

        if (race == DBCRace.ARCOSIAN && call.powerType() == 1 && call.release() >= 100 && call.arcReserve() > 0)
            result = FormStats.powerPoints(result, form.powerPointMulti(), form.powerPointMultiPerPoint(),
                JRMCoreH.getArcosianReserveMaxPointPercentage(call.arcReserve()));

        float absorption = 1;
        if (race == DBCRace.MAJIN && call.powerType() == 1 && call.majinAbsorption().length() > 0
            && JGConfigRaces.CONFIG_MAJIN_ENABLED && JGConfigRaces.CONFIG_MAJIN_ABSORPTION_ENABLED && form.absorptionEnabled())
            absorption = FormStats.absorption(form.absorptionMulti(),
                JRMCoreH.getMajinAbsorptionValueS(call.majinAbsorption()), maxAbsorption);

        //don't forget to multiply this by legend/divine/majin formMulti
        double mastery = 1.0f;
        if (call.ui() && states.state2() > 0)
            mastery = masteryOf(call, "UltraInstict");
        else if (call.god())
            mastery = masteryOf(call, "GodOfDestruction");
        else if (call.mystic())
            mastery = masteryOf(call, "Mystic");

        float stateMulti = FormStats.stateMulti(form.stateStrength(states), call.ui() && states.state2() > 0 ? states.state2() : 0,
            form.uiState2Factor(), JGConfigUltraInstinct.CONFIG_UI_LEVELS, mastery);

        if (race == DBCRace.MAJIN && absorption >= 0) {
            if (JGConfigRaces.CONFIG_MAJIN_ABSORPTON_MULTIPLIES_BONUS_ATTRIBUTE_MULTIPLIERS)
                stateMulti *= absorption;
            else
                result = (int) (result * absorption);
        }

        float kaioken = 1;
        double kaiokenMastery = 1;
        if (call.kaioken() && states.state2() > 0) {
            kaioken = form.kaiokenMulti(call.st2() - 1);
            kaiokenMastery = masteryOf(call, "Kaioken");
        }
        float majin = !call.majin() ? 0 : FormStats.statusBonus(form.useMajinConfig(), JRMCoreConfig.mjn * 0.01F,
            form.majinStrength());
        float legendary = !call.legend() ? 0 : FormStats.statusBonus(form.useLegendaryConfig(), JRMCoreConfig.lgnd * 0.01F,
            form.legendaryStrength());
        float divineBonus = !divine ? 0 : FormStats.statusBonus(form.useDivineConfig(), ConfigDBCEffects.getDivineMulti() - 1,
            form.divineStrength());
        float statusMulti = FormStats.statusMulti(kaioken, kaiokenMastery, majin, legendary, divineBonus);

        return FormStats.attribute(call.attribute(), result, stateMulti, form.masteryMulti(), form.multis(), statusMulti);
    }

    /**
     * One of DBC's statistics with a form's own multiplier and bonus. {@code value} is DBC's before its bonus
     * percentages, {@code bs}.
     */
    public static int statistic(double value, int powerType, int race, int classId, int stat, float skillBonus,
                                float multi, int bonus) {
        double base = value * multi;
        return (int) JRMCoreH.round(base + (double) JRMCoreH.getStatBonus(powerType, race, classId, stat, false) * 0.01 * base
            + (double) JRMCoreH.getStatBonus(powerType, race, classId, stat, true) * 0.01 * base + base * (double) skillBonus,
            0, 0) + bonus;
    }

    private static double masteryOf(Call call, String name) {
        return JRMCoreH.getFormMasteryAttributeMulti(call.player(), name, call.st(), call.st2(), call.race(), call.kaioken(),
            call.mystic(), call.ui(), call.god());
    }

    /** DBC's own result, without its form if the custom form doesn't stack with it. */
    private static int base(Call call, boolean vanillaStackable) {
        int race = call.race(), attribute = call.attribute(), powerType = call.powerType();
        int skillX = powerType == 1 ? JRMCoreH.SklLvlX(1, call.skillX()) : 0;
        int mystic = powerType == 1 ? JRMCoreH.SklLvl(10, 1, call.skills()) : 0;
        int state = vanillaStackable ? call.st() : 0;
        EntityPlayer player = call.player();
        int[] attributes = call.attributes();
        boolean fused = call.fused();

        boolean masteryCalc = JGConfigDBCFormMastery.FM_Enabled;
        JGConfigDBCFormMastery.FM_Enabled = masteryCalc && vanillaStackable;

        float[] multis = vanillaStackable ? null : multiArray(race);
        int index = multis == null ? 0 : Math.max(0, Math.min(attribute, multis.length - 1));
        float old = -1;
        if (multis != null) {
            old = multis[index];
            multis[index] = 1;
        }

        int result = switch (race) {
            case 0 -> JRMCoreH.getAttributeHuman(player, attributes, attribute, state, skillX, false, mystic, fused, false, powerType, false);
            case 1 -> JRMCoreH.getAttributeSaiyan(player, attributes, attribute, state, skillX, false, mystic, fused, false, powerType, false);
            case 2 -> JRMCoreH.getAttributeHalfSaiyan(player, attributes, attribute, state, skillX, false, mystic, fused, false, powerType, false);
            case 3 -> JRMCoreH.getAttributeNamekian(player, attributes, attribute, state, skillX, false, mystic, fused, false, powerType, false);
            case 4 -> JRMCoreH.getAttributeArcosian(player, attributes, attribute, state, call.release(), 0, skillX, false, mystic, fused, false, powerType, false);
            case 5 -> JRMCoreH.getAttributeMajin(player, attributes, attribute, state, skillX, false, mystic, fused, false, powerType, false, "");
            default -> attributes[attribute];
        };

        if (old > 0)
            multis[index] = old;
        JGConfigDBCFormMastery.FM_Enabled = masteryCalc;
        return result;
    }

    private static float[] multiArray(int race) {
        float[][] multis = switch (race) {
            case 0 -> JRMCoreH.TransHmStBnP;
            case 1 -> JRMCoreH.TransSaiStBnP;
            case 2 -> JRMCoreH.TransHalfSaiStBnP;
            case 3 -> JRMCoreH.TransNaStBnP;
            case 4 -> JRMCoreH.TransFrStBnP;
            case 5 -> JRMCoreH.TransMaStBnP;
            default -> null;
        };
        return multis == null ? null : multis[0];
    }
}
