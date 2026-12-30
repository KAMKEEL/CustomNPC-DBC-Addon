package kamkeel.npcdbc.data.skill;

import kamkeel.npcdbc.core.skill.Skill;
import kamkeel.npcdbc.core.skill.Trainee;
import kamkeel.npcdbc.data.dbcdata.DBCPlayerData;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.hook.PlayerEvents;
import net.minecraft.entity.player.EntityPlayer;

import java.util.OptionalInt;
import java.util.UUID;

/** An online player who learns skill records, on the server. */
public final class PlayerTrainee implements Trainee {
    private final EntityPlayer player;

    public PlayerTrainee(EntityPlayer player) {
        this.player = player;
    }

    /** Asked every time: a script may have changed the player. */
    private DBCPlayerData data() {
        return Hooks.PLAYER_DATA.get().apply(player);
    }

    private static PlayerEvents events() {
        return Hooks.PLAYER_EVENTS.get();
    }

    @Override
    public UUID uuid() {
        return player.getUniqueID();
    }

    @Override
    public int tp() {
        return data().TP;
    }

    @Override
    public void takeTp(int amount) {
        DBCPlayerData data = data();
        data.TP -= amount;
        data.saveNBTData(false);
    }

    @Override
    public int freeMind() {
        return data().getAvailableMind();
    }

    @Override
    public boolean mayLearn(Skill skill) {
        return !events().recordSkillLearnCanceled(player, skill.key());
    }

    @Override
    public OptionalInt upgradeCost(Skill skill, int level, int cost) {
        return events().recordSkillUpgraded(player, skill.key(), cost, level);
    }

    @Override
    public boolean mayUnlearn(Skill skill) {
        return !events().recordSkillUnlearnCanceled(player, skill.key());
    }
}
