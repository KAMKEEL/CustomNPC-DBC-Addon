package kamkeel.npcdbc.items;

import cpw.mods.fml.common.registry.GameRegistry;
import kamkeel.npcdbc.LocalizationHelper;
import kamkeel.npcdbc.config.ConfigCapsules;
import kamkeel.npcdbc.items.capsules.ItemHealthCapsule;
import kamkeel.npcdbc.items.capsules.ItemKiCapsule;
import kamkeel.npcdbc.items.capsules.ItemMiscCapsule;
import kamkeel.npcdbc.items.capsules.ItemRegenCapsule;
import kamkeel.npcdbc.items.capsules.ItemStaminaCapsule;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;

public class ModItems {
    public static Item KiCapsules;
    public static Item HealthCapsules;
    public static Item StaminaCapsules;
    public static Item MiscCapsules;
    public static Item RegenCapsules;

    public static Item FruitOfMight;

    public static Item Potaras;

    /**
     * Declare and register items. Do NOT add recipes here!
     */
    public static void init(CreativeTabs tab) {
        if (ConfigCapsules.EnableCapsules) {
            if (ConfigCapsules.EnableKiCapsule) {
                KiCapsules = new ItemKiCapsule();
                register(KiCapsules, tab, "kicapsule");
            }
            if (ConfigCapsules.EnableHealthCapsule) {
                HealthCapsules = new ItemHealthCapsule();
                register(HealthCapsules, tab, "healthcapsule");
            }
            if (ConfigCapsules.EnableStaminaCapsule) {
                StaminaCapsules = new ItemStaminaCapsule();
                register(StaminaCapsules, tab, "staminacapsule");
            }
            if (ConfigCapsules.EnableMiscCapsule) {
                MiscCapsules = new ItemMiscCapsule();
                register(MiscCapsules, tab, "misccapsule");
            }

            if (ConfigCapsules.EnableRegenCapsules) {
                RegenCapsules = new ItemRegenCapsule();
                register(RegenCapsules, tab, "regencapsule");
            }
        }

        FruitOfMight = new ItemFruitOfMight(5, 0.4f, false).setTextureName(LocalizationHelper.MOD_PREFIX + "fruitofmight");
        register(FruitOfMight, tab, FruitOfMight.getUnlocalizedName());

        Potaras = new ItemPotara();
        register(Potaras, tab, "potara");
    }

    private static void register(Item item, CreativeTabs tab, String name) {
        item.setCreativeTab(tab);
        GameRegistry.registerItem(item, name);
    }
}
