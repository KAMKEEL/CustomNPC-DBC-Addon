package kamkeel.npcdbc.migration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What a conversion did and what it could not. */
public final class Report {
    public enum Kind {
        /** A reference to something that is not there. It is kept. */
        UNRESOLVED,
        /** Something 1.2.1 could not read, or that had to be changed to be kept. */
        REPAIRED,
        /** Something that was not converted. Its file is left as it is. */
        SKIPPED,
        /** A key of 1.2.1 data that nothing reads, in 1.2.1 either. */
        PASSED_OVER,
        NOTE
    }

    public record Line(Kind kind, String where, String what) {
        @Override
        public String toString() {
            return kind + " " + where + ": " + what;
        }
    }

    private final List<Line> lines = new ArrayList<>();
    private final Map<String, Integer> counts = new LinkedHashMap<>();

    void add(Kind kind, String where, String what) {
        Line line = new Line(kind, where, what);
        if (!lines.contains(line))
            lines.add(line);
    }

    void unresolved(String where, String what) {
        add(Kind.UNRESOLVED, where, what);
    }

    void repaired(String where, String what) {
        add(Kind.REPAIRED, where, what);
    }

    void skipped(String where, String what) {
        add(Kind.SKIPPED, where, what);
    }

    void note(String where, String what) {
        add(Kind.NOTE, where, what);
    }

    void count(String what, int more) {
        counts.merge(what, more, Integer::sum);
    }

    public List<Line> lines() {
        return new ArrayList<>(lines);
    }

    public List<Line> of(Kind kind) {
        List<Line> of = new ArrayList<>();
        for (Line line : lines) {
            if (line.kind() == kind)
                of.add(line);
        }
        return of;
    }

    /** How many of each thing were converted, such as {@code forms} or {@code players}. */
    public int count(String what) {
        return counts.getOrDefault(what, 0);
    }

    /** As maps and lists, to write to a file. */
    public Map<String, Object> tree() {
        Map<String, Object> tree = new LinkedHashMap<>();
        tree.put("counts", new LinkedHashMap<>(counts));
        for (Kind kind : Kind.values()) {
            List<String> texts = new ArrayList<>();
            for (Line line : of(kind))
                texts.add(line.where() + ": " + line.what());
            if (!texts.isEmpty())
                tree.put(kind.name().toLowerCase(java.util.Locale.ROOT), texts);
        }
        return tree;
    }
}
