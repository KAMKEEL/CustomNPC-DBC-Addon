package kamkeel.npcdbc.form;

import net.minecraftforge.event.entity.living.LivingDeathEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import kamkeel.npcdbc.network.DBCNetwork;
import kamkeel.npcdbc.network.packets.player.FormHeatPacket;
import JinRyuu.JRMCore.JRMCoreH;
import JinRyuu.JRMCore.server.config.dbc.JGConfigDBCFormMastery;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import kamkeel.npcdbc.ContentSystem;
import kamkeel.npcdbc.constants.DBCRace;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.form.FormUpkeep;
import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.data.dbcdata.DBCPlayerData;
import kamkeel.npcdbc.hook.Hooks;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;

/** What a record form costs while it is held. */
public final class FormUpkeepHandler {
    private static final int SAVE_EVERY = 200;
    private int ticks;
    /** A player ticks as their packets arrive, which can be twice in one tick of the game. As 1.2.1 upkeep runs once. */
    private final Map<EntityPlayerMP, Integer> lastTicked = new WeakHashMap<>();

    @SubscribeEvent
    public void onPlayer(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof EntityPlayerMP player && Content.players() != null
            && ContentSystem.usesRecords()) {
            Integer last = lastTicked.put(player, player.ticksExisted);
            if (last == null || last != player.ticksExisted) {
                takeCarried(player);
                tick(player);
                sendHeat(player);
            }
        }
    }

    private static void takeCarried(EntityPlayerMP player) {
        PlayerRecords records = PlayerForms.records(player);
        if (CarriedState.any(records)
            && CarriedState.move(records, Hooks.PLAYER_DATA.get().apply(player).getRawCompound()))
            PlayerForms.save(player, records);
    }

    /** What the player's client was told last. */
    private final Map<UUID, Float> sentHeat = new HashMap<>();

    private void sendHeat(EntityPlayerMP player) {
        float heat = shownHeat(player);
        if (heat != sentHeat.getOrDefault(player.getUniqueID(), FormHeatPacket.NONE)) {
            sentHeat.put(player.getUniqueID(), heat);
            DBCNetwork.sendToPlayer(new FormHeatPacket(heat), player);
        }
    }

    /** What the heat bar shows, in percent: of the form's heat, or what is left of it, as 1.2.1 does. */
    public static float shownHeat(EntityPlayerMP player) {
        float heat = PlayerForms.heat(Hooks.PLAYER_DATA.get().apply(player));
        RecordForm form = PlayerForms.counting(player);
        if (form != null && FormUpkeep.hasHeat(form.mastery().maxHeat()))
            return Math.max(0, Math.min(heat, form.mastery().maxHeat())) / form.mastery().maxHeat() * 100;
        return heat > 0 ? Math.min(heat, 100) : FormHeatPacket.NONE;
    }

    /** A new connection's client knows no heat. */
    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        sentHeat.remove(event.player.getUniqueID());
    }

    @SubscribeEvent
    public void onServer(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && ++ticks % SAVE_EVERY == 0)
            PlayerForms.flushAll();
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PlayerForms.flush(event.player.getUniqueID());
        sentHeat.remove(event.player.getUniqueID());
    }

    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        if (event.entityLiving instanceof EntityPlayerMP player && PlayerForms.active(player) != null)
            PlayerForms.drop(player);
    }

    private static void tick(EntityPlayerMP player) {
        DBCPlayerData data = Hooks.PLAYER_DATA.get().apply(player);
        boolean second = player.ticksExisted % 20 == 0;
        float heat = PlayerForms.heat(data);
        RecordForm form = PlayerForms.counting(player);
        if (form == null) {
            if (heat > 0 && second)
                PlayerForms.setHeat(data, FormUpkeep.cooled(heat));
            return;
        }

        if (data.Release <= 0 || data.Ki <= 0) {
            PlayerForms.drop(player);
            return;
        }
        PlayerForms.turnOffUnstackable(player, form);
        if (form.appearance().needsTail() && DBCRace.isSaiyan(data.Race) && !data.hasTail()) {
            PlayerForms.descend(player, true, false);
            return;
        }

        NBTTagCompound timers = PlayerForms.timers(data);
        String id = form.id().toString();
        if (timers.hasKey(id)) {
            int left = timers.getInteger(id);
            if (left > 0) {
                timers.setInteger(id, left - 1);
            } else {
                timers.removeTag(id);
                PlayerForms.descend(player, false, true);
                return;
            }
        }

        RecordForm.Mastery mastery = form.mastery();
        float level = PlayerForms.level(player, PlayerForms.records(player), PlayerForms.active(player).id());
        float drain = mastery.kiDrain().value();
        if (drain != 0 && mastery.kiDrainTimer() != 0 && !player.capabilities.isCreativeMode
            && player.ticksExisted % mastery.kiDrainTimer() == 0) {
            int might = KiDrain.might(data, JRMCoreH.PlyrAttrbts(player));
            float multi = JGConfigDBCFormMastery.FM_Enabled ? mastery.kiDrain().scaling().at(level) : 1;
            data.stats.restoreKiFlat(FormUpkeep.kiChange(might, drain, multi));
        }

        if (!FormUpkeep.hasHeat(mastery.maxHeat())) {
            if (heat > 0 && second)
                PlayerForms.setHeat(data, FormUpkeep.cooled(heat));
        } else if (second) {
            float heated = FormUpkeep.heated(heat, mastery.heat().at(level), mastery.maxHeat());
            if (heated < mastery.maxHeat()) {
                PlayerForms.setHeat(data, heated);
                return;
            }
            PlayerForms.setPain(player, FormUpkeep.overheatPain(mastery.painTime(), mastery.pain().at(level)));
            PlayerForms.setHeat(data, 0);
            PlayerForms.descend(player, true, false);
        }
    }
}
