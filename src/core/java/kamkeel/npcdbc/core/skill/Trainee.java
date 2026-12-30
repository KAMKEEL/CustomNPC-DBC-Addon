package kamkeel.npcdbc.core.skill;

import java.util.OptionalInt;
import java.util.UUID;

/**
 * The player who learns, as {@link SkillBook} needs them. Events may run scripts that change the player,
 * so every method answers with the current state.
 */
public interface Trainee {
    UUID uuid();

    int tp();

    void takeTp(int amount);

    /** Mind left without counting any skill record; {@link SkillBook} takes those off itself. */
    int freeMind();

    /** Returns false if a script cancels. */
    boolean mayLearn(Skill skill);

    /** Returns the cost after the event, or nothing if it was canceled. */
    OptionalInt upgradeCost(Skill skill, int level, int cost);

    /** Returns false if a script cancels. */
    boolean mayUnlearn(Skill skill);
}
