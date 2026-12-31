package kamkeel.npcdbc.fixtures;

import JinRyuu.JRMCore.JRMCoreH;
import kamkeel.npcdbc.config.ConfigDBCGeneral;
import kamkeel.npcdbc.controllers.FormController;
import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.Value;
import kamkeel.npcdbc.data.PlayerDBCInfo;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.data.dbcdata.DBCPlayerData;
import kamkeel.npcdbc.data.form.Form;
import kamkeel.npcdbc.form.PlayerForms;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.util.PlayerDataUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

import java.util.List;

/** The part of mode {@code formplay} on what a form requires and changes besides numbers. */
final class FormPlayRules {
    private final FormPlay play;
    private final List<String> report;
    private final boolean customNpcs;
    private int step, mind, points;
    private String setting;
    private Form old;

    FormPlayRules(FormPlay play, List<String> report, boolean customNpcs) {
        this.play = play;
        this.report = report;
        this.customNpcs = customNpcs;
    }

    /** As {@link FormPlay#step}, or null when done. */
    Integer step(EntityPlayerMP player) {
        DBCPlayerData data = Hooks.PLAYER_DATA.get().apply(player);
        String name = player.getCommandSenderName();
        switch (step++) {
            case 0:
                report.add("STEP  a tail");
                PlayerForms.drop(player);
                FormPlay.refill(player);
                FormPlay.record("fixture_ape", Fields.builder().set("hairType", Value.constant("oozaru")));
                play.command(MinecraftServer.getServer(), "npcdbcform give " + name + " fixture_ape");
                JRMCoreH.setByte(4, player, "jrmcTlmd");
                return 20;
            case 1:
                GameClient.whileClientWaits(() -> play.check("the client knows the tail is gone: " + JRMCoreH.TlMd, JRMCoreH.TlMd == 4));
                play.command(MinecraftServer.getServer(), "npcdbcform transform " + name + " fixture_ape");
                play.check("refused without a tail", PlayerForms.active(player) == null);
                JRMCoreH.setByte(0, player, "jrmcTlmd");
                play.command(MinecraftServer.getServer(), "npcdbcform transform " + name + " fixture_ape");
                play.checkActive(player, "fixture_ape");
                JRMCoreH.setByte(4, player, "jrmcTlmd");
                return 10;
            case 2:
                play.check("left when the tail is lost", PlayerForms.active(player) == null);
                JRMCoreH.setByte(0, player, "jrmcTlmd");
                report.add("STEP  mind");
                mind = data.calculateMindBonuses();
                FormPlay.record("fixture_mind", Fields.builder().set("mindRequirement", Value.constant(7)));
                play.command(MinecraftServer.getServer(), "npcdbcform give " + name + " fixture_mind");
                data = Hooks.PLAYER_DATA.get().apply(player);
                play.check("an owned form takes mind: " + mind + " to " + data.calculateMindBonuses(), data.calculateMindBonuses() == mind - 7);
                return 20;
            case 3: {
                int server = data.calculateMindBonuses();
                GameClient.whileClientWaits(() -> {
                    int client = Hooks.PLAYER_DATA.get().apply(Minecraft.getMinecraft().thePlayer).calculateMindBonuses();
                    play.check("the client counts it: " + client + ", the server " + server, client == server);
                });
                play.command(MinecraftServer.getServer(), "npcdbcform take " + name + " fixture_mind");
                data = Hooks.PLAYER_DATA.get().apply(player);
                play.check("and gives it back", data.calculateMindBonuses() == mind);
                links(player, name);
                FormPlayCombat.run(play, player, report, customNpcs);
                FormPlayLook.run(play, player, report, customNpcs);
                if (customNpcs)
                    FormPlayAttributes.run(play, player, report);
                report.add("STEP  power points");
                JRMCoreH.setByte(4, player, "jrmcRace");
                JRMCoreH.setByte(4, player, "jrmcState");
                JRMCoreH.setString("TR5", player, "jrmcSSltX");
                FormPlay.record("fixture_points", Fields.builder().set("powerPointEnabled", Value.constant(true))
                    .set("powerPointCost", Value.constant(10)));
                play.command(MinecraftServer.getServer(), "npcdbcform give " + name + " fixture_points");
                play.command(MinecraftServer.getServer(), "npcdbcform transform " + name + " fixture_points");
                play.checkActive(player, "fixture_points");
                startPoints(player, 100);
                return 140;
            }
            case 4:
                checkSpent(player, "a record form");
                PlayerForms.drop(player);
                FormPlay.record("fixture_growth", Fields.builder().set("powerPointEnabled", Value.constant(true))
                    .set("powerPointCost", Value.constant(0)).set("powerPointGrowth", Value.constant(1)));
                play.command(MinecraftServer.getServer(), "npcdbcform give " + name + " fixture_growth");
                play.command(MinecraftServer.getServer(), "npcdbcform transform " + name + " fixture_growth");
                play.checkActive(player, "fixture_growth");
                startPoints(player, 0);
                JRMCoreH.setByte(30, player, "jrmcRelease");
                return 140;
            case 5:
                points = JRMCoreH.getInt(player, "jrmcArcRsrv");
                play.check("they grow below half release: " + points, points > 0);
                PlayerForms.drop(player);
                if (!customNpcs)
                    return 1;
                setting = ConfigDBCGeneral.CONTENT_SYSTEM;
                ConfigDBCGeneral.CONTENT_SYSTEM = "old";
                old = new Form();
                old.name = "fixture_old_points";
                old.mastery.powerPointEnabled = true;
                old.mastery.powerPointCost = 10;
                old = (Form) FormController.getInstance().saveForm(old);
                PlayerDBCInfo info = PlayerDataUtil.getDBCInfo(player);
                info.unlockedForms.add(old.id);
                info.currentForm = old.id;
                DBCData.get(player).saveNBTData(false);
                startPoints(player, 100);
                return 140;
            default:
                if (step == 7) {
                    if (customNpcs) {
                        checkSpent(player, "an old form");
                        PlayerDBCInfo left = PlayerDataUtil.getDBCInfo(player);
                        left.currentForm = -1;
                        left.unlockedForms.remove(old.id);
                        DBCData.get(player).saveNBTData(false);
                        ConfigDBCGeneral.CONTENT_SYSTEM = setting;
                    }
                    JRMCoreH.setByte(1, player, "jrmcRace");
                    JRMCoreH.setByte(0, player, "jrmcState");
                    JRMCoreH.setString("SS5", player, "jrmcSSltX");
                    FormPlay.refill(player);
                    return 5;
                }
                return null;
        }
    }

