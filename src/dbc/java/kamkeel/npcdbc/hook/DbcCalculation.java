package kamkeel.npcdbc.hook;

/** What DBC is asking for an attribute for, where that changes what a form adds. */
public interface DbcCalculation {
    DbcCalculation PLAIN = new DbcCalculation() {
    };

    /** The ki cost of a technique, which no custom form changes. */
    default boolean cost() {
        return false;
    }

    /** A ki drain, which the divine status and a form's statistics stay out of. */
    default boolean kiDrain() {
        return false;
    }
}
