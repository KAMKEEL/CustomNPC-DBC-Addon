package kamkeel.npcdbc;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import kamkeel.npcdbc.items.ModItems;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;

/** What startup does only with CustomNPC+, in the order it is called. {@code main} implements it. */
interface CustomNpcsEntry {
    default void setHooks() {
    }

    default void registerEvents() {
        FMLCommonHandler.instance().bus().register(new DBCServerEvents());
    }

    default CreativeTabs itemTab() {
        return new CreativeTabs("npcdbc") {
            @Override
            @SideOnly(Side.CLIENT)
            public Item getTabIconItem() {
                return ModItems.FruitOfMight;
            }
        };
    }

    default void registerScriptApi() {
    }

    default void init() {
    }

    default void registerPackets() {
    }

    default void loadContent() {
    }

    default void registerProfile() {
    }
}