    private void links(EntityPlayerMP player, String name) {
        report.add("STEP  linked mastery");
        DBCPlayerData data = Hooks.PLAYER_DATA.get().apply(player);
        RecordId low = FormPlay.record("fixture_low", Fields.builder());
        FormPlay.record("fixture_linked", Fields.builder().set("masteryLink." + data.Race, Value.reference(low)));
        FormPlay.record("fixture_dbc", Fields.builder().set("dbcMasteryLink." + data.Race, Value.constant(1)));
        for (String form : new String[]{"fixture_low", "fixture_linked", "fixture_dbc"})
            play.command(MinecraftServer.getServer(), "npcdbcform give " + name + " " + form);
        play.command(MinecraftServer.getServer(), "npcdbcform mastery " + name + " fixture_low 30");
        play.command(MinecraftServer.getServer(), "npcdbcform transform " + name + " fixture_linked");
        play.check("a linked form takes the higher level: " + level(player, "fixture_linked"), level(player, "fixture_linked") == 30);
        PlayerForms.drop(player);

        Hooks.PLAYER_DATA.get().apply(player).stats.setDBCMastery(1, 0);
        play.command(MinecraftServer.getServer(), "npcdbcform mastery " + name + " fixture_dbc 20");
        play.command(MinecraftServer.getServer(), "npcdbcform transform " + name + " fixture_dbc");
        double dbc = Hooks.PLAYER_DATA.get().apply(player).stats.getDBCMastery(1);
        play.check("DBC's form takes a record's level: " + dbc, dbc == 20);
        Hooks.PLAYER_DATA.get().apply(player).stats.setDBCMastery(1, 35);
        play.command(MinecraftServer.getServer(), "npcdbcform mastery " + name + " fixture_dbc 25");
        play.check("and gives it a higher one: " + level(player, "fixture_dbc"), level(player, "fixture_dbc") == 35);
        PlayerForms.drop(player);

        RecordId linked = FormPlay.form("fixture_linked").id();
        play.command(MinecraftServer.getServer(), "npcdbcform mastery " + name + " fixture_low 40");
        FormPlay.record("fixture_over", Fields.builder().set("previous", Value.reference(linked))
            .set("fromParentOnly", Value.constant(false)));
        play.command(MinecraftServer.getServer(), "npcdbcform give " + name + " fixture_over");
        play.command(MinecraftServer.getServer(), "npcdbcform transform " + name + " fixture_over");
        play.command(player, "npcdbcform revert");
        play.checkActive(player, "fixture_linked");
        play.check("a form descended into is linked: " + level(player, "fixture_linked"), level(player, "fixture_linked") == 40);
        PlayerForms.drop(player);

        play.command(MinecraftServer.getServer(), "npcdbcform take " + name + " fixture_low");
        play.command(MinecraftServer.getServer(), "npcdbcform give " + name + " fixture_low");
        // As 1.2.1: the take cleared it, and the link gives it back once the linked form is used
        play.check("a form taken and given again starts anew: " + level(player, "fixture_low"), level(player, "fixture_low") == 0);
        play.command(MinecraftServer.getServer(), "npcdbcform transform " + name + " fixture_linked");
        play.check("until the linked form is used: " + level(player, "fixture_low"), level(player, "fixture_low") == 40);
        PlayerForms.drop(player);

        RecordId unowned = FormPlay.record("fixture_unowned", Fields.builder());
        for (String form : new String[]{"fixture_sharer_a", "fixture_sharer_b"}) {
            FormPlay.record(form, Fields.builder().set("masteryLink." + data.Race, Value.reference(unowned)));
            play.command(MinecraftServer.getServer(), "npcdbcform give " + name + " " + form);
        }
        play.command(MinecraftServer.getServer(), "npcdbcform mastery " + name + " fixture_sharer_a 22");
        // As 1.2.1: a form in use saves its level under the linked one, where the next takes it from
        play.command(MinecraftServer.getServer(), "npcdbcform transform " + name + " fixture_sharer_a");
        PlayerForms.drop(player);
        play.command(MinecraftServer.getServer(), "npcdbcform transform " + name + " fixture_sharer_b");
        play.check("an unowned form passes a level on: " + level(player, "fixture_sharer_b"), level(player, "fixture_sharer_b") == 22);
        play.check("without being given", !PlayerForms.records(player).owns(unowned));
        PlayerForms.drop(player);
    }

    private static float level(EntityPlayerMP player, String name) {
        RecordForm form = FormPlay.form(name);
        return kamkeel.npcdbc.core.form.FormBook.level(PlayerForms.records(player), form.id());
    }

    private void startPoints(EntityPlayerMP player, int reserve) {
        FormPlay.refill(player);
        JRMCoreH.setByte(100, player, "jrmcRelease");
        JRMCoreH.setInt(reserve, player, "jrmcArcRsrv");
    }

    private void checkSpent(EntityPlayerMP player, String what) {
        points = JRMCoreH.getInt(player, "jrmcArcRsrv");
        play.check(what + " takes its cost: 100 to " + points, points < 100);
    }
}
