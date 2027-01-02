package kamkeel.npcdbc.core.record;

import kamkeel.npcdbc.core.key.ContentKind;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Resolves a record over its parents and what it embeds. Keeps every result until any record changes. Make it
 * before anything else listens to the source, so that no listener reads an old result.
 */
public final class InheritingResolver implements Resolver, RecordListener {
    /** A form's race. A parent has the same one or none. */
    public static final String RACE = "race";

    private static final Set<ContentKind> EMBEDDABLE = EnumSet.of(ContentKind.AURA, ContentKind.OUTLINE, ContentKind.OVERLAY);

    private final RecordSource source;
    private final Map<RecordId, Resolved> results = new HashMap<>();

    public InheritingResolver(RecordSource source) {
        this.source = source;
        source.listen(this);
    }

    @Override
    public Resolved resolve(RecordId id) {
        Resolved result = results.get(id);
        ContentRecord record = result == null ? source.get(id) : null;
        if (record != null) {
            var build = new Build();
            var root = new Resolved.Node();
            boolean enabled = build.inherit(record, root);
            result = new Resolved(record, enabled, build.problems, root);
            results.put(id, result);
        }
        return result;
    }

    @Override
    public void changed(ContentRecord record) {
        results.clear();
    }

    @Override
    public void removed(RecordId id) {
        results.clear();
    }

    private final class Build {
        private final List<String> problems = new ArrayList<>();
        /** The records being filled in, to notice one that embeds itself. */
        private final Set<RecordId> open = new HashSet<>();

        /** False if the record is disabled. */
        boolean inherit(ContentRecord record, Resolved.Node into) {
            boolean enabled = true;
            LinkedList<ContentRecord> chain = new LinkedList<>();
            Set<RecordId> seen = new HashSet<>();
            seen.add(record.id());
            chain.add(record);
            for (ContentRecord next = record; next.parent() != null; ) {
                ContentRecord parent = source.get(next.parent());
                if (!seen.add(next.parent())) {
                    problem(next, "its parents form a loop");
                    enabled = false;
                    break;
                }
                if (parent == null || parent.kind() != record.kind()) {
                    problem(next, parent == null ? "its parent is missing" : "its parent is of another kind");
                    enabled = false;
                    break;
                }
                chain.addFirst(parent);
                next = parent;
            }

            open.add(record.id());
            for (ContentRecord each : chain) {
                if (each.kind() == ContentKind.FORM) {
                    Value race = each.fields().values().get(RACE);
                    Value inherited = into.get(RACE);
                    if (race != null && inherited != null && !race.equals(inherited))
                        problem(each, "its parent is of another race");
                }
                apply(into, each.fields(), each);
            }
            open.remove(record.id());
            return enabled;
        }

        private void apply(Resolved.Node node, Fields fields, ContentRecord by) {
            fields.values().forEach((name, value) -> node.values().put(name, new Resolved.Property(value, by.id())));
            fields.lists().forEach((name, changes) -> {
                List<Resolved.Entry> entries = node.lists().computeIfAbsent(name, key -> new ArrayList<>());
                changes.forEach(change -> change(name, entries, change, by));
            });
            fields.embeds().forEach((slot, embed) -> embed(node, slot, embed, by));
        }

        private void change(String list, List<Resolved.Entry> entries, EntryChange change, ContentRecord by) {
            int at = indexOf(entries, change.id());
            if (change.type() == EntryChange.Type.ADD) {
                if (at >= 0) {
                    problem(by, list + " already has the entry " + change.id());
                    return;
                }
                var entry = new Resolved.Entry(change.id(), by.id());
                apply(entry.node(), change.fields(), by);
                int place = place(list, entries, change, by);
                entries.add(place < 0 ? entries.size() : place, entry);
            } else if (at < 0) {
                problem(by, list + " no longer has the entry " + change.id());
            } else if (change.type() == EntryChange.Type.REMOVE) {
                entries.remove(at);
            } else {
                Resolved.Entry entry = entries.get(at);
                apply(entry.node(), change.fields(), by);
                if (change.isFirst() || change.afterId() != null) {
                    entries.remove(at);
                    int place = place(list, entries, change, by);
                    entries.add(place < 0 ? at : place, entry);
                }
            }
        }

        /** -1 without a place, or if the entry it goes behind is gone. */
        private int place(String list, List<Resolved.Entry> entries, EntryChange change, ContentRecord by) {
            if (change.isFirst())
                return 0;
            if (change.afterId() == null)
                return -1;
            int other = indexOf(entries, change.afterId());
            if (other < 0) {
                problem(by, list + " no longer has the entry " + change.afterId() + " to place " + change.id() + " behind");
                return -1;
            }
            return other + 1;
        }

        private void embed(Resolved.Node node, String slot, Embed embed, ContentRecord by) {
            if (embed.isNone()) {
                node.embeds().remove(slot);
                node.removed().add(slot);
                return;
            }
            if (embed.target() != null) {
                node.embeds().remove(slot);
                node.removed().remove(slot);
                Resolved.Embedded embedded = embedded(slot, embed.target(), by);
                if (embedded == null)
                    return;
                node.embeds().put(slot, embedded);
            }
            Resolved.Embedded embedded = node.embeds().get(slot);
            if (embedded == null) {
                problem(by, "it overrides " + slot + ", which holds nothing");
                return;
            }
            boolean opened = open.add(embedded.target());
            apply(embedded.node(), embed.overrides(), by);
            if (opened)
                open.remove(embedded.target());
        }

        private Resolved.Embedded embedded(String slot, RecordId target, ContentRecord by) {
            ContentRecord record = source.get(target);
            if (record == null) {
                problem(by, "the record in " + slot + " is missing");
            } else if (!EMBEDDABLE.contains(record.kind())) {
                problem(by, slot + " holds a " + record.kind().getName() + ", which can't be embedded");
            } else if (open.contains(target)) {
                problem(by, "the record in " + slot + " would contain itself");
            } else {
                var inner = new Resolved.Node();
                if (inherit(record, inner))
                    return new Resolved.Embedded(record, inner);
                problem(by, "the record in " + slot + " is disabled");
            }
            return null;
        }

        private int indexOf(List<Resolved.Entry> entries, String id) {
            for (int i = 0; i < entries.size(); i++) {
                if (entries.get(i).id().equals(id))
                    return i;
            }
            return -1;
        }

        private void problem(ContentRecord record, String what) {
            problems.add(record.kind().getName() + " " + record.key() + ": " + what);
        }
    }
}
