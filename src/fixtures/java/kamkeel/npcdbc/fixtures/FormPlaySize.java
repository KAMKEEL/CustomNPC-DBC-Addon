package kamkeel.npcdbc.fixtures;

import JinRyuu.JRMCore.JRMCoreHDBC;
import kamkeel.npcdbc.CommonProxy;
import kamkeel.npcdbc.core.form.FormSizing;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.Value;
import kamkeel.npcdbc.data.dbcdata.DBCPlayerData;
import kamkeel.npcdbc.form.PlayerForms;
import kamkeel.npcdbc.hook.Hooks;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;

import java.util.List;

/** The part of mode {@code formplay} on the hitbox of a player in a form, on the server and on the client. */
final class FormPlaySize {
    private final FormPlay play;
    private final List<String> report;
    private float[] base, clientBase;
    private int step;

    FormPlaySize(FormPlay play, List<String> report) {
        this.play = play;
        this.report = report;
    }

    /** As {@link FormPlay#step}, or null when done. */
    Integer step(EntityPlayerMP player) {
        String name = player.getCommandSenderName();
        switch (step++) {
            case 0:
                report.add("STEP  the size of a player in a form");
                FormPlay.refill(player);
                PlayerForms.drop(player);
                for (String form : new String[]{"fixture_big", "fixture_grown"}) {
                    Fields.Builder fields = Fields.builder().set("formSize", Value.constant(1.25f))
                        .set("formWidth", Value.constant(1.5f));
                    // One stands in place of DBC's size, the other multiplies it
                    fields.set("keepOriginalSize", Value.constant(form.equals("fixture_grown")));
                    FormPlay.record(form, fields);
                    play.command(MinecraftServer.getServer(), "npcdbcform give " + name + " " + form);
                }
                return 40;
            case 1:
                base = size(player);
                GameClient.whileClientWaits(() -> clientBase = size(Minecraft.getMinecraft().thePlayer));
                return transform(name, "fixture_big");
            case 2:
                check(player, "in a form with its own size");
                PlayerForms.drop(player);
                return 40;
            case 3:
                check(player, "out of it");
                return transform(name, "fixture_grown");
            case 4:
                check(player, "in a form that multiplies DBC's size");
                player.travelToDimension(-1);
                return 100;
            case 5:
                check(player, "in the Nether");
                player.travelToDimension(0);
                return 100;
            case 6:
                check(player, "back");
                return transform(name, "fixture_grown");
            case 7:
                player.capabilities.disableDamage = false;
                player.attackEntityFrom(DamageSource.outOfWorld, Float.MAX_VALUE);
                return 40;
            case 8:
                Minecraft.getMinecraft().func_152344_a(() -> Minecraft.getMinecraft().thePlayer.respawnPlayer());
                return 100;
            case 9:
                check(player, "after dying");
                PlayerForms.drop(player);
                FormPlay.refill(player);
                return 40;
            default:
                return null;
        }
    }

    private int transform(String name, String form) {
        play.command(MinecraftServer.getServer(), "npcdbcform transform " + name + " " + form);
        return 40;
    }

    /** The hitbox is the base one, as much larger as the form the player is in makes DBC's sizes. */
    private void check(EntityPlayerMP player, String when) {
        FormSizing form = Hooks.FORM_SIZING.get().apply(player);
        DBCPlayerData data = Hooks.PLAYER_DATA.get().apply(player);
        CommonProxy.setCurrentJRMCTickPlayer(null);
        float dbcWidth = JRMCoreHDBC.DBCsizeBasedOnRace(data.Race, data.State);
        float dbcHeight = JRMCoreHDBC.DBCsizeBasedOnRace2(data.Race, data.State);
        float height = form == null ? 1 : form.height(dbcHeight) / dbcHeight;
        float width = form == null ? 1 : form.width(dbcWidth) / dbcWidth * height;
        String in = form == null ? "no form" : "a form";

        compare(when + ", " + in + ", server", base, size(player), width, height);
        GameClient.whileClientWaits(() -> compare(when + ", " + in + ", client", clientBase,
            size(Minecraft.getMinecraft().thePlayer), width, height));
    }

    private void compare(String what, float[] from, float[] now, float width, float height) {
        play.check(what + ": " + now[0] + " x " + now[1] + ", from " + from[0] + " x " + from[1] + " by " + width + " and "
            + height, Math.abs(now[0] - from[0] * width) < 0.01f && Math.abs(now[1] - from[1] * height) < 0.01f);
    }

    private static float[] size(EntityPlayer player) {
        return new float[]{player.width, player.height};
    }
}
