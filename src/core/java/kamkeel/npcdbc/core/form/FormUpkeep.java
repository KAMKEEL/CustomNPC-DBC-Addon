package kamkeel.npcdbc.core.form;

/** Ki drain, heat and pain while a form is held, with 1.2.1's casts. */
public final class FormUpkeep {
    /** What is left of damage with a form's negation, in percent. */
    public static float negated(float damage, float percent) {
        return percent == 0 ? damage : damage * (100 - percent) / 100;
    }

    private static final float DECAY = 5;

    private FormUpkeep() {
    }

    /**
     * What to add to ki, so negative for a drain.
     *
     * @param masteryMulti the form's drain multiplier at the player's level, 1 if DBC has mastery off
     */
    public static int kiChange(double might, float drain, float masteryMulti) {
        double cost = might * drain;
        cost *= masteryMulti;
        return (int) Math.floor(-cost);
    }

    /** DBC's Kaioken strain after a step up in a form that stacks with it, on top of what there is. */
    public static int kaiokenStrain(int strain, int skillLevel, float strainMulti) {
        return strain + (int) ((12 + 20 - skillLevel) * strainMulti);
    }

    /** A form with a maximum of 1 or less has no heat. */
    public static boolean hasHeat(int maxHeat) {
        return maxHeat > 1;
    }

    /** Heat after a second in a heated form. */
    public static float heated(float heat, float added, int maxHeat) {
        float next = heat + added;
        return next < 0 ? 0 : Math.min(next, maxHeat);
    }

    /** Heat after a second without one. */
    public static float cooled(float heat) {
        return Math.max(heat - DECAY, 0);
    }

    /** Pain when heat reaches its maximum. */
    public static int overheatPain(int painTime, float masteryMulti) {
        return (int) (painTime * 60f / 5f * masteryMulti);
    }

    /**
     * Whether a form's cost or growth of Arcosian power points takes the place of DBC's.
     *
     * @param amount the form's cost or growth
     */
    public static boolean replacesPowerPoints(boolean enabled, int amount, boolean vanillaStackable) {
        return (enabled || !vanillaStackable) && (amount > 0 || !vanillaStackable);
    }

    /** Power points after paying a form's cost. */
    public static int powerPointsSpent(int reserve, int cost, float masteryMulti, int max) {
        return Math.max(0, Math.min(reserve - (int) (cost * masteryMulti), max));
    }

    /** Whether descending with this much of the maximum heat hurts. */
    public static boolean hurtsOnDescend(float heatRatio, int painThreshold) {
        return heatRatio * 100 >= painThreshold;
    }

    public static int descendPain(int painTime, float masteryMulti, float heatRatio) {
        return (int) (painTime * 60 / 5 * masteryMulti * heatRatio);
    }
}
