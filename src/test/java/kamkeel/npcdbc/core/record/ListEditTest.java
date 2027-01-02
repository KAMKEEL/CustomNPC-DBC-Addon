package kamkeel.npcdbc.core.record;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** An editor's changes to a child's list, as the resolver then sees them. */
public class ListEditTest {
    private final RecordId parent = RecordId.random(), child = RecordId.random();

    private static Fields value(String text) {
        return Fields.builder().set("v", Value.constant(text)).build();
    }

    private static Fields of(String... ids) {
        Fields.Builder fields = Fields.builder();
        for (String id : ids)
            fields.change("l", EntryChange.add(id, value(id)));
        return fields.build();
    }

    /** "id=value" of each entry the child has. */
    private List<String> resolve(Fields parentFields, Fields childFields) {
        RecordStore store = new RecordStore();
        store.put(new ContentRecord(parent, ContentKind.FORM, ResourceKey.custom("parent"), null, parentFields));
        store.put(new ContentRecord(child, ContentKind.FORM, ResourceKey.custom("child"), parent, childFields));
        Resolved resolved = new InheritingResolver(store).resolve(child);
        assertEquals(Collections.emptyList(), resolved.problems());
        List<String> entries = new ArrayList<>();
        for (Resolved.Entry entry : resolved.root().lists().getOrDefault("l", Collections.emptyList()))
            entries.add(entry.id() + "=" + entry.node().get("v").data());
        return entries;
    }

    @Test
    public void entriesAreAddedChangedRemovedAndReset() {
        Fields inherited = of("a", "b", "c");
        Fields own = Fields.EMPTY.toBuilder()
            .editEntry("l", "a", fields -> value("A"))
            .removeEntry("l", "b")
            .change("l", EntryChange.add("d", value("d")))
            .editEntry("l", "d", fields -> value("D"))
            .build();
        assertEquals(Arrays.asList("a=A", "c=c", "d=D"), resolve(inherited, own));
        assertEquals(3, own.lists().get("l").size());

        Fields reset = own.toBuilder().resetEntry("l", "a").resetEntry("l", "b").removeEntry("l", "d").build();
        assertTrue(reset.isEmpty());

        // An edit that takes the last value out leaves the entry to the parent.
        assertTrue(Fields.EMPTY.toBuilder().editEntry("l", "a", fields -> value("A"))
            .editEntry("l", "a", fields -> fields.toBuilder().reset("v").build()).build().isEmpty());
    }

    @Test
    public void onlyWhatMovedIsPlaced() {
        Fields own = Fields.EMPTY.toBuilder()
            .orderEntries("l", Arrays.asList("a", "b", "c", "d"), Arrays.asList("b", "c", "d", "a")).build();
        assertEquals(1, own.lists().get("l").size());
        assertEquals(Arrays.asList("b=b", "c=c", "d=d", "a=a"), resolve(of("a", "b", "c", "d"), own));
        // The others still follow the parent.
        assertEquals(Arrays.asList("c=c", "b=b", "d=d", "a=a"), resolve(of("c", "b", "d", "a"), own));

        Fields back = own.toBuilder()
            .orderEntries("l", Arrays.asList("a", "b", "c", "d"), Arrays.asList("a", "b", "c", "d")).build();
        assertTrue(back.isEmpty());
    }

    @Test(expected = IllegalArgumentException.class)
    public void anOrderNamesEveryEntry() {
        Fields.EMPTY.toBuilder().orderEntries("l", Arrays.asList("a", "b"), Collections.singletonList("a"));
    }

    @Test
    public void anyEditsGiveTheOrderAskedFor() {
        Random random = new Random(8);
        for (int run = 0; run < 3000; run++) {
            String[] base = {"a", "b", "c", "d", "e"};
            List<String> inherited = Arrays.asList(base).subList(0, random.nextInt(base.length + 1));
            Fields parentFields = of(inherited.toArray(new String[0]));
            Fields own = Fields.EMPTY;
            List<String> expected = new ArrayList<>(inherited);
            int added = 0;
            for (int step = 0; step < 8; step++) {
                Fields.Builder builder = own.toBuilder();
                int what = random.nextInt(5);
                if (what == 0) {
                    String id = "n" + added++;
                    builder.change("l", EntryChange.add(id, value(id)));
                    expected.add(id);
                } else if (what == 1 && !expected.isEmpty()) {
                    String id = expected.remove(random.nextInt(expected.size()));
                    builder.removeEntry("l", id);
                } else if (what == 2 && !expected.isEmpty()) {
                    String id = expected.get(random.nextInt(expected.size()));
                    builder.editEntry("l", id, fields -> value(id));
                } else {
                    Collections.shuffle(expected, random);
                    builder.orderEntries("l", inherited, expected);
                }
                own = builder.build();
                List<String> ids = new ArrayList<>();
                for (String entry : resolve(parentFields, own))
                    ids.add(entry.substring(0, entry.indexOf('=')));
                assertEquals("run " + run + " step " + step, expected, ids);
            }
            assertFalse(own.lists().containsKey("l") && own.lists().get("l").isEmpty());
        }
    }
}
