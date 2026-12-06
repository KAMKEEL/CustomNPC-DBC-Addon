package kamkeel.npcdbc.data.form;

import kamkeel.npcdbc.CustomNpcPlusDBC;
import kamkeel.npcdbc.api.form.IForm;
import kamkeel.npcdbc.api.form.IFormAdvanced;
import kamkeel.npcdbc.api.form.IFormDisplay;
import kamkeel.npcdbc.api.form.IFormMastery;
import kamkeel.npcdbc.api.form.IFormStackable;
import kamkeel.npcdbc.config.ConfigDBCGeneral;
import kamkeel.npcdbc.constants.DBCRace;
import kamkeel.npcdbc.controllers.FormController;
import kamkeel.npcdbc.data.PlayerDBCInfo;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.data.registry.KeyedData;
import kamkeel.npcdbc.data.registry.KeyedRef;
import kamkeel.npcdbc.util.PlayerDataUtil;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import noppes.npcs.NBTTags;
import noppes.npcs.api.entity.IPlayer;
import noppes.npcs.scripted.NpcAPI;

import java.util.HashMap;

public class Form extends KeyedData implements IForm {
    private int race = DBCRace.ALL;
    public int timer = -1;

    public FormMastery mastery = new FormMastery(this);
    public FormDisplay display = new FormDisplay(this);
    public FormStackable stackable = new FormStackable(this);
    public FormCustomStackable customStackable = new FormCustomStackable(this);
    public FormAdvanced advanced = new FormAdvanced(this);
    public FormAttributes customAttributes = new FormAttributes(this);
    public FormMagicData magicData = new FormMagicData(this);

    /**
     * Race to the DBC form state required to transform
     */
    public HashMap<Integer, Byte> requiredForm = new HashMap<>();

    public final KeyedRef<Form> childForm = new KeyedRef<>(FormController.Instance);
    public final KeyedRef<Form> parentForm = new KeyedRef<>(FormController.Instance);
    public boolean fromParentOnly = true;

    public float strengthMulti = 1.0f;
    public float dexMulti = 1.0f;
    public float willMulti = 1.0f;

    public int mindRequirement = 0;

    public String ascendSound = "jinryuudragonbc:1610.sss", descendSound = CustomNpcPlusDBC.ID + ":transformationSounds.GodDescend";

    public Form() {
    }

    public Form(int id, String name) {
        this.id = id;
        this.name = name;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        readBaseNBT(compound);
        race = compound.getInteger("race");
        timer = compound.getInteger("timer");
        childForm.readFromNBT(compound, "childKey", "childID");
        parentForm.readFromNBT(compound, "parentKey", "parentID");
        fromParentOnly = compound.getBoolean("fromParentOnly");
        requiredForm = NBTTags.getIntegerByteMap(compound.getTagList("requiredForm", 10));
        mindRequirement = compound.getInteger("mindRequirement");

        NBTTagCompound attributes = compound.getCompoundTag("attributes");
        strengthMulti = attributes.getFloat("strMulti");
        dexMulti = attributes.getFloat("dexMulti");
        willMulti = attributes.getFloat("willMulti");

        NBTTagCompound sounds = compound.getCompoundTag("sounds");
        ascendSound = sounds.getString("ascendSound");
        descendSound = sounds.getString("descendSound");

        mastery.readFromNBT(compound);
        display.readFromNBT(compound);
        stackable.readFromNBT(compound);
        customStackable.readFromNBT(compound);
        advanced.readFromNBT(compound);
        customAttributes.readFromNBT(compound);
        magicData.readFromNBT(compound);
    }

