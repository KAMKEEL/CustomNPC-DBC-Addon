package kamkeel.npcdbc.network;

import kamkeel.npcdbc.core.key.ContentKind;
import net.minecraft.entity.player.EntityPlayer;
import noppes.npcs.CustomNpcsPermissions;
import noppes.npcs.NoppesUtilServer;
import noppes.npcs.config.ConfigMain;

public class DBCAddonPermissions {
    public static final CustomNpcsPermissions.Permission GLOBAL_DBCFORM = new CustomNpcsPermissions.Permission("customnpcs.global.dbc.form");
    public static final CustomNpcsPermissions.Permission GLOBAL_DBCAURA = new CustomNpcsPermissions.Permission("customnpcs.global.dbc.aura");
    public static final CustomNpcsPermissions.Permission GLOBAL_DBCOUTLINE = new CustomNpcsPermissions.Permission("customnpcs.global.dbc.outline");

    public static boolean mayRequest(EntityPlayer player) {
        return !ConfigMain.OpsOnly || NoppesUtilServer.isOp(player);
    }

    /** CustomNPC+ decides. Skills have no editing permission, so nobody may edit them over the network. */
    public static boolean mayEdit(EntityPlayer player, ContentKind kind) {
        switch (kind) {
            case FORM: return CustomNpcsPermissions.hasPermission(player, GLOBAL_DBCFORM);
            case AURA: return CustomNpcsPermissions.hasPermission(player, GLOBAL_DBCAURA);
            case OUTLINE: return CustomNpcsPermissions.hasPermission(player, GLOBAL_DBCOUTLINE);
            default: return false;
        }
    }
}
