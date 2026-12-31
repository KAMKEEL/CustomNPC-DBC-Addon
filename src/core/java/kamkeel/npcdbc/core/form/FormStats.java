package kamkeel.npcdbc.core.form;

/**
 * A custom form's part in an attribute, without player bonuses. The steps are those of 1.2.1's mixin, in order:
 * {@link #powerPoints}, {@link #absorption}, {@link #stateMulti}, the statuses, then {@link #attribute}.
 */
public final class FormStats {
    private FormStats() {
    }

    /** An Arcosian's power points at full release. A {@code perPoint} of -1 leaves the reserve out. */
    public static int powerPoints(int value, float multi, float perPoint, float reservePercentage) {
        return (int) ((float) value * multi * (perPoint != -1 ? 1.0F + reservePercentage * perPoint : 1f));
    }

    /** A Majin's absorption, growing to {@code multi} with what was absorbed. */
    public static float absorption(float multi, int absorbed, int maxAbsorbed) {
        return 1f + (multi - 1f) * Math.min(Math.max(0f, ((float) absorbed / maxAbsorbed)), 1f);
    }

    /**
     * The multiplier of the active DBC state. {@code uiLevel} is 0 unless Ultra Instinct is on, and {@code mastery} is
     * DBC's attribute multiplier for the mastery of UI, God or Mystic.
     */
    public static float stateMulti(float strength, int uiLevel, float uiState2Factor, int uiLevels, double mastery) {
        if (uiLevel > 0)
            strength += strength * uiState2Factor * uiLevel / uiLevels;
        strength *= (float) mastery;
        return strength;
    }

    /** What Majin, legendary or divine adds to the status multiplier, from the server's setting or the form's. */
    public static float statusBonus(boolean useConfig, float configBonus, float strength) {
        return useConfig ? configBonus : strength - 1;
    }

    /**
     * Kaioken, Majin, legendary and divine add up. Without Kaioken give a multiplier and a mastery of 1, and 0 for a
     * status that is off.
     */
    public static float statusMulti(float kaioken, double kaiokenMastery, float majin, float legendary, float divine) {
        float multi = 1;
        multi += (float) (kaioken * kaiokenMastery) - 1;
        multi += majin;
        multi += legendary;
        multi += divine;
        return multi;
    }

    /**
     * @param attribute   DBC's attribute number: only strength, dexterity, constitution and willpower change
     * @param masteryMulti the form's own attribute multiplier at the player's level
     * @param multis      strength, dexterity and willpower; constitution takes their average
     */
    public static int attribute(int attribute, int value, float stateMulti, float masteryMulti, float[] multis,
                                float statusMulti) {
        if (attribute >= 0 && attribute <= 3)
            value *= stateMulti * masteryMulti;
        if (attribute == 0)
            value = (int) (value * (multis[0] * statusMulti));
        else if (attribute == 1)
            value = (int) (value * (multis[1] * statusMulti));
        else if (attribute == 3)
            value = (int) (value * (multis[2] * statusMulti));
        else if (attribute == 2) {
            float average = (multis[0] + multis[1] + multis[2]) / 3;
            value = (int) (value * (average * statusMulti));
        }
        return value;
    }

    /**
     * The form's multiplier for a Kaioken level counted from 0; 1 outside its levels.
     *
     * @param dbc DBC's {@code TransKaiDmg}, whose first entry is no Kaioken
     */
    public static float kaiokenMulti(int level, boolean useDbc, float[] dbc, float[] own, float scalar) {
        if (level < 0 || level >= own.length)
            return 1;
        return (useDbc ? dbc[level + 1] : own[level]) * scalar;
    }

    public static float kaiokenDrain(boolean multipliesDbcDrain, float drain, float dbcDrain) {
        return multipliesDbcDrain ? drain * dbcDrain : drain;
    }
}
