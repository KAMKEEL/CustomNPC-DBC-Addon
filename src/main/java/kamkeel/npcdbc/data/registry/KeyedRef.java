package kamkeel.npcdbc.data.registry;

import kamkeel.npcdbc.controllers.KeyedController;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Saved reference to a form, aura, outline or skill. The key is kept even while its target is missing,
 * so content registered later or reloaded is picked up again. A legacy ID read before its controller loaded
 * is resolved on first use, and saved back unchanged until then.
 */
public class KeyedRef<T extends KeyedData> {
    private final KeyedController<T> controller;
    public ResourceKey key;
    private int legacyID = -1;
    private String legacyIdTag;

    public KeyedRef(KeyedController<T> controller) {
        this.controller = controller;
    }

    public T get() {
        resolvePending();
        return controller.get(key);
    }

    public boolean isSet() {
        resolvePending();
        return key != null || legacyID != -1;
    }

    public boolean exists() {
        return get() != null;
    }

    /**
     * @return the session ID of the target, or -1 if it is missing
     */
    public int getID() {
        T entry = get();
        return entry != null ? entry.id : -1;
    }

    public boolean is(T entry) {
        resolvePending();
        return entry != null && key != null && key.equals(entry.key);
    }

    public boolean sameAs(KeyedRef<T> other) {
        resolvePending();
        other.resolvePending();
        return key != null && key.equals(other.key);
    }

    public void set(T entry) {
        key = entry != null ? entry.key : null;
        legacyID = -1;
    }

    public void setKey(String key) {
        set(controller.getFromKey(key));
    }

    public void setID(int id) {
        set(controller.get(id));
    }

    public void copy(KeyedRef<T> other) {
        key = other.key;
        legacyID = other.legacyID;
        legacyIdTag = other.legacyIdTag;
    }

    public void clear() {
        key = null;
        legacyID = -1;
    }

    public String getKey() {
        resolvePending();
        return ResourceKey.toString(key);
    }

    public void readFromNBT(NBTTagCompound compound, String tag, String legacyIdTag) {
        key = controller.readKey(compound, tag, legacyIdTag);
        boolean pending = key == null && !controller.isLoaded() && !compound.hasKey(tag) && compound.hasKey(legacyIdTag);
        legacyID = pending ? compound.getInteger(legacyIdTag) : -1;
        this.legacyIdTag = legacyIdTag;
    }

    private void resolvePending() {
        if (key != null || legacyID == -1 || !controller.isLoaded())
            return;
        T entry = controller.get(legacyID);
        key = entry != null ? entry.key : null;
        legacyID = -1;
    }

    /**
     * For references read while their own controller is still loading, where a legacy ID cannot be resolved yet.
     *
     * @return true if the reference was saved as a legacy ID
     */
    public boolean resolveLegacy() {
        if (legacyID == -1)
            return false;
        setID(legacyID);
        return true;
    }

    public void writeToNBT(NBTTagCompound compound, String tag) {
        resolvePending();
        ResourceKey.write(compound, tag, key);
        if (key == null && legacyID != -1)
            compound.setInteger(legacyIdTag, legacyID);
    }
}
