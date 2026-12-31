package kamkeel.npcdbc.form;

import kamkeel.npcdbc.hook.DbcCalculation;
import JinRyuu.JRMCore.server.config.dbc.JGConfigRaces;
import kamkeel.npcdbc.core.form.FormStats;
import kamkeel.npcdbc.hook.KaiokenDrain;
import kamkeel.npcdbc.constants.DBCForm;
import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.data.dbcdata.DBCPlayerData;
import kamkeel.npcdbc.hook.Hooks;
import net.minecraft.entity.player.EntityPlayer;

import java.util.List;

/** What the record form a player is in does to their numbers, on both sides. */
public final class RecordFormStats {
    /** DBC's number of the statistic it never changes, which {@link RecordForm#STATS} leaves out. */
    private static final int MAX_SKILLS = 6;

    private RecordFormStats() {
    }

    /** The attribute in place of DBC's, or null if the player is in no record form. */
    public static Integer attribute(EntityPlayer player, int[] attributes, int attribute, int st, int st2, int race,
                                    String skillX, int release, int arcReserve, boolean legend, boolean majin,
                                    boolean kaioken, boolean mystic, boolean ui, boolean god, int powerType,
                                    String[] skills, boolean fused, String majinAbsorption) {
        if (player == null || Hooks.CALCULATION.get().cost())
            return null;
        RecordForm form = PlayerForms.active(player);
        if (form == null)
            return null;

        float masteryMulti = masteryMulti(player, form);
        FormAttributes.Call call = new FormAttributes.Call(player, attributes, attribute, st, st2, race, skillX, release,
            arcReserve, legend, majin, kaioken, mystic, ui, god, powerType, skills, fused, majinAbsorption);
        FormAttributes.States states = states(player, st2, kaioken, ui, god, mystic);
        int result = FormAttributes.of(call, new RecordFormNumbers(form, masteryMulti), states, states.divine() && !Hooks.CALCULATION.get().kiDrain(),
            maxAbsorption());
        int base = attribute >= 0 && attribute < attributes.length ? attributes[attribute] : 0;
        return KiDrain.measuring() ? Math.max(1, result) : Hooks.FORM_BONUSES.get().apply(player, attribute, base, result);
    }

    /** The counting form's mastery curve, at the level of the form the player is in. */
    public static float masteryMulti(EntityPlayer player, RecordForm active) {
        return PlayerForms.counting(player).mastery().attribute()
            .at(PlayerForms.level(player, PlayerForms.records(player), active.id()));
    }

    /** A client has no player data without CustomNPC+, so there it goes by what DBC asked with. */
    private static FormAttributes.States states(EntityPlayer player, int st2, boolean kaioken, boolean ui, boolean god,
                                                boolean mystic) {
        boolean divine = PlayerForms.status(player, 17);
        if (player.worldObj.isRemote)
            return new FormAttributes.States(kaioken, ui, god, mystic, divine, st2);
        DBCPlayerData data = Hooks.PLAYER_DATA.get().apply(player);
        return new FormAttributes.States(data.isForm(DBCForm.Kaioken), data.isForm(DBCForm.UltraInstinct),
            data.isForm(DBCForm.GodOfDestruction), data.isForm(DBCForm.Mystic), divine, data.State2);
    }

    private static int maxAbsorption() {
        return JGConfigRaces.CONFIG_MAJIN_ABSORPTON_MAX_LEVEL;
    }

    public static int statistic(EntityPlayer player, int value, double bs, int powerType, int race, int classId, int stat,
                                float skillBonus) {
        DbcCalculation calculation = Hooks.CALCULATION.get();
        if (calculation.cost() || calculation.kiDrain())
            return value;
        RecordForm form = PlayerForms.counting(player);
        if (form == null)
            return value;
        RecordForm.Stat own = stat(form, stat);
        return own == null ? value
            : FormAttributes.statistic(bs, powerType, race, classId, stat, skillBonus, own.multiplier(), own.bonus());
    }

    /** What the form changes of one of DBC's statistics, or null. */
    public static RecordForm.Stat stat(RecordForm form, int statistic) {
        if (statistic == MAX_SKILLS)
            return null;
        RecordForm.Stat own = form.stats().get(RecordForm.STATS.get(statistic < MAX_SKILLS ? statistic : statistic - 1));
        return own != null && own.enabled() ? own : null;
    }

    /** {@link kamkeel.npcdbc.hook.Hooks#KAIOKEN_DRAIN}, unless the player is in a record form. */
    public static float kaiokenDrain(EntityPlayer player, int race, int state) {
        RecordForm form = PlayerForms.counting(player);
        if (form == null)
            return Hooks.KAIOKEN_DRAIN.get().of(player, race, state);
        boolean multiplies = form.kaioken().multipliesFormDrain();
        return FormStats.kaiokenDrain(multiplies, form.kaioken().drain(),
            multiplies ? KaiokenDrain.DBC.of(player, race, state) : 1);
    }

    public static float kaiokenBalance(RecordForm form, int state2, boolean strained) {
        List<Float> balance = strained ? form.kaioken().strainedBalance() : form.kaioken().balance();
        return balance.get(Math.max(0, Math.min(state2 - 1, balance.size() - 1)));
    }
}
