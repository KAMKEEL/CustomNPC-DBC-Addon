package kamkeel.npcdbc.client.render;

import JinRyuu.DragonBC.common.Items.ItemsDBC;
import JinRyuu.JRMCore.JRMCoreConfig;
import JinRyuu.JRMCore.JRMCoreH;
import JinRyuu.JRMCore.i.ExtendedPlayer;
import JinRyuu.JRMCore.items.ItemVanity;
import kamkeel.npcdbc.items.ItemPotara;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** What DBC has told this client about a player's appearance. {@code index} is the player's in DBC's arrays. */
public record ClientDBCLook(int index, int race, int state, int rage, String dns, String hairCode, int tailState) {
    /** Null while DBC hasn't sent it. */
    public static ClientDBCLook of(EntityPlayer player) {
        try {
            for (int index = 0; index < JRMCoreH.plyrs.length; index++) {
                if (!JRMCoreH.plyrs[index].equals(player.getCommandSenderName()))
                    continue;
                String[] body = JRMCoreH.data1[index].split(";");
                return new ClientDBCLook(index, Integer.parseInt(body[0]),
                    Integer.parseInt(first(JRMCoreH.data2, index, "0")), Integer.parseInt(first(JRMCoreH.data4, index, "0")),
                    body[1], ExtendedPlayer.get(player).getHairCode(), Integer.parseInt(first(JRMCoreH.dat19, index, "0")));
            }
        } catch (NullPointerException | ArrayIndexOutOfBoundsException | NumberFormatException e) {
            return null;
        }
        return null;
    }

    private static String first(String[] data, int index, String fallback) {
        return data == null || index >= data.length || data[index] == null ? fallback : data[index].split(";")[0];
    }

    public static boolean shouldRenderHair(EntityPlayer player, int playerID) {
        String[] s;
        try {
            s = JRMCoreH.data1[playerID].split(";");
        } catch (Exception e) {
            return false;
        }
        ItemStack helmetStack = player.inventory.armorItemInSlot(3);

        boolean helmetOn = helmetStack != null && helmetStack.getItem() != null;
        boolean vanityHelmetOn = false;
        String[][] slot_vanity_num = new String[8][];
        int[] vanitySlots = new int[8];
        for (int i = 0; i < 8; ++i) {
            slot_vanity_num[i] = s[8 + i].split(",");
            vanitySlots[i] = Integer.parseInt(slot_vanity_num[i][0]);
            if (!vanityHelmetOn && vanitySlots[i] > 0) {
                Item vanityItem = Item.getItemById(vanitySlots[i]);
                vanityHelmetOn = vanityItem instanceof ItemVanity && ((ItemVanity) vanityItem).armorType == 5 && vanitySlots[i] != Item.getIdFromItem(ItemsDBC.Coat_2) && vanitySlots[i] != Item.getIdFromItem(ItemsDBC.Coat);
            }
        }
        if (helmetStack != null && helmetStack.getItem() instanceof ItemPotara)
            vanityHelmetOn = true;

        return JRMCoreConfig.HHWHO ? !helmetOn && !vanityHelmetOn || vanityHelmetOn : true;
    }
}
