package kamkeel.npcdbc.controllers;

import kamkeel.npcdbc.data.registry.KeyedData;
import kamkeel.npcdbc.data.registry.ResourceKey;
import kamkeel.npcdbc.network.DBCPacketHandler;
import kamkeel.npcdbc.network.packets.get.DBCInfoSyncPacket;
import kamkeel.npcs.network.enums.EnumSyncAction;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;
import noppes.npcs.CustomNpcs;
import noppes.npcs.NBTTags;
import noppes.npcs.LogWriter;
import noppes.npcs.controllers.CategoryManager;
import noppes.npcs.controllers.TagController;
import noppes.npcs.controllers.data.Category;
import noppes.npcs.util.NBTJsonUtil;

import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.zip.GZIPInputStream;

/**
 * Custom entries are saved per world and identified by session int IDs and fixed keys.
 * Built-in entries are registered by code and never saved. Their session IDs are negative, given in registration order.
 */
public abstract class KeyedController<T extends KeyedData> {
    private HashMap<Integer, T> custom = new HashMap<>();
    private final HashMap<ResourceKey, T> customByKey = new HashMap<>();
    private final HashMap<ResourceKey, T> builtIn = new HashMap<>();
    private final HashMap<Integer, T> builtInByID = new HashMap<>();
    private final HashMap<Integer, String> bootOrder = new HashMap<>();
    private int lastUsedID = 0;
    private boolean loaded;

    public CategoryManager categoryManager = new CategoryManager();

    protected abstract T newEntry();

    /**
     * Name of the world folder holding the entry files, also used for the id map file.
     */
    protected abstract String folderName();

    protected abstract String mapListTag();

    protected abstract int syncType();

    /**
     * Called for every custom entry once all of them are loaded, to resolve references to this same controller.
     *
     * @return true if the entry changed and must be rewritten
     */
    protected boolean onLoaded(T entry) {
        return false;
    }

    protected void onCloned(T clone) {
    }

    public void load() {
        loaded = false;
        custom = new HashMap<>();
        customByKey.clear();
        bootOrder.clear();
        lastUsedID = 0;
        LogWriter.info("Loading " + folderName() + "...");

        readMap();
        File dir = getDir();
        if (!dir.exists())
            dir.mkdir();

        categoryManager.loadCategories(dir);
        List<T> dirty = new ArrayList<>();
        loadFromDir(dir, CategoryManager.UNCATEGORIZED_ID, dirty);
        for (Map.Entry<Integer, Category> entry : categoryManager.getCategories().entrySet())
            loadFromDir(categoryManager.getCategoryDir(entry.getKey()), entry.getKey(), dirty);

        // Keys are indexed after every file is read so a legacy file can never take a key saved in another file
        List<T> keyless = new ArrayList<>();
        for (T entry : custom.values()) {
            if (entry.key != null && !customByKey.containsKey(entry.key))
                customByKey.put(entry.key, entry);
            else
                keyless.add(entry);
        }
        for (T entry : keyless) {
            entry.key = uniqueCustomKey(entry.name, entry);
            customByKey.put(entry.key, entry);
            if (!dirty.contains(entry))
                dirty.add(entry);
        }

        for (T entry : custom.values()) {
            if (onLoaded(entry) && !dirty.contains(entry))
                dirty.add(entry);
        }
        for (T entry : dirty)
            writeFile(entry);
        saveMap();
        loaded = true;
        LogWriter.info("Done loading " + folderName() + ".");
    }

    private void loadFromDir(File dir, int catId, List<T> dirty) {
        File[] files = dir.listFiles();
        if (files == null)
            return;

        for (File file : files) {
            if (!file.isFile() || !file.getName().endsWith(".json"))
                continue;
            try {
                T entry = newEntry();
                entry.readFromNBT(NBTJsonUtil.LoadFile(file));
                entry.name = file.getName().substring(0, file.getName().length() - 5);
                if (entry.id == -1)
                    entry.id = getUnusedId();

                int resolvedID = resolveId(entry.id, entry.name);
                if (resolvedID != entry.id) {
                    LogWriter.info("Found " + folderName() + " ID mismatch: " + entry.name + ", new ID: " + resolvedID);
                    entry.id = resolvedID;
                    dirty.add(entry);
                }

                custom.put(entry.id, entry);
                categoryManager.registerItem(entry.id, catId);
            } catch (Exception e) {
                LogWriter.error("Error loading: " + file.getAbsolutePath(), e);
            }
        }
    }

    private int resolveId(int id, String name) {
        while ((bootOrder.containsKey(id) || custom.containsKey(id)) && !name.equals(bootOrder.get(id)))
            id++;
        return id;
    }

