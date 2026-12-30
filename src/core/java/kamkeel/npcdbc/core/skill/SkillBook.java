package kamkeel.npcdbc.core.skill;

import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.core.player.PlayerStore;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordStore;
import kamkeel.npcdbc.core.record.Resolved;
import kamkeel.npcdbc.core.record.Resolver;
import kamkeel.npcdbc.core.record.Value;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.UUID;

/**
 * Who has learned which skill how far. A player holds one level per permanent ID, so no skill is learned twice,
 * and a new skill under an old name starts at 0. Saving throws as {@link PlayerStore#save} does.
 */
public final class SkillBook {
    public static final String LEVEL = "level";

    public enum Result {
        DONE, KNOWN, NOT_LEARNED, MAXED, NOT_ENOUGH_MIND, NOT_ENOUGH_TP, CANCELED
    }

    private final RecordStore records;
    private final Resolver resolver;
    private final PlayerStore players;

    public SkillBook(RecordStore records, Resolver resolver, PlayerStore players) {
        this.records = records;
        this.resolver = resolver;
        this.players = players;
    }

    /** The running server's skills. Null while no server runs. */
    public static SkillBook server() {
        return Content.records() == null ? null : new SkillBook(Content.records(), Content.resolver(), Content.players());
    }

    /** Null if there is no such skill, or it is disabled. */
    public Skill skill(RecordId id) {
        Resolved resolved = resolver.resolve(id);
        return resolved == null || !resolved.enabled() || resolved.record().kind() != ContentKind.SKILL ? null : resolved.as(Skill.TYPE);
    }

    public List<Skill> skills() {
        List<Skill> skills = new ArrayList<>();
        for (ContentRecord record : records.all()) {
            Skill skill = record.kind() == ContentKind.SKILL ? skill(record.id()) : null;
            if (skill != null)
                skills.add(skill);
        }
        return skills;
    }

    /** By key, or by the name of a custom one. Null if there is none. */
    public Skill find(String typed) {
        ResourceKey key = ResourceKey.parse(typed);
        if (key == null)
            key = ResourceKey.parse(ResourceKey.NAMESPACE + ":" + ResourceKey.CUSTOM_PREFIX + typed);
        ContentRecord record = key == null ? null : records.find(ContentKind.SKILL, key);
        return record == null ? null : skill(record.id());
    }

    /** 0 if not learned. A level above the maximum counts as the maximum and stays saved. */
    public int level(UUID player, Skill skill) {
        return level(players.load(player), skill);
    }

    private static int level(PlayerRecords owned, Skill skill) {
        Value value = owned.get(skill.id(), LEVEL);
        if (value == null || !(value.data() instanceof Number))
            return 0;
        return (int) Math.max(0, Math.min(((Number) value.data()).longValue(), skill.maxLevel()));
    }

    public int usedMind(UUID player) {
        PlayerRecords owned = players.load(player);
        long used = 0;
        for (RecordId id : owned.owned().keySet()) {
            Skill skill = skill(id);
            if (skill != null)
                used += skill.totalMindCost(level(owned, skill));
        }
        return (int) Math.min(used, Integer.MAX_VALUE);
    }

    /** For admins and scripts: sets the level for free, without looking at mind. Posts an event for a new skill. */
    public Result teach(Trainee player, Skill skill, int level) {
        level = Math.max(1, Math.min(level, skill.maxLevel()));
        int old = level(player.uuid(), skill);
        if (old == level)
            return Result.KNOWN;
        if (old == 0 && !player.mayLearn(skill))
            return Result.CANCELED;
        save(player.uuid(), skill, level);
        return Result.DONE;
    }

    /** One level up, for the player's TP. */
    public Result upgrade(Trainee player, Skill skill) {
        int level = level(player.uuid(), skill);
        if (level == 0)
            return Result.NOT_LEARNED;
        if (level >= skill.maxLevel())
            return Result.MAXED;
        int next = level + 1;
        if ((long) player.freeMind() - usedMind(player.uuid()) < skill.mindCost(next))
            return Result.NOT_ENOUGH_MIND;
        OptionalInt cost = player.upgradeCost(skill, next, skill.tpCost(next));
        if (!cost.isPresent())
            return Result.CANCELED;
        // A script may have changed the level meanwhile
        if (level(player.uuid(), skill) != level)
            return Result.CANCELED;
        int tp = Math.max(0, cost.getAsInt());
        if (player.tp() < tp)
            return Result.NOT_ENOUGH_TP;
        // First, so that a failed save costs nothing
        save(player.uuid(), skill, next);
        player.takeTp(tp);
        return Result.DONE;
    }

    /** Gives no TP back. */
    public Result unlearn(Trainee player, Skill skill) {
        if (level(player.uuid(), skill) == 0)
            return Result.NOT_LEARNED;
        if (!player.mayUnlearn(skill))
            return Result.CANCELED;
        PlayerRecords owned = players.load(player.uuid());
        owned.remove(skill.id());
        players.save(player.uuid(), owned);
        return Result.DONE;
    }

    private void save(UUID player, Skill skill, int level) {
        PlayerRecords owned = players.load(player);
        owned.set(skill.id(), LEVEL, Value.constant(level));
        players.save(player, owned);
    }
}
