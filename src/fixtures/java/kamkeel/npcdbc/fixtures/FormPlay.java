package kamkeel.npcdbc.fixtures;

import JinRyuu.JRMCore.JRMCoreH;
import kamkeel.npcdbc.ContentSystem;
import kamkeel.npcdbc.constants.DBCForm;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.form.FormBook;
import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.Value;
import kamkeel.npcdbc.data.dbcdata.DBCPlayerData;
import kamkeel.npcdbc.form.PlayerForms;
import kamkeel.npcdbc.hook.Hooks;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.WorldSettings;

import java.util.List;
import java.util.Map;

/** The steps of mode {@code formplay}: transforming into record forms and what it does to a player. */
final class FormPlay {
    private final List<String> report;
    private final boolean customNpcs;
    private int step;
    private Map<String, Object> base;
    private int ki, body, ticksThen, serverStrength, kaiokenCost;
    private int[] clientBase;
    private DBCPlayerData clientData;
    private float unsaved;
    volatile boolean askClient;
    private FormPlayProfiles profiles;
    final FormPlayKeys keys;
    private final FormPlayRules rules;
    private final FormPlayLook look;
    private final FormPlaySize size;

    FormPlay(List<String> report, boolean customNpcs) {
        this.report = report;
        this.customNpcs = customNpcs;
        keys = new FormPlayKeys(report);
        rules = new FormPlayRules(this, report, customNpcs);
        look = new FormPlayLook(this, report);
        size = new FormPlaySize(this, report);
    }

