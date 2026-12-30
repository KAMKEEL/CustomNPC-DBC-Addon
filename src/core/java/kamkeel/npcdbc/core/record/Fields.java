package kamkeel.npcdbc.core.record;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
        for (Map.Entry<String, List<EntryChange>> list : builder.lists.entrySet())
            copy.put(list.getKey(), Collections.unmodifiableList(new ArrayList<>(list.getValue())));
        lists = Collections.unmodifiableMap(copy);
        embeds = Collections.unmodifiableMap(new LinkedHashMap<>(builder.embeds));
    }

    public static Builder builder() {
        return new Builder();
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
        Builder builder = new Builder();
        builder.values.putAll(values);
        builder.values.putAll(later.values);
        for (Map.Entry<String, List<EntryChange>> list : lists.entrySet())
            builder.lists.put(list.getKey(), new ArrayList<>(list.getValue()));
        for (Map.Entry<String, List<EntryChange>> list : later.lists.entrySet())
            builder.lists.computeIfAbsent(list.getKey(), name -> new ArrayList<>()).addAll(list.getValue());
        builder.embeds.putAll(embeds);
        for (Map.Entry<String, Embed> embed : later.embeds.entrySet())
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

        public Fields build() {
            return new Fields(this);
        }
    }
}
