package kamkeel.npcdbc.fixtures;

import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.player.MemoryPlayerStore;
import kamkeel.npcdbc.core.player.PlayerStore;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.InheritingResolver;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordStore;
import kamkeel.npcdbc.core.record.Resolver;
import kamkeel.npcdbc.core.record.Value;
import kamkeel.npcdbc.core.skill.Skill;
import kamkeel.npcdbc.core.skill.SkillBook;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;

/** Stores in memory with one skill in place of the world's, so that no file is written. Close to put them back. */
final class MemorySkills implements AutoCloseable {
    private final RecordStore worldRecords = Content.records();
    private final PlayerStore worldPlayers = Content.players();
    private final Resolver worldResolver = Content.resolver();
    final RecordStore records = new RecordStore();

    /** A skill of 3 levels that costs 100 TP and 10 mind a level. */
    MemorySkills() {
        Content.start(records, new MemoryPlayerStore(records), new InheritingResolver(records));
        add();
    }

    void add() {
        Fields fields = Fields.builder()
            .set(Skill.MAX_LEVEL_VALUE, Value.constant(3))
            .set(Skill.TP_COST + 1, Value.constant(100))
            .set(Skill.MIND_COST + 1, Value.constant(10))
            .build();
        records.put(new ContentRecord(RecordId.random(), ContentKind.SKILL, ResourceKey.custom("fx_record"), null, fields));
    }

    static void command(ICommandSender sender, String arguments) {
        MinecraftServer.getServer().getCommandManager().executeCommand(sender, "/npcdbcskill " + arguments);
    }

    int level(EntityPlayer player) {
        SkillBook book = SkillBook.server();
        return book.level(player.getUniqueID(), book.find("fx_record"));
    }

    @Override
    public void close() {
        Content.start(worldRecords, worldPlayers, worldResolver);
    }
}