    @Override
    public NBTTagCompound writeToNBT() {
        NBTTagCompound compound = new NBTTagCompound();
        writeBaseNBT(compound);
        compound.setInteger("race", race);
        compound.setInteger("timer", timer);
        childForm.writeToNBT(compound, "childKey");
        parentForm.writeToNBT(compound, "parentKey");
        compound.setBoolean("fromParentOnly", fromParentOnly);
        compound.setInteger("mindRequirement", mindRequirement);
        compound.setTag("requiredForm", NBTTags.nbtIntegerByteMap(requiredForm));

        NBTTagCompound attributes = new NBTTagCompound();
        attributes.setFloat("strMulti", strengthMulti);
        attributes.setFloat("dexMulti", dexMulti);
        attributes.setFloat("willMulti", willMulti);
        compound.setTag("attributes", attributes);

        NBTTagCompound sounds = new NBTTagCompound();
        sounds.setString("ascendSound", ascendSound);
        sounds.setString("descendSound", descendSound);
        compound.setTag("sounds", sounds);

        mastery.writeToNBT(compound);
        display.writeToNBT(compound);
        stackable.writeToNBT(compound);
        customStackable.writeToNBT(compound);
        advanced.writeToNBT(compound);
        customAttributes.writeToNBT(compound);
        magicData.writeToNBT(compound);
        return compound;
    }

    /**
     * Resolves references to other forms saved as IDs by older versions, once every form is loaded.
     *
     * @return true if any was found and the form must be rewritten
     */
    public boolean resolveLegacyRefs() {
        return childForm.resolveLegacy() | parentForm.resolveLegacy() | stackable.resolveLegacyRefs() | customStackable.resolveLegacyRefs() | mastery.masteryLink.resolveLegacyRefs();
    }

    public float[] getAllMulti() {
        return new float[]{strengthMulti, dexMulti, willMulti};
    }

    @Override
    public void setAllMulti(float allMulti) {
        this.strengthMulti = allMulti;
        this.dexMulti = allMulti;
        this.willMulti = allMulti;
    }

    //internal usage
    public int race() {
        if (race == DBCRace.ALL_SAIYANS)
            return 1;
        else
            return race;
    }

    @Override
    public int getRace() {
        return race;
    }

    @Override
    public void setRace(int race) {
        if ((race > 5 || race < -1) && race != DBCRace.ALL_SAIYANS)
            return;

        this.race = race;
    }

    @Override
    public boolean raceEligible(IPlayer player) {
        return raceEligible((EntityPlayer) player.getMCEntity());
    }

    public boolean raceEligible(EntityPlayer player) {
        return raceEligible(DBCData.get(player).Race);
    }

    public boolean raceEligible(int race) {
        if (this.race == DBCRace.ALL_SAIYANS)
            return DBCRace.isSaiyan(race);

        return this.race == DBCRace.ALL || this.race == race;
    }

    @Override
    public void setAttributeMulti(int id, float multi) {
        switch (id) {
            case 0:
                strengthMulti = multi;
                break;
            case 1:
                dexMulti = multi;
                break;
            case 3:
                willMulti = multi;
                break;
        }
    }

    @Override
    public float getAttributeMulti(int id) {
        switch (id) {
            case 0:
                return strengthMulti;
            case 1:
                return dexMulti;
            case 3:
                return willMulti;
        }
        return 1.0f;
    }

    @Override
    public void assignToPlayer(IPlayer player) {
        if (raceEligible(player)) {
            PlayerDBCInfo formData = PlayerDataUtil.getDBCInfo((EntityPlayer) player.getMCEntity());
            formData.addForm(this);
            formData.updateClient();
        }
    }

    @Override
    public void assignToPlayer(String playerName) {
        assignToPlayer(NpcAPI.Instance().getPlayer(playerName));
    }

    @Override
    public void removeFromPlayer(IPlayer player) {
        removeFromPlayer(player, ConfigDBCGeneral.FORM_MASTERIES_CLEAR_ON_REMOVE);
    }

    public void removeFromPlayer(String playerName) {
        removeFromPlayer(playerName, ConfigDBCGeneral.FORM_MASTERIES_CLEAR_ON_REMOVE);
    }

    @Override
    public void removeFromPlayer(IPlayer player, boolean removesMastery) {
        PlayerDBCInfo formData = PlayerDataUtil.getDBCInfo((EntityPlayer) player.getMCEntity());
        formData.removeForm(this, removesMastery);
        if (formData.selectedForm.is(this))
            formData.selectedForm.clear();

        formData.updateClient();
    }

