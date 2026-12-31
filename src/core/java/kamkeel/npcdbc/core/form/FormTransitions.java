package kamkeel.npcdbc.core.form;

import kamkeel.npcdbc.core.record.RecordId;

import java.util.List;
import java.util.Objects;

/** Which form a player ends in. {@code F} is whatever names a form; null means no form. */
public final class FormTransitions {
    /** What happens on a descend, first match wins. */
    public enum Descent {
        /** Leaves every form. */
        UNTRANSFORM,
        /** Leaves the form for the DBC state it needs. */
        REQUIRED_STATE,
        /** Back to the form a stack came from. */
        STACKED_FROM,
        PREVIOUS,
        /** The timer ran out, and the form is kept. */
        TIMED_OUT,
        BASE
    }

    private FormTransitions() {
    }

    /**
     * @param instant       the mastery level allows transforming from anywhere
     * @param requiredState the DBC state the form needs for this race, or {@link RecordForm#NO_STATE}
     * @param previous      the form this one follows
     */
    public static <F> boolean mayAscend(boolean instant, int requiredState, int state, boolean fromPreviousOnly,
                                        F previous, F current) {
        if (instant)
            return true;
        if (requiredState != RecordForm.NO_STATE)
            return requiredState == state;
        return !fromPreviousOnly || previous == null || Objects.equals(previous, current);
    }

    /** The form a custom stack of the current one turns {@code selected} into, or null without one. */
    public static RecordId stacked(List<RecordForm.Stack> stacks, RecordId selected) {
        for (RecordForm.Stack stack : stacks) {
            if (Objects.equals(stack.from(), selected))
                return stack.to();
        }
        return null;
    }

    /**
     * Heat carried into a heated form, for a player who has some.
     *
     * @param previousMaxHeat 0 without a previous form
     */
    public static float carriedHeat(float heat, int previousMaxHeat, int maxHeat) {
        if (FormUpkeep.hasHeat(previousMaxHeat))
            return heat / previousMaxHeat * maxHeat;
        return Math.min(heat, maxHeat);
    }

    /** DBC's own state after ascending. 1.2.1 loses this change again when it updates the client. */
    public static int stateAfterAscend(boolean arcosian, int state, boolean vanillaStackable) {
        boolean base = state == (arcosian ? 4 : 0);
        if (base || vanillaStackable)
            return state;
        return arcosian && state >= 4 ? 4 : 0;
    }

    /** SSJ4 ends with the custom form, except into a previous form. */
    public static int stateAfterDescend(boolean saiyan, int state, boolean intoPrevious, boolean vanillaStackable) {
        if (!intoPrevious && !vanillaStackable && saiyan && (state == 7 || state == 8))
            return 0;
        return state;
    }

    public static Descent descent(boolean full, boolean needsState, boolean stacked, boolean intoPrevious,
                                  boolean timedOut) {
        if (full)
            return Descent.UNTRANSFORM;
        if (needsState)
            return Descent.REQUIRED_STATE;
        if (stacked)
            return Descent.STACKED_FROM;
        if (intoPrevious)
            return Descent.PREVIOUS;
        return timedOut ? Descent.TIMED_OUT : Descent.BASE;
    }
}
