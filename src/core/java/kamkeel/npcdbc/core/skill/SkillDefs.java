package kamkeel.npcdbc.core.skill;

import kamkeel.npcdbc.core.record.FieldDef;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static kamkeel.npcdbc.core.record.FieldDef.*;
import static kamkeel.npcdbc.core.skill.Skill.*;

/** The rows of a skill's editor. 1.2.1 had none, so these are the names of what a skill holds. */
public final class SkillDefs {
    public static final List<FieldDef> ALL;

    static {
        List<FieldDef> all = new ArrayList<>();
        add(all, "Skill", "",
            text("Name", NAME, 40),
            text("Description", DESCRIPTION),
            integer("Max level", LEVELS, 1, MAX_LEVEL),
            // The limit is the number of levels: each field has one value per level.
            costs("Costs", MAX_LEVEL, TP_COST, MIND_COST),
            hidden(STRING_ID));
        ALL = Collections.unmodifiableList(all);
    }

    private SkillDefs() {
    }
}
