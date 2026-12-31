package kamkeel.npcdbc.client.gui.dbc;

import kamkeel.npcdbc.constants.DBCAttribute;
import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.form.PlayerForms;
import kamkeel.npcdbc.form.RecordFormStats;
import net.minecraft.entity.player.EntityPlayer;

public record RecordStatSheetForm(RecordForm form, float masteryLevel, float masteryMulti) implements StatSheetForm {
    public static StatSheetForms of(EntityPlayer player) {
        RecordForm active = PlayerForms.active(player);
        if (active == null)
            return new StatSheetForms(null, null);
        float masteryMulti = RecordFormStats.masteryMulti(player, active);
        return new StatSheetForms(shown(player, active, masteryMulti), shown(player, PlayerForms.counting(player), masteryMulti));
    }

    private static StatSheetForm shown(EntityPlayer player, RecordForm form, float masteryMulti) {
        return new RecordStatSheetForm(form, PlayerForms.level(player, PlayerForms.records(player), form.id()), masteryMulti);
    }

    @Override
    public String menuName() {
        return form.menuName();
    }

    @Override
    public String colorCode() {
        String name = menuName();
        return name.length() > 1 && name.charAt(0) == '§' ? name.substring(0, 2) : "";
    }

    @Override
    public float attributeMulti(int attribute) {
        return switch (attribute) {
            case DBCAttribute.Strength -> form.multipliers().strength();
            case DBCAttribute.Dexterity -> form.multipliers().dexterity();
            case DBCAttribute.Willpower -> form.multipliers().willpower();
            default -> 1;
        };
    }

    @Override
    public boolean stacksWithDbc() {
        return form.stacking().vanilla();
    }

    /** Record forms don't change movement speed yet. */
    @Override
    public float speedMulti() {
        return 1;
    }

    @Override
    public RecordForm.Stat stat(int statistic) {
        return RecordFormStats.stat(form, statistic);
    }
}
