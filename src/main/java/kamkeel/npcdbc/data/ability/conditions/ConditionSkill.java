package kamkeel.npcdbc.data.ability.conditions;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import kamkeel.npcdbc.client.gui.component.SubGuiSelectSkill;
import kamkeel.npcdbc.constants.DBCSkills;
import kamkeel.npcdbc.controllers.SkillController;
import kamkeel.npcdbc.data.ability.DBCAbilityFieldProvider;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.data.registry.KeyedRef;
import kamkeel.npcdbc.data.skill.CustomSkill;
import kamkeel.npcs.controllers.data.ability.conditions.ConditionCompare;
import kamkeel.npcs.controllers.data.ability.enums.UserType;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import noppes.npcs.client.gui.builder.FieldDef;

import java.util.List;

public class ConditionSkill extends ConditionCompare {
    private int dbcSkill = -1;
    private final KeyedRef<CustomSkill> customSkill = new KeyedRef<>(SkillController.Instance);
    private int skillLevel = 0;
    private boolean isCustom = false;

    public ConditionSkill() {
        this.typeId = "condition.npcdbc.skill";
        this.name = "condition.npcdbc.skill";
        this.userType = UserType.PLAYER_ONLY;
    }

    @Override
    protected float getEntityValue(EntityLivingBase entity) {
        DBCData data = DBCData.get((EntityPlayer) entity);
        return isCustom ? data.getCustomSkillLevel(customSkill.get()) : data.getSkillLevel(dbcSkill);
    }

    @Override
    protected float getThreshold() {
        return getSkillLevel();
    }

    @Override
    protected boolean checkEntity(EntityLivingBase entity) {
        if (!(entity instanceof EntityPlayer) || !isSkillValid()) return false;

        DBCData data = DBCData.get((EntityPlayer) entity);
        boolean hasSkill = isCustom ? data.hasCustomSkill(customSkill.get()) : data.hasSkill(dbcSkill);
        return hasSkill && (getSkillLevel() == 0 || super.checkEntity(entity));
    }

    private boolean isSkillValid() {
        return isCustom ? customSkill.exists() : dbcSkill > 0 && dbcSkill < DBCSkills.values().length;
    }

    @Override
    protected void getExtraDefinitions(List<FieldDef> defs) {
        defs.add(DBCAbilityFieldProvider.skillSubGui("condition.skill_id", this::getSkillId, this::setSkillId,
            () -> isCustom ? SubGuiSelectSkill.MODE_CUSTOM : SubGuiSelectSkill.MODE_DBC,
            mode -> isCustom = mode == SubGuiSelectSkill.MODE_CUSTOM));

        defs.add(FieldDef.intField("condition.skill_level", this::getSkillLevel, this::setSkillLevel).range(0, 10));

        defs.add(FieldDef.labelField("condition.is_custom", () -> "§e" + (isCustom ? "Yes" : "No")));
    }

    @SideOnly(Side.CLIENT)
    @Override
    public String getConditionSummary() {
        String filterLabel = StatCollector.translateToLocal(getFilter().toString());
        String skillName = "None";
        if (isCustom) {
            if (customSkill.isSet()) {
                CustomSkill skill = customSkill.get();
                skillName = skill != null ? skill.getStringId() : customSkill.getKey();
            }
        } else if (dbcSkill > 0) {
            skillName = "DBC Skill " + dbcSkill;
        }
        return "[" + filterLabel + "] Skill: " + skillName;
    }

    @Override
    protected void writeExtraNBT(NBTTagCompound nbt) {
        if (isCustom)
            customSkill.writeToNBT(nbt, "skillKey");
        else
            nbt.setInteger("skillId", dbcSkill);
        nbt.setInteger("skillLevel", skillLevel);
        nbt.setBoolean("isCustom", isCustom);
    }

    @Override
    protected void readExtraNBT(NBTTagCompound nbt) {
        isCustom = nbt.getBoolean("isCustom");
        if (isCustom) {
            dbcSkill = -1;
            customSkill.readFromNBT(nbt, "skillKey", "skillId");
        } else {
            dbcSkill = nbt.getInteger("skillId");
            customSkill.clear();
        }
        skillLevel = nbt.getInteger("skillLevel");
    }

    /**
     * @return the DBC skill ID, or the session ID of the custom skill
     */
    public int getSkillId() {
        return isCustom ? customSkill.getID() : dbcSkill;
    }

    /**
     * Interprets the ID by the current mode, so set the mode first.
     */
    public void setSkillId(int skillId) {
        dbcSkill = -1;
        customSkill.clear();
        if (skillId < 0)
            return;
        if (isCustom)
            customSkill.setID(skillId);
        else if (skillId < DBCSkills.values().length)
            dbcSkill = skillId;
    }

    public int getSkillLevel() {
        return skillLevel;
    }

    public void setSkillLevel(int skillLevel) {
        this.skillLevel = Math.max(0, Math.min(10, skillLevel));
    }
}
