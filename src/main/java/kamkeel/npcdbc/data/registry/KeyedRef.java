package kamkeel.npcdbc.data.registry;

import kamkeel.npcdbc.controllers.KeyedController;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Saved reference to a form, aura or outline. The key is kept even while its target is missing,
 * so content registered later or reloaded is picked up again.
 */
public class KeyedRef<T extends KeyedData> {
    private final KeyedController<T> controller;
    public ResourceKey key;
    private int legacyID = -1;

    public KeyedRef(KeyedController<T> controller) {
        this.controller = controller;
    }

    public T get() {
        return controller.get(key);
    }

    public boolean isSet() {
        return key != null;
    }

    public boolean exists() {
        return get() != null;
    }

    /**
     * @return the session ID of the target, or -1 if it is missing or built-in
     */
    public int getID() {
        T entry = get();
        return entry != null ? entry.id : -1;
    }

    public boolean is(T entry) {
        return entry != null && key != null && key.equals(entry.key);
    }

    public boolean sameAs(KeyedRef<T> other) {
        return key != null && key.equals(other.key);
    }

    public void set(T entry) {
        key = entry != null ? entry.key : null;
    }

    public void setKey(String key) {
        set(controller.getFromKey(key));
    }

    public void setID(int id) {
        set(controller.get(id));
    }

    public void copy(KeyedRef<T> other) {
        key = other.key;
    }

    public void clear() {
        key = null;
    }

    public String getKey() {
        return ResourceKey.toString(key);
    }

    public void readFromNBT(NBTTagCompound compound, String tag, String legacyIdTag) {
        key = controller.readKey(compound, tag, legacyIdTag);
        legacyID = !compound.hasKey(tag) && compound.hasKey(legacyIdTag) ? compound.getInteger(legacyIdTag) : -1;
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
        legacyID = -1;
        return true;
    }

    public void writeToNBT(NBTTagCompound compound, String tag) {
        ResourceKey.write(compound, tag, key);
    }
}
