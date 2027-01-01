package kamkeel.npcdbc.profile;

import kamkeel.npcdbc.NPCDBC;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.player.PlayerStore;
import kamkeel.npcdbc.form.PlayerForms;
import kamkeel.npcdbc.hook.Hooks;
import net.minecraft.entity.player.EntityPlayer;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * What whoever manages profile slots ({@code Hooks.PROFILES}) tells DBC, so that the data it keeps per slot follows.
 * Server only. A failure is logged and never stops the caller.
 */
public final class PlayerProfiles {
    private PlayerProfiles() {
    }

    /** The slot the player plays now. Call it at login and after each switch. */
    public static void activate(EntityPlayer player, int slot) {
        boolean[] changed = new boolean[1];
        change(player.getUniqueID(), players -> changed[0] = players.activate(player.getUniqueID(), slot));
        if (changed[0]) {
            PlayerForms.linkLoadedMastery(player);
            Hooks.RECALCULATE_ATTRIBUTES.get().accept(player);
        }
    }

    /** As {@link #activate(EntityPlayer, int)}, for a player who is not there. */
    public static void activate(UUID player, int slot) {
        change(player, players -> players.activate(player, slot));
    }

    /** A slot was copied over another. */
    public static void copy(UUID player, int from, int to) {
        change(player, players -> players.copySlot(player, from, to));
    }

    /** A slot was deleted, or a new one made with this number. */
    public static void delete(UUID player, int slot) {
        change(player, players -> players.deleteSlot(player, slot));
    }

    private static void change(UUID player, Consumer<PlayerStore> change) {
        PlayerStore players = Content.players();
        if (players == null)
            return;
        // Mastery that is not saved yet belongs to the slot the player is in now
        PlayerForms.flush(player);
        PlayerForms.discard(player);
        try {
            change.accept(players);
        } catch (RuntimeException e) {
            NPCDBC.LOG.error("Could not follow the profile slots of {}", player, e);
        }
    }
}