    private ResourceKey uniqueCustomKey(String name, T self) {
        ResourceKey key = ResourceKey.custom(name.trim().isEmpty() ? "unnamed" : name);
        while (isKeyTaken(key, self))
            key = ResourceKey.custom(key.name + "_");
        return key;
    }

    private boolean isKeyTaken(ResourceKey key, T self) {
        T owner = customByKey.get(key);
        return (owner != null && owner != self) || builtIn.containsKey(key);
    }

    private void put(T entry) {
        T old = custom.put(entry.id, entry);
        if (old != null && old.key != null)
            customByKey.remove(old.key);
        if (entry.key != null)
            customByKey.put(entry.key, entry);
    }

    private T remove(int id) {
        T old = custom.remove(id);
        if (old != null && old.key != null)
            customByKey.remove(old.key);
        return old;
    }

    public T create(String name) {
        if (hasName(name))
            return get(name);

        T entry = newEntry();
        entry.name = name;
        entry.id = resolveId(getUnusedId(), name);
        return save(entry);
    }

    public T save(T entry) {
        if (entry.key != null && builtIn.get(entry.key) == entry)
            return entry;

        T existing = entry.id < 0 ? null : custom.get(entry.id);
        if (entry.id < 0)
            entry.id = resolveId(getUnusedId(), entry.name);
        if (existing == null || !existing.name.equals(entry.name)) {
            while (hasName(entry.name))
                entry.name += "_";
        }

        if (existing != null && existing.key != null)
            entry.key = existing.key;
        if (entry.key == null || isKeyTaken(entry.key, entry))
            entry.key = uniqueCustomKey(entry.name, entry);

        TagController.validateTagUUIDs(entry.tagUUIDs);
        put(entry);
        saveMap();

        NBTTagCompound compound = writeFile(entry);
        if (compound != null)
            DBCPacketHandler.Instance.sendToAll(new DBCInfoSyncPacket(syncType(), EnumSyncAction.UPDATE, -1, compound));
        return entry;
    }

    private NBTTagCompound writeFile(T entry) {
        File dir = categoryManager.getItemDir(entry.id);
        if (!dir.exists())
            dir.mkdirs();

        File temp = new File(dir, entry.name + ".json_new");
        File file = new File(dir, entry.name + ".json");
        try {
            NBTTagCompound compound = entry.writeToNBT();
            NBTJsonUtil.SaveFile(temp, compound);
            if (file.exists())
                file.delete();
            temp.renameTo(file);
            return compound;
        } catch (Exception e) {
            LogWriter.except(e);
            return null;
        }
    }

    public T clone(int originalId) {
        T original = custom.get(originalId);
        if (original == null)
            return null;

        T clone = newEntry();
        clone.readFromNBT(original.writeToNBT());
        clone.id = getUnusedId();
        clone.key = null;
        onCloned(clone);

        int catId = categoryManager.getItemCategory(originalId);
        if (catId > CategoryManager.UNCATEGORIZED_ID)
            categoryManager.registerItem(clone.id, catId);

        return save(clone);
    }

    public void delete(int id) {
        T removed = remove(id);
        if (removed == null)
            return;

        File file = new File(categoryManager.getItemDir(id), removed.name + ".json");
        if (file.exists())
            file.delete();

        categoryManager.removeItem(id);
        DBCPacketHandler.Instance.sendToAll(new DBCInfoSyncPacket(syncType(), EnumSyncAction.REMOVE, id, new NBTTagCompound()));
        saveMap();
    }

    public void delete(String name) {
        T entry = get(name);
        if (entry != null)
            delete(entry.id);
    }

    public void deleteFile(String name) {
        categoryManager.deleteFile(name + ".json");
    }

    public T get(int id) {
        return id < 0 ? builtInByID.get(id) : custom.get(id);
    }

    public boolean has(int id) {
        return get(id) != null;
    }

    public T get(String name) {
        for (T entry : custom.values()) {
            if (entry.name.equalsIgnoreCase(name))
                return entry;
        }
        for (T entry : builtIn.values()) {
            if (entry.name.equalsIgnoreCase(name))
                return entry;
        }
        return null;
    }

    public boolean has(String name) {
        return get(name) != null;
    }

    public boolean hasName(String name) {
        if (name.trim().isEmpty())
            return true;
        for (T entry : custom.values()) {
            if (entry.name.equals(name))
                return true;
        }
        return false;
    }

    public T get(ResourceKey key) {
        if (key == null)
            return null;
        T entry = builtIn.get(key);
        return entry != null ? entry : customByKey.get(key);
    }

