package kamkeel.npcdbc.controllers;

import kamkeel.npcdbc.constants.DBCSyncType;
import kamkeel.npcdbc.data.skill.CustomSkill;
import kamkeel.npcdbc.network.DBCPacketHandler;
import kamkeel.npcdbc.network.packets.get.DBCInfoSyncPacket;
import kamkeel.npcdbc.util.NBTHelper;
import kamkeel.npcs.network.enums.EnumSyncAction;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import java.util.HashMap;

public class DBCSyncController {

    public static void syncPlayer(EntityPlayerMP player) {
        FormController.getInstance().syncPlayer(player);
        AuraController.getInstance().syncPlayer(player);
        OutlineController.getInstance().syncPlayer(player);

        NBTTagList list = NBTHelper.nbtIntegerObjectMap(SkillController.Instance.customSkills, s -> s.writeToNBT());
        NBTTagCompound compound = new NBTTagCompound();
        compound.setTag("Data", list);
        DBCPacketHandler.Instance.sendToPlayer(new DBCInfoSyncPacket(DBCSyncType.SKILL, EnumSyncAction.RELOAD, -1, compound), player);
    }

    private static KeyedController<?> getKeyedController(int synctype) {
        switch (synctype) {
            case DBCSyncType.FORM:
                return FormController.getInstance();
            case DBCSyncType.AURA:
                return AuraController.getInstance();
            case DBCSyncType.OUTLINE:
                return OutlineController.getInstance();
            default:
                return null;
        }
    }

    public static void clientSync(int synctype, NBTTagCompound compound) {
        KeyedController<?> controller = getKeyedController(synctype);
        if (controller != null) {
            controller.clientReload(compound);
        } else if (synctype == DBCSyncType.SKILL) {
            NBTTagList list = compound.getTagList("Data", 10);
            SkillController.Instance.customSkillsSync = NBTHelper.javaIntegerObjectMap(list, t -> {
                CustomSkill skill = new CustomSkill();
                skill.readFromNBT(t);
                return skill;
            });

            SkillController.Instance.customSkills = SkillController.Instance.customSkillsSync;
            SkillController.Instance.customSkillsSync = new HashMap<>();
        }
    }

    public static void clientSyncUpdate(int synctype, NBTTagCompound compound) {
        KeyedController<?> controller = getKeyedController(synctype);
        if (controller != null) {
            controller.clientUpdate(compound);
        } else if (synctype == DBCSyncType.SKILL) {
            CustomSkill skill = new CustomSkill();
            skill.readFromNBT(compound);
            SkillController.Instance.customSkills.put(skill.id, skill);
        }
    }

    public static void clientSyncRemove(int synctype, int id) {
        KeyedController<?> controller = getKeyedController(synctype);
        if (controller != null)
            controller.clientRemove(id);
        else if (synctype == DBCSyncType.SKILL)
            SkillController.Instance.customSkills.remove(id);
    }
}
