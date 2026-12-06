package kamkeel.npcdbc.data;

import JinRyuu.JRMCore.JRMCoreH;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.relauncher.Side;
import kamkeel.npcdbc.config.ConfigDBCGeneral;
import kamkeel.npcdbc.constants.DBCForm;
import kamkeel.npcdbc.controllers.AuraController;
import kamkeel.npcdbc.controllers.BonusController;
import kamkeel.npcdbc.controllers.DBCEffectController;
import kamkeel.npcdbc.controllers.FormController;
import kamkeel.npcdbc.controllers.TransformController;
import kamkeel.npcdbc.data.aura.Aura;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.data.form.Form;
import kamkeel.npcdbc.data.form.FormDisplay;
import kamkeel.npcdbc.data.form.FormMastery;
import kamkeel.npcdbc.data.form.FormMasteryLinkData;
import kamkeel.npcdbc.data.overlay.OverlayManager;
import kamkeel.npcdbc.data.registry.KeyedRef;
import kamkeel.npcdbc.data.registry.ResourceKey;
import kamkeel.npcdbc.mixins.late.IPlayerDBCInfo;
import kamkeel.npcdbc.util.NBTHelper;
import kamkeel.npcdbc.util.PlayerDataUtil;
import kamkeel.npcdbc.util.Utility;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;
import noppes.npcs.NBTTags;
import noppes.npcs.NoppesUtilServer;
import noppes.npcs.controllers.data.PlayerData;
import noppes.npcs.util.ValueUtil;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Store all player Addon DBC Info here
 */
public class PlayerDBCInfo {
    public PlayerData parent;

    public final KeyedRef<Form> currentForm = new KeyedRef<>(FormController.Instance);
    public final KeyedRef<Form> selectedForm = new KeyedRef<>(FormController.Instance);
    public int selectedDBCForm = -1, tempSelectedDBCForm = -1;
    public final KeyedRef<Form> lastFormBeforeStack = new KeyedRef<>(FormController.Instance);

    public final KeyedRef<Aura> currentAura = new KeyedRef<>(AuraController.Instance);
    public final KeyedRef<Aura> selectedAura = new KeyedRef<>(AuraController.Instance);
    public HashSet<ResourceKey> unlockedAuras = new HashSet<>();

    public HashSet<ResourceKey> unlockedForms = new HashSet<>();
    public HashMap<ResourceKey, Float> formLevels = new HashMap<>();
    public HashMap<ResourceKey, Integer> formTimers = new HashMap<>();
    public HashMap<ResourceKey, FormDisplay.BodyColor> configuredFormColors = new HashMap<>();
    public FormWheelData[] formWheel = new FormWheelData[6];

    public OverlayManager overlayManager = new OverlayManager();

    public PlayerDBCInfo(PlayerData parent) {
        this.parent = parent;

        for (int i = 0; i < formWheel.length; i++)
            formWheel[i] = new FormWheelData(i);

    }

    public void addForm(Form form) {
        if (form == null || form.key == null)
            return;

        unlockedForms.add(form.key);
        formLevels.putIfAbsent(form.key, 0f);
    }

    public void addFormWheel(int wheelSlot, FormWheelData data) {
        if (wheelSlot < 0 || wheelSlot > 5)
            return;
        formWheel[wheelSlot].readFromNBT(data.writeToNBT(new NBTTagCompound()));
    }

    public boolean removeForm(Form form) {
        return removeForm(form, ConfigDBCGeneral.FORM_MASTERIES_CLEAR_ON_REMOVE);
    }

    public boolean removeForm(Form form, boolean removesMastery) {
        if (form == null)
            return false;
        if (removesMastery)
            formLevels.remove(form.key);
        return unlockedForms.remove(form.key);
    }

    public void removeFormWheel(int wheelSlot) {
        if (wheelSlot <= 5 && wheelSlot >= 0)
            formWheel[wheelSlot].reset();
    }



