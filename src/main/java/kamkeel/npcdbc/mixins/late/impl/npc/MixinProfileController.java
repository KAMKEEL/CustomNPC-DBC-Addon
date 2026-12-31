package kamkeel.npcdbc.mixins.late.impl.npc;

import kamkeel.npcdbc.data.CustomNpcProfiles;
import kamkeel.npcdbc.profile.PlayerProfiles;
import kamkeel.npcs.controllers.ProfileController;
import kamkeel.npcs.controllers.data.profile.EnumProfileOperation;
import kamkeel.npcs.controllers.data.profile.Profile;
import kamkeel.npcs.controllers.data.profile.ProfileOperation;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

/** Keeps DBC's data per profile slot in step with CustomNPC+'s profiles, which post no event for every change. */
@Mixin(value = ProfileController.class, remap = false)
public abstract class MixinProfileController {
    /** The slot the clone being made goes to. */
    @Unique
    private int npcdbc$clonedTo;

    @Inject(method = "login", at = @At("RETURN"))
    private void npcdbc$login(EntityPlayer player, CallbackInfo ci) {
        Profile profile = player == null ? null : ProfileController.activeProfiles.get(player.getUniqueID());
        if (profile != null && !player.worldObj.isRemote)
            PlayerProfiles.activate(player, profile.getCurrentSlotId());
    }

    /** Every switch and rollback ends here, with the slot's data in the player. */
    @Inject(method = "loadSlotData(Lnet/minecraft/entity/player/EntityPlayer;Lkamkeel/npcs/controllers/data/profile/Profile;I)V",
        at = @At("TAIL"))
    private void npcdbc$loaded(EntityPlayer player, Profile profile, int slot, CallbackInfo ci) {
        PlayerProfiles.activate(player, slot);
    }

    /**
     * A new slot has nothing, so anything DBC has under its number is left over. Here every check has passed and the
     * slot is not listed yet, nor have the scripts run that could switch to it.
     */
    @Inject(method = "createSlotInternal",
        at = @At(value = "INVOKE", target = "Lkamkeel/npcs/controllers/data/profile/Slot;setLastLoaded(J)V"))
    private void npcdbc$create(Profile profile, CallbackInfoReturnable<ProfileOperation> cir) {
        int slot = 0;
        while (profile.getSlots().containsKey(slot))
            slot++;
        int created = slot;
        CustomNpcProfiles.changed(profile, player -> PlayerProfiles.delete(player, created));
    }

    @Inject(method = "removeSlotInternal", at = @At("RETURN"))
    private void npcdbc$remove(Profile profile, int slot, CallbackInfoReturnable<ProfileOperation> cir) {
        if (cir.getReturnValue().getResult() == EnumProfileOperation.SUCCESS)
            CustomNpcProfiles.changed(profile, player -> PlayerProfiles.delete(player, slot));
    }

    @Inject(method = "cloneSlotInternal", at = @At("HEAD"))
    private void npcdbc$cloning(Profile profile, int from, int to, boolean temporary, CallbackInfoReturnable<ProfileOperation> cir) {
        npcdbc$clonedTo = to;
        // As CustomNPC+ numbers a temporary slot
        if (temporary) {
            npcdbc$clonedTo = -1;
            while (profile.getSlots().containsKey(npcdbc$clonedTo))
                npcdbc$clonedTo--;
        }
    }

    @Inject(method = "cloneSlotInternal", at = @At("RETURN"))
    private void npcdbc$cloned(Profile profile, int from, int to, boolean temporary, CallbackInfoReturnable<ProfileOperation> cir) {
        int target = npcdbc$clonedTo;
        if (cir.getReturnValue().getResult() == EnumProfileOperation.SUCCESS)
            CustomNpcProfiles.changed(profile, player -> PlayerProfiles.copy(player, from, target));
    }

    @Inject(method = "saveOffline", at = @At("HEAD"))
    private void npcdbc$savedOffline(Profile profile, UUID player, CallbackInfo ci) {
        CustomNpcProfiles.savedOffline(profile, player);
    }
}