    @Override
    public void removeFromPlayer(String playerName, boolean removesMastery) {
        removeFromPlayer(NpcAPI.Instance().getPlayer(playerName), removesMastery);
    }

    @Override
    public String getAscendSound() {
        return ascendSound;
    }

    @Override
    public void setAscendSound(String directory) {
        ascendSound = directory;
    }

    @Override
    public String getDescendSound() {
        return descendSound;
    }

    @Override
    public void setDescendSound(String directory) {
        descendSound = directory;
    }

    @Deprecated
    @Override
    public void linkChild(int formID) {
        linkChild(FormController.Instance.get(formID));
    }

    @Override
    public void linkChild(IForm form) {
        Form child = (Form) form;
        if (child == null || child == this || child.is(this))
            return;
        childForm.set(child);
        child.parentForm.set(this);
    }

    @Deprecated
    @Override
    public void linkParent(int formID) {
        linkParent(FormController.Instance.get(formID));
    }

    @Override
    public void linkParent(IForm form) {
        Form parent = (Form) form;
        if (parent == null || parent == this || parent.is(this))
            return;
        parentForm.set(parent);
        parent.childForm.set(this);
    }

    @Override
    public boolean isFromParentOnly() {
        return fromParentOnly;
    }

    @Override
    public void setFromParentOnly(boolean set) {
        fromParentOnly = set;
    }

    @Override
    public void addFormRequirement(int race, byte state) {
        if ((race > 5 || race < 0) && race != 12)
            return;

        // Add some kind of validate State Index Here
        // Goatee

        requiredForm.put(race, state);
    }

    @Override
    public void removeFormRequirement(int race) {
        if ((race > 5 || race < 0) && race != 12)
            return;
        requiredForm.remove(race);
    }

    @Override
    public int getFormRequirement(int race) {
        if (!requiredForm.containsKey(race))
            return -1;

        return requiredForm.get(race);
    }

    @Override
    public boolean isChildOf(IForm parent) {
        Form current = (Form) parent;
        while (current != null && current.childForm.isSet()) {
            if (current.is(this) || current.childForm.is(this))
                return true;
            current = current.childForm.get();
        }
        return false;
    }

    @Override
    public Form getChild() {
        return childForm.get();
    }

    @Deprecated
    @Override
    public int getChildID() {
        return childForm.getID();
    }

    @Override
    public String getChildKey() {
        return childForm.getKey();
    }

    @Override
    public boolean hasChild() {
        return childForm.exists();
    }

    public void removeChildForm() {
        Form child = childForm.get();
        if (child != null)
            child.parentForm.clear();
        childForm.clear();
    }

    @Override
    public Form getParent() {
        return parentForm.get();
    }

    @Override
    public int getTimer() {
        return timer;
    }

    @Override
    public void setTimer(int timeInTicks) {
        timer = timeInTicks;
    }

    @Override
    public boolean hasTimer() {
        return timer > 0;
    }

    @Deprecated
    @Override
    public int getParentID() {
        return parentForm.getID();
    }

    @Override
    public String getParentKey() {
        return parentForm.getKey();
    }

    @Override
    public boolean hasParent() {
        return parentForm.exists();
    }

    public void removeParentForm() {
        Form parent = parentForm.get();
        if (parent != null)
            parent.childForm.clear();
        parentForm.clear();
    }

    @Override
    public IFormMastery getMastery() {
        return mastery;
    }

    @Override
    public IFormDisplay getDisplay() {
        return display;
    }

    // TODO api class for FormOverlay

    @Override
    public IFormStackable getStackable() {
        return stackable;
    }

    @Override
    public IFormAdvanced getAdvanced() {
        return advanced;
    }

    @Override
    public void setMindRequirement(int mind) {
        mindRequirement = Math.max(mind, 0);
    }

    @Override
    public int getMindRequirement() {
        return mindRequirement;
    }

    @Override
    public IForm clone() {
        Form form = new Form();
        form.readFromNBT(writeToNBT());
        form.id = FormController.Instance.getUnusedId();
        form.key = null;
        return form;
    }

    @Override
    public IForm save() {
        return FormController.Instance.saveForm(this);
    }
}