    public boolean hasSelectedForm() {
        return selectedForm.exists();
    }

    public boolean hasForm(Form form) {
        return form != null && unlockedForms.contains(form.key);
    }

    public boolean isInCustomForm() {
        return currentForm.exists();
    }

    public String getFormColorCode(Form f) {
        if (f != null && f.getMenuName().contains("§")) {
            String s = f.getMenuName();
            int i = s.indexOf("§");
            return s.substring(i, 2);
        }
        return "";
    }

    public String getColoredName(Form f) {
        if (f == null)
            return "";
        return getFormColorCode(f) + f.getName();
    }

    public boolean isInForm(String formName) {
        Form form = getCurrentForm();
        if (form == null)
            return false;
        return form.getName().equals(formName);
    }

    public Form getCurrentForm() {
        return currentForm.get();
    }

    public Form getSelectedForm() {
        return selectedForm.get();
    }

    public void clearAllForms() {
        resetFormData(true, true);
    }

    public void resetFormData(boolean removeForms, boolean removeMasteries) {
        TransformController.handleFormDescend(parent.player, -10);
        currentForm.clear();
        selectedForm.clear();
        if (removeForms)
            unlockedForms.clear();
        if (removeMasteries)
            formLevels.clear();

        for (FormWheelData formWheelData : formWheel) formWheelData.reset();
    }

    /// /////////////////////////////////////////////
    /// /////////////////////////////////////////////
    // Form mastery stuff
    public void updateCurrentFormMastery(String gainType) {
        updateFormMastery(getCurrentForm(), gainType);
    }

    public void updateFormMastery(Form form, String gainType) {
        if (form == null || !isInCustomForm() || parent.player == null)
            return;

        DBCData data = DBCData.get(parent.player);
        if (data == null)
            return;

        FormMastery fm = form.mastery;
        float playerLevel = formLevels.getOrDefault(form.key, 0f);
        float fullGain = fm.calculateFullGain(gainType, playerLevel, data.MND);
        formLevels.put(form.key, ValueUtil.clamp(playerLevel + fullGain, 0, fm.maxLevel));
        updateClient();
    }

    public void addFormLevel(Form form, float amount) {
        if (form != null)
            setFormLevel(form, formLevels.getOrDefault(form.key, 0f) + amount, true);
    }

    public void setFormLevel(Form form, float amount) {
        setFormLevel(form, amount, true);
    }

    public void setFormLevel(Form form, float amount, boolean updateClient) {
        if (form == null || form.key == null)
            return;

        formLevels.put(form.key, ValueUtil.clamp(amount, 0, form.mastery.maxLevel));
        if (updateClient)
            updateClient();
    }

    public void removeFormMastery(Form form) {
        if (form != null && formLevels.remove(form.key) != null)
            updateClient();
    }

    public float getFormLevel(Form form) {
        return getFormLevel(form, true);
    }

    public float getFormLevel(Form form, boolean checkFusion) {
        if (form == null || form.key == null)
            return 0f;

        float mastery = formLevels.getOrDefault(form.key, 0f);
        if (!checkFusion || parent.player == null)
            return mastery;

        NBTTagCompound compound = parent.player.getEntityData().getCompoundTag("PlayerPersisted");
        if (isFused(compound)) {
            EntityPlayer fusedPlayer = getSpectatorEntity(compound);
            if (fusedPlayer != null)
                mastery += PlayerDataUtil.getDBCInfo(fusedPlayer).formLevels.getOrDefault(form.key, 0f);
        }

        return mastery;
    }

    public float getCurrentLevel() {
        return getFormLevel(getCurrentForm());
    }

    /// /////////////////////////////////////////////
    /// /////////////////////////////////////////////
    // Form timer stuff
    public void addTimer(Form form, int timeInTicks) {
        if (form != null && form.key != null)
            formTimers.put(form.key, timeInTicks);
    }

