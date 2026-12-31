package kamkeel.npcdbc.data;

import kamkeel.npcdbc.hook.ProfileControl;
import kamkeel.npcdbc.profile.PlayerProfiles;
import kamkeel.npcs.controllers.ProfileController;
import kamkeel.npcs.controllers.data.profile.EnumProfileOperation;
import kamkeel.npcs.controllers.data.profile.Profile;
import kamkeel.npcs.controllers.data.profile.ProfileOperation;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import noppes.npcs.CustomNpcsPermissions;
import noppes.npcs.config.ConfigMain;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Consumer;

/**
 * CustomNPC+'s profiles as the manager of profile slots. {@code MixinProfileController} passes on what CustomNPC+
 * does with them, from its own screens and commands too.
 */
public final class CustomNpcProfiles implements ProfileControl {
    /** Changes to the profiles of absent players, whose ID is known only once they are saved. */
    private static final Map<Profile, List<Consumer<UUID>>> offline = new WeakHashMap<>();

    public static void changed(Profile profile, Consumer<UUID> change) {
        if (profile.player == null) {
            offline.computeIfAbsent(profile, key -> new ArrayList<>()).add(change);
            return;
        }
        UUID player = profile.player.getUniqueID();
        // So that data from before there were slots is in the one it belongs to
        PlayerProfiles.activate(player, profile.getCurrentSlotId());
        change.accept(player);
    }

    public static void savedOffline(Profile profile, UUID player) {
        List<Consumer<UUID>> changes = offline.remove(profile);
        if (changes == null)
            return;
        PlayerProfiles.activate(player, profile.getCurrentSlotId());
        changes.forEach(change -> change.accept(player));
    }

    private static Profile profile(EntityPlayer player) {
        return ConfigMain.ProfilesEnabled ? ProfileController.Instance.getProfile(player) : null;
    }

    private static boolean succeeded(ProfileOperation operation) {
        return operation.getResult() == EnumProfileOperation.SUCCESS;
    }

    @Override
    public boolean may(EntityPlayer actor, EntityPlayerMP player, Action action) {
        if (!ConfigMain.ProfilesEnabled)
            return false;
        if (!actor.getUniqueID().equals(player.getUniqueID()))
            return CustomNpcsPermissions.hasPermission(actor, CustomNpcsPermissions.PROFILE_ADMIN);
        // What CustomNPC+'s own screen asks of a player
        return switch (action) {
            case LIST -> true;
            case CREATE -> CustomNpcsPermissions.hasPermission(actor, CustomNpcsPermissions.PROFILE_CREATE);
            case SWITCH -> CustomNpcsPermissions.hasPermission(actor, CustomNpcsPermissions.PROFILE_CHANGE);
            case DELETE -> CustomNpcsPermissions.hasPermission(actor, CustomNpcsPermissions.PROFILE_DELETE);
            default -> CustomNpcsPermissions.hasPermission(actor, CustomNpcsPermissions.PROFILE_ADMIN);
        };
    }

    @Override
    public int activeSlot(EntityPlayerMP player) {
        Profile profile = profile(player);
        return profile == null ? ProfileControl.NONE.activeSlot(player) : profile.getCurrentSlotId();
    }

    @Override
    public Set<Integer> slots(EntityPlayerMP player) {
        Profile profile = profile(player);
        return profile == null ? ProfileControl.NONE.slots(player) : new HashSet<>(profile.getSlots().keySet());
    }

    @Override
    public OptionalInt create(EntityPlayerMP player) {
        Profile profile = profile(player);
        if (profile == null)
            return OptionalInt.empty();
        Set<Integer> before = new HashSet<>(profile.getSlots().keySet());
        if (!succeeded(ProfileController.Instance.createSlotInternal(profile)))
            return OptionalInt.empty();
        return profile.getSlots().keySet().stream().filter(slot -> !before.contains(slot)).mapToInt(Integer::intValue).findFirst();
    }

    @Override
    public boolean switchTo(EntityPlayerMP player, int slot) {
        return ConfigMain.ProfilesEnabled && succeeded(ProfileController.Instance.changeSlot(player, slot));
    }

    @Override
    public boolean copy(EntityPlayerMP player, int from, int to) {
        return ConfigMain.ProfilesEnabled && succeeded(ProfileController.Instance.cloneSlot(player, from, to, false));
    }

    @Override
    public boolean delete(EntityPlayerMP player, int slot) {
        return ConfigMain.ProfilesEnabled && succeeded(ProfileController.Instance.removeSlot(player, slot));
    }
}
