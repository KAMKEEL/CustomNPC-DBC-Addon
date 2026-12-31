package kamkeel.npcdbc.data.dbcdata;

import JinRyuu.DragonBC.common.DBCKiTech;
import JinRyuu.JRMCore.JRMCoreH;
import JinRyuu.JRMCore.entity.EntityCusPar;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import kamkeel.npcdbc.api.aura.IAura;
import kamkeel.npcdbc.api.form.IForm;
import kamkeel.npcdbc.api.outline.IOutline;
import kamkeel.npcdbc.api.skill.ICustomSkill;
import kamkeel.npcdbc.client.utils.SimplifiedDBCData;
import kamkeel.npcdbc.constants.*;
import kamkeel.npcdbc.controllers.AuraController;
import kamkeel.npcdbc.controllers.BonusController;
import kamkeel.npcdbc.controllers.FormController;
import kamkeel.npcdbc.controllers.OutlineController;
import kamkeel.npcdbc.controllers.SkillController;
import kamkeel.npcdbc.controllers.TransformController;
import kamkeel.npcdbc.data.IAuraData;
import kamkeel.npcdbc.data.PlayerBonus;
import kamkeel.npcdbc.data.PlayerDBCInfo;
import kamkeel.npcdbc.data.aura.Aura;
import kamkeel.npcdbc.data.aura.RecordBackedAura;
import kamkeel.npcdbc.data.form.FacePartData;
import kamkeel.npcdbc.data.form.Form;
import kamkeel.npcdbc.ContentSystem;
import kamkeel.npcdbc.client.render.DrawnForm;
import kamkeel.npcdbc.client.render.PlayerOverlays;
import kamkeel.npcdbc.core.overlay.RecordOverlay;
import kamkeel.npcdbc.util.DNSColors;
import kamkeel.npcdbc.data.form.FormDisplay;
import kamkeel.npcdbc.client.render.PlayerOutlines;
import kamkeel.npcdbc.core.outline.OutlineLook;
import kamkeel.npcdbc.data.outline.Outline;
import kamkeel.npcdbc.data.overlay.OverlayChain;
import kamkeel.npcdbc.data.overlay.OverlayManager;
import kamkeel.npcdbc.data.skill.CustomSkillContainer;
import kamkeel.npcdbc.entity.EntityAura;
import kamkeel.npcdbc.network.DBCNetwork;
import kamkeel.npcdbc.network.packets.player.*;
import kamkeel.npcdbc.util.NBTHelper;
import kamkeel.npcdbc.util.PlayerDataUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;
import noppes.npcs.api.entity.IEntityLivingBase;
import noppes.npcs.controllers.CustomEffectController;
import noppes.npcs.controllers.data.EffectKey;
import noppes.npcs.controllers.data.PlayerEffect;
import noppes.npcs.scripted.CustomNPCsException;
import noppes.npcs.scripted.NpcAPI;
import noppes.npcs.util.ValueUtil;

import java.util.stream.Collectors;
import java.util.*;

import static kamkeel.npcdbc.controllers.DBCEffectController.DBC_EFFECT_INDEX;

public class DBCData extends DBCDataUniversal implements IAuraData {

    public static String DBCPersisted = "PlayerPersisted";

    @Override
    protected String persistedTag() {
        return DBCPersisted;
    }

    // Custom Form / Custom Aura
    public int addonFormID = -1, auraID = -1, outlineID = -1;
    public float addonFormLevel = 0, addonCurrentHeat = 0;

    /** Sets addon heat and writes directly to NBT so DBC picks it up immediately. */
    public void setAddonHeat(float heat) {
        this.addonCurrentHeat = heat;
        getRawCompound().setFloat("addonCurrentHeat", heat);
    }

    /** Sets pain duration and writes directly to NBT so DBC's native pain handler ticks it down. */
    public void setAddonPain(int pain) {
        this.Pain = pain;
        getRawCompound().setInteger("jrmcGyJ7dp", pain);
    }

