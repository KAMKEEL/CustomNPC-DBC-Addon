package kamkeel.npcdbc.fixtures;

import JinRyuu.JRMCore.JRMCoreH;
import kamkeel.npcdbc.constants.DBCForm;
import kamkeel.npcdbc.data.dbcdata.DBCPlayerData;
import kamkeel.npcdbc.form.KiDrain;
import kamkeel.npcdbc.form.RecordFormStats;
import kamkeel.npcdbc.hook.Hooks;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;

import java.util.LinkedHashMap;
import java.util.Map;

/** The numbers DBC asks for about a player in a form. Works with either content system. */
final class FormPlayMeasure {
    private FormPlayMeasure() {
    }

    static Map<String, Object> of(EntityPlayerMP player) {
        DBCPlayerData data = Hooks.PLAYER_DATA.get().apply(player);
        Map<String, Object> out = new LinkedHashMap<>();
        int[] base = JRMCoreH.PlyrAttrbts(player);
        String[] names = {"strength", "dexterity", "constitution", "willpower"};
        for (int attribute = 0; attribute < names.length; attribute++) {
            int value = attribute(player, data, base, attribute);
            out.put(names[attribute], value);
            out.put(names[attribute] + " statistic", JRMCoreH.stat(player, attribute, 1, attribute, value, data.Race, data.Class, 0));
        }
        out.put("might", KiDrain.might(data, JRMCoreH.PlyrAttrbts(player)));
        out.put("kaioken drain", RecordFormStats.kaiokenDrain(player, data.Race, 1));
        return out;
    }

    static int attribute(EntityPlayer player, DBCPlayerData data, int[] base, int attribute) {
        return JRMCoreH.getPlayerAttribute(player, base, attribute, data.State, data.State2, data.Race, data.RacialSkills,
            data.Release, data.ArcReserve, false, false, data.isForm(DBCForm.Kaioken), false, false, false, data.Powertype,
            data.Skills.split(","), false, data.MajinAbsorptionData);
    }
}
