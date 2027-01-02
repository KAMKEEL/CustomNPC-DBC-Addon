package kamkeel.npcdbc.core.record;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * What a record, a list entry or an override says: only its own changes. Immutable.
 */
public final class Fields {
    public static final Fields EMPTY = new Builder().build();

    private final Map<String, Value> values;
    private final Map<String, List<EntryChange>> lists;
    private final Map<String, Embed> embeds;

    private Fields(Builder builder) {
        values = Collections.unmodifiableMap(new LinkedHashMap<>(builder.values));
        Map<String, List<EntryChange>> copy = new LinkedHashMap<>();
        for (var list : builder.lists.entrySet())
            copy.put(list.getKey(), Collections.unmodifiableList(new ArrayList<>(list.getValue())));
        lists = Collections.unmodifiableMap(copy);
        embeds = Collections.unmodifiableMap(new LinkedHashMap<>(builder.embeds));
    }

    public static Builder builder() {
        return new Builder();
    }

    /** A builder that starts with these changes, for an editor to change them. */
    public Builder toBuilder() {
        var builder = new Builder();
        builder.values.putAll(values);
        for (var list : lists.entrySet())
            builder.lists.put(list.getKey(), new ArrayList<>(list.getValue()));
        builder.embeds.putAll(embeds);
        return builder;
    }

    public boolean isEmpty() {
        return values.isEmpty() && lists.isEmpty() && embeds.isEmpty();
    }

    public Map<String, Value> values() {
        return values;
    }

    /** Each list's changes, applied in order to the inherited list. */
    public Map<String, List<EntryChange>> lists() {
        return lists;
    }

    public Map<String, Embed> embeds() {
        return embeds;
    }

    /** One set of changes that does what these and then {@code later} do. */
    public Fields then(Fields later) {
        var builder = new Builder();
        builder.values.putAll(values);
        builder.values.putAll(later.values);
        for (var list : lists.entrySet())
            builder.lists.put(list.getKey(), new ArrayList<>(list.getValue()));
        for (var list : later.lists.entrySet())
            builder.lists.computeIfAbsent(list.getKey(), name -> new ArrayList<>()).addAll(list.getValue());
        builder.embeds.putAll(embeds);
        for (var embed : later.embeds.entrySet())
            builder.embeds.merge(embed.getKey(), embed.getValue(), Embed::then);
        return builder.build();
    }

    /** Adds every embed target in here, also those inside list entries and overrides. */
    void addEmbedded(Collection<RecordId> to) {
        for (List<EntryChange> list : lists.values())
            list.forEach(change -> change.fields().addEmbedded(to));
        for (Embed embed : embeds.values()) {
            if (embed.target() != null)
                to.add(embed.target());
            embed.overrides().addEmbedded(to);
        }
    }

    public static final class Builder {
        private final Map<String, Value> values = new LinkedHashMap<>();
        private final Map<String, List<EntryChange>> lists = new LinkedHashMap<>();
        private final Map<String, Embed> embeds = new LinkedHashMap<>();

        public Builder set(String name, Value value) {
            values.put(name, value);
            return this;
        }

        public Builder change(String list, EntryChange change) {
            lists.computeIfAbsent(list, name -> new ArrayList<>()).add(change);
            return this;
        }

        public Builder embed(String slot, Embed embed) {
            embeds.put(slot, embed);
            return this;
        }

        /** Takes the value out, so that it is inherited again. */
        public Builder reset(String name) {
            values.remove(name);
            return this;
        }

        /** Drops everything said about the slot, so that it is inherited again. */
        public Builder resetEmbed(String slot) {
            embeds.remove(slot);
            return this;
        }

        /**
         * Changes what is overridden in the embedded record, keeping which record it is. Nothing is left of it if
         * that names no record and overrides nothing.
         */
        public Builder editEmbed(String slot, UnaryOperator<Fields> edit) {
            Embed embed = embeds.get(slot);
            if (embed != null && embed.isNone())
                throw new IllegalStateException(slot + " is empty here");
            Fields overrides = edit.apply(embed == null ? Fields.EMPTY : embed.overrides());
            if (embed != null && embed.target() != null)
                embeds.put(slot, Embed.of(embed.target(), overrides));
            else if (overrides.isEmpty())
                embeds.remove(slot);
            else
                embeds.put(slot, Embed.override(overrides));
            return this;
        }

        /** Drops every change to the entry: an inherited one is as the parent has it, an added one is gone. */
        public Builder resetEntry(String list, String id) {
            List<EntryChange> changes = lists.get(list);
            if (changes == null)
                return this;
            EntryChange own = collapse(changes, id);
            if (own != null) {
                changes.remove(own);
                // What was placed behind this entry takes its place, or it would follow it back or be lost with it.
                if (own.isPlaced())
                    changes.replaceAll(change -> id.equals(change.afterId()) ? change.placedAs(own) : change);
            }
            if (changes.isEmpty())
                lists.remove(list);
            return this;
        }