    public EntityLivingBase LockOn;

    @SideOnly(Side.CLIENT)
    public byte potaraFusionLevel;

    @SideOnly(Side.CLIENT)
    public FormDisplay.BodyColor currentCustomizedColors;

    /**
     * ALL overlay chains that were drawn this tick, forms and everything
     */
    public List<OverlayChain> cachedOverlays = new ArrayList<>();
    private List<RecordOverlay> recordOverlays = new ArrayList<>();
    private List<OverlayChain> recordChains = new ArrayList<>();

    //RENDERING DATA
    public float XZSize, YSize, age;
    public int renderingHairColor;
    public byte skinType;
    public boolean useStencilBuffer;
    public boolean renderGoD, renderKK, renderUI;
    public EntityAura auraEntity;
    public int activeAuraColor = -1;
    public List<EntityCusPar> particleRenderQueue = new LinkedList<>();
    // Some servers tend to repeat one tick multiple times (up to 3-4 times in under a second)
    public int lastTicked = -1;

    public Map<Integer, CustomSkillContainer> customSkills = new HashMap<>();

    public final SimplifiedDBCData simplifiedDBCData = new SimplifiedDBCData(this);

    public DBCData() {
    }

    public DBCData(EntityPlayer player) {
        super(player);

        if (side == Side.SERVER)
            loadNBTData(true);
        else
            potaraFusionLevel = -1;
    }

    @Override
    public NBTTagCompound saveFromNBT(NBTTagCompound comp) {
//        SkillController.Instance.getSkill(1).teachPlayerSkill(PlayerDataUtil.getIPlayer(player));

        super.saveFromNBT(comp);
        comp.setInteger("addonFormID", addonFormID);
        comp.setInteger("auraID", auraID);
        comp.setInteger("outlineID", outlineID);

        comp.setFloat("addonFormLevel", addonFormLevel);
        comp.setFloat("addonCurrentHeat", addonCurrentHeat);

        NBTTagList skillList = NBTHelper.nbtIntegerObjectMap(this.customSkills, skill -> skill.writeToNBT(new NBTTagCompound()), (i, skill) -> SkillController.Instance.getSkill(i) != null);
        // A skill whose file is missing keeps its level for when the file returns.
        NBTTagList saved = comp.getTagList("customSkills", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < saved.tagCount(); i++)
            if (SkillController.Instance.getSkill(saved.getCompoundTagAt(i).getInteger("Slot")) == null)
                skillList.appendTag(saved.getCompoundTagAt(i).copy());
        comp.setTag("customSkills", skillList);
        return comp;
    }

    @Override
    public void loadFromNBT(NBTTagCompound c) {
        super.loadFromNBT(c);

        if (!c.hasKey("addonFormID"))
            c.setInteger("addonFormID", addonFormID);
        addonFormID = c.getInteger("addonFormID");

        addonFormLevel = c.getFloat("addonFormLevel");
        addonCurrentHeat = c.getFloat("addonCurrentHeat");

        if (!c.hasKey("auraID"))
            c.setInteger("auraID", auraID);
        auraID = c.getInteger("auraID");

        if (!c.hasKey("outlineID"))
            c.setInteger("outlineID", outlineID);
        outlineID = c.getInteger("outlineID");

        if (c.hasKey("customSkills"))
            this.customSkills = NBTHelper.javaIntegerObjectMap(c.getTagList("customSkills", Constants.NBT.TAG_COMPOUND), tag -> CustomSkillContainer.fromNBT(this, tag), (id, skill) -> skill != null);
    }

    /** The chain of the form record's overlay, once {@link #getOverlayChains} has made it. Null without one. */
    public OverlayChain formOverlayChain() {
        DrawnForm form = DrawnForm.selected(player);
        int index = form == null || form.looks().overlay() == null ? -1 : recordOverlays.lastIndexOf(form.looks().overlay());
        return index < 0 ? null : recordChains.get(index);
    }

