package kamkeel.npcdbc.scripted;

import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.hook.PlayerEvents;
import kamkeel.npcdbc.util.PlayerDataUtil;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;

import java.util.OptionalInt;

public final class ScriptPlayerEvents implements PlayerEvents {
    @Override
    public boolean formChangeCanceled(EntityPlayer player, int after) {
        return DBCEventHooks.onFormChangeEvent(new DBCPlayerEvent.FormChangeEvent(PlayerDataUtil.getIPlayer(player), false, DBCData.get(player).State, false, after));
    }

    @Override
    public boolean senzuCanceled(EntityPlayer player) {
        return DBCEventHooks.onSenzuUsedEvent(new DBCPlayerEvent.SenzuUsedEvent(PlayerDataUtil.getIPlayer(player)));
    }

    @Override
    public void revived(EntityPlayer player) {
        DBCEventHooks.onReviveEvent(new DBCPlayerEvent.ReviveEvent(PlayerDataUtil.getIPlayer(player)));
    }

    @Override
    public boolean knockoutCanceled(EntityPlayer player, DamageSource source) {
        return DBCEventHooks.onKnockoutEvent(new DBCPlayerEvent.KnockoutEvent(PlayerDataUtil.getIPlayer(player), source));
    }

    @Override
    public OptionalInt skillLearned(EntityPlayer player, int id, int cost) {
        DBCPlayerEvent.SkillEvent.Learn event = new DBCPlayerEvent.SkillEvent.Learn(PlayerDataUtil.getIPlayer(player), 1, id, cost);
        return DBCEventHooks.onSkillEvent(event) ? OptionalInt.empty() : OptionalInt.of(event.getCost());
    }

    @Override
    public OptionalInt skillUpgraded(EntityPlayer player, int id, int cost, int level) {
        DBCPlayerEvent.SkillEvent.Upgrade event = new DBCPlayerEvent.SkillEvent.Upgrade(PlayerDataUtil.getIPlayer(player), id == 100 ? 0 : 1, id, cost, level);
        return DBCEventHooks.onSkillEvent(event) ? OptionalInt.empty() : OptionalInt.of(event.getCost());
    }

    @Override
    public boolean unlearnCanceled(EntityPlayer player, int id) {
        return DBCEventHooks.onSkillEvent(new DBCPlayerEvent.SkillEvent.Unlearn(PlayerDataUtil.getIPlayer(player), 1, id));
    }

    @Override
    public boolean recordSkillLearnCanceled(EntityPlayer player, ResourceKey key) {
        DBCPlayerEvent.SkillEvent.Learn event = new DBCPlayerEvent.SkillEvent.Learn(PlayerDataUtil.getIPlayer(player), 2, -1, 0);
        event.skillKey = key.toString();
        return DBCEventHooks.onSkillEvent(event);
    }

    @Override
    public OptionalInt recordSkillUpgraded(EntityPlayer player, ResourceKey key, int cost, int level) {
        DBCPlayerEvent.SkillEvent.Upgrade event = new DBCPlayerEvent.SkillEvent.Upgrade(PlayerDataUtil.getIPlayer(player), 2, -1, cost, level);
        event.skillKey = key.toString();
        return DBCEventHooks.onSkillEvent(event) ? OptionalInt.empty() : OptionalInt.of(event.getCost());
    }

    @Override
    public boolean recordSkillUnlearnCanceled(EntityPlayer player, ResourceKey key) {
        DBCPlayerEvent.SkillEvent.Unlearn event = new DBCPlayerEvent.SkillEvent.Unlearn(PlayerDataUtil.getIPlayer(player), 2, -1);
        event.skillKey = key.toString();
        return DBCEventHooks.onSkillEvent(event);
    }
}