    /** Runs the next step. Ticks to wait, -1 to leave and open the world again, or null when all are done. */
    Integer step(EntityPlayerMP player) {
        DBCPlayerData data = Hooks.PLAYER_DATA.get().apply(player);
        switch (step++) {
            case 0:
                report.add("STEP  set up, " + (customNpcs ? "with" : "without") + " CustomNPC+");
                setUp(player);
                return 40;
            case 1:
                report.add("STEP  giving");
                check("records are the content", ContentSystem.usesRecords());
                base = FormPlayMeasure.of(player);
                command(player, "npcdbcform list");
                command(player, "npcdbcform transform " + name(player) + " fixture_strong");
                check("a form that was not given is not taken", PlayerForms.active(player) == null
                    && PlayerForms.transform(player, form("fixture_strong")).refusal() == FormBook.Refusal.NOT_OWNED);
                command(MinecraftServer.getServer(), "npcdbcform give " + name(player) + " fixture_strong");
                command(MinecraftServer.getServer(), "npcdbcform give " + name(player) + " fixture_timed");
                check("given", PlayerForms.records(player).owns(form("fixture_strong").id()));
                command(player, "npcdbcform select fixture_strong");
                check("selecting does not transform", PlayerForms.active(player) == null);
                return 5;
            case 2: {
                report.add("STEP  transforming");
                command(MinecraftServer.getServer(), "npcdbcform transform " + name(player) + " fixture_strong");
                checkActive(player, "fixture_strong");
                Map<String, Object> inForm = FormPlayMeasure.of(player);
                report.add("      before " + base);
                report.add("      in the form " + inForm);
                for (String stat : new String[]{"strength", "dexterity", "willpower"})
                    check(stat + " about doubled", (int) inForm.get(stat) > (int) base.get(stat) * 3 / 2);
                check("its statistic bonus counts", (int) inForm.get("strength statistic") > (int) base.get("strength statistic") * 3);
                clientData = data;
                clientBase = JRMCoreH.PlyrAttrbts(player);
                serverStrength = (int) inForm.get("strength");
                askClient = true;
                return 10;
            }
            case 3:
                check("the client looked", !askClient);
                report.add("STEP  holding it");
                JRMCoreH.addToFormMasteriesValue(player, 1, 1, data.Race, data.State, 0, false, false, false, false, 0);
                check("mastery was gained: " + level(player), level(player) > 0);
                check("not saved yet", FormBook.level(Content.players().load(player.getUniqueID()), form("fixture_strong").id()) == 0);
                ki = Hooks.PLAYER_DATA.get().apply(player).Ki;
                ticksThen = player.ticksExisted;
                return 45;
            case 4:
                report.add("      player ticks in 45 of the server: " + (player.ticksExisted - ticksThen));
                check("ki drains: " + ki + " to " + data.Ki, data.Ki < ki);
                check("heat rises: " + PlayerForms.heat(data), PlayerForms.heat(data) > 0);
                return 200;
            case 5:
                report.add("STEP  overheated");
                check("the form was left", PlayerForms.active(player) == null);
                check("in pain: " + data.Pain, data.Pain > 0);
                check("heat starts again", PlayerForms.heat(data) == 0);
                check("mastery was saved", FormBook.level(Content.players().load(player.getUniqueID()), form("fixture_strong").id()) > 0);
                JRMCoreH.setInt(0, player, "jrmcGyJ7dp");
                refill(player);
                return 5;
            case 6:
                report.add("STEP  a timer");
                command(MinecraftServer.getServer(), "npcdbcform give " + name(player) + " fixture_follow");
                command(MinecraftServer.getServer(), "npcdbcform transform " + name(player) + " fixture_strong");
                command(MinecraftServer.getServer(), "npcdbcform transform " + name(player) + " fixture_follow");
                checkActive(player, "fixture_follow");
                return 80;
            case 7:
                checkActive(player, "fixture_strong");
                command(player, "npcdbcform revert");
                check("reverted", PlayerForms.active(player) == null);
                JRMCoreH.setInt(0, player, "jrmcGyJ7dp");
                PlayerForms.setHeat(Hooks.PLAYER_DATA.get().apply(player), 0);
                refill(player);
                return 5;
            case 8:
                report.add("STEP  kaioken");
                data.setForm(DBCForm.Kaioken, true);
                command(MinecraftServer.getServer(), "npcdbcform transform " + name(player) + " fixture_timed");
                checkActive(player, "fixture_timed");
                check("kaioken drain of the form: " + FormPlayMeasure.of(player).get("kaioken drain"),
                    ((Float) FormPlayMeasure.of(player).get("kaioken drain")) == 3f);
                command(player, "npcdbcform revert");
                Hooks.PLAYER_DATA.get().apply(player).setForm(DBCForm.Kaioken, false);
                refill(player);
                return 5;
            case 9:
                report.add("STEP  DBC's own costs, without a record form");
                startDbcCosts(player);
                return 100;
            case 10:
                check("DBC takes ki for its form: " + ki + " to " + data.Ki, data.Ki < ki);
                check("and health for Kaioken: " + body + " to " + data.Body, data.Body < body);
                kaiokenCost = body - data.Body;
                stopDbcCosts(player);
                command(MinecraftServer.getServer(), "npcdbcform give " + name(player) + " fixture_plain");
                command(MinecraftServer.getServer(), "npcdbcform transform " + name(player) + " fixture_plain");
                checkActive(player, "fixture_plain");
                startDbcCosts(player);
                return 100;
            case 11:
                report.add("STEP  in a form that replaces DBC's and balances Kaioken to nothing");
                check("ki stays: " + ki + " to " + data.Ki, data.Ki >= ki);
                // DBC still charges its share for the Kaioken level, the balance only adds to it
                check("Kaioken costs far less health: " + (body - data.Body) + " of " + kaiokenCost, body - data.Body < kaiokenCost / 4);
                stopDbcCosts(player);
                command(player, "npcdbcform revert");
                refill(player);
                return 5;
            case 12:
                report.add("STEP  mastery is saved on its own");
                command(MinecraftServer.getServer(), "npcdbcform transform " + name(player) + " fixture_timed");
                PlayerForms.gain(player, 0);
                return 210;
            case 13:
                check("saved: " + stored(player, "fixture_timed"), stored(player, "fixture_timed") > 0);
                command(player, "npcdbcform revert");
                return 5;
            case 14:
                report.add("STEP  mastery set, then the world is left");
                command(MinecraftServer.getServer(), "npcdbcform mastery " + name(player) + " fixture_strong 50");
                // A form without heat or a timer, which lasts until the world is open again
                command(MinecraftServer.getServer(), "npcdbcform transform " + name(player) + " fixture_timed");
                checkActive(player, "fixture_timed");
                PlayerForms.gain(player, 0);
                unsaved = FormBook.level(PlayerForms.records(player), form("fixture_timed").id());
                check("a gain that only leaving saves", unsaved > stored(player, "fixture_timed"));
                return -1;
            case 15:
                report.add("STEP  back in the world");
                checkActive(player, "fixture_timed");
                check("mastery is kept: " + level(player), level(player) >= 50);
                check("saved on leaving: " + stored(player, "fixture_timed"), stored(player, "fixture_timed") >= unsaved);
                check("and the numbers", (int) FormPlayMeasure.of(player).get("strength") > (int) base.get("strength") * 3 / 2);
                JRMCoreH.setByte(0, player, "jrmcRelease");
                return 5;
            case 16:
                check("without release the form is gone", PlayerForms.active(player) == null);
                refill(player);
                return 5;
            case 17:
                report.add("STEP  taking it away");
                command(MinecraftServer.getServer(), "npcdbcform transform " + name(player) + " fixture_strong");
                checkActive(player, "fixture_strong");
                command(MinecraftServer.getServer(), "npcdbcform take " + name(player) + " fixture_strong");
                check("left and gone", PlayerForms.active(player) == null
                    && !PlayerForms.records(player).owns(form("fixture_strong").id()));
                return 5;
            case 18:
                if (customNpcs) {
                    report.add("STEP  the same form in both systems");
                    GameClient.whileClientWaits(() -> FormPlayParity.run(player, report));
                }
                return 1;
            default: {
                if (profiles != null)
                    return profiles.step(player);
                Integer wait = rules.step(player);
                if (wait == null)
                    wait = look.step(player);
                if (wait == null)
                    wait = keys.step(player);
                if (wait == null)
                    wait = size.step(player);
                if (wait != null || !customNpcs)
                    return wait;
                profiles = new FormPlayProfiles(this, report);
                return profiles.step(player);
            }
        }
    }

