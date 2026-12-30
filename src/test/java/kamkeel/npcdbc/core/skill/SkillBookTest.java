package kamkeel.npcdbc.core.skill;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.player.MemoryPlayerStore;
import kamkeel.npcdbc.core.player.PlayerStore;
import kamkeel.npcdbc.core.record.ChildPolicy;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.InheritingResolver;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordStore;
import kamkeel.npcdbc.core.record.Value;
import org.junit.Test;

import java.util.OptionalInt;
import java.util.UUID;

import static kamkeel.npcdbc.core.skill.SkillBook.Result.CANCELED;
import static kamkeel.npcdbc.core.skill.SkillBook.Result.DONE;
import static kamkeel.npcdbc.core.skill.SkillBook.Result.KNOWN;
import static kamkeel.npcdbc.core.skill.SkillBook.Result.MAXED;
import static kamkeel.npcdbc.core.skill.SkillBook.Result.NOT_ENOUGH_MIND;
import static kamkeel.npcdbc.core.skill.SkillBook.Result.NOT_ENOUGH_TP;
import static kamkeel.npcdbc.core.skill.SkillBook.Result.NOT_LEARNED;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class SkillBookTest {
    private static final class Player implements Trainee {
        final UUID uuid = UUID.randomUUID();
        int tp = 1000, mind = 100, events;
        boolean cancel;
        Integer scriptCost;
        Runnable script = () -> {
        };

        @Override
        public UUID uuid() {
            return uuid;
        }

        @Override
        public int tp() {
            return tp;
        }

        @Override
        public void takeTp(int amount) {
            tp -= amount;
        }

        @Override
        public int freeMind() {
            return mind;
        }

        @Override
        public boolean mayLearn(Skill skill) {
            events++;
            return !cancel;
        }

        @Override
        public OptionalInt upgradeCost(Skill skill, int level, int cost) {
            events++;
            script.run();
            return cancel ? OptionalInt.empty() : OptionalInt.of(scriptCost == null ? cost : scriptCost);
        }

        @Override
        public boolean mayUnlearn(Skill skill) {
            events++;
            return !cancel;
        }
    }

    private final RecordStore records = new RecordStore();
    private final PlayerStore players = new MemoryPlayerStore(records);
    private final SkillBook book = new SkillBook(records, new InheritingResolver(records), players);
    private final Player player = new Player();

    private Skill skill(String name, int maxLevel, int tp, int mind) {
        Fields fields = Fields.builder()
            .set(Skill.MAX_LEVEL_VALUE, Value.constant(maxLevel))
            .set(Skill.TP_COST + 1, Value.constant(tp))
            .set(Skill.MIND_COST + 1, Value.constant(mind))
            .build();
        ContentRecord record = new ContentRecord(RecordId.random(), ContentKind.SKILL, ResourceKey.custom(name), null, fields);
        records.put(record);
        return book.skill(record.id());
    }

    @Test
    public void upgradingTakesTpAndCountsMind() {
        Skill skill = skill("fly", 3, 100, 10);

        assertEquals(NOT_LEARNED, book.upgrade(player, skill));
        assertEquals(DONE, book.teach(player, skill, 1));
        assertEquals(1000, player.tp);
        assertEquals(DONE, book.upgrade(player, skill));
        assertEquals(2, book.level(player.uuid, skill));
        assertEquals(900, player.tp);
        assertEquals(20, book.usedMind(player.uuid));
        assertEquals(DONE, book.upgrade(player, skill));
        assertEquals(MAXED, book.upgrade(player, skill));
        assertEquals(800, player.tp);
    }

    @Test
    public void whatCannotBePaidChangesNothing() {
        Skill skill = skill("fly", 3, 100, 10);
        Skill other = skill("swim", 3, 0, 45);
        book.teach(player, skill, 1);
        book.teach(player, other, 2);

        assertEquals(NOT_ENOUGH_MIND, book.upgrade(player, skill));
        player.mind = 200;
        player.tp = 99;
        assertEquals(NOT_ENOUGH_TP, book.upgrade(player, skill));
        player.cancel = true;
        assertEquals(CANCELED, book.upgrade(player, skill));
        assertEquals(CANCELED, book.unlearn(player, skill));
        assertEquals(1, book.level(player.uuid, skill));
        assertEquals(99, player.tp);
    }

    @Test
    public void aScriptSetsTheCost() {
        Skill skill = skill("fly", 3, 100, 0);
        book.teach(player, skill, 1);
        player.scriptCost = 7;

        assertEquals(DONE, book.upgrade(player, skill));
        assertEquals(993, player.tp);
    }

    @Test
    public void aScriptThatChangesTheLevelStopsTheUpgrade() {
        Skill skill = skill("fly", 3, 100, 0);
        book.teach(player, skill, 1);
        player.script = () -> book.teach(player, skill, 3);

        assertEquals(CANCELED, book.upgrade(player, skill));
        assertEquals(3, book.level(player.uuid, skill));
        assertEquals(1000, player.tp);
    }

    @Test
    public void aSkillIsNotLearnedTwice() {
        Skill skill = skill("fly", 3, 100, 0);

        assertEquals(DONE, book.teach(player, skill, 1));
        assertEquals(KNOWN, book.teach(player, skill, 1));
        assertEquals(DONE, book.teach(player, skill, 9));
        assertEquals(3, book.level(player.uuid, skill));
        assertEquals(1, players.load(player.uuid).owned().size());
        assertEquals("only learning it is an event", 1, player.events);
        assertEquals(DONE, book.unlearn(player, skill));
        assertEquals(NOT_LEARNED, book.unlearn(player, skill));
        assertEquals(0, book.level(player.uuid, skill));
    }

    @Test
    public void aNewSkillWithADeletedOnesNameStartsAtZero() {
        Skill old = skill("fly", 3, 0, 10);
        book.teach(player, old, 3);
        records.delete(old.id(), ChildPolicy.CASCADE);
        Skill replacement = skill("fly", 3, 0, 10);

        assertNull(book.skill(old.id()));
        assertEquals(0, book.level(player.uuid, replacement));
        assertEquals(0, book.usedMind(player.uuid));
        assertEquals(replacement.id(), book.find("fly").id());
        assertEquals(replacement.id(), book.find("npcdbc:custom/fly").id());
    }

    @Test
    public void aLevelAboveTheMaximumCountsAsTheMaximumAndIsKept() {
        Skill skill = skill("fly", 5, 0, 1);
        book.teach(player, skill, 5);
        records.put(records.get(skill.id()).withFields(Fields.builder().set(Skill.MAX_LEVEL_VALUE, Value.constant(2)).build()));

        assertEquals(2, book.level(player.uuid, book.skill(skill.id())));
        assertEquals(Value.constant(5), players.load(player.uuid).get(skill.id(), SkillBook.LEVEL));
    }

    @Test
    public void aLevelWithoutACostTakesTheOneBelow() {
        Skill skill = skill("fly", 4, 100, 10);
        records.put(records.get(skill.id()).withFields(records.get(skill.id()).fields()
            .then(Fields.builder().set(Skill.TP_COST + 3, Value.constant(300)).build())));
        skill = book.skill(skill.id());

        assertEquals(100, skill.tpCost(2));
        assertEquals(300, skill.tpCost(4));
        assertEquals(300, skill.tpCost(99));
        assertEquals(40, skill.totalMindCost(99));
    }
}
