package kamkeel.npcdbc.client.gui.dbc;

/**
 * The player's forms for the stat sheet: the one they are in, and the one whose numbers count, which fusion or a
 * status can swap. Null if in none.
 */
public record StatSheetForms(StatSheetForm active, StatSheetForm counting) {
}
