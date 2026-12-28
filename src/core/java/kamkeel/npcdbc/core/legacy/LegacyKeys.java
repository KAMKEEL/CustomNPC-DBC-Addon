package kamkeel.npcdbc.core.legacy;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.KeyNames;
import kamkeel.npcdbc.core.key.ResourceKey;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Gives every 1.2.1 entry of one kind its permanent key, and tells which entry each old ID meant.
 * The same files always give the same result, whatever order they are passed in.
 */
public final class LegacyKeys {
    // Close to the order in which Windows lists files, which decides what 1.2.1 loads last.
    private static final Comparator<String> FILE_ORDER = Comparator.comparing((String name) -> name.toUpperCase(Locale.ROOT)).thenComparing(Comparator.naturalOrder());

    private final SortedMap<Integer, LegacyEntry> owners = new TreeMap<>();
    private final Map<LegacyEntry, ResourceKey> keys = new LinkedHashMap<>();
    private final SortedMap<Integer, String> missing;

    /**
     * @param entries    every file 1.2.1 would load for that kind
     * @param idMap      ID to name, from the .dat map of that kind; empty if it cannot be read
     * @param currentMap false if the map came from the older .dat_old, which may miss the latest changes
     */
    public LegacyKeys(ContentKind kind, Collection<LegacyEntry> entries, Map<Integer, String> idMap, boolean currentMap) {
        List<LegacyEntry> sorted = new ArrayList<>(entries);
        sorted.sort(Comparator.comparing((LegacyEntry entry) -> entry.category, FILE_ORDER).thenComparing(entry -> entry.fileName, FILE_ORDER));
        missing = new TreeMap<>(idMap);
        findOwners(sorted, new TreeMap<>(idMap), currentMap);
        missing.keySet().removeAll(owners.keySet());
        assignKeys(kind.getName(), sorted);
    }

    private void findOwners(List<LegacyEntry> sorted, SortedMap<Integer, String> idMap, boolean currentMap) {
        // When a file and its copy in a category share an ID, 1.2.1 keeps the one it loads last.
        for (LegacyEntry entry : sorted)
            if (entry.fileName.equals(idMap.get(entry.savedId)))
                owners.put(entry.savedId, entry);

        Set<LegacyEntry> confirmed = new HashSet<>(owners.values());
        for (LegacyEntry entry : sorted)
            if (!confirmed.contains(entry))
                idMap.forEach((id, name) -> {
                    if (name.equals(entry.fileName))
                        owners.putIfAbsent(id, entry);
                });

        // Renamed by hand: the map and the text inside the file still have the old name.
        for (LegacyEntry entry : sorted)
            if (entry.savedName.equals(idMap.get(entry.savedId)))
                owners.putIfAbsent(entry.savedId, entry);

        List<LegacyEntry> originalsFirst = new ArrayList<>(sorted);
        originalsFirst.sort(Comparator.comparing(entry -> !entry.fileName.equals(entry.savedName)));
        for (LegacyEntry entry : originalsFirst)
            if (entry.savedId > LegacyEntry.NO_ID && !idMap.containsKey(entry.savedId))
                owners.putIfAbsent(entry.savedId, entry);

        // Renamed in the game after the older map was written: the file has its new name inside, and that map has never heard of it.
        if (!currentMap)
            for (LegacyEntry entry : sorted)
                if (idMap.containsKey(entry.savedId) && entry.fileName.equals(entry.savedName) && !idMap.containsValue(entry.fileName))
                    owners.putIfAbsent(entry.savedId, entry);
    }

    private void assignKeys(String kind, List<LegacyEntry> sorted) {
        Set<ResourceKey> taken = new HashSet<>();
        owners.forEach((id, entry) -> assignKey(entry, kind + "_" + id, taken));
        for (LegacyEntry entry : sorted)
            assignKey(entry, kind, taken);
    }

    private void assignKey(LegacyEntry entry, String fallback, Set<ResourceKey> taken) {
        if (keys.containsKey(entry))
            return;
        ResourceKey key = KeyNames.unique(KeyNames.from(entry.fileName, fallback), taken::contains);
        taken.add(key);
        keys.put(entry, key);
    }

    public ResourceKey keyOf(LegacyEntry entry) {
        return keys.get(entry);
    }

    /**
     * @return the key of the entry this ID meant in 1.2.1, or null if there is none; see {@link #missing()}
     */
    public ResourceKey keyOf(int id) {
        LegacyEntry owner = owners.get(id);
        return owner == null ? null : keys.get(owner);
    }

    /**
     * @return every old ID that still means something
     */
    public Set<Integer> knownIds() {
        return new LinkedHashSet<>(owners.keySet());
    }

    /**
     * @return IDs the map knows whose file is gone, with the name each one had
     */
    public Map<Integer, String> missing() {
        return Collections.unmodifiableMap(missing);
    }
}
