package kamkeel.npcdbc.controllers;

import kamkeel.npcdbc.api.skill.ICustomSkill;
import kamkeel.npcdbc.api.skill.ISkillHandler;
import kamkeel.npcdbc.constants.DBCSyncType;
import kamkeel.npcdbc.data.skill.CustomSkill;

public class SkillController extends KeyedController<CustomSkill> implements ISkillHandler {
    public static SkillController Instance = new SkillController();

    public SkillController() {
        Instance = this;
    }

    public static SkillController getInstance() {
        return Instance;
    }

    @Override
    protected CustomSkill newEntry() {
        return new CustomSkill();
    }

    @Override
    protected String folderName() {
        return "customskills";
    }

    @Override
    protected String mapListTag() {
        return "CustomSkills";
    }

    @Override
    protected int syncType() {
        return DBCSyncType.SKILL;
    }

    @Override
    public void delete(ICustomSkill skill) {
        if (skill != null)
            delete(skill.getId());
    }

    @Override
    public ICustomSkill getSkill(int id) {
        return get(id);
    }

    @Override
    public ICustomSkill getSkill(String stringLiteralId) {
        return get(stringLiteralId);
    }

    @Override
    public ICustomSkill getSkillFromKey(String key) {
        return getFromKey(key);
    }

    @Override
    public ICustomSkill createSkill(String stringLiteralId) {
        return createSkill(stringLiteralId, 1);
    }

    @Override
    public ICustomSkill createSkill(String stringLiteralId, int maxLevel) {
        return createSkill(stringLiteralId, maxLevel, null, null);
    }

    @Override
    public ICustomSkill createSkill(String stringLiteralId, int maxLevel, int[] tpCosts, int[] mindCosts) {
        if (hasName(stringLiteralId))
            return getSkill(stringLiteralId);

        return save(new CustomSkill(stringLiteralId, maxLevel, tpCosts, mindCosts));
    }

    @Override
    public ICustomSkill saveSkill(ICustomSkill skill) {
        return save((CustomSkill) skill);
    }
}
