package kamkeel.npcdbc.core.form;

/** The parts of a form a player can colour for themself, as in 1.2.1. */
public enum FormColor {
    BODY("color.body"), BODY_1("color.body1"), BODY_2("color.body2"), BODY_3("color.body3"), FUR("color.fur"),
    HAIR("color.hair"), EYE("color.eye");

    /** The name in the player's progress. */
    final String value;

    FormColor(String value) {
        this.value = value;
    }
}
