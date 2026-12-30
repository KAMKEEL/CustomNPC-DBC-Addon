package kamkeel.npcdbc.core.skill;

import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.Resolved;
import kamkeel.npcdbc.core.record.Value;

/** A skill record's settings. A value of the wrong type counts as not set. */
public final class Skill {
    /** As in 1.2.1. */
    public static final int MAX_LEVEL = 10;

    public static final String NAME = "name";
    public static final String DESCRIPTION = "description";
    public static final String MAX_LEVEL_VALUE = "maxLevel";
    /** Followed by the level, such as {@code tpCost.1}. */
    public static final String TP_COST = "tpCost.";
    public static final String MIND_COST = "mindCost.";

    private final Resolved resolved;

    Skill(Resolved resolved) {
        this.resolved = resolved;
    }

    public RecordId id() {
        return resolved.record().id();
    }

    public ResourceKey key() {
        return resolved.record().key();
    }

    public String name() {
        Object name = data(NAME);
        return name instanceof String ? (String) name : key().toString();
    }

    /** Null without one. */
    public String description() {
        Object description = data(DESCRIPTION);
        return description instanceof String ? (String) description : null;
    }

    public int maxLevel() {
        return Math.max(1, Math.min(number(MAX_LEVEL_VALUE, 1), MAX_LEVEL));
    }

    /** What reaching this level from the one below costs. */
    public int tpCost(int level) {
        return cost(TP_COST, level);
    }

    public int mindCost(int level) {
        return cost(MIND_COST, level);
    }

    public int totalMindCost(int level) {
        long sum = 0;
        for (int i = 1; i <= Math.min(level, maxLevel()); i++)
            sum += mindCost(i);
        return (int) Math.min(sum, Integer.MAX_VALUE);
    }

    /** A level without a cost of its own takes the one of the closest level below, as 1.2.1 repeats the last. */
    private int cost(String prefix, int level) {
        for (int i = Math.max(1, Math.min(level, maxLevel())); i > 0; i--) {
            int cost = number(prefix + i, -1);
            if (cost >= 0)
                return cost;
        }
        return 0;
    }

    private int number(String name, int fallback) {
        Object data = data(name);
        return data instanceof Number ? (int) Math.min(((Number) data).longValue(), Integer.MAX_VALUE) : fallback;
    }

    private Object data(String name) {
        Value value = resolved.root().get(name);
        return value == null || value.kind() != Value.Kind.CONSTANT ? null : value.data();
    }
}