    public void decrementTimer(Form form) {
        Integer currentTime = form != null ? formTimers.get(form.key) : null;
        if (currentTime == null)
            return;

        if (currentTime > 0) {
            formTimers.put(form.key, currentTime - 1);
        } else if (currentTime == 0) {
            TransformController.handleFormDescend(parent.player, 0);
            formTimers.remove(form.key);
        }
    }

    public int getTimer(Form form) {
        return form != null ? formTimers.getOrDefault(form.key, -1) : -1;
    }

    public boolean hasTimer(Form form) {
        return getTimer(form) > -1;
    }

    /// ////////////////////////////////////////
    /// ////////////////////////////////////////
    // Aura stuff
    public void addAura(Aura aura) {
        if (aura != null && aura.key != null)
            unlockedAuras.add(aura.key);
    }

    public boolean removeAura(Aura aura) {
        return aura != null && unlockedAuras.remove(aura.key);
    }

    public boolean hasAura(Aura aura) {
        return aura != null && unlockedAuras.contains(aura.key);
    }

    public boolean isInCustomAura() {
        return currentAura.isSet() && getCurrentAura() != null;
    }

    public boolean isInAura(String AuraName) {
        Aura aura = getCurrentAura();
        if (aura == null)
            return false;
        return aura.getName().equals(AuraName);
    }

    public Aura getCurrentAura() {
        Form form = getCurrentForm();
        if (form != null && form.display.hasAura())
            return form.display.getAura();
        return currentAura.get();
    }

    public Aura getSelectedAura() {
        return selectedAura.get();
    }

    public void clearAllAuras() {
        unlockedAuras.clear();
        currentAura.clear();
        selectedAura.clear();
    }

    /// ////////////////////////////////////////
    /// ////////////////////////////////////////
    // Data handler
    public void resetChar() {
        resetChar(ConfigDBCGeneral.FORMS_CLEAR_ON_RESET, ConfigDBCGeneral.FORM_MASTERIES_CLEAR_ON_RESET);
    }

    public void resetChar(boolean removeForms, boolean removeMasteries) {
        resetFormData(removeForms, removeMasteries);
        if (ConfigDBCGeneral.AURAS_CLEAR_ON_RESET)
            clearAllAuras();

        configuredFormColors.clear();
        DBCEffectController.getInstance().clearDBCEffects(parent.player);
        BonusController.getInstance().clearBonuses(parent.player);

        updateClient();
    }

    public void updateClient() {
        this.handleLinkedFormMastery();
        ((IPlayerDBCInfo) parent).updateDBCInfo();
    }

    public void saveNBTData(NBTTagCompound compound) {
        NBTTagCompound dbcCompound = new NBTTagCompound();
        currentForm.writeToNBT(dbcCompound, "CurrentFormKey");
        selectedForm.writeToNBT(dbcCompound, "SelectedFormKey");
        dbcCompound.setInteger("SelectedDBCForm", selectedDBCForm);
        lastFormBeforeStack.writeToNBT(dbcCompound, "LastFormBeforeStackKey");
        ResourceKey.writeSet(dbcCompound, "UnlockedForms", unlockedForms);
        ResourceKey.writeMap(dbcCompound, "FormMastery", formLevels, (entry, level) -> entry.setFloat("value", level));
        ResourceKey.writeMap(dbcCompound, "FormTimers", formTimers, (entry, timer) -> entry.setInteger("value", timer));
        HashMap<ResourceKey, FormDisplay.BodyColor> colors = new HashMap<>(configuredFormColors);
        colors.values().removeIf(FormDisplay.BodyColor::isEmpty);
        ResourceKey.writeMap(dbcCompound, "ConfigurableFormColors", colors, (entry, color) -> entry.setTag("Content", color.writeToNBT(new NBTTagCompound())));

        for (int i = 0; i < formWheel.length; i++)
            formWheel[i].writeToNBT(dbcCompound);


        currentAura.writeToNBT(dbcCompound, "CurrentAuraKey");
        selectedAura.writeToNBT(dbcCompound, "SelectedAuraKey");
        ResourceKey.writeSet(dbcCompound, "UnlockedAuras", unlockedAuras);
        saveBonuses(dbcCompound);

        dbcCompound.setTag("OverlayManager", overlayManager.writeToNBT());
        compound.setTag("DBCInfo", dbcCompound);
    }

