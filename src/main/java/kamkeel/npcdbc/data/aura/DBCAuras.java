package kamkeel.npcdbc.data.aura;

import kamkeel.npcdbc.AddonRegistries;

public class DBCAuras {
    public static Aura FRUIT_OF_MIGHT;

    public static void register() {
        FRUIT_OF_MIGHT = AddonRegistries.AURAS.register("fruit_of_might", aura -> {
            aura.name = "Fruit of Might";
            aura.display.setColor("color1", 0x0);
            aura.display.setColor("color3", 0xb329ba);
            aura.display.hasLightning = true;
            aura.display.lightningColor = 0xb329ba;
        });
    }
}
