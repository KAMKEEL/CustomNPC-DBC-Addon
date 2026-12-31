package kamkeel.npcdbc.migration;

import java.util.List;

/** As 1.2.1's {@code CustomSkill}. The record's name is the one players see, {@code stringId} the one scripts use. */
final class SkillConversion {
    private static final int MAX_LEVEL = 10;

    private SkillConversion() {
    }

    static Out convert(Tag skill, String fileName, Report report) {
        Out out = new Out().set("name", skill.has("name") ? skill.text("name") : fileName).set("stringId", fileName);
        // The file name wins in 1.2.1.
        skill.ignore("s_id");
        if (skill.has("description"))
            out.set("description", skill.text("description"));
        int maxLevel = skill.integer("maxLevel");
        out.set("maxLevel", maxLevel);
        if (maxLevel < 1 || maxLevel > MAX_LEVEL)
            report.note(skill.path() + ".maxLevel", maxLevel + " is kept, but counts as " + Math.max(1, Math.min(maxLevel, MAX_LEVEL)));
        costs(out, "tpCost", skill, "tpCosts", report);
        costs(out, "mindCost", skill, "mindCosts", report);
        return out;
    }

    private static void costs(Out out, String name, Tag skill, String key, Report report) {
        List<Integer> costs = skill.numbers(key);
        for (int level = 1; level <= costs.size(); level++) {
            int cost = costs.get(level - 1);
            if (level <= MAX_LEVEL) {
                out.set(name + "." + level, cost);
                if (cost < 0)
                    report.note(skill.path() + "." + key, "level " + level + " costs " + cost + ", which counts as the cost before it");
            } else {
                report.skipped(skill.path() + "." + key, "the cost of level " + level + " has no place: levels end at " + MAX_LEVEL);
            }
        }
    }
}
