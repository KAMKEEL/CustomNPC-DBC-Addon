package kamkeel.npcdbc.fixtures.editor;

import java.util.List;

/** The races a form can look different for. Each is keyed by a name, so that custom ones can be added. */
final class Races {
    /** {@code dbc} is DBC's number, by which the preview shows the race; -1 for one DBC doesn't have. */
    record Race(String id, String label, int dbc) {
    }

    static final List<Race> ALL = List.of(new Race("dbc:human", "Human", 0), new Race("dbc:saiyan", "Saiyan", 1),
        new Race("dbc:half_saiyan", "Half-Saiyan", 2), new Race("dbc:namekian", "Namekian", 3),
        new Race("dbc:arcosian", "Arcosian", 4), new Race("dbc:majin", "Majin", 5));

    private Races() {
    }
}
