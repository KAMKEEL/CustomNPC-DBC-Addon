package kamkeel.npcdbc.fixtures;

import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.form.FormBook;
import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.core.player.PlayerSlots;
import kamkeel.npcdbc.form.PlayerForms;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.hook.ProfileControl;
import kamkeel.npcs.controllers.ProfileController;
import kamkeel.npcs.controllers.data.profile.EnumProfileOperation;
import net.minecraft.entity.player.EntityPlayerMP;

import java.util.List;
import java.util.UUID;

/**
 * CustomNPC+'s profiles and DBC's data of each slot. Changes the player's data, so it runs last. CustomNPC+ locks a
 * profile until its own thread has saved it, so each change gets a step of its own.
 */
final class FormPlayProfiles {
    private static final int WAIT = 20;

    private final FormPlay play;
    private final List<String> report;
    private int step, first, second;

    FormPlayProfiles(FormPlay play, List<String> report) {
        this.play = play;
        this.report = report;
    }

    /** Ticks to wait, or null when done. */
    Integer step(EntityPlayerMP player) {
        ProfileControl profiles = Hooks.PROFILES.get();
        UUID uuid = player.getUniqueID();
        RecordForm form = FormPlay.form("fixture_strong");
        switch (step++) {
            case 0: {
                report.add("STEP  profile slots");
                first = profiles.activeSlot(player);
                play.check("DBC knows the active slot " + first, slots(uuid).bound() && slots(uuid).active() == first);
                setLevel(player, form, 12);
                second = profiles.create(player).orElse(-1);
                play.check("a slot is created: " + second, second >= 0 && profiles.slots(player).contains(second));
                return WAIT;
            }
            case 1:
                play.check("switched to it", profiles.switchTo(player, second));
                play.check("its slot is active", slots(uuid).active() == second);
                play.check("it has no forms", PlayerForms.records(player).isEmpty());
                setLevel(player, form, 3);
                return WAIT;
            case 2:
                play.check("switched back", profiles.switchTo(player, first));
                play.check("the first slot is as it was",
                    PlayerForms.records(player).owns(form.id()) && level(player, form) == 12);
                return WAIT;
            case 3:
                // CustomNPC+ changes slots on its own screens and commands too
                play.check("CustomNPC+ copies", ProfileController.Instance.cloneSlot(player, second, 7, false)
                    .getResult() == EnumProfileOperation.SUCCESS);
                play.check("DBC copied its data", FormBook.level(slots(uuid).get(7), form.id()) == 3);
                return WAIT;
            case 4:
                play.check("CustomNPC+ removes", ProfileController.Instance.removeSlot(player, 7)
                    .getResult() == EnumProfileOperation.SUCCESS);
                play.check("DBC dropped it", !slots(uuid).known().contains(7));
                return WAIT;
            case 5:
                play.check("deleted", profiles.delete(player, second));
                play.check("and its data", !slots(uuid).known().contains(second));
                play.check("the first is untouched", level(player, form) == 12);
                return WAIT;
            default:
                return null;
        }
    }

    private static void setLevel(EntityPlayerMP player, RecordForm form, float level) {
        PlayerRecords records = PlayerForms.records(player);
        records.add(form.id());
        FormBook.setLevel(records, form, level);
        PlayerForms.save(player, records);
    }

    private static PlayerSlots slots(UUID player) {
        return Content.players().slots(player);
    }

    private static float level(EntityPlayerMP player, RecordForm form) {
        return FormBook.level(PlayerForms.records(player), form.id());
    }
}
