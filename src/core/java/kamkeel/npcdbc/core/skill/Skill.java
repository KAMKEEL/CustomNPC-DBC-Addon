package kamkeel.npcdbc.core.skill;

import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.record.Field;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordType;
import kamkeel.npcdbc.core.record.RecordValues;

/** A skill record's settings. */
public final class Skill {
    /** As in 1.2.1. */
    public static final int MAX_LEVEL = 10;

    static final Field<String> NAME = Field.text("name");
    static final Field<String> DESCRIPTION = Field.text("description");
    static final Field<Integer> LEVELS = Field.integer("maxLevel", 1, 1, MAX_LEVEL);
    /** What reaching each level from the one below costs. A level without a cost repeats the last, as in 1.2.1. */
    static final Field<int[]> TP_COST = Field.perLevel("tpCost", MAX_LEVEL, 0);
    static final Field<int[]> MIND_COST = Field.perLevel("mindCost", MAX_LEVEL, 0);

    static final RecordType<Skill> TYPE = RecordType.of(Skill::new, NAME, DESCRIPTION, LEVELS, TP_COST, MIND_COST);

    private final RecordId id;
    private final ResourceKey key;
    private final String name;
    private final String description;
    private final int maxLevel;
    private final int[] tpCost;
    private final int[] mindCost;

    private Skill(RecordValues values) {
        id = values.id();
        key = values.key();
        String named = values.get(NAME);
        name = named != null ? named : key.toString();
        description = values.get(DESCRIPTION);
        maxLevel = values.get(LEVELS);
        tpCost = values.get(TP_COST);
        mindCost = values.get(MIND_COST);
    }

    public RecordId id() {
        return id;
    }

    public ResourceKey key() {
        return key;
    }

    public String name() {
        return name;
    }

    /** Null without one. */
    public String description() {
        return description;
    }

    public int maxLevel() {
        return maxLevel;
    }

    public int tpCost(int level) {
        return tpCost[index(level)];
    }

    public int mindCost(int level) {
        return mindCost[index(level)];
    }

    public int totalMindCost(int level) {
        long sum = 0;
        for (int i = 1; i <= Math.min(level, maxLevel); i++)
            sum += mindCost(i);
        return (int) Math.min(sum, Integer.MAX_VALUE);
    }

    private int index(int level) {
        return Math.max(1, Math.min(level, maxLevel)) - 1;
    }
}
