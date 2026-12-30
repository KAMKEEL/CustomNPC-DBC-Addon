package kamkeel.npcdbc.core.record;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import org.junit.Test;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class InheritingResolverTest {
    private final RecordStore store = new RecordStore();
    private final Resolver resolver = new InheritingResolver(store);

    private ContentRecord put(ContentKind kind, String name, RecordId parent, Fields.Builder fields) {
        ContentRecord record = new ContentRecord(RecordId.random(), kind, ResourceKey.custom(name), parent, fields.build());
        store.put(record);
        return record;
    }

    private ContentRecord form(String name, ContentRecord parent, Fields.Builder fields) {
        return put(ContentKind.FORM, name, parent == null ? null : parent.id(), fields);
    }

    private static Fields.Builder fields() {
        return Fields.builder();
    }

    private static Fields.Builder value(String name, Object value) {
        return fields().set(name, Value.constant(value));
    }

    private Resolved resolve(ContentRecord record) {
        return resolver.resolve(record.id());
    }

    private static String entries(Resolved.Node node) {
        return node.lists().get("l").stream().map(Resolved.Entry::id).collect(Collectors.joining());
    }

    private static String text(Resolved.Node node) {
        StringBuilder text = new StringBuilder("{");
        node.values().forEach((name, property) -> text.append(name).append('=').append(property.value()).append(';'));
        node.lists().forEach((name, list) -> {
            text.append(name).append('[');
            list.forEach(entry -> text.append(entry.id()).append(text(entry.node())));
            text.append(']');
        });
        node.embeds().forEach((slot, embedded) -> text.append(slot).append(':').append(embedded.target()).append(text(embedded.node())));
        return text.append('}').toString();
    }

    private static void assertProblem(Resolved resolved, String part) {
        List<String> problems = resolved.problems();
        assertTrue(problems.toString(), problems.stream().anyMatch(problem -> problem.contains(part)));
    }

    @Test
    public void valuesAreInheritedOverriddenAndAdded() {
        ContentRecord base = form("base", null, value("str", 1).set("dex", Value.constant(2)));
        ContentRecord child = form("child", base, value("dex", 3).set("wil", Value.constant(4)));
        ContentRecord grandchild = form("grandchild", child, value("str", 5));

        Resolved resolved = resolve(grandchild);

        assertTrue(resolved.enabled());
        assertTrue(resolved.problems().isEmpty());
        assertEquals(Value.constant(5), resolved.root().get("str"));
        assertEquals(Value.constant(3), resolved.root().get("dex"));
        assertEquals(Value.constant(4), resolved.root().get("wil"));
        assertEquals(grandchild.id(), resolved.root().values().get("str").from());
        assertEquals(child.id(), resolved.root().values().get("dex").from());
        assertNull(resolver.resolve(RecordId.random()));
    }

    @Test
    public void listEntriesCanBeEditedInsertedRemovedAndMoved() {
        ContentRecord base = form("base", null, fields()
            .change("l", EntryChange.add("a", value("x", 1).build()))
            .change("l", EntryChange.add("b", Fields.EMPTY))
            .change("l", EntryChange.add("c", Fields.EMPTY)));
        ContentRecord child = form("child", base, fields()
            .change("l", EntryChange.edit("a", value("y", 2).build()))
            .change("l", EntryChange.add("d", Fields.EMPTY).after("a"))
            .change("l", EntryChange.add("e", Fields.EMPTY).first())
            .change("l", EntryChange.remove("b"))
            .change("l", EntryChange.edit("c", Fields.EMPTY).after("e")));

        Resolved resolved = resolve(child);

        assertEquals("ecad", entries(resolved.root()));
        Resolved.Entry a = resolved.root().lists().get("l").get(2);
        assertEquals(base.id(), a.from());
        assertEquals(base.id(), a.node().values().get("x").from());
        assertEquals(child.id(), a.node().values().get("y").from());
        assertEquals("abc", entries(resolve(base).root()));
        assertTrue(resolved.problems().isEmpty());
    }

    @Test
    public void changesToEntriesTheParentDroppedAreSkippedAndReported() {
        ContentRecord base = form("base", null, fields().change("l", EntryChange.add("k", Fields.EMPTY)));
        ContentRecord child = form("child", base, fields()
            .change("l", EntryChange.edit("gone", value("x", 1).build()))
            .change("l", EntryChange.remove("removed"))
            .change("l", EntryChange.add("n", Fields.EMPTY).after("anchor"))
            .change("l", EntryChange.edit("k", Fields.EMPTY).after("anchor"))
            .change("l", EntryChange.add("k", Fields.EMPTY)));

        Resolved resolved = resolve(child);

        assertTrue(resolved.enabled());
        assertEquals("kn", entries(resolved.root()));
        assertEquals(5, resolved.problems().size());
        assertProblem(resolved, "gone");
    }

    @Test
    public void embeddedRecordsTakeOverridesFromTheParentThenTheChild() {
        ContentRecord outline = put(ContentKind.OUTLINE, "line", null, value("width", 1));
        ContentRecord aura = put(ContentKind.AURA, "glow", null, value("color", "red")
            .set("size", Value.constant(1)).set("speed", Value.constant(1))
            .embed("outline", Embed.of(outline.id(), Fields.EMPTY)));
        ContentRecord base = form("base", null, fields().embed("aura", Embed.of(aura.id(),
            value("color", "blue").set("size", Value.constant(2)).build())));
        ContentRecord child = form("child", base, fields().embed("aura", Embed.override(
            value("color", "green").embed("outline", Embed.override(value("width", 9).build())).build())));

        Resolved.Node inChild = resolve(child).root().embeds().get("aura").node();

        assertEquals(Value.constant("green"), inChild.get("color"));
        assertEquals(Value.constant(2), inChild.get("size"));
        assertEquals(Value.constant(1), inChild.get("speed"));
        assertEquals(child.id(), inChild.values().get("color").from());
        assertEquals(base.id(), inChild.values().get("size").from());
        assertEquals(aura.id(), inChild.values().get("speed").from());
        assertEquals(Value.constant(9), inChild.embeds().get("outline").node().get("width"));
        assertEquals(Value.constant(1), resolve(aura).root().embeds().get("outline").node().get("width"));
        assertEquals(Value.constant("blue"), resolve(base).root().embeds().get("aura").node().get("color"));
    }

    @Test
    public void namingATargetStartsOverAndNoneTakesAway() {
        ContentRecord red = put(ContentKind.AURA, "red", null, value("color", "red"));
        ContentRecord other = put(ContentKind.AURA, "other", null, value("color", "other"));
        ContentRecord base = form("base", null, fields().embed("aura", Embed.of(red.id(), value("size", 2).build())));
        ContentRecord swapped = form("swapped", base, fields().embed("aura", Embed.of(other.id(), Fields.EMPTY)));
        ContentRecord bare = form("bare", base, fields().embed("aura", Embed.none()));

        assertNull(resolve(swapped).root().embeds().get("aura").node().get("size"));
        assertEquals(other.id(), resolve(swapped).root().embeds().get("aura").target());
        assertTrue(resolve(bare).root().embeds().isEmpty());
    }

    @Test
    public void aBadEmbedIsLeftOutAndTheRecordStaysEnabled() {
        ContentRecord skill = put(ContentKind.SKILL, "skill", null, fields());
        ContentRecord orphan = put(ContentKind.AURA, "orphan", RecordId.random(), fields());
        ContentRecord form = form("base", null, fields()
            .embed("missing", Embed.of(RecordId.random(), Fields.EMPTY))
            .embed("wrong", Embed.of(skill.id(), Fields.EMPTY))
            .embed("broken", Embed.of(orphan.id(), Fields.EMPTY))
            .embed("nothing", Embed.override(value("x", 1).build())));

        Resolved resolved = resolve(form);

        assertTrue(resolved.enabled());
        assertTrue(resolved.root().embeds().isEmpty());
        assertProblem(resolved, "missing");
        assertProblem(resolved, "can't be embedded");
        assertProblem(resolved, "disabled");
        assertProblem(resolved, "holds nothing");
    }

    @Test
    public void loopsAreRefusedByTheStoreAndSurvivedByTheResolver() {
        RecordId first = RecordId.random();
        RecordId second = RecordId.random();
        ContentRecord a = new ContentRecord(first, ContentKind.AURA, ResourceKey.custom("a"), null,
            fields().embed("in", Embed.of(second, Fields.EMPTY)).build());
        ContentRecord embedsBack = new ContentRecord(second, ContentKind.AURA, ResourceKey.custom("b"), null,
            fields().change("l", EntryChange.add("e", fields().embed("in", Embed.of(first, Fields.EMPTY)).build())).build());
        store.put(a);
        assertThrows(IllegalArgumentException.class, () -> store.put(embedsBack));
        assertThrows(IllegalArgumentException.class, () -> store.put(embedsBack.withFields(Fields.EMPTY).withParent(first)));

        RecordMirror mirror = new RecordMirror();
        mirror.changed(a);
        mirror.changed(embedsBack);
        Resolved embedded = new InheritingResolver(mirror).resolve(first);
        assertTrue(embedded.enabled());
        assertProblem(embedded, "contain itself");

        mirror.changed(a.withParent(second));
        mirror.changed(embedsBack.withParent(first));
        Resolved inherited = new InheritingResolver(mirror).resolve(first);
        assertFalse(inherited.enabled());
        assertProblem(inherited, "loop");
    }

    @Test
    public void aMissingParentDisablesAllBelowIt() {
        ContentRecord base = form("base", null, value("a", 1));
        ContentRecord child = form("child", base, value("b", 2));
        ContentRecord grandchild = form("grandchild", child, value("c", 3));
        assertTrue(resolve(grandchild).enabled());

        store.unload(base.id());

        assertFalse(resolve(child).enabled());
        assertFalse(resolve(grandchild).enabled());
        assertProblem(resolve(grandchild), "missing");
        assertEquals(Value.constant(2), resolve(grandchild).root().get("b"));
        assertEquals(2, store.all().size());
    }

    @Test
    public void linksAreNotInheritedThrough() {
        ContentRecord next = form("next", null, value("str", 9));
        ContentRecord base = form("base", null, fields().set("next", Value.reference(next.id())));

        assertEquals(Value.reference(next.id()), resolve(base).root().get("next"));
        assertNull(resolve(base).root().get("str"));
    }

    @Test
    public void aParentOfAnotherRaceIsReported() {
        ContentRecord base = form("base", null, value(InheritingResolver.RACE, 1));
        ContentRecord other = form("other", base, value(InheritingResolver.RACE, 2));
        ContentRecord same = form("same", base, value(InheritingResolver.RACE, 1));
        ContentRecord none = form("none", form("plain", null, fields()), value(InheritingResolver.RACE, 2));

        assertProblem(resolve(other), "race");
        assertTrue(resolve(other).enabled());
        assertTrue(resolve(same).problems().isEmpty());
        assertTrue(resolve(none).problems().isEmpty());
    }

    @Test
    public void childrenLookTheSameAfterTheirParentIsDeleted() {
        for (ChildPolicy policy : new ChildPolicy[]{ChildPolicy.PROMOTE, ChildPolicy.TO_GRANDPARENT}) {
            RecordStore store = new RecordStore();
            Resolver resolver = new InheritingResolver(store);
            ContentRecord red = new ContentRecord(RecordId.random(), ContentKind.AURA, ResourceKey.custom("red"), null, value("color", "red").build());
            ContentRecord blue = new ContentRecord(RecordId.random(), ContentKind.AURA, ResourceKey.custom("blue"), null, value("color", "blue").build());
            ContentRecord root = new ContentRecord(RecordId.random(), ContentKind.FORM, ResourceKey.custom("root"), null, value("a", 1)
                .change("l", EntryChange.add("x", Fields.EMPTY)).change("l", EntryChange.add("y", Fields.EMPTY))
                .embed("aura", Embed.of(red.id(), value("size", 2).build())).embed("other", Embed.of(red.id(), Fields.EMPTY)).build());
            ContentRecord middle = new ContentRecord(RecordId.random(), ContentKind.FORM, ResourceKey.custom("middle"), root.id(), value("a", 2)
                .change("l", EntryChange.edit("y", value("v", 1).build()).first()).change("l", EntryChange.remove("x"))
                .embed("aura", Embed.override(value("size", 3).build())).embed("other", Embed.none()).build());
            ContentRecord child = new ContentRecord(RecordId.random(), ContentKind.FORM, ResourceKey.custom("child"), middle.id(), value("b", 3)
                .change("l", EntryChange.add("x", value("v", 2).build()).after("y"))
                .embed("aura", Embed.override(value("speed", 4).build())).embed("other", Embed.of(blue.id(), Fields.EMPTY)).build());
            for (ContentRecord record : new ContentRecord[]{red, blue, root, middle, child})
                store.put(record);
            String before = text(resolver.resolve(child.id()).root());

            store.delete(middle.id(), policy);

            assertEquals(before, text(resolver.resolve(child.id()).root()));
            assertTrue(resolver.resolve(child.id()).problems().isEmpty());
        }
    }

    @Test
    public void anEmbeddedRecordBringsWhatItInherits() {
        ContentRecord plain = put(ContentKind.AURA, "plain", null, value("color", "red").set("size", Value.constant(1)));
        ContentRecord big = put(ContentKind.AURA, "big", plain.id(), value("size", 5));
        ContentRecord form = form("base", null, fields().embed("aura", Embed.of(big.id(), value("speed", 2).build())));

        Resolved.Node aura = resolve(form).root().embeds().get("aura").node();

        assertEquals(Value.constant("red"), aura.get("color"));
        assertEquals(Value.constant(5), aura.get("size"));
        assertEquals(Value.constant(2), aura.get("speed"));
    }

    @Test
    public void aLoopThroughOnlyAnOverrideIsRefused() {
        ContentRecord inner = put(ContentKind.AURA, "inner", null, fields());
        ContentRecord outer = put(ContentKind.AURA, "outer", null, fields().embed("in", Embed.of(inner.id(), Fields.EMPTY)));
        Fields back = fields().embed("in", Embed.override(fields().embed("x", Embed.of(outer.id(), Fields.EMPTY)).build())).build();

        assertThrows(IllegalArgumentException.class, () -> store.put(inner.withFields(back)));
    }

    @Test
    public void aParentOfAnotherKindDisables() {
        ContentRecord aura = put(ContentKind.AURA, "aura", null, value("a", 1));
        ContentRecord form = new ContentRecord(RecordId.random(), ContentKind.FORM, ResourceKey.custom("f"), aura.id(), Fields.EMPTY);
        RecordMirror mirror = new RecordMirror();
        mirror.changed(aura);
        mirror.changed(form);

        Resolved resolved = new InheritingResolver(mirror).resolve(form.id());

        assertFalse(resolved.enabled());
        assertNull(resolved.root().get("a"));
        assertProblem(resolved, "another kind");
    }

    @Test
    public void resultsAreKeptUntilSomethingChanges() {
        ContentRecord base = form("base", null, value("a", 1));
        ContentRecord child = form("child", base, fields());
        Resolved first = resolve(child);
        assertSame(first, resolve(child));

        store.put(base.withFields(value("a", 2).build()));

        assertNotSame(first, resolve(child));
        assertEquals(Value.constant(2), resolve(child).root().get("a"));
    }
}
