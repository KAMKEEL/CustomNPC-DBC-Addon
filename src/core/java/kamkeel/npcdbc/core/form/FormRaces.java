package kamkeel.npcdbc.core.form;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Which races may take a form. Races go by name, so that others can be added. {@code any} also covers those, and
 * without it an empty set is no race.
 */
public record FormRaces(boolean any, Set<String> names) {
    /** DBC's races, by its numbers. */
    public static final List<String> DBC = Collections.unmodifiableList(Arrays.asList("dbc:human", "dbc:saiyan",
        "dbc:half_saiyan", "dbc:namekian", "dbc:arcosian", "dbc:majin"));
    /** 1.2.1's number for both Saiyan races. */
    private static final int ALL_SAIYANS = 12;

    /** Null for a number DBC has no race for. */
    public static String name(int race) {
        return race >= 0 && race < DBC.size() ? DBC.get(race) : null;
    }

    /** From 1.2.1's {@code race}: -1 for any, DBC's number, or 12. No player is of any other, as there. */
    public static FormRaces legacy(int race) {
        Set<String> names = new LinkedHashSet<>();
        if (race == ALL_SAIYANS) {
            names.add(DBC.get(1));
            names.add(DBC.get(2));
        } else if (name(race) != null) {
            names.add(name(race));
        }
        return new FormRaces(race == -1, Collections.unmodifiableSet(names));
    }

    /** Whether a player of DBC's race {@code race} may take the form. */
    public boolean includes(int race) {
        return any || names.contains(name(race));
    }
}
