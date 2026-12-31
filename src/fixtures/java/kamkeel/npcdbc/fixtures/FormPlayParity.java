package kamkeel.npcdbc.fixtures;

import kamkeel.npcdbc.config.ConfigDBCGeneral;
import kamkeel.npcdbc.constants.DBCForm;
import kamkeel.npcdbc.controllers.FormController;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.form.FormBook;
import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.Value;
import kamkeel.npcdbc.data.PlayerDBCInfo;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.data.form.Form;
import kamkeel.npcdbc.form.PlayerForms;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.util.PlayerDataUtil;
import net.minecraft.entity.player.EntityPlayerMP;

import java.util.List;
import java.util.Map;

/** Builds one form in the old system and as a record, and compares what a player in each has. Needs CustomNPC+. */
final class FormPlayParity {
    private FormPlayParity() {
    }

    static void run(EntityPlayerMP player, List<String> report) {
        Form old = new Form();
        old.name = "fixture_parity";
        old.strengthMulti = 2.5f;
        old.dexMulti = 1.5f;
        old.willMulti = 3;
        old.mastery.attributeMultiPerLevel = 0.02f;
        old.mastery.attributeMultiMinOrMax = 3;
        old.advanced.setStatEnabled(0, true);
        old.advanced.setStatMulti(0, 1.5f);
        old.advanced.setStatBonus(0, 7);
        old.stackable.divineStrength = 1.5f;
        old.stackable.kaiokenData.setKaioDrain(2.5f);
        old.stackable.kaiokenData.setMultiplyingCurrentFormDrain(true);
        old = (Form) FormController.getInstance().saveForm(old);

        ContentRecord record = new ContentRecord(RecordId.random(), ContentKind.FORM, ResourceKey.custom("fixture_parity" + System.nanoTime()), null,
            Fields.builder().set("strMulti", Value.constant(2.5f)).set("dexMulti", Value.constant(1.5f)).set("willMulti", Value.constant(3))
                .set("attributeMulti.perLevel", Value.constant(0.02f)).set("attributeMulti.minOrMax", Value.constant(3))
                .set("stat.Melee.enabled", Value.constant(true)).set("stat.Melee.multiplier", Value.constant(1.5f))
                .set("stat.Melee.bonus", Value.constant(7)).set("kaiokenDrainMulti", Value.constant(2.5f))
                .set("kaiokenMultipliesCurrentFormDrain", Value.constant(true)).set("divineStrength", Value.constant(1.5f)).build());
        Content.records().put(record);

        Map<String, Object> previous = null;
        String setting = ConfigDBCGeneral.CONTENT_SYSTEM;
        for (int[] each : new int[][]{{0, 0}, {40, 0}, {40, 1}}) {
            int level = each[0];
            boolean divine = each[1] == 1;
            Hooks.PLAYER_DATA.get().apply(player).setForm(DBCForm.Divine, divine);
            ConfigDBCGeneral.CONTENT_SYSTEM = "old";
            PlayerDBCInfo info = PlayerDataUtil.getDBCInfo(player);
            info.unlockedForms.add(old.id);
            info.formLevels.put(old.id, (float) level);
            info.currentForm = old.id;
            DBCData.get(player).saveNBTData(false);
            Map<String, Object> before = FormPlayMeasure.of(player);
            info.currentForm = -1;
            DBCData.get(player).saveNBTData(false);

            ConfigDBCGeneral.CONTENT_SYSTEM = "new";
            PlayerRecords records = PlayerForms.records(player);
            records.add(record.id());
            FormBook.setLevel(records, new FormBook(Content.resolver()).form(record.id()), level);
            records.select(FormBook.ACTIVE, record.id());
            PlayerForms.save(player, records);
            Map<String, Object> after = FormPlayMeasure.of(player);
            PlayerForms.drop(player);

            report.add((before.equals(after) ? "      " : "ERROR ") + "level " + level + (divine ? ", divine" : "") + ": old " + before);
            report.add("      record " + after);
            // Without this, a level or a status that does nothing in either system would pass
            if (before.equals(previous))
                report.add("ERROR the level or divine changed nothing");
            previous = before;
        }
        Hooks.PLAYER_DATA.get().apply(player).setForm(DBCForm.Divine, false);
        ConfigDBCGeneral.CONTENT_SYSTEM = setting;
    }
}
