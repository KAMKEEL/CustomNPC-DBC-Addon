package kamkeel.npcdbc.controllers;

import kamkeel.npcdbc.constants.DBCSyncType;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;

public class DBCSyncController {

    public static void syncPlayer(EntityPlayerMP player) {
        FormController.getInstance().syncPlayer(player);
        AuraController.getInstance().syncPlayer(player);
        OutlineController.getInstance().syncPlayer(player);
        SkillController.getInstance().syncPlayer(player);
    }

    private static KeyedController<?> getKeyedController(int synctype) {
        switch (synctype) {
            case DBCSyncType.FORM:
                return FormController.getInstance();
            case DBCSyncType.AURA:
                return AuraController.getInstance();
            case DBCSyncType.OUTLINE:
                return OutlineController.getInstance();
            case DBCSyncType.SKILL:
                return SkillController.getInstance();
            default:
                return null;
        }
    }

    public static void clientSync(int synctype, NBTTagCompound compound) {
        KeyedController<?> controller = getKeyedController(synctype);
        if (controller != null)
            controller.clientReload(compound);
    }

    public static void clientSyncUpdate(int synctype, NBTTagCompound compound) {
        KeyedController<?> controller = getKeyedController(synctype);
        if (controller != null)
            controller.clientUpdate(compound);
    }

    public static void clientSyncRemove(int synctype, int id) {
        KeyedController<?> controller = getKeyedController(synctype);
        if (controller != null)
            controller.clientRemove(id);
    }
}
