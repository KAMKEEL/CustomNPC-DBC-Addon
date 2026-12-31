package kamkeel.npcdbc.form;

import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.Value;
import net.minecraft.nbt.NBTTagCompound;

import java.util.ArrayList;
import java.util.Map;

/** The heat and form timers that the conversion of a 1.2.1 world leaves in a profile slot's records. */
public final class CarriedState {
    private CarriedState() {
    }

    public static boolean any(PlayerRecords records) {
        return records.carriedHeat() != 0 || records.progress().values().stream()
            .anyMatch(values -> values.containsKey(PlayerRecords.CARRIED_TIMER));
    }

    /**
     * Moves them into the player's tags, where a tag that holds something already wins. Nothing is written to the tags
     * of an inactive slot: they are only there once it is played.
     *
     * @return whether the records changed and have to be saved
     */
    public static boolean move(PlayerRecords records, NBTTagCompound persisted) {
        boolean moved = false;
        float heat = records.carriedHeat();
        if (heat != 0) {
            if (!persisted.hasKey(PlayerForms.HEAT))
                persisted.setFloat(PlayerForms.HEAT, heat);
            records.setCarriedHeat(0);
            moved = true;
        }
        for (Map.Entry<RecordId, Map<String, Value>> form : new ArrayList<>(records.progress().entrySet())) {
            Value left = form.getValue().get(PlayerRecords.CARRIED_TIMER);
            if (left == null)
                continue;
            NBTTagCompound timers = persisted.getCompoundTag(PlayerForms.TIMERS);
            String id = form.getKey().toString();
            if (!timers.hasKey(id) && left.data() instanceof Number ticks) {
                timers.setInteger(id, ticks.intValue());
                persisted.setTag(PlayerForms.TIMERS, timers);
            }
            records.setProgress(form.getKey(), PlayerRecords.CARRIED_TIMER, null);
            moved = true;
        }
        return moved;
    }
}
