package kamkeel.npcdbc.migration;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.record.NumberTable;
import kamkeel.npcdbc.core.record.RecordId;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Which record each old number means. A number without a definition gets an ID of its own, so that what refers to it
 * keeps doing so and nothing new ever takes the number. The number table keeps all of them.
 */
final class Ids {
    private final NumberTable table;
    private final Map<ContentKind, Map<Integer, RecordId>> pending = new EnumMap<>(ContentKind.class);
    private final Map<ContentKind, Integer> last = new EnumMap<>(ContentKind.class);
    private final Map<ContentKind, Set<Integer>> defined = new EnumMap<>(ContentKind.class);

    Ids(NumberTable table) {
        this.table = table;
    }

    /** Null if neither the table nor this run has one. */
    private RecordId known(ContentKind kind, int number) {
        RecordId id = table.id(kind, number);
        return id != null ? id : pending.getOrDefault(kind, new HashMap<>()).get(number);
    }

    /** The ID of the number, a new one if there is none yet. */
    RecordId of(ContentKind kind, int number) {
        RecordId id = known(kind, number);
        if (id == null) {
            id = RecordId.random();
            pending.computeIfAbsent(kind, each -> new HashMap<>()).put(number, id);
        }
        return id;
    }

    /**
     * Gives the definition with these old numbers its ID, taking one the table has for them.
     *
     * @param fallback the ID if it has no number, or none with an ID yet
     */
    RecordId define(ContentKind kind, Set<Integer> numbers, RecordId fallback) {
        RecordId id = null;
        for (int number : numbers) {
            if (id == null)
                id = known(kind, number);
        }
        if (id == null)
            id = fallback;
        for (int number : numbers) {
            defined.computeIfAbsent(kind, each -> new HashSet<>()).add(number);
            if (known(kind, number) == null)
                pending.computeIfAbsent(kind, each -> new HashMap<>()).put(number, id);
        }
        return id;
    }

    /**
     * What an old reference means, or null for none: -1, and 0 unless something has that number. One without a
     * definition is reported.
     */
    RecordId reference(ContentKind kind, int number, String where, Report report) {
        if (number < 0 || number == 0 && known(kind, 0) == null)
            return null;
        if (!defined.getOrDefault(kind, new HashSet<>()).contains(number))
            report.unresolved(where, kind.getName() + " " + number + " has no definition; the reference is kept");
        return of(kind, number);
    }

    /** The highest number 1.2.1 ever gave. */
    void last(ContentKind kind, int number) {
        last.merge(kind, number, Math::max);
    }

    /**
     * Puts the numbers into the table. Before any record with them is saved.
     *
     * @throws IllegalArgumentException, IllegalStateException, java.io.UncheckedIOException as {@link NumberTable#migrate}
     */
    void save() {
        table.migrate(pending, last);
        pending.clear();
    }
}