    public List<OverlayChain> getOverlayChains() {
        List<OverlayChain> chains = new ArrayList<>();

        if (ContentSystem.usesRecords()) {
            List<RecordOverlay> records = PlayerOverlays.shown(player);
            // Made again only when a record changes, since every overlay comes with a script handler.
            if (!records.equals(recordOverlays)) {
                recordOverlays = records;
                recordChains = records.stream().map(OverlayChain::of).collect(Collectors.toList());
            }
            chains.addAll(recordChains);
            return chains;
        }

        OverlayManager overlays = PlayerDataUtil.getClientDBCInfo().overlayManager;
        if (overlays.enabled)
            chains.addAll(overlays.getChains());

        return chains;
    }

    @SideOnly(Side.CLIENT)
    public void loadClientSideData(NBTTagCompound c) {
        this.potaraFusionLevel = c.getByte("potaraLevel");

        if (this.currentBonuses == null)
            this.currentBonuses = new HashMap<>();
        else
            this.currentBonuses.clear();

        if (c.hasKey("addonBonus", 9)) {
            NBTTagList nbttaglist = c.getTagList("addonBonus", 10);
            for (int i = 0; i < nbttaglist.tagCount(); ++i) {
                NBTTagCompound nbttagcompound1 = nbttaglist.getCompoundTagAt(i);
                PlayerBonus bonus = PlayerBonus.readBonusData(nbttagcompound1);
                this.currentBonuses.put(bonus.name, bonus);
            }
        }

        loadClientSideFormColorData(c);
    }

    @SideOnly(Side.CLIENT)
    public void loadClientSideFormColorData(NBTTagCompound c) {
        currentCustomizedColors = new FormDisplay.BodyColor();
        if (c.hasKey("CustomFormColors", Constants.NBT.TAG_COMPOUND)) {
            currentCustomizedColors.readFromNBT(c.getCompoundTag("CustomFormColors"));
        }
    }

    @Override
    public void saveNBTData(boolean syncTracking) {
        NBTTagCompound nbt = this.saveFromNBT(getRawCompound());

        PlayerDBCInfo formData = PlayerDataUtil.getDBCInfo(player);
        addonFormID = formData.currentForm;
        addonFormLevel = formData.getCurrentLevel();
        auraID = formData.currentAura;
        nbt.setInteger("addonFormID", addonFormID);
        nbt.setFloat("addonFormLevel", addonFormLevel);
        nbt.setInteger("auraID", auraID);
        nbt.setInteger("outlineID", outlineID);

        this.player.getEntityData().setTag(DBCPersisted, nbt);

        // Send to Tracking Only
        if (syncTracking)
            syncTracking();
    }

    @Override
    public void loadNBTData(boolean syncALL) {
        NBTTagCompound dbc = getRawCompound();

        // Save the DBC Addon tags to PlayerPersisted before loading it to fields
        PlayerDBCInfo formData = PlayerDataUtil.getDBCInfo(player);
        dbc.setInteger("addonFormID", formData.currentForm);
        dbc.setInteger("auraID", formData.currentAura);
        dbc.setFloat("addonFormLevel", formData.getCurrentLevel());
        loadFromNBT(dbc);
        if (syncALL)
            syncTracking();
    }

    @Override
    public void syncTracking() {
        NBTTagCompound dataNeededOnClient = new NBTTagCompound();

        bonus.saveBonusNBT(dataNeededOnClient);
        PlayerEffect potara = CustomEffectController.getInstance().getPlayerEffects(this.player).get(new EffectKey(Effects.POTARA, DBC_EFFECT_INDEX));
        if (potara != null)
            dataNeededOnClient.setByte("potaraLevel", potara.level);
        else
            dataNeededOnClient.setByte("potaraLevel", (byte) -1);

        FormDisplay.BodyColor currentColors = getCurrentFormColorCustomization();
        if (currentColors != null) {
            NBTTagCompound colorCompound = new NBTTagCompound();
            currentColors.writeToNBT(colorCompound);
            dataNeededOnClient.setTag("CustomFormColors", colorCompound);
        }

        DBCNetwork.sendTracking(new PingPacket(this, dataNeededOnClient), player);

    }

