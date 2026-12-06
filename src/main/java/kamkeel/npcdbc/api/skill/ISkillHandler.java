package kamkeel.npcdbc.api.skill;

public interface ISkillHandler {

    ICustomSkill getSkill(int id);

    ICustomSkill getSkill(String stringLiteralId);

    /**
     * @param key "namespace/name" key of the skill, as returned by {@link ICustomSkill#getKey()}
     */
    ICustomSkill getSkillFromKey(String key);

    void delete(int id);

    void delete(ICustomSkill skill);

    /**
     * Calls {@linkplain ISkillHandler#createSkill(String, int, int[], int[]) createSkill(stringLiteralId, 1, null, null)}
     *
     * @param stringLiteralId String ID which can be used to look up the skill with.
     * @return newly created or existing skill.
     */
    ICustomSkill createSkill(String stringLiteralId);

    /**
     * Calls {@linkplain ISkillHandler#createSkill(String, int, int[], int[]) createSkill(stringLiteralId, maxLevel, null, null)}
     *
     * @param stringLiteralId String ID which can be used to look up the skill with.
     * @param maxLevel        Max level of a skill. Minimum 1, Max 10.
     * @return newly created or existing skill.
     */
    ICustomSkill createSkill(String stringLiteralId, int maxLevel);

    /**
     * Creates a new skill or returns an existing one with the given ID. <br>
     * If skill existed, no changes happen to it.
     *
     * @param stringLiteralId String ID which can be used to look up the skill with.
     * @param maxLevel        Max level of a skill. Minimum 1, Max 10.
     * @param tpCosts         Array of TP costs. Refer to {@linkplain ICustomSkill#setTPCostsArray(int[])}.
     * @param mindCosts       Array of Mind costs. Refer to {@linkplain ICustomSkill#setMindCostsArray(int[])}.
     * @return newly created skill.
     */
    ICustomSkill createSkill(String stringLiteralId, int maxLevel, int[] tpCosts, int[] mindCosts);

    ICustomSkill saveSkill(ICustomSkill iskill);
}
