package kamkeel.npcdbc.fixtures;

import JinRyuu.DragonBC.common.DBCConfig;
import JinRyuu.JRMCore.JRMCoreGuiScreen;
import JinRyuu.JRMCore.JRMCoreH;
import JinRyuu.JRMCore.JRMCoreKeyHandler;
import kamkeel.npcdbc.client.FormKeys;
import kamkeel.npcdbc.client.gui.dbc.StatSheetGui;
import kamkeel.npcdbc.client.gui.hud.RecordFormWheel;
import kamkeel.npcdbc.config.ConfigDBCClient;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.form.FormBook;
import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.Value;
import kamkeel.npcdbc.data.dbcdata.DBCPlayerData;
import kamkeel.npcdbc.form.PlayerForms;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.network.DBCNetwork;
import kamkeel.npcdbc.network.packets.player.FormRequest;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ScreenShotHelper;

import java.util.Arrays;
import java.util.List;

/** The part of mode {@code formplay} that asks as a player does: DBC's keys and the client's requests. */
final class FormPlayKeys {
    private final List<String> report;
    private int step;
    private int meter;
    private boolean tapped;
    private boolean sheetShown;
    private boolean advanced;
    private String racial;
    /** Run once on the client's thread. */
    volatile Runnable clientTask;

    FormPlayKeys(List<String> report) {
        this.report = report;
    }

    /** As {@link FormPlay#step}. */
    Integer step(EntityPlayerMP player) {
        if (step == 11 && !tapped) {
            tapped = true;
            step = 90;
        }
        if (step == 20 && !sheetShown) {
            sheetShown = true;
            step = 92;
        }
        DBCPlayerData data = Hooks.PLAYER_DATA.get().apply(player);
        switch (step++) {
            case 0:
                report.add("STEP  keys: set up");
                RecordId second = record("fixture_second", Fields.builder().set("strMulti", Value.constant(3))
                    .set("instantTransformationUnlockLevel", Value.constant(0)));
                RecordId first = record("fixture_first", Fields.builder().set("strMulti", Value.constant(2))
                    .set("next", Value.reference(second)));
                Content.records().put(new ContentRecord(second, ContentKind.FORM, ResourceKey.custom("fixture_second"), null,
                    Fields.builder().set("name", Value.constant("fixture_second")).set("strMulti", Value.constant(3))
                        .set("instantTransformationUnlockLevel", Value.constant(0)).set("previous", Value.reference(first)).build()));
                for (String name : new String[]{"fixture_first", "fixture_second"})
                    command("npcdbcform give " + player.getCommandSenderName() + " " + name);
                refill(player);
                return 10;
            case 1:
                report.add("STEP  what the client may not ask");
                RecordId foreign = id("fixture_follow");
                command("npcdbcform take " + player.getCommandSenderName() + " fixture_follow");
                clientTask = () -> {
                    DBCNetwork.sendToServer(FormRequest.select(foreign));
                    DBCNetwork.sendToServer(FormRequest.wheel(Arrays.asList(foreign, null, null, null, null, null)));
                    DBCNetwork.sendToServer(FormRequest.transform());
                };
                return 20;
            case 2:
                PlayerRecords records = PlayerForms.records(player);
                check("a form the player lacks is not selected", records.selected(FormBook.SHELF.slot()) == null
                    || !records.selected(FormBook.SHELF.slot()).equals(id("fixture_follow")));
                check("nor put on the wheel", FormBook.wheel(records, 0) == null);
                RecordId chosen = id("fixture_first");
                clientTask = () -> DBCNetwork.sendToServer(FormRequest.select(chosen));
                return 20;
            case 3:
                check("selected by the client", id("fixture_first").equals(PlayerForms.records(player).selected(FormBook.SHELF.slot())));
                check("but not transformed", PlayerForms.active(player) == null);
                report.add("STEP  holding the ascend key");
                // DBC transforms only with its racial skill, which the fixtures' character lacks; without it DBC's
                // staying out of the way below would prove nothing
                racial = JRMCoreH.getString(player, "jrmcSSltX");
                JRMCoreH.setString("TR3", player, "jrmcSSltX");
                refill(player);
                clientTask = () -> {
                    press(JRMCoreKeyHandler.KiAscend, true);
                    check("the key is down", JRMCoreKeyHandler.KiAscend.getIsKeyPressed());
                };
                return 30;
            case 4:
                clientTask = () -> meter = JRMCoreH.TransSaiCurRg;
                return 30;
            case 5:
                clientTask = () -> check("the rage meter fills: " + meter + " then " + JRMCoreH.TransSaiCurRg,
                    meter > 0 && JRMCoreH.TransSaiCurRg > meter);
                return 80;
            case 6:
                checkActive(player, "fixture_first");
                check("DBC did not transform too: " + data.State, data.State == 0);
                clientTask = () -> press(JRMCoreKeyHandler.KiAscend, false);
                return 140;
            case 7:
                refill(player);
                clientTask = () -> press(JRMCoreKeyHandler.KiAscend, true);
                return 60;
            case 8:
                checkActive(player, "fixture_second");
                clientTask = () -> press(JRMCoreKeyHandler.KiAscend, false);
                return 60;
            case 9:
                report.add("STEP  the descend key");
                clientTask = () -> {
                    DBCConfig.SingleFormDescendOn = true;
                    press(JRMCoreKeyHandler.KiDescend, true);
                };
                return 3;
            case 10:
                // DBC's setting to descend by a double tap
                clientTask = () -> press(JRMCoreKeyHandler.KiDescend, false);
                return 3;
            case 90:
                clientTask = () -> press(JRMCoreKeyHandler.KiDescend, true);
                return 3;
            case 91:
                clientTask = () -> press(JRMCoreKeyHandler.KiDescend, false);
                step = 11;
                return 20;
            case 92:
                report.add("STEP  our stat sheet takes DBC's place, in a record form");
                clientTask = () -> {
                    advanced = ConfigDBCClient.AdvancedGui;
                    ConfigDBCClient.AdvancedGui = true;
                    Minecraft.getMinecraft().displayGuiScreen(new JRMCoreGuiScreen(10));
                };
                return 60;
            case 93:
                clientTask = () -> {
                    Minecraft mc = Minecraft.getMinecraft();
                    check("our stat sheet is open: " + mc.currentScreen, mc.currentScreen instanceof StatSheetGui);
                    ScreenShotHelper.saveScreenshot(mc.mcDataDir, "statsheet.png", mc.displayWidth, mc.displayHeight,
                        mc.getFramebuffer());
                    mc.displayGuiScreen(null);
                    ConfigDBCClient.AdvancedGui = advanced;
                };
                step = 20;
                return 20;
            case 11:
                checkActive(player, "fixture_first");
                check("release is kept: " + data.Release, data.Release > 0);
                clientTask = () -> DBCNetwork.sendToServer(FormRequest.revert(true));
                return 20;
            case 12:
                check("all forms left", PlayerForms.active(player) == null);
                report.add("STEP  the wheel");
                RecordId one = id("fixture_first"), two = id("fixture_second");
                clientTask = () -> {
                    DBCNetwork.sendToServer(FormRequest.wheel(Arrays.asList(one, null, two, null, null, null)));
                    DBCNetwork.sendToServer(FormRequest.select(null));
                };
                return 20;
            case 13:
                check("selection cleared", PlayerForms.records(player).selected(FormBook.SHELF.slot()) == null);
                return -1;
            case 14:
                check("the wheel is kept", id("fixture_second").equals(FormBook.wheel(PlayerForms.records(player), 2)));
                clientTask = () -> {
                    Minecraft mc = Minecraft.getMinecraft();
                    check("the client has its wheel", FormBook.wheel(PlayerForms.records(mc.thePlayer), 0) != null);
                    RecordFormWheel wheel = new RecordFormWheel();
                    mc.displayGuiScreen(wheel);
                    wheel.drawScreen(5, 5, 0);
                    mc.displayGuiScreen(null);
                    check("the wheel draws", true);
                };
                return 20;
            case 15:
                report.add("STEP  control: DBC's ascend key with no record form");
                JRMCoreH.setByte(0, player, "jrmcState");
                refill(player);
                return 20;
            case 16:
                clientTask = () -> press(JRMCoreKeyHandler.KiAscend, true);
                return 100;
            case 17:
                return 100;
            case 18:
                clientTask = () -> press(JRMCoreKeyHandler.KiAscend, false);
                check("DBC transforms without one: " + data.State, data.State > 0);
                JRMCoreH.setByte(0, player, "jrmcState");
                return 100;
            case 19:
                report.add("STEP  DBC's own keys leave a form that doesn't stack");
                command("npcdbcform transform " + player.getCommandSenderName() + " fixture_first");
                checkActive(player, "fixture_first");
                refill(player);
                return 20;
            case 20:
                clientTask = () -> press(JRMCoreKeyHandler.KiAscend, true);
                return 100;
            case 21:
                return 100;
            case 22:
                clientTask = () -> press(JRMCoreKeyHandler.KiAscend, false);
                check("DBC transformed: " + data.State, data.State > 0);
                check("and the record form is left", PlayerForms.active(player) == null);
                JRMCoreH.setByte(0, player, "jrmcState");
                JRMCoreH.setString(racial, player, "jrmcSSltX");
                return 40;
            default:
                return null;
        }
    }

