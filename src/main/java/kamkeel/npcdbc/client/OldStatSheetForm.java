package kamkeel.npcdbc.client;

import kamkeel.npcdbc.ContentSystem;
import kamkeel.npcdbc.client.gui.dbc.GuiFormCustomizer;
import kamkeel.npcdbc.client.gui.dbc.RecordStatSheetForm;
import kamkeel.npcdbc.client.gui.dbc.StatSheetForm;
import kamkeel.npcdbc.client.gui.dbc.StatSheetForms;
import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.data.PlayerDBCInfo;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.data.form.Form;
import kamkeel.npcdbc.util.PlayerDataUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import noppes.npcs.client.NoppesUtil;

record OldStatSheetForm(Form form, PlayerDBCInfo info, DBCData data) implements StatSheetForm {
    static StatSheetForms of(EntityPlayer player) {
        if (ContentSystem.usesRecords())
            return RecordStatSheetForm.of(player);
        PlayerDBCInfo info = PlayerDataUtil.getClientDBCInfo();
        DBCData data = DBCData.getClient();
        if (info == null || data == null)
            return new StatSheetForms(null, null);
        return new StatSheetForms(shown(info.isInCustomForm() ? info.getCurrentForm() : null, info, data),
            shown(data.getForm(), info, data));
    }

    private static StatSheetForm shown(Form form, PlayerDBCInfo info, DBCData data) {
        return form == null ? null : new OldStatSheetForm(form, info, data);
    }

    @Override
    public String menuName() {
        return form.getMenuName();
    }

    @Override
    public String colorCode() {
        return info.getFormColorCode(form);
    }

    @Override
    public float masteryLevel() {
        return data.addonFormLevel;
    }

    @Override
    public float masteryMulti() {
        return form.mastery.calculateMulti("attribute", info.formLevels.getOrDefault(form.id, 0f));
    }

    @Override
    public float attributeMulti(int attribute) {
        return form.getAttributeMulti(attribute);
    }

    @Override
    public boolean stacksWithDbc() {
        return form.stackable.vanillaStackable;
    }

    @Override
    public float speedMulti() {
        return form.mastery.movementSpeed * form.mastery.calculateMulti("movementspeed", data.addonFormLevel);
    }

    @Override
    public RecordForm.Stat stat(int statistic) {
        return form.advanced.isStatEnabled(statistic) ? new RecordForm.Stat(true,
            form.advanced.getStat(statistic).getBonus(), form.advanced.getStat(statistic).getMultiplier()) : null;
    }

    @Override
    public Runnable customizer() {
        return form.display.isCustomizable()
            ? () -> NoppesUtil.openGUI(Minecraft.getMinecraft().thePlayer, new GuiFormCustomizer(form)) : null;
    }
}
