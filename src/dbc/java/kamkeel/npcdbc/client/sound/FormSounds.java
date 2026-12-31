package kamkeel.npcdbc.client.sound;

import kamkeel.npcdbc.core.form.FormBook;
import kamkeel.npcdbc.client.render.ClientRecords;
import kamkeel.npcdbc.client.render.DrawnForm;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.data.SoundSource;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Plays a form record's sounds when a player this client sees takes it or leaves it. */
public final class FormSounds {
    /** A player who just appeared may be in a form that this client only now hears of. */
    private static final int SETTLING = 100;
    private static final Map<UUID, RecordId> FORMS = new HashMap<>();
    private static int played;

    private FormSounds() {
    }

    /** How many sounds were played since the game started, for tests. */
    public static int played() {
        return played;
    }

    @SuppressWarnings("unchecked")
    public static void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) {
            FORMS.clear();
            return;
        }
        for (EntityPlayer player : (Iterable<EntityPlayer>) mc.theWorld.playerEntities) {
            RecordId form = ClientRecords.of(player).selected(FormBook.ACTIVE);
            UUID id = player.getUniqueID();
            boolean known = FORMS.containsKey(id);
            RecordId last = FORMS.put(id, form);
            if (!known || Objects.equals(form, last) || player.ticksExisted < SETTLING)
                continue;
            DrawnForm drawn = DrawnForm.of(form != null ? form : last, player);
            if (drawn != null)
                play(form != null ? drawn.looks().sounds().ascend() : drawn.looks().sounds().descend(), player);
        }
    }

    private static void play(String sound, EntityPlayer player) {
        if (sound.isEmpty())
            return;
        new ClientSound(new SoundSource(sound, player)).play(false);
        played++;
    }
}