    private static void press(KeyBinding key, boolean down) {
        KeyBinding.setKeyBindState(key.getKeyCode(), down);
    }

    private static RecordId record(String name, Fields.Builder fields) {
        ContentRecord old = Content.records().findTyped(ContentKind.FORM, name);
        if (old != null)
            return old.id();
        ContentRecord record = new ContentRecord(RecordId.random(), ContentKind.FORM, ResourceKey.custom(name), null,
            fields.set("name", Value.constant(name)).build());
        Content.records().put(record);
        return record.id();
    }

    private static RecordId id(String name) {
        return Content.records().findTyped(ContentKind.FORM, name).id();
    }

    private static void refill(EntityPlayerMP player) {
        JRMCoreH.setByte(50, player, "jrmcRelease");
        DBCPlayerData data = Hooks.PLAYER_DATA.get().apply(player);
        JRMCoreH.setInt(data.stats.getMaxBody(), player, "jrmcBdy");
        JRMCoreH.setInt(data.stats.getMaxKi() * 3 / 4, player, "jrmcEnrgy");
        JRMCoreH.setInt(0, player, "jrmcGyJ7dp");
    }

    private void command(String command) {
        MinecraftServer.getServer().getCommandManager().executeCommand(MinecraftServer.getServer(), "/" + command);
    }

    private void checkActive(EntityPlayerMP player, String expected) {
        RecordForm form = PlayerForms.active(player);
        check("in " + expected + ": " + (form == null ? "no form" : form.name()), form != null && form.name().equals(expected));
    }

    private void check(String what, boolean passed) {
        report.add((passed ? "      " : "ERROR ") + what);
    }
}