    public boolean hasSkill(String skillName) {
        DBCSkills skill = DBCSkills.byName(skillName);
        if (skill == null) {
//            throw new CustomNPCsException("Skill name not recognized");
            return false;
        }

        return Skills.contains(skill.getStringId());
    }

    public boolean hasSkill(int index) {
        DBCSkills skill = DBCSkills.byIndex(index);
        if (skill == null) {
//            throw new CustomNPCsException("Skill index not recognized");
            return false;
        }

        return Skills.contains(skill.getStringId());
    }

    public int getSkillLevel(String skillName) {
        if (!hasSkill(skillName)) return 0;

        DBCSkills skill = DBCSkills.byName(skillName);
        if (skill == null) {
//            throw new CustomNPCsException("Skill name not recognized");
            return 0;
        }

        return getSkillLevel(skill.getId());
    }

    public int getSkillLevel(int index) {
        if (!hasSkill(index)) return 0;
        return JRMCoreH.SklLvl(index, Skills.split(","));
    }

    public void setSkillLevel(String skillName, int level) {
        DBCSkills skill = DBCSkills.byName(skillName);
        if (skill == null) {
            return;
        }

        setSkillLevel(skill.getId(), level);
    }

    public void setSkillLevel(int id, int level) {
        DBCSkills skill = DBCSkills.byIndex(id);
        level--;
        if (skill == null) {
            return;
        }
        String stringID = skill.getStringId();

        if (level == -1) {
            // Remove skill
            String[] parts = Skills.equals(",") ? new String[0] : Skills.split(",");
            List<String> list = new ArrayList<>(Arrays.asList(parts));
            list.removeIf(s -> s.startsWith(stringID));
            Skills = list.isEmpty() ? "," : String.join(",", list);
        } else {
            // Update or add skill
            String newEntry = stringID + level;
            if (Skills.equals(",") || Skills.isEmpty()) {
                Skills = newEntry;
            } else {
                String[] parts = Skills.split(",");
                List<String> list = new ArrayList<>(Arrays.asList(parts));
                boolean found = false;
                for (int i = 0; i < list.size(); i++) {
                    if (list.get(i).startsWith(stringID)) {
                        list.set(i, newEntry);
                        found = true;
                        break;
                    }
                }
                if (!found) list.add(newEntry);
                Skills = String.join(",", list);
            }
        }

        if (Skills.length() < 3 && !Skills.equals(",")) {
            // Single skill - valid, do nothing; but if somehow empty, reset
            if (Skills.isEmpty()) Skills = ",";
        }

        saveNBTData(true);
    }

    public boolean hasCustomSkill(int id) {
        return customSkills.containsKey(id);
    }

    public int getCustomSkillLevel(int id) {
        if (!hasCustomSkill(id)) return 0;

        CustomSkillContainer container = customSkills.get(id);
        return container.getLevel();
    }

    public boolean isAuraOn() {
        return isTransforming() || containsSE(3) || containsSE(4) || containsSE(5) || containsSE(7);
    }

    @Override
    public void useStencilBuffer(boolean use) {
        this.useStencilBuffer = use;
    }

    public boolean isTransforming() {
        if (FMLCommonHandler.instance().getEffectiveSide().isClient() && player == Minecraft.getMinecraft().thePlayer && TransformController.ascending)
            return true;

        return containsSE(1);
    }

    public void setTurboState(boolean on) {
        StatusEffects = setSE(3, on);

        if (FMLCommonHandler.instance().getEffectiveSide() == Side.SERVER) {
            DBCNetwork.sendToPlayer(new TurboPacket(on), (EntityPlayerMP) player);
        } else {
            DBCKiTech.turbo = on;
        }
    }

    public Aura getToggledAura() {
        if (!isAuraOn() && !isTransforming())
            return null;
        return getAura();
    }

