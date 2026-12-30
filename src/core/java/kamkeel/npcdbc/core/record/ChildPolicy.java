package kamkeel.npcdbc.core.record;

/** What happens to the children of a deleted record. A child that stays looks as it did before. */
public enum ChildPolicy {
    /** They get no parent. */
    PROMOTE,
    /** They move to the deleted record's parent. */
    TO_GRANDPARENT,
    /** They are deleted with all their children. */
    CASCADE
}
