package kamkeel.npcdbc.hook;

import net.minecraft.entity.player.EntityPlayer;

/** An attribute with what else raises it: {@code base} is it without any form, {@code value} with the form. */
public interface FormBonuses {
    int apply(EntityPlayer player, int attribute, int base, int value);
}
