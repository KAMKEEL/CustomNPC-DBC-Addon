package kamkeel.npcdbc.hook;

import kamkeel.npcdbc.core.key.ResourceKey;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;

import java.util.OptionalInt;

/** Script events for what DBC does to a player. A script can cancel all but the revival, and set what a skill costs. */
public interface PlayerEvents {
    PlayerEvents NONE = new PlayerEvents() {
        @Override
        public boolean formChangeCanceled(EntityPlayer player, int after) {
            return false;
        }

        @Override
        public boolean senzuCanceled(EntityPlayer player) {
            return false;
        }

        @Override
        public void revived(EntityPlayer player) {
        }

        @Override
        public boolean knockoutCanceled(EntityPlayer player, DamageSource source) {
            return false;
        }

        @Override
        public OptionalInt skillLearned(EntityPlayer player, int id, int cost) {
            return OptionalInt.of(cost);
        }

        @Override
        public OptionalInt skillUpgraded(EntityPlayer player, int id, int cost, int level) {
            return OptionalInt.of(cost);
        }

        @Override
        public boolean unlearnCanceled(EntityPlayer player, int id) {
            return false;
        }

        @Override
        public boolean recordSkillLearnCanceled(EntityPlayer player, ResourceKey key) {
            return false;
        }

        @Override
        public OptionalInt recordSkillUpgraded(EntityPlayer player, ResourceKey key, int cost, int level) {
            return OptionalInt.of(cost);
        }

        @Override
        public boolean recordSkillUnlearnCanceled(EntityPlayer player, ResourceKey key) {
            return false;
        }
    };

    /** Only for DBC's own forms, before the change. */
    boolean formChangeCanceled(EntityPlayer player, int after);

    boolean senzuCanceled(EntityPlayer player);

    void revived(EntityPlayer player);

    boolean knockoutCanceled(EntityPlayer player, DamageSource source);

    /** Returns the cost after the event, or nothing if it was canceled. */
    OptionalInt skillLearned(EntityPlayer player, int id, int cost);

    /** Like {@link #skillLearned}. ID 100 is the racial skill. */
    OptionalInt skillUpgraded(EntityPlayer player, int id, int cost, int level);

    boolean unlearnCanceled(EntityPlayer player, int id);

    /** As {@link #skillLearned}, for a skill record. */
    boolean recordSkillLearnCanceled(EntityPlayer player, ResourceKey key);

    OptionalInt recordSkillUpgraded(EntityPlayer player, ResourceKey key, int cost, int level);

    boolean recordSkillUnlearnCanceled(EntityPlayer player, ResourceKey key);
}
