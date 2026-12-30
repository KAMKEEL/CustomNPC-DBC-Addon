package kamkeel.npcdbc.core.record;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * A record's own values and added entries, without parents or embeds: enough to test what reads records.
 * The resolver that inherits replaces it.
 */
public final class OwnFieldsResolver implements Resolver {
    private final RecordSource source;

    public OwnFieldsResolver(RecordSource source) {
        this.source = source;
    }

    @Override
    public Resolved resolve(RecordId id) {
        ContentRecord record = source.get(id);
        if (record == null)
            return null;
        Resolved.Node root = new Resolved.Node();
        fill(root, record.fields(), id);
        return new Resolved(record, true, Collections.<String>emptyList(), root);
    }

    private static void fill(Resolved.Node node, Fields fields, RecordId from) {
        fields.values().forEach((name, value) -> node.values().put(name, new Resolved.Property(value, from)));
        for (Map.Entry<String, List<EntryChange>> list : fields.lists().entrySet()) {
            List<Resolved.Entry> entries = new ArrayList<>();
            for (EntryChange change : list.getValue()) {
                if (change.type() != EntryChange.Type.ADD)
                    continue;
                Resolved.Entry entry = new Resolved.Entry(change.id(), from);
                fill(entry.node(), change.fields(), from);
                entries.add(entry);
            }
            node.lists().put(list.getKey(), entries);
        }
    }
}
