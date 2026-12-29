package kamkeel.npcdbc.hook;

import net.minecraft.entity.player.EntityPlayer;

/** Status effects of the addon. Without CustomNPC+ nobody has one and none can be given. */
public interface PlayerEffects {
    PlayerEffects NONE = new PlayerEffects() {
        @Override
        public boolean hasEffect(EntityPlayer player, int id) {
            return false;
        }

        @Override
        public void applyEffect(EntityPlayer player, int id) {
        }

        @Override
        public void applyEffect(EntityPlayer player, int id, int duration) {
        }

        @Override
        public boolean allowSenzuConsumption(EntityPlayer player) {
            return true;
        }

        @Override
        public void recordDamage(EntityPlayer player, double damageAmount) {
        }
    };

    boolean hasEffect(EntityPlayer player, int id);

    void applyEffect(EntityPlayer player, int id);

    void applyEffect(EntityPlayer player, int id, int duration);

    /** Counts the senzu. Too many give the bloated effect, and then no more are allowed. */
    boolean allowSenzuConsumption(EntityPlayer player);

    /** Much damage in a short time gives the human spirit effect. */
    void recordDamage(EntityPlayer player, double damageAmount);
}
