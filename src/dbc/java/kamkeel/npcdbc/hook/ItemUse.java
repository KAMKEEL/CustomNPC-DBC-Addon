package kamkeel.npcdbc.hook;

import kamkeel.npcdbc.constants.Effects;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.StatCollector;

/** What our items do. Without CustomNPC+ they stay in the world, but do nothing. */
public interface ItemUse {
    ItemUse REFUSED = new ItemUse() {
        @Override
        public boolean mayUse(EntityPlayer player) {
            if (!player.worldObj.isRemote)
                player.addChatMessage(new ChatComponentTranslation("npcdbc.itemNeedsCustomNpcs"));
            return false;
        }

        @Override
        public boolean capsule(EntityPlayer player, int type, int tier) {
            return mayUse(player);
        }

        @Override
        public void fruitEaten(EntityPlayer player) {
        }

        @Override
        public void requestFusion(EntityPlayer player, EntityPlayer target, boolean rightSide, String hash, int tier) {
        }

        @Override
        public String effectName(int effect) {
            String name = effect == Effects.REGEN_HEALTH ? "health" : effect == Effects.REGEN_KI ? "ki" : "stamina";
            return StatCollector.translateToLocal("effect." + name + "regeneration");
        }
    };

    /** Asked before a fruit is eaten or Potara are split. A refusal tells the player why. */
    boolean mayUse(EntityPlayer player);

    /** Returns false if nothing happened. The capsule is then neither consumed nor put on cooldown. */
    boolean capsule(EntityPlayer player, int type, int tier);

    void fruitEaten(EntityPlayer player);

    void requestFusion(EntityPlayer player, EntityPlayer target, boolean rightSide, String hash, int tier);

    /** The name of a regeneration capsule's effect. */
    String effectName(int effect);
}