    /** On the client's thread. */
    void client(EntityPlayer player) {
        if (player == null)
            return;
        RecordForm form = PlayerForms.active(player);
        // Asked on the next tick, which can be before the form has arrived. One that never does fails the next step.
        if (form == null)
            return;
        check("the client knows the form", form.name().equals("fixture_strong"));
        int strength = FormPlayMeasure.attribute(player, clientData, clientBase, 0);
        check("the client's strength: " + strength + ", the server's: " + serverStrength, strength == serverStrength);
        askClient = false;
    }

    private void setUp(EntityPlayerMP player) {
        player.setGameType(WorldSettings.GameType.SURVIVAL);
        MinecraftServer.getServer().func_147139_a(EnumDifficulty.PEACEFUL);
        NBTTagCompound persisted = player.getEntityData().getCompoundTag("PlayerPersisted");
        NBTTagCompound character = Characters.character(1000);
        for (Object key : character.func_150296_c())
            persisted.setTag((String) key, (NBTBase) character.getTag((String) key).copy());
        persisted.removeTag("npcdbcFormHeat");
        persisted.removeTag("npcdbcFormTimers");
        player.getEntityData().setTag("PlayerPersisted", persisted);
        refill(player);

        RecordId strong = record("fixture_strong", Fields.builder()
            .set("strMulti", Value.constant(2)).set("dexMulti", Value.constant(2)).set("willMulti", Value.constant(2))
            .set("maxHeat", Value.constant(8)).set("heatMulti.flat", Value.constant(3)).set("heatMulti.perLevel", Value.constant(0)).set("heatMulti.minOrMax", Value.constant(3))
            .set("painTime", Value.constant(60)).set("kiDrain", Value.constant(1)).set("kiDrainTimer", Value.constant(10))
            .set("updateGain.gain", Value.constant(5))
            .set("stat.Melee.enabled", Value.constant(true)).set("stat.Melee.multiplier", Value.constant(2))
            .set("stat.Melee.bonus", Value.constant(5)));
        record("fixture_timed", Fields.builder().set("strMulti", Value.constant(2)).set("kaiokenDrainMulti", Value.constant(3))
            .set("updateGain.gain", Value.constant(5)));
        Fields.Builder plain = Fields.builder();
        for (int i = 0; i < 6; i++)
            plain.set("kaiokenBalance." + i, Value.constant(0)).set("kaiokenStrainedBalance." + i, Value.constant(0));
        record("fixture_plain", plain);
        record("fixture_follow", Fields.builder().set("timer", Value.constant(40)).set("fromParentOnly", Value.constant(false))
            .set("previous", Value.reference(strong)));
    }

