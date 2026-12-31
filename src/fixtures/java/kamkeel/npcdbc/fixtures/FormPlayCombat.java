package kamkeel.npcdbc.fixtures;

import JinRyuu.JRMCore.JRMCoreH;
import JinRyuu.JRMCore.i.ExtendedPlayer;
import JinRyuu.JRMCore.server.config.dbc.JGConfigDBCGoD;
import kamkeel.npcdbc.config.ConfigDBCGameplay;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.Value;
import kamkeel.npcdbc.form.PlayerForms;
import kamkeel.npcdbc.hook.Hooks;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;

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
        destroyer(play, player, report);
        dodge(play, player, report);
        speed(play, player, report, customNpcs);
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

    private static void speed(FormPlay play, EntityPlayerMP player, List<String> report, boolean customNpcs) {
        report.add("STEP  movement speed");
        String name = player.getCommandSenderName();
        FormPlay.record("fixture_quick", Fields.builder().set("movementSpeed", Value.constant(2))
            .set("stat.FlySpeed.enabled", Value.constant(true)).set("stat.FlySpeed.multiplier", Value.constant(3)));
        play.command(MinecraftServer.getServer(), "npcdbcform give " + name + " fixture_quick");
        float sprint = customNpcs ? FormPlayParity.sprintSpeed(player) : 1;
        play.command(MinecraftServer.getServer(), "npcdbcform transform " + name + " fixture_quick");
        play.check("sprinting is twice as fast, flying six times",
            PlayerForms.speed(player, "Speed") == 2 && PlayerForms.speed(player, "FlySpeed") == 6);
        if (customNpcs)
            play.check("and DBCData says so: " + sprint + " to " + FormPlayParity.sprintSpeed(player),
                FormPlayParity.sprintSpeed(player) == sprint * 2);
        PlayerForms.drop(player);
    }

    private static void destroyer(FormPlay play, EntityPlayerMP player, List<String> report) {
        report.add("STEP  a form that destroys");
        String name = player.getCommandSenderName();
        FormPlay.record("fixture_god", Fields.builder().set("destroyerEnabled", Value.constant(true)));
        play.command(MinecraftServer.getServer(), "npcdbcform give " + name + " fixture_god");
        boolean enabled = JGConfigDBCGoD.CONFIG_GOD_ENABLED, energy = JGConfigDBCGoD.CONFIG_GOD_ENERGY_ENABLED;
        JGConfigDBCGoD.CONFIG_GOD_ENABLED = true;
        JGConfigDBCGoD.CONFIG_GOD_ENERGY_ENABLED = true;
        int before = ExtendedPlayer.get(player).getGoDOn();
        play.command(MinecraftServer.getServer(), "npcdbcform transform " + name + " fixture_god");
        play.checkActive(player, "fixture_god");
        play.check("has god energy: " + before + " to " + ExtendedPlayer.get(player).getGoDOn(),
            before != 1 && ExtendedPlayer.get(player).getGoDOn() == 1);
        play.check("its ki attacks are multiplied by " + Hooks.DESTROYER.get().apply(player),
            Hooks.DESTROYER.get().apply(player) == 1);
        PlayerForms.drop(player);
        JGConfigDBCGoD.CONFIG_GOD_ENABLED = enabled;
        JGConfigDBCGoD.CONFIG_GOD_ENERGY_ENABLED = energy;
    }

    private static void dodge(FormPlay play, EntityPlayerMP player, List<String> report) {
        report.add("STEP  dodging");
        String name = player.getCommandSenderName();
        FormPlay.record("fixture_dodger", Fields.builder().set("dodgeChance", Value.constant(100)));
        play.command(MinecraftServer.getServer(), "npcdbcform give " + name + " fixture_dodger");
        EntityZombie zombie = new EntityZombie(player.worldObj);
        zombie.setPosition(player.posX + 1, player.posY, player.posZ);
        double x = player.posX, y = player.posY, z = player.posZ;
        play.check("no dodge without a form", !attack(player, zombie) && player.posX == x && player.posZ == z);
        play.command(MinecraftServer.getServer(), "npcdbcform transform " + name + " fixture_dodger");
        play.checkActive(player, "fixture_dodger");
        float yaw = player.rotationYaw = 45;
        boolean dodged = attack(player, zombie);
        play.check("and turned from " + yaw + " to " + player.rotationYaw,
            !ConfigDBCGameplay.DodgeCameraLock || player.rotationYaw != yaw);
        play.check("an attack is dodged and the player moved by " + player.getDistance(x, y, z),
            dodged && player.getDistance(x, y, z) > 0.1);
        PlayerForms.drop(player);
        player.playerNetServerHandler.setPlayerLocation(x, y, z, player.rotationYaw, player.rotationPitch);
    }

    /** Whether something cancelled the attack. */
    private static boolean attack(EntityPlayerMP player, EntityZombie zombie) {
        return MinecraftForge.EVENT_BUS.post(new LivingAttackEvent(player, DamageSource.causeMobDamage(zombie), 4));
    }

    private static int lost(EntityPlayerMP player, int damage) {
        FormPlay.refill(player);
        int before = JRMCoreH.getInt(player, "jrmcBdy");
        JRMCoreH.jrmcDam(player, damage, DamageSource.generic);
        return before - JRMCoreH.getInt(player, "jrmcBdy");
    }
}
