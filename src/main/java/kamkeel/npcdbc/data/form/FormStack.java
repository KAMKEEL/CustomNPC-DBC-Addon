package kamkeel.npcdbc.data.form;

import kamkeel.npcdbc.controllers.FormController;
import kamkeel.npcdbc.data.registry.KeyedRef;
import net.minecraft.nbt.NBTTagCompound;

public class FormStack {
    private final Form parent;
    public final KeyedRef<Form> fromForm = new KeyedRef<>(FormController.Instance);
    public final KeyedRef<Form> toForm = new KeyedRef<>(FormController.Instance);

    public FormStack(Form parent) {
        this.parent = parent;
    }

    public NBTTagCompound writeToNBT() {
        NBTTagCompound compound = new NBTTagCompound();
        fromForm.writeToNBT(compound, "fromFormKey");
        toForm.writeToNBT(compound, "toFormKey");
        return compound;
    }

    public void readFromNBT(NBTTagCompound compound) {
        fromForm.readFromNBT(compound, "fromFormKey", "fromFormID");
        toForm.readFromNBT(compound, "toFormKey", "toFormID");
    }

    public boolean resolveLegacyRefs() {
        return fromForm.resolveLegacy() | toForm.resolveLegacy();
    }

    public boolean setFromForm(int id) {
        return setFromForm(FormController.Instance.get(id));
    }

    public boolean setFromForm(Form form) {
        if (!canStack(form) || fromForm.is(form))
            return false;
        fromForm.set(form);
        return true;
    }

    public void clearFromForm() {
        fromForm.clear();
    }

    public boolean setToForm(int id) {
        return setToForm(FormController.Instance.get(id));
    }

    public boolean setToForm(Form form) {
        if (!canStack(form) || toForm.is(form))
            return false;
        toForm.set(form);
        return true;
    }

    public void clearToForm() {
        toForm.clear();
    }

    public boolean isEmpty() {
        return !fromForm.isSet() || !toForm.isSet();
    }

    private boolean canStack(Form form) {
        return form != null && form.key != null && !form.is(parent) && !isInParentLine(form);
    }

    public boolean isInParentLine(Form form) {
        for (Form ancestor = parent.parentForm.get(); ancestor != null; ancestor = ancestor.parentForm.get()) {
            if (ancestor.is(form))
                return true;
        }
        for (Form descendant = parent.childForm.get(); descendant != null; descendant = descendant.childForm.get()) {
            if (descendant.is(form))
                return true;
        }
        return false;
    }
}