    public Aura getAura() {
        Form form = getForm();
        Aura aura = null;


        if (ContentSystem.usesRecords())
            aura = RecordBackedAura.selected(player);
        else if (form != null && form.display.hasAura())
            aura = form.display.getAur();
        else
            aura = (Aura) AuraController.Instance.get(auraID);

        if (aura != null) {
            if (!aura.display.overrideDBCAura && (!isForm(DBCForm.Base) && !(isForm(DBCForm.Kaioken) && aura.display.hasKaiokenAura && State == 0)))
                return null;
            else
                return aura;
        }
        return null;
    }

    public Form getForm() {
        if (ContentSystem.usesRecords())
            return null;
        Form form = (Form) FormController.getInstance().get(addonFormID);
        if (form != null) {
            Form fusionForm = (Form) FormController.getInstance().get(form.stackable.fusionID);
            if (fusionForm != null && stats.isFused())
                form = fusionForm;

            if (form.stackable.divineID != -1 && isForm(DBCForm.Divine)) {
                Form divine = (Form) FormController.getInstance().get(form.stackable.divineID);
                if (divine != null)
                    return divine;
            }
            if (form.stackable.legendaryID != -1 && isForm(DBCForm.Legendary)) {
                Form legendary = (Form) FormController.getInstance().get(form.stackable.legendaryID);
                if (legendary != null)
                    return legendary;
            }
            if (form.stackable.majinID != -1 && isForm(DBCForm.Majin)) {
                Form majin = (Form) FormController.getInstance().get(form.stackable.majinID);
                if (majin != null)
                    return majin;
            }
        }
        return form;
    }

    /** The outline to draw: the selected record, or {@link #getOutline()} while the old content is live. */
    public OutlineLook getOutlineLook() {
        return ContentSystem.usesRecords() ? PlayerOutlines.selected(player, getToggledAura() != null) : getOutline();
    }

    /**
     * Order of getting outline from player:
     * <p>
     * >Currently toggled aura
     * >Currently selected form outline / selected form aura's outline
     * >Currently manually selected aura
     * >Force-set outline
     *
     * @return The outline object a player is using
     */
    public Outline getOutline() {
        OutlineController OC = OutlineController.getInstance();

        Aura aura = getToggledAura();

        if (aura != null && OC.has(aura.display.outlineID))
            return (Outline) OC.get(aura.display.outlineID);

        Form form = getForm();
        if (form != null && OC.has(form.display.outlineID))
            return (Outline) OC.get(form.display.outlineID);

        IAura formAura = form != null ? form.display.getAura() : null;

        if (formAura != null) {
            aura = (Aura) formAura;
            if (aura.display.outlineAlwaysOn && OC.has(aura.display.outlineID)) {
                return (Outline) OC.get(aura.display.outlineID);
            }
        }

        aura = (Aura) AuraController.Instance.get(auraID);
        if (aura != null && aura.display.outlineAlwaysOn && OC.has(aura.display.outlineID)) {
            return (Outline) OC.get(aura.display.outlineID);
        }

        return (Outline) OC.get(outlineID);
    }

    public void setOutline(IOutline outline) {
        int id = outline != null ? outline.getID() : -1;
        setOutline(id);
    }

    public void setOutline(int outlineID) {
        getRawCompound().setInteger("outlineID", outlineID);
    }

    public float getBaseFlightSpeed() {
        float formSpeed = 1;
        Form form = getForm();
        if (form != null) {
            formSpeed = form.mastery.movementSpeed * form.mastery.calculateMulti("movementspeed", addonFormLevel);
            if (form.advanced.isStatEnabled(DBCStatistics.FlySpeed)) {
                formSpeed *= form.advanced.getStatMulti(DBCStatistics.FlySpeed);
                formSpeed += form.advanced.getStatBonus(DBCStatistics.FlySpeed) * 0.01f;
            }
        }
        return baseFlightSpeed * formSpeed;
    }

