package kamkeel.npcdbc.form;

import kamkeel.npcdbc.ContentSystem;
import JinRyuu.JRMCore.JRMCoreH;
import JinRyuu.JRMCore.server.config.dbc.JGConfigDBCFormMastery;
import kamkeel.npcdbc.CustomNpcPlusDBC;
import kamkeel.npcdbc.NPCDBC;
import kamkeel.npcdbc.config.ConfigDBCGameplay;
import kamkeel.npcdbc.constants.DBCForm;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.form.FormBook;
import kamkeel.npcdbc.core.form.FormTransitions;
import kamkeel.npcdbc.core.form.FormUpkeep;
import kamkeel.npcdbc.core.form.FormSizing;
import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.Value;
import kamkeel.npcdbc.data.dbcdata.DBCPlayerData;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.hook.PowerPointForm;
import kamkeel.npcdbc.constants.DBCRace;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Record forms of players in the game, while {@link kamkeel.npcdbc.ContentSystem#usesRecords()}. {@link #active} and
 * {@link #counting} work on both sides, the rest on the server.
 */
public final class PlayerForms {
    /** Our own tags, so that what 1.2.1 saved about heat stays as it was. */
    static final String HEAT = "npcdbcFormHeat";
    static final String TIMERS = "npcdbcFormTimers";

    /** Mastery levels that are not saved yet. Saving on every gain would write the player's file on every hit. */
    private static final Map<UUID, Map<RecordId, Float>> pending = new HashMap<>();

    private PlayerForms() {
    }

    public static FormBook book(EntityPlayer player) {
        return new FormBook(player.worldObj.isRemote ? Content.CLIENT_RESOLVER : Content.resolver());
    }

    /** A copy, with the mastery that is not saved yet. A client knows only its own player's levels. */
    public static PlayerRecords records(EntityPlayer player) {
        UUID uuid = player.getUniqueID();
        if (player.worldObj.isRemote)
            return player == CustomNpcPlusDBC.proxy.getClientPlayer() ? Content.CLIENT_PLAYERS.own() : Content.CLIENT_PLAYERS.get(uuid);
        return stored(uuid);
    }

    private static PlayerRecords stored(UUID player) {
        PlayerRecords records = Content.players().load(player);
        pending.getOrDefault(player, Collections.emptyMap()).forEach((id, level) -> {
            if (!Content.records().isDeleted(id))
                records.setProgress(id, RecordForm.LEVEL, Value.constant(level));
        });
        return records;
    }

    /** Saves records that came from {@link #records}. */
    public static void save(EntityPlayer player, PlayerRecords records) {
        Content.players().save(player.getUniqueID(), records);
        pending.remove(player.getUniqueID());
    }

    /** The form the player is in, or null. */
    public static RecordForm active(EntityPlayer player) {
        if (!ContentSystem.usesRecords() || !player.worldObj.isRemote && Content.players() == null)
            return null;
        return book(player).active(records(player));
    }

    /** How the active form sizes the player. Null if in none. */
    public static FormSizing sizing(EntityPlayer player) {
        RecordForm form = active(player);
        return form == null ? null : FormSizing.of(form);
    }

    /** The form whose numbers count: {@link #active}, or the one fusion or a status swaps in. Null if in none. */
    public static RecordForm counting(EntityPlayer player) {
        RecordForm active = active(player);
        if (active == null)
            return null;
        return book(player).effective(active, status(player, 10) || status(player, 11) || isFused(player),
            status(player, 17), status(player, 14), status(player, 12));
    }

    /** One of DBC's status effects. */
    public static boolean status(EntityPlayer player, int effect) {
        if (player.worldObj.isRemote)
            return JRMCoreH.StusEfctsClient(effect, player);
        return data(player).containsSE(effect);
    }

    private static boolean isFused(EntityPlayer player) {
        return !player.worldObj.isRemote && data(player).stats.isFused();
    }

    private static DBCPlayerData data(EntityPlayer player) {
        return Hooks.PLAYER_DATA.get().apply(player);
    }

    /** The other player of a fusion this player controls, or null. */
    private static PlayerRecords partner(EntityPlayer player) {
        if (player.worldObj.isRemote)
            return null;
        DBCPlayerData data = data(player);
        String[] fusion = data.Fusion.split(",");
        if (!data.stats.isFused() || data.stats.isFusionSpectator() || fusion.length != 3)
            return null;
        EntityPlayerMP partner = MinecraftServer.getServer().getConfigurationManager().func_152612_a(fusion[1]);
        return partner == null ? null : records(partner);
    }

    /** The level of a form as it counts, with a fusion partner's. */
    public static float level(EntityPlayer player, PlayerRecords records, RecordId form) {
        PlayerRecords partner = partner(player);
        return FormBook.level(records, form) + (partner == null ? 0 : FormBook.level(partner, form));
    }

    public static FormBook.Ascent transform(EntityPlayerMP player, RecordForm selected) {
        DBCPlayerData data = data(player);
        FormBook book = book(player);
        PlayerRecords records = records(player);
        RecordForm previous = book.active(records);
        FormBook.Body body = new FormBook.Body(data.Race, data.State, data.stats.getCurrentBodyPercentage(), data.Release,
            data.Ki, data.Pain, data.stats.isFusionSpectator(), data.isForm(DBCForm.Kaioken),
            data.isForm(DBCForm.UltraInstinct), data.isForm(DBCForm.Mystic), data.isForm(DBCForm.GodOfDestruction),
            DBCRace.isSaiyan(data.Race) && !data.hasTail());
        FormBook.Ascent ascent = book.ascend(records, selected, counting(player), body, partner(player),
            ConfigDBCGameplay.InstantTransform);
        RecordForm form = ascent.form();
        if (form == null)
            return ascent;

        float heat = heat(data);
        if (FormUpkeep.hasHeat(form.mastery().maxHeat()) && heat > 0)
            setHeat(data, FormTransitions.carriedHeat(heat, previous == null ? 0 : previous.mastery().maxHeat(),
                form.mastery().maxHeat()));
        turnOffUnstackable(player, form);
        if (form.timer() > 0)
            timers(data).setInteger(form.id().toString(), form.timer());
        save(player, records);
        linkMastery(player);
        say(player, "§a", "npcdbc.transform", form);
        Hooks.RECALCULATE_ATTRIBUTES.get().accept(player);
        return ascent;
    }

    /** Leaves the active form, as 1.2.1's descend does. Null if the player is in none. */
    public static FormBook.Descended descend(EntityPlayerMP player, boolean full, boolean timedOut) {
        DBCPlayerData data = data(player);
        PlayerRecords records = records(player);
        FormBook.Descended descended = book(player).descend(records, data.Race, full, timedOut);
        if (descended == null)
            return null;
        RecordForm left = descended.left();

        float heat = heat(data);
        int maxHeat = left.mastery().maxHeat();
        if (FormUpkeep.hasHeat(maxHeat) && heat > 0) {
            float ratio = heat / maxHeat;
            if (FormUpkeep.hurtsOnDescend(ratio, left.mastery().painThreshold()))
                setPain(player, FormUpkeep.descendPain(left.mastery().painTime(),
                    left.mastery().pain().at(level(player, records, left.id())), ratio));
        }
        // Where another form is kept, 1.2.1 loses the change of DBC's state
        if (descended.into() == null) {
            int state = descended.requiredState() != RecordForm.NO_STATE ? descended.requiredState()
                : FormTransitions.stateAfterDescend(JRMCoreH.rSai(data.Race), data.State, descended.intoPrevious(),
                left.stacking().vanilla());
            JRMCoreH.setByte((byte) state, player, "jrmcState");
        }
        JRMCoreH.setByte(0, player, "jrmcSaiRg");
        save(player, records);
        linkMastery(player);
        report(player, descended);
        Hooks.RECALCULATE_ATTRIBUTES.get().accept(player);
        return descended;
    }

    private static void report(EntityPlayerMP player, FormBook.Descended descended) {
        switch (descended.descent()) {
            case REQUIRED_STATE -> say(player, "§c", "npcdbc.descend", descended.left());
            case STACKED_FROM, PREVIOUS -> say(player, "§c", "npcdbc.descend", descended.into());
            case TIMED_OUT -> say(player, "§c", "npcdbc.timeExpired", null);
            case BASE -> say(player, "§c", "npcdbc.descendFrom", descended.left());
            default -> {
            }
        }
    }

    private static void say(EntityPlayerMP player, String color, String key, RecordForm form) {
        ChatComponentText message = new ChatComponentText(color);
        message.appendSibling(new ChatComponentTranslation(key));
        if (form != null)
            message.appendText("§r " + form.menuName());
        player.addChatMessage(message);
    }

    /** What forms take of the player's mind: the requirement of each record form they have. */
    public static int mindSpent(EntityPlayer player) {
        if (!ContentSystem.usesRecords() || !player.worldObj.isRemote && Content.players() == null)
            return 0;
        FormBook book = book(player);
        int mind = 0;
        for (RecordId id : records(player).owned().keySet()) {
            RecordForm form = book.form(id);
            if (form != null)
                mind += form.links().mindRequirement();
        }
        return mind;
    }

    /** The default of {@link Hooks#POWER_POINTS}. */
    public static PowerPointForm powerPoints(EntityPlayer player) {
        RecordForm form = counting(player);
        if (form == null)
            return null;
        RecordForm.PowerPoints points = form.mastery().powerPoints();
        float multi = JGConfigDBCFormMastery.FM_Enabled
            ? points.costScaling().at(level(player, records(player), active(player).id())) : 1;
        return new PowerPointForm(points.enabled(), points.cost(), points.growth(), form.stacking().vanilla(), multi);
    }

    /** In percent. As in 1.2.1, of the record form the player is in, whatever fusion or a status swaps in. */
    public static float damageNegation(EntityPlayer player) {
        RecordForm form = active(player);
        if (form == null || form.mastery().damageNegation().value() <= 0)
            return 0;
        return form.mastery().damageNegation().at(activeLevel(player));
    }

    /** The chance in percent to dodge an attack. */
    public static float dodgeChance(EntityPlayer player) {
        RecordForm form = counting(player);
        return form == null ? 0 : form.mastery().dodge().at(activeLevel(player));
    }

    /** See {@link RecordForm#speed}, 1 outside a form. */
    public static float speed(EntityPlayer player, String statistic) {
        RecordForm form = counting(player);
        return form == null ? 1 : form.speed(statistic, activeLevel(player));
    }

    /** The default of {@link Hooks#TAIL_CUT}: record forms whose hair needs a tail. */
    public static Float tailCutChance(EntityPlayer player) {
        RecordForm form = counting(player);
        if (form == null || !form.appearance().needsTail())
            return null;
        return form.mastery().tailCutChance().at(activeLevel(player));
    }

    /** The default of {@link Hooks#DESTROYER}. As in 1.2.1, mastery alone gives the number. */
    public static Float destroyer(EntityPlayer player) {
        RecordForm form = counting(player);
        if (form == null || !form.mastery().destroyer().enabled())
            return null;
        return form.mastery().destroyer().kiDamage().scaling().at(activeLevel(player));
    }

    private static float activeLevel(EntityPlayer player) {
        return level(player, records(player), active(player).id());
    }

    /**
     * For a player whose data was just loaded, at login or into another profile slot: links the mastery of the form
     * they are in right away and tells them, as 1.2.1 did soon after.
     */
    public static void linkLoadedMastery(EntityPlayer player) {
        linkMastery(player);
        flush(player.getUniqueID());
    }

    /** Gives the active form and what its mastery is linked to the higher of their levels. */
    public static void linkMastery(EntityPlayer player) {
        RecordForm form = active(player);
        if (form == null)
            return;
        PlayerRecords records = records(player);
        DBCPlayerData data = data(player);
        FormBook book = book(player);
        RecordForm raised = book.link(records, form, data.Race);
        RecordForm.MasteryLink link = FormBook.masteryLink(form, data.Race);
        if (link != null && link.form() == null && link.dbcForm() != -1 && records.owns(form.id())
            && DBCForm.getJRMCFormID(link.dbcForm(), data.Race) != -1) {
            float own = FormBook.level(records, form.id());
            double dbc = data.stats.getDBCMastery(link.dbcForm());
            if (dbc > own) {
                FormBook.setLevel(records, form, (float) dbc);
                if (FormBook.level(records, form.id()) != own)
                    raised = form;
            } else if (own > dbc) {
                data.stats.setDBCMastery(link.dbcForm(), own);
            }
        }
        if (raised != null) {
            pending.computeIfAbsent(player.getUniqueID(), uuid -> new LinkedHashMap<>())
                .put(raised.id(), FormBook.level(records, raised.id()));
        }
    }

    /** Leaves every form at once, without what a descend costs. */
    public static void drop(EntityPlayerMP player) {
        PlayerRecords records = records(player);
        book(player).drop(records);
        save(player, records);
        Hooks.RECALCULATE_ATTRIBUTES.get().accept(player);
    }

    /** What taking a form does to its mastery, if the config says so. */
    public static void forgetMastery(EntityPlayer player, RecordId form) {
        PlayerRecords records = records(player);
        if (records.progress(form, RecordForm.LEVEL) == null)
            return;
        records.setProgress(form, RecordForm.LEVEL, null);
        save(player, records);
    }

    /** What a reset of the character does to the player's forms. */
    public static void reset(EntityPlayer player, boolean removeForms, boolean removeMasteries) {
        if (player.worldObj.isRemote || !ContentSystem.usesRecords() || Content.players() == null)
            return;
        PlayerRecords records = records(player);
        FormBook book = book(player);
        book.drop(records);
        // As 1.2.1, which keeps a selected DBC form
        if (records.selected(FormBook.SHELF.slot()) != null)
            records.select(FormBook.SHELF.slot(), null);
        FormBook.clearWheel(records);
        if (removeForms)
            for (RecordId id : new ArrayList<>(records.owned().keySet()))
                if (book.form(id) != null)
                    records.remove(id);
        // As 1.2.1: the mastery of every form if told to, and the player's colours whatever is kept
        for (RecordId id : new ArrayList<>(records.progress().keySet())) {
            if (removeMasteries)
                records.setProgress(id, RecordForm.LEVEL, null);
            FormBook.clearColors(records, id);
        }
        save(player, records);
        Hooks.RECALCULATE_ATTRIBUTES.get().accept(player);
    }

    public static void turnOffUnstackable(EntityPlayer player, RecordForm form) {
        DBCPlayerData data = data(player);
        RecordForm.Stacking stacking = form.stacking();
        if (!stacking.god() && data.isForm(DBCForm.GodOfDestruction))
            data.setForm(DBCForm.GodOfDestruction, false);
        if (!stacking.mystic() && data.isForm(DBCForm.Mystic))
            data.setForm(DBCForm.Mystic, false);
        if (!stacking.ui() && data.isForm(DBCForm.UltraInstinct))
            data.setForm(DBCForm.UltraInstinct, false);
        if (!stacking.kaioken() && data.isForm(DBCForm.Kaioken))
            data.setForm(DBCForm.Kaioken, false);
    }

    public static float heat(DBCPlayerData data) {
        return data.getRawCompound().getFloat(HEAT);
    }

    public static void setHeat(DBCPlayerData data, float heat) {
        data.getRawCompound().setFloat(HEAT, heat);
    }

    public static void setPain(EntityPlayer player, int pain) {
        JRMCoreH.setInt(pain, player, "jrmcGyJ7dp");
    }

    /** Ticks left per form with a timer. */
    public static NBTTagCompound timers(DBCPlayerData data) {
        NBTTagCompound raw = data.getRawCompound();
        if (!raw.hasKey(TIMERS))
            raw.setTag(TIMERS, new NBTTagCompound());
        return raw.getCompoundTag(TIMERS);
    }

    /** What DBC gives mastery for, {@code kind} as it numbers them: held, attacking, damaged, firing ki. */
    public static void gain(EntityPlayer player, int kind) {
        RecordForm form = active(player);
        if (form == null)
            return;
        PlayerRecords records = records(player);
        if (!records.owns(form.id()))
            return;
        RecordForm.Mastery mastery = form.mastery();
        RecordForm.Gain gain = switch (kind) {
            case 0 -> mastery.update();
            case 1 -> mastery.attack();
            case 2 -> mastery.damaged();
            case 3 -> mastery.fireKi();
            default -> null;
        };
        if (gain == null)
            return;
        float before = FormBook.level(records, form.id());
        FormBook.setLevel(records, form, before + gain.at(before, data(player).MND));
        float after = FormBook.level(records, form.id());
        if (after != before)
            pending.computeIfAbsent(player.getUniqueID(), uuid -> new LinkedHashMap<>()).put(form.id(), after);
        linkMastery(player);
    }

    public static void setLevel(EntityPlayerMP player, RecordForm form, float level) {
        PlayerRecords records = records(player);
        FormBook.setLevel(records, form, level);
        save(player, records);
        linkMastery(player);
        Hooks.RECALCULATE_ATTRIBUTES.get().accept(player);
    }

    /** Saves a player's pending mastery, if there is any. */
    public static void flush(UUID uuid) {
        if (!pending.containsKey(uuid) || Content.players() == null)
            return;
        try {
            Content.players().save(uuid, stored(uuid));
            pending.remove(uuid);
        } catch (RuntimeException e) {
            NPCDBC.LOG.error("Could not save the form mastery of {}", uuid, e);
        }
    }

    /** Drops mastery that could not be saved. */
    public static void discard(UUID uuid) {
        pending.remove(uuid);
    }

    public static void flushAll() {
        new ArrayList<>(pending.keySet()).forEach(PlayerForms::flush);
    }

    /** At server stop, after {@link #flushAll}: what could not be saved must not reach another world. */
    public static void clear() {
        pending.clear();
    }
}