    public boolean has(ResourceKey key) {
        return get(key) != null;
    }

    public T getFromKey(String key) {
        return get(ResourceKey.parse(key));
    }

    public ResourceKey keyOf(int id) {
        T entry = custom.get(id);
        return entry != null ? entry.key : null;
    }

    /**
     * Reads a saved reference, converting a reference saved as an int ID by older versions.
     * Legacy IDs only resolve on the server, after this controller has loaded.
     */
    public ResourceKey readKey(NBTTagCompound compound, String keyTag, String legacyIdTag) {
        if (compound.hasKey(keyTag))
            return ResourceKey.parse(compound.getString(keyTag));
        if (compound.hasKey(legacyIdTag))
            return keyOf(compound.getInteger(legacyIdTag));
        return null;
    }

    /**
     * Reads a set written by {@link ResourceKey#writeSet}, converting the int ID set saved by older versions.
     */
    public HashSet<ResourceKey> readKeySet(NBTTagCompound compound, String tag) {
        HashSet<ResourceKey> keys = new HashSet<>();
        NBTTagList legacy = compound.getTagList(tag, Constants.NBT.TAG_COMPOUND);
        if (legacy.tagCount() > 0) {
            for (int id : NBTTags.getIntegerSet(legacy)) {
                ResourceKey key = keyOf(id);
                if (key != null)
                    keys.add(key);
            }
            return keys;
        }

        NBTTagList list = compound.getTagList(tag, Constants.NBT.TAG_STRING);
        for (int i = 0; i < list.tagCount(); i++) {
            ResourceKey key = ResourceKey.parse(list.getStringTagAt(i));
            if (key != null)
                keys.add(key);
        }
        return keys;
    }

