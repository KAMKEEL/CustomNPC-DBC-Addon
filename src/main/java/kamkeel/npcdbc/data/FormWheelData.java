package kamkeel.npcdbc.data;

import kamkeel.npcdbc.controllers.FormController;
import kamkeel.npcdbc.data.form.Form;
import kamkeel.npcdbc.data.registry.KeyedRef;
import net.minecraft.nbt.NBTTagCompound;

public class FormWheelData {
    public int slot = -1;
    public int dbcForm = -1;
    public final KeyedRef<Form> customForm = new KeyedRef<>(FormController.Instance);
    public boolean isDBC;

    public FormWheelData() {
    }

    public FormWheelData(int slot) {
        this.slot = slot;
    }

    /**
     * @return the DBC form ID, or the session ID of the custom form
     */
    public int getFormID() {
        return isDBC ? dbcForm : customForm.getID();
    }

    public void setForm(int formID, boolean isDBC) {
        this.isDBC = isDBC;
        dbcForm = isDBC ? formID : -1;
        if (isDBC)
            customForm.clear();
        else
            customForm.setID(formID);
    }

    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        NBTTagCompound wheel = new NBTTagCompound();
        wheel.setInteger("slot", slot);
        wheel.setBoolean("isDBC", isDBC);
        if (isDBC)
            wheel.setInteger("formID", dbcForm);
        else
            customForm.writeToNBT(wheel, "formKey");

        compound.setTag("FormWheel" + slot, wheel);
        return compound;
    }

    public void readFromNBT(NBTTagCompound compound) {
        isDBC = compound.getBoolean("isDBC");
        if (isDBC) {
            dbcForm = compound.getInteger("formID");
            customForm.clear();
        } else {
            dbcForm = -1;
            customForm.readFromNBT(compound, "formKey", "formID");
        }
    }

    public void reset() {
        dbcForm = -1;
        customForm.clear();
        isDBC = false;
    }
}
