package kamkeel.npcdbc.fixtures;

import JinRyuu.JRMCore.JRMCoreGuiScreen;
import kamkeel.npcdbc.client.render.DrawnForm;
import kamkeel.npcdbc.config.ConfigDBCClient;
import kamkeel.npcdbc.core.form.FormAppearance;
import kamkeel.npcdbc.core.form.FormBook;
import kamkeel.npcdbc.core.form.FormColor;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.Value;
import kamkeel.npcdbc.data.dbcdata.DBCPlayerData;
import kamkeel.npcdbc.form.FormUpkeepHandler;
import kamkeel.npcdbc.form.PlayerForms;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.network.packets.player.FormHeatPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ScreenShotHelper;

import java.util.List;

/** The part of mode {@code formplay} on what a form shows. What the client draws has to be looked at. */
final class FormPlayLook {
    private final FormPlay play;
    private final List<String> report;
    private int step;
    private boolean enhancedGui, oldSheetToggle;

    FormPlayLook(FormPlay play, List<String> report) {
        this.play = play;
        this.report = report;
    }

    static void run(FormPlay play, EntityPlayerMP player, List<String> report, boolean customNpcs) {
        report.add("STEP  what the heat bar shows");
        String name = player.getCommandSenderName();
        FormPlay.refill(player);
        FormPlay.record("fixture_hot", Fields.builder().set("maxHeat", Value.constant(400)));
        play.command(MinecraftServer.getServer(), "npcdbcform give " + name + " fixture_hot");
        DBCPlayerData data = Hooks.PLAYER_DATA.get().apply(player);
        float heat = PlayerForms.heat(data);

        PlayerForms.setHeat(data, 0);
        play.check("DBC's own without heat", FormUpkeepHandler.shownHeat(player) == FormHeatPacket.NONE);
        PlayerForms.setHeat(data, 250);
        play.check("what is left of it, up to 100", FormUpkeepHandler.shownHeat(player) == 100);
        PlayerForms.setHeat(data, 0);

        play.command(MinecraftServer.getServer(), "npcdbcform transform " + name + " fixture_hot");
        play.checkActive(player, "fixture_hot");
        play.check("an empty bar in a form that heats up", FormUpkeepHandler.shownHeat(player) == 0);
        PlayerForms.setHeat(Hooks.PLAYER_DATA.get().apply(player), 100);
        play.check("a quarter of its heat: " + FormUpkeepHandler.shownHeat(player),
            FormUpkeepHandler.shownHeat(player) == 25);
        PlayerForms.drop(player);
        PlayerForms.setHeat(Hooks.PLAYER_DATA.get().apply(player), heat);
    }

    /** Screenshots of the heat bar and DBC's status screen. As {@link FormPlay#step}, or null when done. */
    Integer step(EntityPlayerMP player) {
        String name = player.getCommandSenderName();
        switch (step++) {
            case 0:
                report.add("STEP  what a form looks like on screen");
                FormPlay.refill(player);
                FormPlay.record("fixture_shown", Fields.builder().set("menuName", Value.constant("§eShown"))
                    .set("maxHeat", Value.constant(400)).set("strMulti", Value.constant(2))
                    .set("dexMulti", Value.constant(2)).set("willMulti", Value.constant(2))
                    .set("isCustomizable", Value.constant(true)).set("hairColor", Value.color(0xff0000))
                    .set("eyeColor", Value.color(0x0000ff)));
                play.command(MinecraftServer.getServer(), "npcdbcform give " + name + " fixture_shown");
                play.command(MinecraftServer.getServer(), "npcdbcform transform " + name + " fixture_shown");
                play.checkActive(player, "fixture_shown");
                PlayerForms.setHeat(Hooks.PLAYER_DATA.get().apply(player), 200);
                PlayerRecords records = PlayerForms.records(player);
                FormBook.setColor(records, FormPlay.form("fixture_shown").id(), FormColor.HAIR, 0x00ff00);
                PlayerForms.save(player, records);
                return 40;
            case 1:
                client(() -> {
                    Minecraft mc = Minecraft.getMinecraft();
                    play.check("the client's heat bar shows " + FormHeatPacket.shown(), FormHeatPacket.shown() >= 50);
                    FormAppearance.Colors colors = DrawnForm.selected(mc.thePlayer).looks().colors();
                    play.check("drawn with the player's own hair colour and the form's eyes: " + colors,
                        colors.hair() == 0x00ff00 && colors.eye() == 0x0000ff);
                    mc.displayGuiScreen(null);
                    mc.gameSettings.thirdPersonView = 0;
                    mc.gameSettings.hideGUI = false;
                });
                return 20;
            case 2:
                client(() -> {
                    save("formplay_heat.png");
                    // DBC's screen, not ours in its place
                    enhancedGui = ConfigDBCClient.EnhancedGui;
                    oldSheetToggle = ConfigDBCClient.EnableDebugStatSheetSwitching;
                    ConfigDBCClient.EnhancedGui = false;
                    ConfigDBCClient.EnableDebugStatSheetSwitching = true;
                    Minecraft.getMinecraft().displayGuiScreen(new JRMCoreGuiScreen(10));
                });
                return 40;
            case 3:
                client(() -> {
                    Minecraft mc = Minecraft.getMinecraft();
                    play.check("DBC's status screen is open: " + mc.currentScreen, mc.currentScreen instanceof JRMCoreGuiScreen);
                    save("formplay_status.png");
                    mc.displayGuiScreen(null);
                    ConfigDBCClient.EnhancedGui = enhancedGui;
                    ConfigDBCClient.EnableDebugStatSheetSwitching = oldSheetToggle;
                });
                return 20;
            case 4:
                PlayerForms.drop(player);
                PlayerForms.setHeat(Hooks.PLAYER_DATA.get().apply(player), 0);
                FormPlay.refill(player);
                return 5;
            default:
                return null;
        }
    }

    private static void client(Runnable action) {
        Minecraft.getMinecraft().func_152344_a(action);
    }

    private static void save(String name) {
        Minecraft mc = Minecraft.getMinecraft();
        ScreenShotHelper.saveScreenshot(mc.mcDataDir, name, mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
    }
}
