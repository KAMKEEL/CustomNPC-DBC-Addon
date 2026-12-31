package kamkeel.npcdbc.core.skill;

import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.record.Field;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordType;
import kamkeel.npcdbc.core.record.RecordValues;

import java.util.Objects;

/**
 * A skill record's settings. The description is null without one, and {@code stringId} too: it is the name scripts
 * knew a 1.2.1 skill by, its {@code s_id}.
 */
public record Skill(RecordId id, ResourceKey key, String name, String stringId, String description, int maxLevel,
                    int[] tpCosts, int[] mindCosts) {
    /** As in 1.2.1. */
    public static final int MAX_LEVEL = 10;

    static final Field<String> NAME = Field.text("name");
    static final Field<String> STRING_ID = Field.text("stringId");
    static final Field<String> DESCRIPTION = Field.text("description");
    static final Field<Integer> LEVELS = Field.integer("maxLevel", 1, 1, MAX_LEVEL);
    /** What reaching each level from the one below costs. A level without a cost repeats the last, as in 1.2.1. */
    static final Field<int[]> TP_COST = Field.perLevel("tpCost", MAX_LEVEL, 0);
    static final Field<int[]> MIND_COST = Field.perLevel("mindCost", MAX_LEVEL, 0);

    public static final RecordType<Skill> TYPE = RecordType.of(Skill::new, NAME, STRING_ID, DESCRIPTION, LEVELS, TP_COST, MIND_COST);

    public Skill {
        tpCosts = tpCosts.clone();
        mindCosts = mindCosts.clone();
    }

    private Skill(RecordValues values) {
        this(values.id(), values.key(), Objects.toString(values.get(NAME), values.key().toString()),
            values.get(STRING_ID), values.get(DESCRIPTION), values.get(LEVELS), values.get(TP_COST), values.get(MIND_COST));
    }

    @Override
    public int[] tpCosts() {
        return tpCosts.clone();
    }

    @Override
    public int[] mindCosts() {
        return mindCosts.clone();
    }

    public int tpCost(int level) {
        return tpCosts[index(level)];
    }

    public int mindCost(int level) {
        return mindCosts[index(level)];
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
