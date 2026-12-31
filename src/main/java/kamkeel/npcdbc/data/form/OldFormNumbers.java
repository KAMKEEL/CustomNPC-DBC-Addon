package kamkeel.npcdbc.data.form;

import kamkeel.npcdbc.constants.DBCForm;
import kamkeel.npcdbc.form.FormAttributes;

/** A 1.2.1 form as {@link FormAttributes} reads it. */
public record OldFormNumbers(Form form, float masteryMulti) implements FormAttributes.Form {
    @Override
    public boolean vanillaStackable() {
        return form.stackable.vanillaStackable;
    }

    @Override
    public float powerPointMulti() {
        return form.mastery.powerPointMultiNormal;
    }

    @Override
    public float powerPointMultiPerPoint() {
        return form.mastery.powerPointMultiBasedOnPoints;
    }

    @Override
    public boolean absorptionEnabled() {
        return form.mastery.absorptionEnabled;
    }

    @Override
    public float absorptionMulti() {
        return form.mastery.absorptionMulti;
    }

    @Override
    public float stateStrength(FormAttributes.States states) {
        int state = states.kaioken() ? DBCForm.Kaioken : states.ui() ? DBCForm.UltraInstinct
            : states.god() ? DBCForm.GodOfDestruction : states.mystic() ? DBCForm.Mystic : -1;
        return state == -1 ? 1 : form.stackable.getFormMulti(state);
    }

    @Override
    public float uiState2Factor() {
        return form.stackable.getState2Factor(DBCForm.UltraInstinct);
    }

    @Override
    public float kaiokenMulti(int level) {
        return ((FormKaiokenStackableData) form.stackable.getKaiokenConfigs()).getCurrentFormMulti(level);
    }

    @Override
    public float majinStrength() {
        return form.stackable.majinStrength;
    }

    @Override
    public float legendaryStrength() {
        return form.stackable.legendaryStrength;
    }

    @Override
    public float divineStrength() {
        return form.stackable.divineStrength;
    }

    @Override
    public boolean useMajinConfig() {
        return form.stackable.useConfigMulti(DBCForm.Majin);
    }

    @Override
    public boolean useLegendaryConfig() {
        return form.stackable.useConfigMulti(DBCForm.Legendary);
    }

    @Override
    public boolean useDivineConfig() {
        return form.stackable.useConfigMulti(DBCForm.Divine);
    }

    @Override
    public float[] multis() {
        return form.getAllMulti();
    }
}
