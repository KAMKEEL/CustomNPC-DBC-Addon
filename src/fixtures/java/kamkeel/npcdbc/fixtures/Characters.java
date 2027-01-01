package kamkeel.npcdbc.fixtures;

import JinRyuu.JRMCore.JRMCoreH;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;

/** A Saiyan's DBC values. Without CustomNPC+ types, so that every mode can use it. */
final class Characters {
    private Characters() {
    }

    /** Makes the player this race, with a skin of DBC's own: on another skin body and eye colors don't show. */
    static void wearOwnSkin(EntityPlayer player, int race) {
        // On top of what the player has: DBC reads keys a new character doesn't list
        NBTTagCompound nbt = player.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        NBTTagCompound character = character(1000);
        for (Object key : character.func_150296_c())
            nbt.setTag((String) key, character.getTag((String) key).copy());
        nbt.setByte("jrmcRace", (byte) race);
        nbt.setByte("jrmcTlmd", (byte) 0);
        nbt.setString("jrmcDNS", FixtureSteps.DNS.substring(0, 13) + "1" + FixtureSteps.DNS.substring(14));
        player.getEntityData().setTag(EntityPlayer.PERSISTED_NBT_TAG, nbt);
    }

    static NBTTagCompound character(int stat) {
        NBTTagCompound nbt = new NBTTagCompound();
        String[] stats = {"jrmcStrI", "jrmcDexI", "jrmcCnsI", "jrmcWilI", "jrmcIntI", "jrmcCncI"};
        for (int i = 0; i < stats.length; i++)
            nbt.setInteger(stats[i], stat + i);
        nbt.setInteger("jrmcBdy", 20000);
        nbt.setInteger("jrmcEnrgy", 5000);
        nbt.setInteger("jrmcStamina", 3000);
        nbt.setByte("jrmcRace", (byte) 1);
        nbt.setByte("jrmcPwrtyp", (byte) 1);
        nbt.setByte("jrmcClass", (byte) 0);
        nbt.setByte("jrmcRelease", (byte) 50);
        nbt.setByte("jrmcAlign", (byte) 80);
        nbt.setString("jrmcDNS", FixtureSteps.DNS);
        // DBC knows the racial skill only as TR and a level: anything else shows ERROR and cannot be descended from
        nbt.setString("jrmcSSltX", "TR5");
        // Without fly and jump, which take away fall damage
        nbt.setString("jrmcSSlts", "EN3,KP4,KF3,KK5,FZ5,DF3,KB2,");
        nbt.setByte("jrmcAccept", (byte) 1);
        // DBC gives points for a hit at random, and none above the maximum
        nbt.setInteger("jrmcTpint", JRMCoreH.getMaxTP());
        return nbt;
    }
}
