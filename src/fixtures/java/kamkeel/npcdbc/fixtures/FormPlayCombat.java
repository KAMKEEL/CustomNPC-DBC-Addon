package kamkeel.npcdbc.fixtures;

import JinRyuu.JRMCore.JRMCoreH;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.Value;
import kamkeel.npcdbc.form.PlayerForms;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;

import java.util.List;

/** The part of mode {@code formplay} on what a form does in a fight. */
final class FormPlayCombat {
    private FormPlayCombat() {
    }

    static void run(FormPlay play, EntityPlayerMP player, List<String> report, boolean customNpcs) {
        boolean creative = player.capabilities.isCreativeMode;
        player.capabilities.isCreativeMode = false;
        negation(play, player, report, customNpcs);
        tail(play, player, report);
        player.capabilities.isCreativeMode = creative;
        FormPlay.refill(player);
    }

    private static void negation(FormPlay play, EntityPlayerMP player, List<String> report, boolean customNpcs) {
        report.add("STEP  damage negation");
        String name = player.getCommandSenderName();
        FormPlay.record("fixture_plain", Fields.builder());
        FormPlay.record("fixture_guard", Fields.builder().set("damageNegation", Value.constant(40)));
        for (String form : new String[]{"fixture_plain", "fixture_guard"})
            play.command(MinecraftServer.getServer(), "npcdbcform give " + name + " " + form);

        // With CustomNPC+ the damage of a player or mob is worked out by the addon, so DBC's own stays as it is
        play.command(MinecraftServer.getServer(), "npcdbcform transform " + name + " fixture_plain");
        int whole = lost(player, 4000), part = lost(player, 2400);
        float full = customNpcs ? FormPlayParity.damage(player, 1e8f) : 0;
        PlayerForms.drop(player);
        play.command(MinecraftServer.getServer(), "npcdbcform transform " + name + " fixture_guard");
        int guarded = lost(player, 4000);
        if (customNpcs) {
            float share = FormPlayParity.damage(player, 1e8f) / full;
            play.check("40% negation takes " + share + " of the damage", Math.abs(share - 0.6f) < 0.01f);
            play.check("and is not taken off again by DBC: " + guarded + ", without " + whole, guarded == whole);
        } else {
            play.check("40% negation takes a hit of 4000 like one of 2400: " + guarded + ", " + part + ", not " + whole,
                part > 1 && part < whole && Math.abs(guarded - part) <= 1);
        }
        PlayerForms.drop(player);
    }

    private static void tail(FormPlay play, EntityPlayerMP player, List<String> report) {
        report.add("STEP  a tail that is cut");
        String name = player.getCommandSenderName();
        FormPlay.refill(player);
        FormPlay.record("fixture_tailed", Fields.builder().set("hairType", Value.constant("ssj4")));
        play.command(MinecraftServer.getServer(), "npcdbcform give " + name + " fixture_tailed");
        JRMCoreH.setByte(0, player, "jrmcTlmd");
        play.command(MinecraftServer.getServer(), "npcdbcform transform " + name + " fixture_tailed");
        play.checkActive(player, "fixture_tailed");
        // A record's chance is 100% without mastery
        JRMCoreH.jrmcDam(player, 10, DamageSource.generic, (byte) 2);
        play.check("a hit on the tail cuts it", JRMCoreH.getByte(player, "jrmcTlmd") == 4);
        PlayerForms.drop(player);
        JRMCoreH.setByte(0, player, "jrmcTlmd");
    }

    private static int lost(EntityPlayerMP player, int damage) {
        FormPlay.refill(player);
        int before = JRMCoreH.getInt(player, "jrmcBdy");
        JRMCoreH.jrmcDam(player, damage, DamageSource.generic);
        return before - JRMCoreH.getInt(player, "jrmcBdy");
    }
}
