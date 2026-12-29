package kamkeel.npcdbc.hook;

import JinRyuu.JRMCore.JRMCoreConfig;
import net.minecraft.entity.player.EntityPlayer;

/** How much more life kaioken costs in the form a player is in. */
public interface KaiokenDrain {
    KaiokenDrain DBC = (player, race, state) -> JRMCoreConfig.KaiokenFormHealthCost[race][state];

    float of(EntityPlayer player, int race, int state);
}
