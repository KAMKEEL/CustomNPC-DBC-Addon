package kamkeel.npcdbc.items;

import kamkeel.npcdbc.LocalizationHelper;
import kamkeel.npcdbc.config.ConfigDBCGameplay;
import kamkeel.npcdbc.hook.Hooks;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public class ItemFruitOfMight extends ItemFood {

    public ItemFruitOfMight(int saturation, float eatTime, boolean wolfFeed) {
        super(saturation, eatTime, wolfFeed);

        this.setMaxStackSize(ConfigDBCGameplay.FruitOfMightStackSize);
        this.setAlwaysEdible();
        this.setMaxDamage(0);
        this.setUnlocalizedName("fruitofmight");
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return LocalizationHelper.ITEM_PREFIX + "fruitofmight";
    }

    public EnumRarity getRarity(ItemStack p_77613_1_) {
        return EnumRarity.uncommon;
    }

    protected void onFoodEaten(ItemStack itemStack, World world, EntityPlayer player) {
        if (!world.isRemote) {
            Hooks.ITEM_USE.get().fruitEaten(player);
        }
    }

    @Override
    public ItemStack onItemRightClick(ItemStack itemStackIn, World worldIn, EntityPlayer player) {
        // Only the server refuses: the client can't finish eating without it.
        if (!worldIn.isRemote && !Hooks.ITEM_USE.get().mayUse(player))
            return itemStackIn;
        player.setItemInUse(itemStackIn, this.getMaxItemUseDuration(itemStackIn));

        return itemStackIn;
    }
}