    /** The record of that name, kept from an earlier run or made now. */
    static RecordId record(String name, Fields.Builder fields) {
        ContentRecord old = Content.records().findTyped(ContentKind.FORM, name);
        if (old != null)
            return old.id();
        ContentRecord record = new ContentRecord(RecordId.random(), ContentKind.FORM, ResourceKey.custom(name), null,
            fields.set("name", Value.constant(name)).build());
        Content.records().put(record);
        return record.id();
    }

    /** Super Saiyan and Kaioken of DBC, which cost ki and health while they are on. */
    private void startDbcCosts(EntityPlayerMP player) {
        refill(player);
        DBCPlayerData data = Hooks.PLAYER_DATA.get().apply(player);
        JRMCoreH.setByte(1, player, "jrmcState");
        JRMCoreH.setByte(1, player, "jrmcState2");
        data.setForm(DBCForm.Kaioken, true);
        data = Hooks.PLAYER_DATA.get().apply(player);
        ki = data.Ki;
        body = data.Body;
    }

    private static void stopDbcCosts(EntityPlayerMP player) {
        Hooks.PLAYER_DATA.get().apply(player).setForm(DBCForm.Kaioken, false);
        JRMCoreH.setByte(0, player, "jrmcState");
        JRMCoreH.setByte(0, player, "jrmcState2");
    }

    private static float stored(EntityPlayerMP player, String name) {
        return FormBook.level(Content.players().load(player.getUniqueID()), form(name).id());
    }

    static void refill(EntityPlayerMP player) {
        JRMCoreH.setByte(50, player, "jrmcRelease");
        DBCPlayerData data = Hooks.PLAYER_DATA.get().apply(player);
        JRMCoreH.setInt(data.stats.getMaxBody(), player, "jrmcBdy");
        JRMCoreH.setInt(data.stats.getMaxKi() * 3 / 4, player, "jrmcEnrgy");
    }

    static RecordForm form(String name) {
        return new FormBook(Content.resolver()).form(Content.records().findTyped(ContentKind.FORM, name).id());
    }

    private float level(EntityPlayerMP player) {
        return FormBook.level(PlayerForms.records(player), form("fixture_strong").id());
    }

    private static String name(EntityPlayerMP player) {
        return player.getCommandSenderName();
    }

    void command(ICommandSender sender, String command) {
        if (MinecraftServer.getServer().getCommandManager().executeCommand(sender, "/" + command) == 0
            && !command.contains("transform"))
            report.add("ERROR the command failed: " + command);
    }

    void checkActive(EntityPlayerMP player, String expected) {
        RecordForm form = PlayerForms.active(player);
        check("in " + expected + ": " + (form == null ? "no form" : form.name()), form != null && form.name().equals(expected));
    }

    void check(String what, boolean passed) {
        report.add((passed ? "      " : "ERROR ") + what);
    }
}