    public void loadNBTData(NBTTagCompound compound) {
        NBTTagCompound dbcCompound = compound.getCompoundTag("DBCInfo");

        FormController forms = FormController.Instance;
        currentForm.readFromNBT(dbcCompound, "CurrentFormKey", "CurrentForm");
        selectedForm.readFromNBT(dbcCompound, "SelectedFormKey", "SelectedForm");
        selectedDBCForm = dbcCompound.hasKey("SelectedDBCForm") ? dbcCompound.getInteger("SelectedDBCForm") : -1;
        lastFormBeforeStack.readFromNBT(dbcCompound, "LastFormBeforeStackKey", "LastFormBeforeStack");
        unlockedForms = forms.readKeySet(dbcCompound, "UnlockedForms");
        formLevels = forms.readKeyMap(dbcCompound, "FormMastery", entry -> entry.getFloat("value"), NBTTags::getIntegerFloatMap);
        formTimers = forms.readKeyMap(dbcCompound, "FormTimers", entry -> entry.getInteger("value"), NBTTags::getIntegerIntegerMap);
        configuredFormColors = forms.readKeyMap(dbcCompound, "ConfigurableFormColors", entry -> readBodyColor(entry.getCompoundTag("Content")), list -> NBTHelper.javaIntegerObjectMap(list, PlayerDBCInfo::readBodyColor));
        configuredFormColors.values().removeIf(FormDisplay.BodyColor::isEmpty);

        for (int i = 0; i < formWheel.length; i++)
            formWheel[i].readFromNBT(dbcCompound.getCompoundTag("FormWheel" + i));


        currentAura.readFromNBT(dbcCompound, "CurrentAuraKey", "CurrentAura");
        selectedAura.readFromNBT(dbcCompound, "SelectedAuraKey", "SelectedAura");
        unlockedAuras = AuraController.Instance.readKeySet(dbcCompound, "UnlockedAuras");

        loadBonuses(dbcCompound);

        if (dbcCompound.hasKey("OverlayManager"))
            overlayManager.readFromNBT(dbcCompound.getCompoundTag("OverlayManager"));
    }


    private void loadBonuses(NBTTagCompound dbcCompound) {
        if (FMLCommonHandler.instance().getEffectiveSide().isClient() || this.parent.player == null)
            return;

        ConcurrentHashMap<String, PlayerBonus> currentBonuses = new ConcurrentHashMap<>();
        if (dbcCompound.hasKey("addonBonus", 9)) {
            NBTTagList nbttaglist = dbcCompound.getTagList("addonBonus", 10);
            for (int i = 0; i < nbttaglist.tagCount(); ++i) {
                NBTTagCompound nbttagcompound1 = nbttaglist.getCompoundTagAt(i);
                PlayerBonus bonus = PlayerBonus.readBonusData(nbttagcompound1);
                currentBonuses.put(bonus.name, bonus);
            }
        }

        BonusController.getInstance().playerBonus.put(Utility.getUUID(parent.player), currentBonuses);
    }

    private void saveBonuses(NBTTagCompound dbcCompound) {
        if (FMLCommonHandler.instance().getEffectiveSide() == Side.CLIENT || parent.player == null)
            return;

        Map<String, PlayerBonus> test = BonusController.getInstance().getPlayerBonus(parent.player);
        if (test == null || test.isEmpty())
            return;

        NBTTagList nbttaglist = new NBTTagList();

        for (PlayerBonus bonus : test.values()) {
            nbttaglist.appendTag(bonus.writeBonusData(new NBTTagCompound()));
        }
        dbcCompound.setTag("addonBonus", nbttaglist);
    }

