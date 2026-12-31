package kamkeel.npcdbc.hook;

import kamkeel.npcdbc.core.Content;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;

import java.util.Collections;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Control and management of players' profile slots, which CustomNPC+ or Scribe take over. DBC keeps the data of each
 * slot; whoever implements this tells it what happens through {@code PlayerProfiles}. Server only.
 */
public interface ProfileControl {
    enum Action {
        LIST, CREATE, SWITCH, COPY, DELETE
    }

    /** Whether {@code actor} may do this to the profiles of {@code player}. The operations don't ask it themselves. */
    boolean may(EntityPlayer actor, EntityPlayerMP player, Action action);

    int activeSlot(EntityPlayerMP player);

    Set<Integer> slots(EntityPlayerMP player);

    /** The new slot, or empty if refused. */
    OptionalInt create(EntityPlayerMP player);

    /** False if refused, as are the other operations. */
    boolean switchTo(EntityPlayerMP player, int slot);

    boolean copy(EntityPlayerMP player, int from, int to);

    boolean delete(EntityPlayerMP player, int slot);

    /** With no profiles: the slots DBC has data of are kept, and none can be chosen. */
    ProfileControl NONE = new ProfileControl() {
        @Override
        public boolean may(EntityPlayer actor, EntityPlayerMP player, Action action) {
            return false;
        }

        @Override
        public int activeSlot(EntityPlayerMP player) {
            return Content.players() == null ? 0 : Content.players().slots(player.getUniqueID()).active();
        }

        @Override
        public Set<Integer> slots(EntityPlayerMP player) {
            return Content.players() == null ? Collections.singleton(0) : Content.players().slots(player.getUniqueID()).known();
        }

        @Override
        public OptionalInt create(EntityPlayerMP player) {
            return OptionalInt.empty();
        }

        @Override
        public boolean switchTo(EntityPlayerMP player, int slot) {
            return false;
        }

        @Override
        public boolean copy(EntityPlayerMP player, int from, int to) {
            return false;
        }

        @Override
        public boolean delete(EntityPlayerMP player, int slot) {
            return false;
        }
    };
}
