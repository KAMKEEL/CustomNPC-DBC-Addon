package kamkeel.npcdbc.data.form;

import JinRyuu.JRMCore.JRMCoreH;
import kamkeel.npcdbc.api.form.IForm;
import kamkeel.npcdbc.api.form.IFormMasteryLinkData;
import kamkeel.npcdbc.controllers.FormController;
import kamkeel.npcdbc.data.registry.KeyedRef;
import net.minecraft.nbt.NBTTagCompound;

import java.util.HashMap;

public class FormMasteryLinkData implements IFormMasteryLinkData {

    public FormMastery parent;

    public HashMap<Integer, LinkData> masteryLinks = new HashMap<>();

    public FormMasteryLinkData(FormMastery formMastery) {
        this.parent = formMastery;
    }

    public void saveToNBT(NBTTagCompound compound) {
        NBTTagCompound masteryLinksNBT = new NBTTagCompound();

        for (int i = 0; i < JRMCoreH.Races.length; i++) {
            LinkData data = masteryLinks.get(i);
            if (data == null)
                continue;

            masteryLinksNBT.setTag("" + i, data.writeCompound());
        }

        compound.setTag("masteryLinkData", masteryLinksNBT);

    }

    public void loadFromNBT(NBTTagCompound compound) {
        if (!compound.hasKey("masteryLinkData"))
            return;

        NBTTagCompound masteryLinksNBT = compound.getCompoundTag("masteryLinkData");
        for (int i = 0; i < JRMCoreH.Races.length; i++) {
            if (!masteryLinksNBT.hasKey("" + i))
                continue;
            LinkData data = LinkData.loadFromNBT(masteryLinksNBT.getCompoundTag("" + i));
            masteryLinks.put(i, data);
        }
    }


    @Override
    public boolean hasLinkData(int race) {
        return masteryLinks.get(race) != null;
    }

    @Override
    public boolean isCustomFormLink(int race) {
        return hasLinkData(race) && masteryLinks.get(race).isCustomLink;
    }

    public boolean resolveLegacyRefs() {
        boolean changed = false;
        for (LinkData data : masteryLinks.values())
            changed |= data.customForm.resolveLegacy();
        return changed;
    }

    @Override
    public int getFormID(int race) {
        LinkData linkData = masteryLinks.get(race);
        if (linkData == null)
            return -1;
        return linkData.isCustomLink ? linkData.customForm.getID() : linkData.dbcForm;
    }

    @Override
    public String getFormKey(int race) {
        LinkData linkData = masteryLinks.get(race);
        return linkData != null ? linkData.customForm.getKey() : null;
    }

    @Override
    public Form getForm(int race) {
        LinkData linkData = masteryLinks.get(race);
        return linkData != null ? linkData.customForm.get() : null;
    }

    @Deprecated
    @Override
    public void setCustomFormLink(int formID, int race) {
        setCustomFormLink(FormController.getInstance().get(formID), race);
    }

    @Override
    public void setCustomFormLink(IForm form, int race) {
        if (form == null) {
            removeLinkData(race);
            return;
        }

        LinkData data = new LinkData(true);
        data.customForm.set((Form) form);
        masteryLinks.put(race, data);
    }

    @Override
    public void setDBCFormLink(int formID, int race) {
        if (formID == -1) {
            removeLinkData(race);
            return;
        }

        LinkData data = new LinkData(false);
        data.dbcForm = formID;
        masteryLinks.put(race, data);
    }

    @Deprecated
    @Override
    public void setMasteryLink(int formID, int race, boolean isCustomFormLink) {
        if (isCustomFormLink)
            setCustomFormLink(formID, race);
        else
            setDBCFormLink(formID, race);
    }

    @Override
    public void removeLinkData(int race) {
        masteryLinks.remove(race);
    }

    @Override
    public void removeAllLinkData() {
        masteryLinks.clear();
    }

    public static class LinkData {
        public final boolean isCustomLink;
        public int dbcForm = -1;
        public final KeyedRef<Form> customForm = new KeyedRef<>(FormController.Instance);

        public LinkData(boolean isCustomLink) {
            this.isCustomLink = isCustomLink;
        }

        public NBTTagCompound writeCompound() {
            NBTTagCompound compound = new NBTTagCompound();
            compound.setBoolean("isCustom", isCustomLink);
            if (isCustomLink)
                customForm.writeToNBT(compound, "formKey");
            else
                compound.setInteger("formID", dbcForm);
            return compound;
        }

        public static LinkData loadFromNBT(NBTTagCompound compound) {
            LinkData data = new LinkData(compound.getBoolean("isCustom"));
            if (data.isCustomLink)
                data.customForm.readFromNBT(compound, "formKey", "formID");
            else
                data.dbcForm = compound.getInteger("formID");
            return data;
        }
    }
}
