package kamkeel.npcdbc.fixtures;

import kamkeel.npcdbc.controllers.AuraController;
import kamkeel.npcdbc.controllers.CapsuleController;
import kamkeel.npcdbc.controllers.FormController;
import kamkeel.npcdbc.controllers.OutlineController;
import kamkeel.npcdbc.controllers.SkillController;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.player.PlayerCodec;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.core.record.RecordCodec;
import kamkeel.npcdbc.core.record.RecordSource;
import net.minecraft.nbt.NBTTagCompound;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * What the server sends at login. Client and server must describe it with the same lines.
 */
public class SyncedContent {

    /** The player is only used on the server. */
    public static List<String> describe(UUID player) {
        List<String> lines = new ArrayList<>();
        FormController.getInstance().customForms.values().forEach(form -> add(lines, "form " + form.id + " " + form.name, form.writeToNBT()));
        AuraController.getInstance().customAuras.values().forEach(aura -> add(lines, "aura " + aura.id + " " + aura.name, aura.writeToNBT()));
        OutlineController.getInstance().customOutlines.values().forEach(outline -> add(lines, "outline " + outline.id + " " + outline.name, outline.writeToNBT()));
        SkillController.Instance.customSkills.values().forEach(skill -> add(lines, "skill " + skill.id, skill.writeToNBT()));
        CapsuleController capsules = CapsuleController.getInstance();
        lines.add("SYNC capsules strength " + capsules.capsuleStrength);
        lines.add("SYNC capsules cooldowns " + capsules.capsuleCooldowns);
        lines.add("SYNC capsules effect times " + capsules.capsuleEffectTimes);
        // A server has a store, its client only the mirror.
        RecordSource records = Content.records() != null ? Content.records() : Content.CLIENT;
        records.all().forEach(record -> lines.add("SYNC record " + RecordCodec.write(record)));
        PlayerRecords has = Content.players() != null ? Content.players().load(player) : Content.CLIENT_PLAYERS.own();
        lines.add("SYNC player " + PlayerCodec.write(has));
        Collections.sort(lines);
        return lines;
    }

    private static void add(List<String> lines, String name, NBTTagCompound compound) {
        NbtFiller.flatten(compound).forEach((path, value) -> lines.add("SYNC " + name + " " + path + " = " + value));
    }
}
