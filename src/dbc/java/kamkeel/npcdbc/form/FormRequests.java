package kamkeel.npcdbc.form;

import kamkeel.npcdbc.ContentSystem;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.form.FormBook;
import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.core.record.RecordId;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;

/**
 * What a player's own client may ask for. Nothing it says is taken on trust: each is checked against what the server
 * has of the player.
 */
public final class FormRequests {
    /** Ticks before the same request counts again, so a client can't keep the server saving and sending. */
    private static final int INTERVAL = 5;
    private static final int TRANSFORM = 0, REVERT = 1, SELECT = 2, WHEEL = 3;
    private static final Map<EntityPlayerMP, int[]> NEXT = new WeakHashMap<>();

    private FormRequests() {
    }

    private static boolean refused(EntityPlayerMP player, int request) {
        if (!ContentSystem.usesRecords() || Content.players() == null || player.isDead || player.getHealth() <= 0)
            return true;
        int[] next = NEXT.computeIfAbsent(player, key -> new int[4]);
        // A respawned player counts ticks from 0 again but finds the old entry, as entities are equal by their ID
        int wait = next[request] - player.ticksExisted;
        if (wait > 0 && wait <= INTERVAL)
            return true;
        next[request] = player.ticksExisted + INTERVAL;
        return false;
    }

    /** Into the form the player's selection leads to now; the client doesn't name one. */
    public static void transform(EntityPlayerMP player) {
        if (refused(player, TRANSFORM))
            return;
        PlayerRecords records = PlayerForms.records(player);
        RecordForm target = PlayerForms.book(player).target(records);
        if (target == null)
            return;
        FormBook.Ascent ascent = PlayerForms.transform(player, target);
        if (ascent.refusal() != null)
            FormRefusals.say(player, ascent.refusal(), target, PlayerForms.level(player, records, target.id()));
    }

    public static void revert(EntityPlayerMP player, boolean full) {
        if (!refused(player, REVERT))
            PlayerForms.descend(player, full, false);
    }

    /** A null record clears the selection. */
    public static void select(EntityPlayerMP player, RecordId id) {
        if (refused(player, SELECT))
            return;
        PlayerRecords records = PlayerForms.records(player);
        RecordForm form = PlayerForms.book(player).form(id);
        if (id != null && (form == null || !records.owns(id))
            || Objects.equals(id, records.selected(FormBook.SHELF.slot()))
            && (id != null || FormBook.selectedDbc(records) < 0))
            return;
        records.select(FormBook.SHELF.slot(), id);
        PlayerForms.save(player, records);
        ChatComponentText message = new ChatComponentText(form == null ? "§9" : "§a");
        message.appendSibling(new ChatComponentTranslation(form == null ? "npcdbc.clearedSelection" : "npcdbc.formSelect"));
        if (form != null)
            message.appendText(" " + form.menuName());
        player.addChatMessage(message);
    }

    public static void saveWheel(EntityPlayerMP player, List<RecordId> slots) {
        if (refused(player, WHEEL))
            return;
        for (RecordId id : slots)
            if (id != null && PlayerForms.book(player).form(id) == null)
                return;
        PlayerRecords records = PlayerForms.records(player);
        PlayerRecords before = records.copy();
        if (FormBook.setWheel(records, slots) && !records.selections().equals(before.selections()))
            PlayerForms.save(player, records);
    }
}
