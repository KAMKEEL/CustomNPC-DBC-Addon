package kamkeel.npcdbc.core.record;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** A record with everything it inherits, as everything that uses records reads it. */
public final class Resolved {
    private final ContentRecord record;
    private final boolean enabled;
    private final List<String> problems;
    private final Node root;
    private final Map<RecordType<?>, Object> typed = new HashMap<>();

    public Resolved(ContentRecord record, boolean enabled, List<String> problems, Node root) {
        this.record = record;
        this.enabled = enabled;
        this.problems = new ArrayList<>(problems);
        this.root = root;
    }

    public ContentRecord record() {
        return record;
    }

    /** False while a parent is missing or the parents form a loop. */
    public boolean enabled() {
        return enabled;
    }

    /** For whoever repairs content: what was skipped, and why it is disabled. */
    public List<String> problems() {
        return Collections.unmodifiableList(problems);
    }

    public Node root() {
        return root;
    }

    /** This record as a typed object, made on first use and kept. Values that don't fit join {@link #problems}. */
    public <T> T as(RecordType<T> type) {
        @SuppressWarnings("unchecked")
        T object = (T) typed.get(type);
        if (object == null) {
            object = type.create(new RecordValues(record, root, type, problems));
            typed.put(type, object);
        }
        return object;
    }

    /** A record, a list entry or an embedded record. A resolver fills it and it is only read afterwards. */
    public static final class Node {
        private final Map<String, Property> values = new LinkedHashMap<>();
        private final Map<String, List<Entry>> lists = new LinkedHashMap<>();
        private final Map<String, Embedded> embeds = new LinkedHashMap<>();
        private final Set<String> removed = new LinkedHashSet<>();

        public Map<String, Property> values() {
            return values;
        }

        public Map<String, List<Entry>> lists() {
            return lists;
        }

        public Map<String, Embedded> embeds() {
            return embeds;
        }

        /** The slots whose embed was taken away, for a node that is laid over another. */
        public Set<String> removed() {
            return removed;
        }

        /** A copy of this node with what {@code over} sets in place of its own. */
        Node under(Node over) {
            var node = new Node();
            node.values.putAll(values);
            node.values.putAll(over.values);
            node.lists.putAll(lists);
            node.lists.putAll(over.lists);
            node.embeds.putAll(embeds);
            node.embeds.keySet().removeAll(over.removed);
            node.embeds.putAll(over.embeds);
            return node;
        }

        /** Null if nothing sets it. */
        public Value get(String name) {
            Property property = values.get(name);
            return property == null ? null : property.value();
        }
    }

    /** @param from the record that set it: the resolved one, one it inherits from, or an embedded one */
    public record Property(Value value, RecordId from) {
    }

    public static final class Entry {
        private final String id;
        private final RecordId from;
        private final Node node = new Node();

        public Entry(String id, RecordId from) {
            this.id = id;
            this.from = from;
        }

        public String id() {
            return id;
        }

        /** The record that added it. */
        public RecordId from() {
            return from;
        }

        public Node node() {
            return node;
        }
    }

    public record Embedded(ContentRecord record, Node node) {
        public RecordId target() {
            return record.id();
        }
    }
}