    public float getDynamicFlightSpeed() {
        float formSpeed = 1;
        Form form = getForm();
        if (form != null) {
            formSpeed = form.mastery.movementSpeed * form.mastery.calculateMulti("movementspeed", addonFormLevel);
            if (form.advanced.isStatEnabled(DBCStatistics.FlySpeed)) {
                formSpeed *= form.advanced.getStatMulti(DBCStatistics.FlySpeed);
                formSpeed += form.advanced.getStatBonus(DBCStatistics.FlySpeed) * 0.01f;
            }
        }
        return dynamicFlightSpeed * formSpeed;
    }

    public float getSprintSpeed() {
        float formSpeed = 1;
        Form form = getForm();
        if (form != null) {
            formSpeed = form.mastery.movementSpeed * form.mastery.calculateMulti("movementspeed", addonFormLevel);
            if (form.advanced.isStatEnabled(DBCStatistics.Speed)) {
                formSpeed *= form.advanced.getStatMulti(DBCStatistics.Speed);
                formSpeed += form.advanced.getStatBonus(DBCStatistics.Speed) * 0.01f;
            }
        }
        return sprintSpeed * formSpeed;
    }

    /**
     * Fuse with another player
     *
     * @param spectator player that is supposed to be the spectator
     * @param time      time in minutes
     */
    public void fuseWith(DBCData spectator, float time) {
        if (spectator == null || this.player == null)
            return;

        if (spectator.player == this.player)
            throw new CustomNPCsException("Tried to fuse the player with themselves");

        time *= 12; //Gets DBC time

        //EntityPlayer specPlayer = spectator.player;

        String controllerName = this.player.getCommandSenderName();
        String spectatorName = spectator.player.getCommandSenderName();

        NBTTagCompound controllerTag = this.getRawCompound();

        NBTTagCompound spectatorTag = spectator.getRawCompound();

        String fusionString = String.format("%s,%s,%d", controllerName, spectatorName, ((int) time));

        controllerTag.setString("jrmcFuzion", fusionString);
        spectatorTag.setString("jrmcFuzion", fusionString);

        this.setSE(10, true);
        spectator.setSE(11, true);

        JRMCoreH.PlyrSettingsRem(this.player, DBCSettings.FUSION_ENABLED);
        JRMCoreH.PlyrSettingsRem(spectator.player, DBCSettings.FUSION_ENABLED);

        controllerTag.setByte("jrmcState2", (byte) 0);
        spectatorTag.setByte("jrmcState2", (byte) 0);

        spectator.setSE(3, false);
        spectator.setSE(4, false);
        spectator.setSE(5, false);

        this.stats.restoreHealthPercent(100);
        spectator.stats.restoreHealthPercent(100);
        this.stats.restoreKiPercent(100);
        spectator.stats.restoreKiPercent(100);
    }

    public float getFusionMastery(DBCData controller, DBCData spectator) {
        float mastery = 0f;

        Form form = controller.getForm();
        if (form != null) {
            mastery = controller.getDBCInfo().getFormLevel(form.id);
            if (spectator.getDBCInfo().hasFormUnlocked(form.id))
                mastery = ValueUtil.clamp(mastery + spectator.getDBCInfo().getFormLevel(form.id), 0, form.mastery.getMaxLevel());
        }
        return mastery;
    }

    public PlayerDBCInfo getDBCInfo() {
        return PlayerDataUtil.getDBCInfo(player);
    }

    @Override
    public EntityAura getAuraEntity() {
        return this.auraEntity;
    }

    @Override
    public void setAuraEntity(EntityAura aura) {
        this.auraEntity = aura;
    }

    @Override
    public Entity getEntity() {
        return player;
    }

    @Override
    public int getFormID() {
        return addonFormID;
    }

