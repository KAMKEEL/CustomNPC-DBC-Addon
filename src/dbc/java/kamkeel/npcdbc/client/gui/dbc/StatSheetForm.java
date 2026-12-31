package kamkeel.npcdbc.client.gui.dbc;

import kamkeel.npcdbc.core.form.RecordForm;

/** What the stat sheet shows of a form of ours, old or record. */
public interface StatSheetForm {
    String menuName();

    /** The § code its name starts with, or empty. */
    String colorCode();

    float masteryLevel();

    /** What the mastery level multiplies the attributes by. */
    float masteryMulti();

    /** For strength, dexterity or willpower. */
    float attributeMulti(int attribute);

    boolean stacksWithDbc();

    float speedMulti();

    /** What it adds to one of {@code DBCStatistics}, or null. */
    RecordForm.Stat stat(int statistic);

    /** Opens the screen to colour the form, or null if it can't be. */
    default Runnable customizer() {
        return null;
    }
}