    /**
     * Reads a map written by {@link ResourceKey#writeMap}. Maps saved by older versions are keyed by int ID and read by legacyReader.
     */
    public <V> HashMap<ResourceKey, V> readKeyMap(NBTTagCompound compound, String tag, Function<NBTTagCompound, V> reader, Function<NBTTagList, Map<Integer, V>> legacyReader) {
        HashMap<ResourceKey, V> map = new HashMap<>();
        NBTTagList list = compound.getTagList(tag, Constants.NBT.TAG_COMPOUND);
        if (list.tagCount() == 0)
            return map;

        if (!list.getCompoundTagAt(0).hasKey("key")) {
            for (Map.Entry<Integer, V> entry : legacyReader.apply(list).entrySet()) {
                ResourceKey key = keyOf(entry.getKey());
                if (key != null)
                    map.put(key, entry.getValue());
            }
            return map;
        }

        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            ResourceKey key = ResourceKey.parse(entry.getString("key"));
            if (key != null)
                map.put(key, reader.apply(entry));
        }
        return map;
    }

    public void registerBuiltIn(T entry) {
        if (entry.key == null) {
            LogWriter.error("Cannot register a built-in " + folderName() + " entry without a key: " + entry.name);
            return;
        }
        if (builtIn.containsKey(entry.key)) {
            LogWriter.error("Duplicate built-in key " + entry.key + ", skipping.");
            return;
        }
        entry.id = -2 - builtIn.size();
        builtIn.put(entry.key, entry);
        builtInByID.put(entry.id, entry);
    }

    public boolean isBuiltIn(ResourceKey key) {
        return key != null && builtIn.containsKey(key);
    }

    public Collection<T> getCustom() {
        return Collections.unmodifiableCollection(custom.values());
    }

    public Collection<T> getBuiltIns() {
        return Collections.unmodifiableCollection(builtIn.values());
    }

    /**
     * Client side: swaps in an entry edited in a GUI, only if it already exists.
     */
    public void replace(T entry) {
        if (custom.containsKey(entry.id))
            put(entry);
    }

    public String[] getNames() {
        String[] names = new String[custom.size()];
        int i = 0;
        for (T entry : custom.values())
            names[i++] = entry.name.toLowerCase();
        return names;
    }

    public int getUnusedId() {
        for (int id : custom.keySet()) {
            if (id > lastUsedID)
                lastUsedID = id;
        }
        return ++lastUsedID;
    }

    private File getDir() {
        return new File(CustomNpcs.getWorldSaveDirectory(), folderName());
    }

    ////////////////////////////////////////////////////////
    // SYNC
    ////////////////////////////////////////////////////////

    public void syncPlayer(EntityPlayerMP player) {
        NBTTagList list = new NBTTagList();
        for (T entry : custom.values())
            list.appendTag(entry.writeToNBT());

        NBTTagCompound compound = new NBTTagCompound();
        compound.setTag("Data", list);
        DBCPacketHandler.Instance.sendToPlayer(new DBCInfoSyncPacket(syncType(), EnumSyncAction.RELOAD, -1, compound), player);
    }

    /**
     * @return true once the entries are loaded on the server, or received on the client
     */
    public boolean isLoaded() {
        return loaded;
    }

    public void clientReload(NBTTagCompound compound) {
        loaded = true;
        custom = new HashMap<>();
        customByKey.clear();
        NBTTagList list = compound.getTagList("Data", 10);
        for (int i = 0; i < list.tagCount(); i++)
            clientUpdate(list.getCompoundTagAt(i));
    }

    public void clientUpdate(NBTTagCompound compound) {
        T entry = newEntry();
        entry.readFromNBT(compound);
        put(entry);
    }

    public void clientRemove(int id) {
        remove(id);
    }

    ////////////////////////////////////////////////////////
    // ID MAP
    ////////////////////////////////////////////////////////

    private File getMapFile(String suffix) {
        File dir = CustomNpcs.getWorldSaveDirectory();
        if (!dir.exists())
            dir.mkdir();
        return new File(dir, folderName() + ".dat" + suffix);
    }

    private void readMap() {
        for (String suffix : new String[]{"", "_old"}) {
            File file = getMapFile(suffix);
            if (!file.exists())
                continue;
            try (DataInputStream stream = new DataInputStream(new GZIPInputStream(new FileInputStream(file)))) {
                readMapNBT(CompressedStreamTools.read(stream));
                return;
            } catch (Exception e) {
                LogWriter.error("Error reading " + file.getName(), e);
            }
        }
    }

    private void readMapNBT(NBTTagCompound compound) {
        lastUsedID = compound.getInteger("lastID");
        NBTTagList list = compound.getTagList(mapListTag(), 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            bootOrder.put(entry.getInteger("ID"), entry.getString("Name"));
        }
    }

    private NBTTagCompound writeMapNBT() {
        NBTTagList list = new NBTTagList();
        for (T entry : custom.values()) {
            if (entry.name.isEmpty())
                continue;
            NBTTagCompound compound = new NBTTagCompound();
            compound.setString("Name", entry.name);
            compound.setInteger("ID", entry.id);
            list.appendTag(compound);
        }

        NBTTagCompound nbt = new NBTTagCompound();
        nbt.setTag(mapListTag(), list);
        nbt.setInteger("lastID", lastUsedID);
        return nbt;
    }

    private void saveMap() {
        try {
            File temp = getMapFile("_new");
            File old = getMapFile("_old");
            File current = getMapFile("");
            CompressedStreamTools.writeCompressed(writeMapNBT(), new FileOutputStream(temp));
            if (old.exists())
                old.delete();
            current.renameTo(old);
            if (current.exists())
                current.delete();
            temp.renameTo(current);
            if (temp.exists())
                temp.delete();
        } catch (Exception e) {
            LogWriter.except(e);
        }
    }

    ////////////////////////////////////////////////////////
    // CATEGORIES
    ////////////////////////////////////////////////////////

    public Map<String, Integer> getCategoryScrollData() {
        return categoryManager.getCategoryScrollData();
    }

    public Map<String, Integer> getItemsByCategoryScrollData(int catId) {
        Map<String, Integer> map = new HashMap<>();
        for (int itemId : categoryManager.getItemsInCategory(catId, custom.keySet())) {
            T entry = custom.get(itemId);
            if (entry != null)
                map.put(entry.name, entry.id);
        }
        return map;
    }

    public HashMap<String, HashSet<UUID>> getItemTagMapForCategory(int catId) {
        HashMap<String, HashSet<UUID>> tagMap = new HashMap<>();
        for (int itemId : categoryManager.getItemsInCategory(catId, custom.keySet())) {
            T entry = custom.get(itemId);
            if (entry != null && !entry.tagUUIDs.isEmpty())
                tagMap.put(entry.name, entry.tagUUIDs);
        }
        return tagMap;
    }

    public void moveItemToCategory(int itemId, int catId) {
        T entry = custom.get(itemId);
        if (entry == null)
            return;
        categoryManager.moveItem(itemId, entry.name + ".json", catId);
        saveMap();
    }

    public Category createCategory(String name) {
        return categoryManager.createCategory(name);
    }

    public void saveCategory(Category cat) {
        categoryManager.saveCategory(cat);
    }

    public boolean removeCategory(int catId) {
        return categoryManager.removeCategory(catId, custom.keySet());
    }

    public Category getCategory(int catId) {
        return categoryManager.getCategory(catId);
    }
}
