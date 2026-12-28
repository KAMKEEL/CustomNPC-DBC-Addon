package kamkeel.npcdbc.items.capsules;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import kamkeel.npcdbc.LocalizationHelper;
import kamkeel.npcdbc.config.ConfigCapsules;
import kamkeel.npcdbc.constants.Capsule;
import kamkeel.npcdbc.constants.enums.EnumMiscCapsules;
import kamkeel.npcdbc.controllers.CapsuleController;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.util.Utility;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.List;
import java.util.UUID;

public class ItemMiscCapsule extends Item {

    protected IIcon[] icons;

    public ItemMiscCapsule() {
        this.setMaxStackSize(ConfigCapsules.MiscCapsuleMaxStack);
        this.setHasSubtypes(true);
        this.setMaxDamage(0);
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {

        int metadata = stack.getItemDamage();
        EnumMiscCapsules misc = EnumMiscCapsules.values()[metadata];
        return LocalizationHelper.ITEM_PREFIX + misc.getName().toLowerCase() + "_misccapsule";
    }

    @Override
    public void registerIcons(IIconRegister reg) {

        icons = new IIcon[EnumMiscCapsules.count()];
        String prefix = "npcdbc:misccapsules/";

        for (EnumMiscCapsules misc : EnumMiscCapsules.values()) {
            icons[misc.getMeta()] = reg.registerIcon(prefix + misc.getName().toLowerCase());
        }
    }

    @Override
    public IIcon getIconFromDamage(int meta) {
        if (meta >= 0 && meta < EnumMiscCapsules.count()) {
            return icons[meta];
        }
        return icons[0];
    }

    /**
     * Return an item rarity from EnumRarity
     */
    public EnumRarity getRarity(ItemStack item) {
        return EnumRarity.epic;
    }

    /**
     * returns a list of items with the same ID, but different meta (eg: dye returns 16 items)
     */
    @Override
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (EnumMiscCapsules miscCapsules : EnumMiscCapsules.values()) {
            list.add(new ItemStack(item, 1, miscCapsules.getMeta()));
        }
    }

    @Override
    public ItemStack onItemRightClick(ItemStack itemStack, World world, EntityPlayer player) {
        player.setItemInUse(itemStack, this.getMaxItemUseDuration(itemStack));
        if (world.isRemote)
            return itemStack;

        int meta = itemStack.getItemDamage();
        if (meta < 0 || meta >= EnumMiscCapsules.count())
            meta = 0;

        UUID playerUUID = Utility.getUUID(player);
        long remainingTime = CapsuleController.canUseMiscCapsule(playerUUID, meta);
        if (remainingTime > 0) {
            player.addChatComponentMessage(new ChatComponentText("§fCapsule is on cooldown for " + remainingTime + " seconds"));
            return itemStack;
        }

        if (!Hooks.ITEM_USE.get().capsule(player, Capsule.MISC, meta))
            return itemStack;

        itemStack.splitStack(1);
        if (itemStack.stackSize <= 0)
            player.destroyCurrentEquippedItem();
        CapsuleController.setMiscCapsule(playerUUID, meta);

        return itemStack;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.block;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack par1ItemStack) {
        return 100;
    }

    @Override
    public ItemStack onEaten(ItemStack par1ItemStack, World par2World, EntityPlayer par3EntityPlayer) {
        return par1ItemStack;
    }

    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack itemStack, EntityPlayer par2EntityPlayer, List par3List, boolean par4) {
        int meta = itemStack.getItemDamage();
        if (meta < 0 || meta >= EnumMiscCapsules.count())
            meta = 0;

        HashMap<Integer, Integer> miscCooldown = CapsuleController.Instance.capsuleCooldowns.get(Capsule.MISC);
        par3List.add(StatCollector.translateToLocalFormatted("capsule.cooldown", miscCooldown.get(meta)));
    }
}