    private void handleLinkedFormMastery() {
        Form form = getCurrentForm();
        if (form == null)
            return;

        DBCData data = DBCData.get(parent.player);

        if (!form.mastery.masteryLink.hasLinkData(data.getRace()))
            return;

        FormMasteryLinkData.LinkData linkData = form.mastery.masteryLink.masteryLinks.get((int) data.Race);
        if (linkData.isCustomLink)
            handleCustomLinking(form, linkData.customForm.get());
        else
            handleDBCLinking(data, form, linkData.dbcForm);
    }

    private void handleCustomLinking(Form form, Form otherForm) {
        if (otherForm == null)
            return;

        float highest = Math.max(formLevels.getOrDefault(form.key, 0f), formLevels.getOrDefault(otherForm.key, 0f));
        setFormLevel(form, highest, false);
        setFormLevel(otherForm, highest, false);
    }

    private void handleDBCLinking(DBCData data, Form form, int dbcForm) {
        int jrmcFormID = DBCForm.getJRMCFormID(dbcForm, data.Race);

        if (jrmcFormID == -1)
            return;

        double currentDBCFormLevel = data.stats.getDBCMastery(jrmcFormID);
        float currentCustomMastery = formLevels.getOrDefault(form.key, 0f);

        double highest = Math.max(currentCustomMastery, currentDBCFormLevel);
        data.stats.setDBCMastery(jrmcFormID, highest);
        setFormLevel(form, (float) highest, false);
    }


    private boolean isFused(NBTTagCompound compound) {
        String statusEffects = compound.getString("jrmcStatusEff");
        String fusionString = compound.getString("jrmcFuzion");
        if (JRMCoreH.StusEfcts(10, statusEffects) || JRMCoreH.StusEfcts(11, statusEffects))
            return true;
        if (fusionString.contains(",")) {
            String[] fusionMembers = fusionString.split(",");
            return fusionMembers.length == 3;
        }
        return false;
    }

    private String getSpectatorName(NBTTagCompound compound) {
        String fusionString = compound.getString("jrmcFuzion");
        if (fusionString.contains(",")) {
            String[] fusionMembers = fusionString.split(",");
            if (fusionMembers.length == 3)
                return fusionMembers[1];

        }
        return "";
    }

    private boolean isFusionSpectator(NBTTagCompound compound) {
        String statusEffects = compound.getString("jrmcStatusEff");
        if (JRMCoreH.StusEfcts(11, statusEffects)) {
            return true;
        }
        String fusionString = compound.getString("jrmcFuzion");
        if (fusionString.contains(",")) {
            String[] fusionMembers = fusionString.split(",");
            if (fusionMembers.length == 3)
                return fusionMembers[1].equalsIgnoreCase(parent.player.getCommandSenderName());

        }
        return false;
    }

    private EntityPlayer getSpectatorEntity(NBTTagCompound compound) {
        if (isFused(compound) && !isFusionSpectator(compound)) {
            String spectator = getSpectatorName(compound);
            if (!spectator.isEmpty()) {
                EntityPlayer specEntity = null;
                if (parent.player.worldObj.isRemote) {
                    specEntity = parent.player.worldObj.getPlayerEntityByName(spectator);
                } else {
                    specEntity = NoppesUtilServer.getPlayerByName(spectator);
                }
                return specEntity;
            }
        }
        return null;
    }

    public void setFormColorConfig(Form form, FormDisplay.BodyColor colors) {
        if (colors.isEmpty())
            configuredFormColors.remove(form.key);
        else
            configuredFormColors.put(form.key, colors);
    }

    private static FormDisplay.BodyColor readBodyColor(NBTTagCompound compound) {
        FormDisplay.BodyColor color = new FormDisplay.BodyColor();
        color.readFromNBT(compound);
        return color;
    }
}
