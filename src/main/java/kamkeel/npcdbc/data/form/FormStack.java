package kamkeel.npcdbc.data.form;

import kamkeel.npcdbc.api.form.IForm;
import kamkeel.npcdbc.controllers.FormController;
import net.minecraft.nbt.NBTTagCompound;

public class FormStack {
    private final Form parent;
    // IDs, because a linked form may load after this one or be replaced later
    private int fromID = -1;
    private int toID = -1;

    public FormStack(Form parent) {
        this.parent = parent;
    }

    public NBTTagCompound writeToNBT() {
        NBTTagCompound compound = new NBTTagCompound();

        compound.setInteger("fromFormID", fromID);
        compound.setInteger("toFormID", toID);

        return compound;
    }

    public void readFromNBT(NBTTagCompound compound) {
        this.fromID = compound.hasKey("fromFormID") ? compound.getInteger("fromFormID") : -1;
        this.toID = compound.hasKey("toFormID") ? compound.getInteger("toFormID") : -1;
    }

    public boolean setForm(String fromID, String toID) {
        if (FormController.Instance.has(fromID) && FormController.Instance.has(toID)) {
            IForm from = FormController.Instance.get(fromID);
            IForm to = FormController.Instance.get(toID);
            return setForm(from, to);
        }

        return false;
    }

    public boolean setForm(int fromID, int toID) {
        if (FormController.Instance.has(fromID) && FormController.Instance.has(toID)) {
            IForm from = FormController.Instance.get(fromID);
            IForm to = FormController.Instance.get(toID);
            return setForm(from, to);
        }

        return false;
    }

    public boolean setForm(IForm from, IForm to) {
        if (from == null || to == null)
            return false;

        int fromID = from.getID();
        int toID = to.getID();

        if (fromID == toID)
            return false;

        if (fromID == parent.id || toID == parent.id)
            return false;

        if (isInParentLine(fromID) || isInParentLine(toID))
            return false;

        if (this.fromID == fromID || this.toID == toID)
            return false;

        if (fromID <= -1 || toID <= -1)
            return false;

        this.fromID = fromID;
        this.toID = toID;

        return true;
    }

    public boolean setFromForm(IForm form) {
        if (form == null)
            return false;

        int formID = form.getID();

        if (formID == this.fromID)
            return false;

        if (formID == parent.id)
            return false;

        if (isInParentLine(formID))
            return false;

        if (formID <= -1)
            return false;

        this.fromID = formID;

        return true;
    }

    public boolean setFromForm(String fromID) {
        if (FormController.Instance.has(fromID)) {
            IForm from = FormController.Instance.get(fromID);
            return setFromForm(from);
        }

        return false;
    }

    public boolean setFromForm(int fromID) {
        if (FormController.Instance.has(fromID)) {
            IForm from = FormController.Instance.get(fromID);
            return setFromForm(from);
        }

        return false;
    }

    public IForm getFromForm() {
        return getOrBlank(fromID);
    }

    public int getFromID() {
        return fromID;
    }

    public void clearFromForm() {
        this.fromID = -1;
    }

    public boolean setToForm(IForm form) {
        if (form == null)
            return false;

        int formID = form.getID();

        if (formID == this.toID)
            return false;

        if (formID == parent.id)
            return false;

        if (isInParentLine(formID))
            return false;

        if (formID <= -1)
            return false;

        this.toID = formID;

        return true;
    }

    public boolean setToForm(String toID) {
        if (FormController.Instance.has(toID)) {
            IForm to = FormController.Instance.get(toID);
            return setToForm(to);
        }

        return false;
    }

    public boolean setToForm(int toID) {
        if (FormController.Instance.has(toID)) {
            IForm to = FormController.Instance.get(toID);
            return setToForm(to);
        }

        return false;
    }

    public IForm getToForm() {
        return getOrBlank(toID);
    }

    public int getToID() {
        return toID;
    }

    public void clearToForm() {
        this.toID = -1;
    }

    public IForm[] getForms() {
        if (isEmpty())
            return new IForm[0];

        return new IForm[]{getFromForm(), getToForm()};
    }

    private static IForm getOrBlank(int id) {
        IForm form = FormController.Instance.get(id);
        return form != null ? form : new Form();
    }

    public boolean isEmpty() {
        return fromID == -1 || toID == -1;
    }

    public boolean isDirectRelation(int id) {
        return id == parent.parentID || id == parent.childID;
    }

    public boolean isAncestor(int id) {
        Form f = parent;
        while (f != null && f.parentID != -1 && FormController.Instance.has(f.parentID)) {
            if (f.parentID == id)
                return true;

            f = (Form) FormController.Instance.get(f.parentID);
        }
        return false;
    }

    public boolean isDescendant(int id) {
        int current = parent.childID;
        while (current != -1 && FormController.Instance.has(current)) {
            if (current == id)
                return true;
            Form f = (Form) FormController.Instance.get(current);
            current = f.childID;
        }

        return false;
    }

    public boolean isInParentLine(int id) {
        return isDirectRelation(id) || isAncestor(id) || isDescendant(id);
    }
}