        /** Changes an entry's fields, one of this record's own or an inherited one. */
        public Builder editEntry(String list, String id, UnaryOperator<Fields> edit) {
            List<EntryChange> changes = lists.computeIfAbsent(list, name -> new ArrayList<>());
            EntryChange own = collapse(changes, id);
            if (own != null && own.type() == EntryChange.Type.REMOVE)
                throw new IllegalStateException(list + " " + id + " is removed here");
            EntryChange changed = own == null ? EntryChange.edit(id, edit.apply(Fields.EMPTY))
                : own.withFields(edit.apply(own.fields()));
            boolean says = changed.type() == EntryChange.Type.ADD || changed.isPlaced() || !changed.fields().isEmpty();
            if (own == null && says)
                changes.add(changed);
            else if (own != null && says)
                changes.set(changes.indexOf(own), changed);
            else if (own != null)
                changes.remove(own);
            if (changes.isEmpty())
                lists.remove(list);
            return this;
        }

        /** Takes an entry out of the list, whether this record added it or inherits it. */
        public Builder removeEntry(String list, String id) {
            List<EntryChange> changes = lists.computeIfAbsent(list, name -> new ArrayList<>());
            EntryChange own = collapse(changes, id);
            boolean added = own != null && own.type() == EntryChange.Type.ADD;
            resetEntry(list, id);
            if (!added)
                lists.computeIfAbsent(list, name -> new ArrayList<>()).add(EntryChange.remove(id));
            return this;
        }

        /**
         * Puts the list in a new order. Only the entries that moved, and the added ones, are given a place, so that
         * the others still follow the parent.
         *
         * @param inherited the parent's entries in its order
         * @param order     every entry the list has with these changes, as it should be
         */
        public Builder orderEntries(String list, List<String> inherited, List<String> order) {
            List<EntryChange> changes = lists.computeIfAbsent(list, name -> new ArrayList<>());
            new ArrayList<>(changes).forEach(change -> collapse(changes, change.id()));
            Map<String, EntryChange> own = new LinkedHashMap<>();
            changes.forEach(change -> own.put(change.id(), change));
            Set<String> wanted = new HashSet<>(order);
            Set<String> expected = new HashSet<>(inherited);
            own.values().forEach(change -> {
                if (change.type() == EntryChange.Type.ADD)
                    expected.add(change.id());
                else if (change.type() == EntryChange.Type.REMOVE)
                    expected.remove(change.id());
            });
            if (wanted.size() != order.size() || !wanted.equals(expected))
                throw new IllegalArgumentException("The order of " + list + " has to name " + expected + " once each");

            Set<String> stay = longestInOrder(inherited, order);
            List<EntryChange> result = new ArrayList<>();
            // Removals, and edits of entries the parent no longer has, which stay in case they return.
            own.values().stream().filter(change -> !wanted.contains(change.id())).forEach(result::add);
            String before = null;
            for (String id : order) {
                EntryChange change = own.get(id);
                Fields fields = change == null ? Fields.EMPTY : change.fields();
                boolean added = change != null && change.type() == EntryChange.Type.ADD;
                if (added || !stay.contains(id)) {
                    EntryChange placed = added ? EntryChange.add(id, fields) : EntryChange.edit(id, fields);
                    result.add(before == null ? placed.first() : placed.after(before));
                } else if (!fields.isEmpty()) {
                    result.add(EntryChange.edit(id, fields));
                }
                before = id;
            }
            if (result.isEmpty())
                lists.remove(list);
            else
                lists.put(list, result);
            return this;
        }

        /** Joins the changes to one entry into one, where the first was. Null without any. */
        private static EntryChange collapse(List<EntryChange> changes, String id) {
            EntryChange joined = null;
            int at = -1;
            for (int i = 0; i < changes.size(); i++) {
                EntryChange change = changes.get(i);
                if (!change.id().equals(id))
                    continue;
                if (joined == null) {
                    joined = change;
                    at = i;
                    continue;
                }
                if (change.type() == EntryChange.Type.EDIT && joined.type() != EntryChange.Type.REMOVE) {
                    EntryChange fields = joined.withFields(joined.fields().then(change.fields()));
                    joined = change.isPlaced() ? fields.placedAs(change) : fields;
                } else if (change.type() != EntryChange.Type.EDIT) {
                    joined = change;
                }
                changes.remove(i--);
            }
            if (joined != null)
                changes.set(at, joined);
            return joined;
        }

        /** The most inherited entries that are already in the wanted order among themselves. */
        private static Set<String> longestInOrder(List<String> inherited, List<String> order) {
            int[][] length = new int[inherited.size() + 1][order.size() + 1];
            for (int i = inherited.size() - 1; i >= 0; i--) {
                for (int j = order.size() - 1; j >= 0; j--) {
                    length[i][j] = inherited.get(i).equals(order.get(j)) ? length[i + 1][j + 1] + 1
                        : Math.max(length[i + 1][j], length[i][j + 1]);
                }
            }
            Set<String> found = new HashSet<>();
            for (int i = 0, j = 0; i < inherited.size() && j < order.size(); ) {
                if (inherited.get(i).equals(order.get(j))) {
                    found.add(inherited.get(i));
                    i++;
                    j++;
                } else if (length[i + 1][j] >= length[i][j + 1]) {
                    i++;
                } else {
                    j++;
                }
            }
            return found;
        }

        public Fields build() {
            return new Fields(this);
        }
    }
}
