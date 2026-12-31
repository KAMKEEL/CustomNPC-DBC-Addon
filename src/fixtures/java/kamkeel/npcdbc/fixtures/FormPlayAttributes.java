package kamkeel.npcdbc.fixtures;

import kamkeel.npcdbc.core.record.EntryChange;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.Value;
import kamkeel.npcdbc.form.PlayerForms;
import kamkeel.npcs.CustomAttributes;
import kamkeel.npcs.controllers.AttributeController;
import kamkeel.npcs.controllers.data.attribute.tracker.PlayerAttributeTracker;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import noppes.npcs.config.ConfigMain;

import java.util.List;

/** The part of mode {@code formplay} on CustomNPC+'s attributes and magic. */
final class FormPlayAttributes {
    private static final String STRENGTH = "dbc.Strength";
    private static final int MAGIC = 0;

    private FormPlayAttributes() {
    }

    static void run(FormPlay play, EntityPlayerMP player, List<String> report) {
        report.add("STEP  CustomNPC+ attributes and magic");
        if (!ConfigMain.AttributesEnabled) {
            report.add("      attributes are off in CustomNPC+, nothing to check");
            return;
        }
        String name = player.getCommandSenderName();
        FormPlay.record("fixture_bare", Fields.builder());
        FormPlay.record("fixture_geared", Fields.builder()
            .change("attributes", EntryChange.add(STRENGTH, Fields.builder().set("value", Value.constant(500)).build()))
            .change("magic", EntryChange.add("fire", Fields.builder()
                .set("attribute", Value.constant(CustomAttributes.MAGIC_DAMAGE_KEY))
                .set("magic", Value.constant(MAGIC)).set("value", Value.constant(25)).build())));
        for (String form : new String[]{"fixture_bare", "fixture_geared"})
            play.command(MinecraftServer.getServer(), "npcdbcform give " + name + " " + form);
        FormPlay.refill(player);

        float attribute = attribute(player), magic = magic(player);
        play.command(MinecraftServer.getServer(), "npcdbcform transform " + name + " fixture_bare");
        play.checkActive(player, "fixture_bare");
        int bare = strength(player);
        PlayerForms.drop(player);

        play.command(MinecraftServer.getServer(), "npcdbcform transform " + name + " fixture_geared");
        play.checkActive(player, "fixture_geared");
        play.check("the form gives its attribute: " + attribute + " to " + attribute(player), attribute(player) == attribute + 500);
        play.check("and its magic: " + magic + " to " + magic(player), magic(player) == magic + 25);
        play.check("which raises strength: " + bare + " to " + strength(player), strength(player) > bare);

        play.command(player, "npcdbcform revert");
        play.check("both gone after leaving it", attribute(player) == attribute && magic(player) == magic);
        FormPlay.refill(player);
    }

    private static float attribute(EntityPlayerMP player) {
        return tracker(player).getAttributeValue(STRENGTH);
    }

    private static float magic(EntityPlayerMP player) {
        return tracker(player).magicDamage.getOrDefault(MAGIC, 0f);
    }

    private static PlayerAttributeTracker tracker(EntityPlayerMP player) {
        return AttributeController.getTracker(player);
    }

    private static int strength(EntityPlayerMP player) {
        return (int) FormPlayMeasure.of(player).get("strength");
    }
}
