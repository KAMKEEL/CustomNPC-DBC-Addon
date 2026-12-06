package kamkeel.npcdbc.data.registry;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * Fixed identity of a form, aura or outline, written as "namespace/name".
 * Assigned once at creation and never changed by renaming.
 */
public final class ResourceKey {
    public static final String CUSTOM_NAMESPACE = "npcdbc:custom";

    public final String namespace;
    public final String name;

    public ResourceKey(String namespace, String name) {
        if (namespace == null || namespace.trim().isEmpty())
            throw new IllegalArgumentException("ResourceKey namespace must not be empty");
        if (name == null || name.trim().isEmpty())
            throw new IllegalArgumentException("ResourceKey name must not be empty");

        this.namespace = namespace.trim().toLowerCase();
        this.name = name.trim().toLowerCase();
    }

    public static ResourceKey of(String namespace, String name) {
        return new ResourceKey(namespace, name);
    }

    public static ResourceKey custom(String name) {
        return new ResourceKey(CUSTOM_NAMESPACE, name);
    }

    /**
     * @return the key, or null if the string is not in "namespace/name" format
     */
    public static ResourceKey parse(String key) {
        if (key == null)
            return null;

        String trimmed = key.trim();
        int split = trimmed.indexOf('/');
        if (split <= 0 || split == trimmed.length() - 1)
            return null;

        return new ResourceKey(trimmed.substring(0, split), trimmed.substring(split + 1));
    }

    /**
     * Removes the tag when the key is null, so persistent compounds never keep a stale reference.
     */
    public static void write(NBTTagCompound compound, String tag, ResourceKey key) {
        if (key != null)
            compound.setString(tag, key.toString());
        else
            compound.removeTag(tag);
    }

    public static void writeSet(NBTTagCompound compound, String tag, Collection<ResourceKey> keys) {
        NBTTagList list = new NBTTagList();
        for (ResourceKey key : keys)
            list.appendTag(new NBTTagString(key.toString()));
        compound.setTag(tag, list);
    }

    /**
     * Each entry is a compound holding the key under "key" and whatever the writer adds.
     */
    public static <V> void writeMap(NBTTagCompound compound, String tag, Map<ResourceKey, V> map, BiConsumer<NBTTagCompound, V> writer) {
        NBTTagList list = new NBTTagList();
        for (Map.Entry<ResourceKey, V> entry : map.entrySet()) {
            NBTTagCompound entryCompound = new NBTTagCompound();
            entryCompound.setString("key", entry.getKey().toString());
            writer.accept(entryCompound, entry.getValue());
            list.appendTag(entryCompound);
        }
        compound.setTag(tag, list);
    }

    public static String toString(ResourceKey key) {
        return key != null ? key.toString() : null;
    }

    public boolean isCustom() {
        return CUSTOM_NAMESPACE.equals(namespace);
    }

    @Override
    public String toString() {
        return namespace + "/" + name;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (!(obj instanceof ResourceKey))
            return false;
        ResourceKey other = (ResourceKey) obj;
        return namespace.equals(other.namespace) && name.equals(other.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(namespace, name);
    }
}
