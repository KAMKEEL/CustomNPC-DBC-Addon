package kamkeel.npcdbc.data.outline;

import kamkeel.npcdbc.api.Color;
import kamkeel.npcdbc.api.outline.IOutline;
import kamkeel.npcdbc.controllers.OutlineController;
import kamkeel.npcdbc.core.outline.OutlineLook;
import net.minecraft.nbt.NBTTagCompound;
import noppes.npcs.controllers.TagController;
import noppes.npcs.util.ValueUtil;

import java.util.HashSet;
import java.util.UUID;

public class Outline implements IOutline, OutlineLook {
    public int id = -1;
    public String name = "", menuName = "§aNEW";

    public Color innerColor = new Color(0x00ffff, 1), outerColor = new Color(0xffffff, 1);
    public float size = 1f, speed = 1f, noiseSize = 1f, colorSmoothness = 0.2f, colorInterpolation = 0.55f, pulsingSpeed = 0;

    public HashSet<UUID> tagUUIDs = new HashSet<>();

    public Outline() {
    }

    public Outline(int id, String name) {
        this.id = id;
        this.name = name;
    }

    public NBTTagCompound writeToNBT() {
        NBTTagCompound compound = new NBTTagCompound();
        compound.setInteger("ID", id);
        compound.setString("name", name);
        compound.setString("menuName", name);
        compound.setFloat("size", size);
        compound.setFloat("speed", speed);
        compound.setFloat("noiseSize", noiseSize);
        compound.setFloat("colorSmoothness", colorSmoothness);
        compound.setFloat("colorInterpolation", colorInterpolation);
        compound.setFloat("pulsingSpeed", pulsingSpeed);

        innerColor.writeToNBT(compound, "inner");
        outerColor.writeToNBT(compound, "outer");

        TagController.writeTagUUIDs(compound, "TagUUIDs", tagUUIDs);
        return compound;
    }

    public void readFromNBT(NBTTagCompound compound) {
        if (compound.hasKey("ID"))
            id = compound.getInteger("ID");
        else
            id = OutlineController.Instance.getUnusedId();
        name = compound.getString("name");
        menuName = compound.getString("menuName");
        size = compound.getFloat("size");
        speed = compound.getFloat("speed");
        noiseSize = compound.getFloat("noiseSize");
        colorSmoothness = compound.getFloat("colorSmoothness");
        colorInterpolation = compound.getFloat("colorInterpolation");
        pulsingSpeed = compound.getFloat("pulsingSpeed");

        innerColor.readFromNBT(compound, "inner");
        outerColor.readFromNBT(compound, "outer");

        tagUUIDs = TagController.readTagUUIDs(compound, "TagUUIDs");
    }

    @Override
    public int innerColor() {
        return innerColor.color;
    }

    @Override
    public int outerColor() {
        return outerColor.color;
    }

    @Override
    public float size() {
        return size;
    }

    @Override
    public float speed() {
        return speed;
    }

    @Override
    public float noiseSize() {
        return noiseSize;
    }

    @Override
    public float colorSmoothness() {
        return colorSmoothness;
    }

    @Override
    public float colorInterpolation() {
        return colorInterpolation;
    }

    @Override
    public float pulsingSpeed() {
        return pulsingSpeed;
    }

    @Override
    public void setInnerColor(int color, float alpha) {
        innerColor.setColor(color, ValueUtil.clamp(alpha, 0, 1));
    }

    @Override
    public void setOuterColor(int color, float alpha) {
        outerColor.setColor(color, ValueUtil.clamp(alpha, 0, 1));
    }

    @Override
    public IOutline setSize(float size) {
        this.size = ValueUtil.clamp(size, 0, 5);
        return this;
    }

    @Override
    public IOutline setNoiseSize(float size) {
        this.noiseSize = ValueUtil.clamp(size, 0, 50);
        return this;
    }

    @Override
    public IOutline setSpeed(float speed) {
        this.speed = ValueUtil.clamp(size, 0, 50);
        return this;
    }

    @Override
    public IOutline setPulsingSpeed(float speed) {
        this.pulsingSpeed = ValueUtil.clamp(speed, 0, 50);
        return this;
    }

    @Override
    public IOutline setColorSmoothness(float smoothness) {
        this.colorSmoothness = ValueUtil.clamp(smoothness, 0, 1);
        return this;
    }

    @Override
    public IOutline setColorInterpolation(float interp) {
        this.colorInterpolation = ValueUtil.clamp(interp, 0, 1);
        return this;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public void setName(String name) {
        this.name = name;
    }

    @Override
    public String getMenuName() {
        return menuName;
    }

    @Override
    public void setMenuName(String name) {
        if (name.contains("&"))
            name = name.replace("&", "§");

        this.menuName = name;
    }

    @Override
    public int getID() {
        return id;
    }

    @Override
    public void setID(int newID) {
        id = newID;
    }

    @Override
    public IOutline clone() {
        Outline outline = new Outline();
        outline.readFromNBT(writeToNBT());
        outline.id = OutlineController.Instance.getUnusedId();
        return outline;
    }

    @Override
    public IOutline save() {
        return OutlineController.Instance.saveOutline(this);
    }
}