    /**
     * Set a players lock on state!
     *
     * @param lockOnTarget Reference to new target Entity or null to remove lock on.
     */
    public void setLockOnTarget(EntityLivingBase lockOnTarget) {

        if (FMLCommonHandler.instance().getEffectiveSide() == Side.SERVER) {
            DBCLockOn.Update packet;
            if (lockOnTarget == null) {
                packet = new DBCLockOn.Update();
            } else {
                packet = new DBCLockOn.Update(lockOnTarget.getEntityId());
            }
            DBCNetwork.sendToPlayer(packet, (EntityPlayerMP) player);
            return;
        }


        if (side == Side.CLIENT) {
            if (player == Minecraft.getMinecraft().thePlayer) {
                DBCLockOn.Update.setLockOnTarget(lockOnTarget);
            }
            return;
        }
    }

    public IEntityLivingBase getLockOnTarget() {
        if (LockOn != null) {
            return (IEntityLivingBase) NpcAPI.Instance().getIEntity(LockOn);
        }

        return null;
    }

    public boolean hasLockOnTarget() {
        return getLockOnTarget() != null;
    }

    @Override
    public HashMap getDBCAuras(boolean secondary) {
        return null;
    }

    @Override
    public List<EntityCusPar> getParticles() {
        return particleRenderQueue;
    }

    @Override
    public int getActiveAuraColor() {
        return activeAuraColor;
    }

    @Override
    public void setActiveAuraColor(int color) {
        activeAuraColor = color;
    }

    @Override
    public int calculateMindBonuses() {
        int mindBonus = 0;
        // TODO: Think of a nice way to implement mind bonuses / penalties.
        //      I do not quite like the idea of using `PlayerBonus`es.

        // While records are live the old forms take no mind
        if (ContentSystem.usesRecords()) {
            mindBonus += super.calculateMindBonuses();
        } else {
            FormController formController = FormController.getInstance();
            for (int formID : getDBCInfo().unlockedForms) {
                IForm form = formController.get(formID);
                if (form != null)
                    mindBonus -= form.getMindRequirement();
            }
        }

        for (CustomSkillContainer container : customSkills.values()) {
            ICustomSkill skill = SkillController.Instance.getSkill(container.getSkillID());
            if (skill != null)
                mindBonus -= skill.getTotalMindCost(container.getLevel());
        }

        return mindBonus;
    }

    public FormDisplay.BodyColor getCurrentFormColorCustomization() {
        if (side.isClient())
            return currentCustomizedColors;

        Form form = getForm();
        if (form == null || !form.display.isCustomizable())
            return null;

        PlayerDBCInfo info = getDBCInfo();
        return info.configuredFormColors.get(form.id);
    }

    public int getColor(String type) {
        int customCol = currentCustomizedColors.getColor(type);
        if (customCol != -1)
            return customCol;

        // While records are live the form is a record, and only a client draws one
        DrawnForm record = ContentSystem.usesRecords() && player.worldObj.isRemote ? DrawnForm.selected(player) : null;
        Form form = record == null ? getForm() : null;
        int formCol = record != null ? record.color(type) : form != null ? form.display.getColor(type) : -1;
        return formCol != -1 ? formCol : DNSColors.of(type, DNS, skinType);
    }

    public Set<FacePartData.Part> getDisabledFaceParts() {
        return FacePartData.getDisabledParts(null, getForm(), cachedOverlays, JRMCoreH.dnsEyes(DNS));
    }

    public void sendCurrentFormColorData() {
        FormDisplay.BodyColor currentColors = getCurrentFormColorCustomization();
        NBTTagCompound dataNeededOnClient = new NBTTagCompound();

        if (currentColors != null) {
            NBTTagCompound colorCompound = new NBTTagCompound();
            currentColors.writeToNBT(colorCompound);
            dataNeededOnClient.setTag("CustomFormColors", colorCompound);
        }

        DBCNetwork.sendTracking(new PingFormColorPacket(this, dataNeededOnClient), player);
    }

    @Override
    Map<String, PlayerBonus> serverBonuses() {
        return BonusController.getInstance().getPlayerBonus(player);
    }
}
