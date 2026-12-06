package kamkeel.npcdbc.data.skill;

import cpw.mods.fml.relauncher.Side;
import kamkeel.npcdbc.api.skill.ICustomSkillContainer;
import kamkeel.npcdbc.controllers.SkillController;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.data.registry.KeyedRef;
import kamkeel.npcdbc.data.registry.ResourceKey;
import kamkeel.npcdbc.scripted.DBCEventHooks;
import kamkeel.npcdbc.scripted.DBCPlayerEvent;
import kamkeel.npcdbc.util.PlayerDataUtil;
import noppes.npcs.api.entity.IPlayer;

public class CustomSkillContainer implements ICustomSkillContainer {

    private final DBCData data;
    private final KeyedRef<CustomSkill> skill = new KeyedRef<>(SkillController.Instance);
    private int level;
    private boolean finishedSettingUp;

    public CustomSkillContainer(DBCData data, CustomSkill skill, int level) {
        this.data = data;
        this.skill.set(skill);
        setLevel(level);
    }

    /**
     * For a saved skill, whose definition may be missing until it is created again.
     */
    public static CustomSkillContainer load(DBCData data, ResourceKey key, int level) {
        CustomSkillContainer container = new CustomSkillContainer(data, null, level);
        container.skill.key = key;
        container.finishedSettingUp = true;
        return container;
    }

    @Override
    public IPlayer getPlayer() {
        return PlayerDataUtil.getIPlayer(data.player);
    }

    @Override
    public int getSkillID() {
        return skill.getID();
    }

    public ResourceKey getSkillKey() {
        return skill.key;
    }

    @Override
    public CustomSkill getSkill() {
        return skill.get();
    }

    @Override
    public void setLevel(int level) {
        CustomSkill definition = getSkill();
        level = Math.max(level, 1);
        if (definition != null)
            level = Math.min(level, definition.getMaxLevel());
        this.level = level;
        if (finishedSettingUp && data.side == Side.SERVER)
            data.saveNBTData(false);
    }

    @Override
    public int getLevel() {
        return this.level;
    }

    @Override
    public boolean tryToProgressLevel() {
        return tryToProgressLevel(false);
    }

    @Override
    public boolean tryToProgressLevel(boolean postEvent) {
        CustomSkill definition = getSkill();
        if (definition == null)
            return false;

        int currentLevel = getLevel();
        int newLevel = Math.min(definition.getMaxLevel(), getLevel() + 1);

        if (newLevel == currentLevel)
            return false;

        int tpCost = definition.getTPCost(newLevel);
        int mindCost = definition.getMindCost(newLevel);

        if (data.getAvailableMind() < mindCost)
            return false;

        DBCPlayerEvent.SkillEvent.Upgrade event = new DBCPlayerEvent.SkillEvent.Upgrade(getPlayer(), 2, getSkillID(), tpCost, newLevel);
        if (postEvent && DBCEventHooks.onSkillEvent(event))
            return false;

        if (data.TP < event.getCost())
            return false;

        data.TP -= event.getCost();
        level = newLevel;

        if (finishedSettingUp && data.side == Side.SERVER)
            data.saveNBTData(false);

        return true;
    }

    @Override
    public void unlearnSkill() {
        unlearnSkill(false);
    }

    @Override
    public void unlearnSkill(boolean postEvent) {
        DBCPlayerEvent.SkillEvent.Unlearn event = new DBCPlayerEvent.SkillEvent.Unlearn(getPlayer(), 2, getSkillID());
        if (postEvent && DBCEventHooks.onSkillEvent(event))
            return;

        data.customSkills.remove(skill.key);
        if (finishedSettingUp && data.side == Side.SERVER)
            data.saveNBTData(false);
    }
}
