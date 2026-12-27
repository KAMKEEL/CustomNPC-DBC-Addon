package kamkeel.npcdbc.core.legacy;

import kamkeel.npcdbc.core.key.ResourceKey;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;

public class LegacyKeysTest {
    private final Map<Integer, String> idMap = new HashMap<>();
    private final List<LegacyEntry> entries = new ArrayList<>();

    private LegacyEntry file(String category, String fileName, String savedName, int id) {
        LegacyEntry entry = new LegacyEntry(category, fileName, savedName, id);
        entries.add(entry);
        return entry;
    }

    private LegacyEntry file(String name, int id) {
        return file("", name, name, id);
    }

    private LegacyKeys assign() {
        LegacyKeys keys = new LegacyKeys("form", entries, idMap);
        List<LegacyEntry> reversed = new ArrayList<>(entries);
        Collections.reverse(reversed);
        LegacyKeys again = new LegacyKeys("form", reversed, idMap);
        for (LegacyEntry entry : entries)
            assertEquals(keys.keyOf(entry), again.keyOf(entry));
        assertEquals(keys.knownIds(), again.knownIds());
        for (int id : keys.knownIds())
            assertEquals(keys.keyOf(id), again.keyOf(id));
        return keys;
    }

    private static void assertKey(String name, ResourceKey key) {
        assertEquals(ResourceKey.custom(name), key);
    }

    @Test
    public void healthyFilesKeepTheirIds() {
        idMap.put(1, "Super Form");
        idMap.put(2, "other");
        file("Super Form", 1);
        file("category", "other", "other", 2);
        LegacyKeys keys = assign();
        assertKey("super_form", keys.keyOf(1));
        assertKey("other", keys.keyOf(2));
        assertNull(keys.keyOf(3));
        assertNull(keys.keyOf(-1));
    }

    @Test
    public void copyDoesNotTakeTheOriginalsId() {
        idMap.put(1, "original");
        LegacyEntry copy = file("", "a_copy", "original", 1);
        file("original", 1);
        LegacyKeys keys = assign();
        assertKey("original", keys.keyOf(1));
        assertKey("a_copy", keys.keyOf(copy));
    }

    @Test
    public void copyDoesNotTakeTheOriginalsIdWithoutAMap() {
        file("", "a_copy", "original", 1);
        file("original", 1);
        assertKey("original", assign().keyOf(1));
    }

    @Test
    public void renamedFileKeepsItsId() {
        idMap.put(5, "old_name");
        file("", "new_name", "old_name", 5);
        assertKey("new_name", assign().keyOf(5));
    }

    @Test
    public void unrelatedFileDoesNotTakeAMissingEntrysId() {
        idMap.put(5, "missing");
        LegacyEntry foreign = file("downloaded", 5);
        LegacyKeys keys = assign();
        assertNull(keys.keyOf(5));
        assertKey("downloaded", keys.keyOf(foreign));
    }

    @Test
    public void mapWinsOverAnOutdatedIdInTheFile() {
        idMap.put(1, "original");
        idMap.put(8, "copy");
        file("original", 1);
        file("copy", 1);
        LegacyKeys keys = assign();
        assertKey("original", keys.keyOf(1));
        assertKey("copy", keys.keyOf(8));
    }

    @Test
    public void copyInACategoryWinsLikeIn121() {
        idMap.put(8, "copy");
        LegacyEntry root = file("copy", 8);
        LegacyEntry inCategory = file("category", "copy", "copy", 8);
        LegacyKeys keys = assign();
        assertEquals(keys.keyOf(inCategory), keys.keyOf(8));
        assertNotEquals(keys.keyOf(root), keys.keyOf(8));
        assertKey("copy", keys.keyOf(8));
    }

    @Test
    public void namesThatBecomeTheSameKeyAreNumberedByOldId() {
        idMap.put(1, "Forma É");
        idMap.put(2, "forma e");
        file("forma e", 2);
        file("Forma É", 1);
        LegacyKeys keys = assign();
        assertKey("forma_e", keys.keyOf(1));
        assertKey("forma_e_2", keys.keyOf(2));
    }

    @Test
    public void unusableNamesUseTheOldId() {
        idMap.put(12, "超サイヤ人");
        file("超サイヤ人", 12);
        LegacyEntry withoutId = file("界王拳", LegacyEntry.NO_ID);
        LegacyKeys keys = assign();
        assertKey("form_12", keys.keyOf(12));
        assertKey("form", keys.keyOf(withoutId));
    }

    @Test
    public void entriesWithoutAnIdStillGetKeys() {
        LegacyEntry first = file("a", LegacyEntry.NO_ID);
        LegacyEntry second = file("category", "a", "a", LegacyEntry.NO_ID);
        LegacyKeys keys = assign();
        assertEquals(Collections.emptySet(), keys.knownIds());
        assertEquals(Arrays.asList(ResourceKey.custom("a"), ResourceKey.custom("a_2")), Arrays.asList(keys.keyOf(first), keys.keyOf(second)));
    }
}
