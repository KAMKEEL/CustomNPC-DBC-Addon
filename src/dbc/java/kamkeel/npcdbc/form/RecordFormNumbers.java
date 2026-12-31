package kamkeel.npcdbc.form;

import JinRyuu.JRMCore.JRMCoreH;
import kamkeel.npcdbc.core.form.FormStats;
import kamkeel.npcdbc.core.form.RecordForm;

/** A record form as {@link FormAttributes} reads it. */
public record RecordFormNumbers(RecordForm form, float masteryMulti) implements FormAttributes.Form {
    @Override
    public boolean vanillaStackable() {
        return form.stacking().vanilla();
    }

    @Override
    public float powerPointMulti() {
        return form.mastery().powerPoints().multi();
    }

    @Override
    public float powerPointMultiPerPoint() {
        return form.mastery().powerPoints().multiPerPoint();
    }

    @Override
    public boolean absorptionEnabled() {
        return form.mastery().absorption().enabled();
    }

    @Override
    public float absorptionMulti() {
        return form.mastery().absorption().multi();
    }

    @Override
    public float stateStrength(FormAttributes.States states) {
        if (states.kaioken())
            return 1;
        if (states.ui())
            return form.stacking().uiStrength();
        if (states.god())
            return form.stacking().godStrength();
        return states.mystic() ? form.stacking().mysticStrength() : 1;
    }

    @Override
    public float uiState2Factor() {
        return form.stacking().uiState2Factor();
    }

    @Override
    public float kaiokenMulti(int level) {
        RecordForm.Kaioken kaioken = form.kaioken();
        return FormStats.kaiokenMulti(level, kaioken.useDbcMultis(), JRMCoreH.TransKaiDmg,
            kaioken.multis(JRMCoreH.TransKaiDmg), kaioken.scalar());
    }

    @Override
    public float majinStrength() {
        return form.stacking().majinStrength();
    }

    @Override
    public float legendaryStrength() {
        return form.stacking().legendaryStrength();
    }

    @Override
    public float divineStrength() {
        return form.stacking().divineStrength();
    }

    @Override
    public boolean useMajinConfig() {
        return form.stacking().useMajinConfig();
    }

    @Override
    public boolean useLegendaryConfig() {
        return form.stacking().useLegendaryConfig();
    }

    @Override
    public boolean useDivineConfig() {
        return form.stacking().useDivineConfig();
    }

    @Override
    public float[] multis() {
        return new float[]{form.multipliers().strength(), form.multipliers().dexterity(), form.multipliers().willpower()};
    }
}
