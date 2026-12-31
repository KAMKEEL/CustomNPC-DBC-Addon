package kamkeel.npcdbc.core.record;

import kamkeel.npcdbc.core.key.ContentKind;

import java.io.UncheckedIOException;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.function.Consumer;

/**
 * The numbers the legacy script API names content by, one set per kind, as 1.2.1 numbered them
 * ({@code docs/record-rules.md}). A number is given once and never again. In memory as it is; storage extends it and
 * overrides {@link #save}. Not thread safe.
 */
public class NumberTable implements RecordListener {
    /** Which new records get a number. Migrated ones keep their old numbers in every mode. */
    public enum Mode {
        /** Only in a world converted from 1.2.1. */
        MIGRATED,
        ALWAYS,
        NEVER;

        /** {@link #MIGRATED} for anything else. */
        public static Mode of(String name) {
            for (Mode mode : values()) {
                if (mode.name().equalsIgnoreCase(name.trim()))
                    return mode;
            }
            return MIGRATED;
        }
    }

    /** The kinds 1.2.1 numbers. */
    public static final Set<ContentKind> NUMBERED =
        Collections.unmodifiableSet(EnumSet.of(ContentKind.FORM, ContentKind.AURA, ContentKind.OUTLINE, ContentKind.SKILL));

    /** {@code last} is the highest number ever taken, also by content that is gone. */
    public record Numbers(int last, SortedMap<Integer, RecordId> ids) {
        public static final Numbers NONE = new Numbers(0, Collections.emptySortedMap());

        public Numbers {
            ids = Collections.unmodifiableSortedMap(new TreeMap<>(ids));
        }
    }

    /** {@code migrated}: the world was converted from 1.2.1. */
    public record State(boolean migrated, Map<ContentKind, Numbers> kinds) {
        public static final State EMPTY = new State(false, Collections.emptyMap());

        public State {
            Map<ContentKind, Numbers> copy = new EnumMap<>(ContentKind.class);
            copy.putAll(kinds);
            kinds = Collections.unmodifiableMap(copy);
        }

        public Numbers of(ContentKind kind) {
            return kinds.getOrDefault(kind, Numbers.NONE);
        }
    }

    private final Mode mode;
    private final Consumer<String> report;
    /** Null while what is saved can't be read: nothing is given or written then. */
    private State state = State.EMPTY;

    public NumberTable(Mode mode, Consumer<String> report) {
        this.mode = mode;
        this.report = report;
    }

    /** False if what is saved can't be read. */
    public boolean usable() {
        return state != null;
    }

    public boolean migrated() {
        return state != null && state.migrated();
    }

    /** Null if no record has it. The record may be deleted. */
    public RecordId id(ContentKind kind, int number) {
        return state == null ? null : state.of(kind).ids().get(number);
    }

    /** -1 without one. A record that 1.2.1 knew by several numbers has the highest of them here. */
    public int number(ContentKind kind, RecordId id) {
        int number = -1;
        if (state != null) {
            for (Map.Entry<Integer, RecordId> entry : state.of(kind).ids().entrySet()) {
                if (entry.getValue().equals(id))
                    number = entry.getKey();
            }
        }
        return number;
    }

    public int last(ContentKind kind) {
        return state == null ? 0 : state.of(kind).last();
    }

    /**
     * Takes over the numbers of a 1.2.1 world and marks it as migrated, all in one save. To be called before its
     * records are put and before {@link #assign}, so that nothing new takes an old number.
     *
     * @param old  for each kind, which record each old number means; records need not exist yet
     * @param last for each kind, the highest ID 1.2.1 ever gave, also to content that is gone
     * @throws IllegalArgumentException if a number is another record's already; nothing changes then
     * @throws IllegalStateException    while the table is not {@link #usable}
     * @throws UncheckedIOException     if it can't be saved; nothing changes then
     */
    public void migrate(Map<ContentKind, Map<Integer, RecordId>> old, Map<ContentKind, Integer> last) {
        if (state == null)
            throw new IllegalStateException("The number table can't be read");
        Set<ContentKind> kinds = EnumSet.noneOf(ContentKind.class);
        kinds.addAll(old.keySet());
        kinds.addAll(last.keySet());
        Map<ContentKind, Numbers> next = new EnumMap<>(ContentKind.class);
        next.putAll(state.kinds());
        for (ContentKind kind : kinds) {
            if (!NUMBERED.contains(kind))
                throw new IllegalArgumentException(kind.getName() + " records have no numbers");
            SortedMap<Integer, RecordId> ids = new TreeMap<>(state.of(kind).ids());
            int highest = Math.max(state.of(kind).last(), last.getOrDefault(kind, 0));
            for (Map.Entry<Integer, RecordId> entry : old.getOrDefault(kind, Collections.emptyMap()).entrySet()) {
                RecordId taken = ids.put(entry.getKey(), entry.getValue());
                if (entry.getKey() < 0 || taken != null && !taken.equals(entry.getValue()))
                    throw new IllegalArgumentException(kind.getName() + " " + entry.getKey() + " can't be " + entry.getValue()
                        + (taken == null ? "" : ", it is " + taken));
                highest = Math.max(highest, entry.getKey());
            }
            next.put(kind, new Numbers(highest, ids));
        }
        commit(new State(true, next));
    }

    /**
     * Gives each record that has none the next free number, if the mode wants it, and saves once. A failure to save
     * is reported and nothing is given.
     */
    public void assign(Collection<ContentRecord> records) {
        if (state == null || mode == Mode.NEVER || mode == Mode.MIGRATED && !state.migrated())
            return;
        Map<ContentKind, SortedMap<Integer, RecordId>> ids = new EnumMap<>(ContentKind.class);
        Map<ContentKind, Integer> last = new EnumMap<>(ContentKind.class);
        Set<RecordId> numbered = new HashSet<>();
        state.kinds().values().forEach(numbers -> numbered.addAll(numbers.ids().values()));
        for (ContentRecord record : records) {
            ContentKind kind = record.kind();
            if (!NUMBERED.contains(kind) || numbered.contains(record.id()))
                continue;
            int number = last.getOrDefault(kind, state.of(kind).last());
            if (number == Integer.MAX_VALUE) {
                report.accept("No number is left for " + kind.getName() + " " + record.key());
                continue;
            }
            ids.computeIfAbsent(kind, each -> new TreeMap<>(state.of(each).ids())).put(++number, record.id());
            last.put(kind, number);
        }
        if (ids.isEmpty())
            return;
        Map<ContentKind, Numbers> next = new EnumMap<>(ContentKind.class);
        next.putAll(state.kinds());
        ids.forEach((kind, taken) -> next.put(kind, new Numbers(last.get(kind), taken)));
        try {
            commit(new State(state.migrated(), next));
        } catch (UncheckedIOException e) {
            report.accept(e.getMessage());
        }
    }

    private void commit(State next) {
        if (next.equals(state))
            return;
        save(next);
        state = next;
    }

    @Override
    public void changed(ContentRecord record) {
        assign(Collections.singletonList(record));
    }

    /** The number stays taken. */
    @Override
    public void removed(RecordId id) {
    }

    /** For storage, when it loads; null if what is saved can't be read. */
    protected void restore(State state) {
        this.state = state;
    }

    /** Called before the change is made, so throwing leaves the table as it was. */
    protected void save(State state) {
    }
}
