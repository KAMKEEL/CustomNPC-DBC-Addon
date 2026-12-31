package kamkeel.npcdbc.core.form;

/**
 * How mastery changes a form, with 1.2.1's order of operations and casts. {@code FormRulesTest} holds these to numbers
 * recorded from 1.2.1's code.
 */
public final class FormMasteryRules {
    private FormMasteryRules() {
    }

    /** A multiplier at a mastery level: {@code minOrMax} is a floor when it falls with the level, else a cap. */
    public static float scale(float flat, float perLevel, float minOrMax, float level) {
        float value = perLevel * level + flat;
        boolean downwards = perLevel < 0.0;
        if (downwards ? value < minOrMax : value > minOrMax)
            value = minOrMax;
        return value;
    }

    /** What mind multiplies a gain with. A {@code max} of 0 or less is the result. */
    public static float mindMulti(int mind, float flat, float perMind, float max) {
        if (max <= 0.0)
            return max;
        float multi = mind * perMind + flat;
        return multi > max ? max : multi;
    }

    /** A gain, smaller the higher the level. */
    public static float levelledGain(float gain, float multiDivPlus, float level) {
        if (multiDivPlus != 0.0 && gain != 0.0) {
            float lossFromLevel = level / (level + multiDivPlus);
            return gain - gain * lossFromLevel;
        }
        return gain;
    }

    public static float clampLevel(float level, float maxLevel) {
        return level < 0 ? 0 : Math.min(level, maxLevel);
    }

    /** An unlock level of -1 lets every level through; {@code ConfigDBCGameplay.InstantTransform} also has to be on. */
    public static boolean canInstantTransform(float level, float unlockLevel) {
        return level >= unlockLevel;
    }

    /**
     * How much of 100 the rage meter gains in a tick of holding the ascend key, as 1.2.1 charges.
     *
     * @param unlockLevel the level from which the form is taken fast, or -1 for none
     */
    public static float rageStep(float level, float maxLevel, float unlockLevel) {
        if (unlockLevel > -1 && canInstantTransform(level, unlockLevel))
            return 15;
        if (level >= 0 && level < maxLevel / 100.0 * 5)
            return 1;
        if (level >= maxLevel / 100.0 * 5 && level < maxLevel / 100.0 * 101)
            return 15 * (level / maxLevel);
        return 0;
    }
}
