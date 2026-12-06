package kamkeel.npcdbc.data.registry;

import net.minecraft.nbt.NBTTagCompound;
import noppes.npcs.controllers.TagController;

import java.util.HashSet;
import java.util.UUID;

public abstract class KeyedData {
    /**
     * Session handle used by GUIs, categories and sync. References that are saved must use {@link #key}.
     */
    public int id = -1;
    public ResourceKey key;
    public String name = "";
    public String menuName = "§aNEW";
    public HashSet<UUID> tagUUIDs = new HashSet<>();

    public abstract NBTTagCompound writeToNBT();

    public abstract void readFromNBT(NBTTagCompound compound);

    protected void writeBaseNBT(NBTTagCompound compound) {
        compound.setInteger("ID", id);
        if (key != null)
            compound.setString("key", key.toString());
        compound.setString("name", name);
        compound.setString("menuName", menuName);
        TagController.writeTagUUIDs(compound, "TagUUIDs", tagUUIDs);
    }

    protected void readBaseNBT(NBTTagCompound compound) {
        id = compound.hasKey("ID") ? compound.getInteger("ID") : -1;
        key = ResourceKey.parse(compound.getString("key"));
        name = compound.getString("name");
        menuName = compound.getString("menuName");
        tagUUIDs = TagController.readTagUUIDs(compound, "TagUUIDs");
    }

    public boolean is(KeyedData other) {
        return other != null && key != null && key.equals(other.key);
    }

    public String getKey() {
        return ResourceKey.toString(key);
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getMenuName() {
        return menuName;
    }

    public void setMenuName(String name) {
        this.menuName = name.replace("&", "§");
    }

    public int getID() {
        return id;
    }

    public void setID(int newID) {
        id = newID;
    }
}
