package kamkeel.npcdbc.core.player;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.record.ChildPolicy;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordStore;
import kamkeel.npcdbc.core.record.Value;
import org.junit.Test;

import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class PlayerStoreTest {
    @Test
    public void onlyDeletedRecordsAreForgotten() {
        RecordStore records = new RecordStore();
        ContentRecord skill = new ContentRecord(RecordId.random(), ContentKind.SKILL, ResourceKey.custom("fly"), null, Fields.EMPTY);
        records.put(skill);
        RecordId missing = RecordId.random();
        PlayerStore players = new MemoryPlayerStore(records);
        UUID player = UUID.randomUUID();

        PlayerRecords data = players.load(player);
        data.set(skill.id(), "level", Value.constant(3));
        data.select("skill", skill.id());
        data.add(missing);
        data.setProgress(skill.id(), "mastery", Value.constant(1));
        data.setProgress(missing, "mastery", Value.constant(1));
        assertFalse(players.load(player).owns(skill.id()));
        players.save(player, data);
        assertEquals(Value.constant(3), players.load(player).get(skill.id(), "level"));

        records.delete(skill.id(), ChildPolicy.CASCADE);

        PlayerRecords after = players.load(player);
        assertFalse(after.owns(skill.id()));
        assertNull(after.selected("skill"));
        assertTrue(after.owns(missing));
        assertNull(after.progress(skill.id(), "mastery"));
        assertEquals(Value.constant(1), after.progress(missing, "mastery"));
    }
}
