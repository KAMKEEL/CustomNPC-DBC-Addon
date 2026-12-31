package kamkeel.npcdbc.client.render;

import JinRyuu.JRMCore.JRMCoreH;
import kamkeel.npcdbc.ContentSystem;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.aura.RecordAura;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.Resolver;
import kamkeel.npcdbc.core.form.FormAppearance;
import kamkeel.npcdbc.core.form.FormBook;
import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.core.record.SelectableBook;
import net.minecraft.entity.player.EntityPlayer;

/**
 * The form a player is drawn in, old or new. Its colors already have what the player customized.
 */
public record DrawnForm(FormAppearance looks, boolean vanillaStackable) {
    /** The player's active form record on this client. Null without one, or while records aren't live. */
    public static DrawnForm selected(EntityPlayer player) {
        if (!ContentSystem.usesRecords())
            return null;
        PlayerRecords records = ClientRecords.of(player);
        return drawn(new FormBook(Content.CLIENT_RESOLVER).active(records), records);
    }

    /** A form record as this client has it. Null if there is no such form. */
    public static DrawnForm of(RecordId form, EntityPlayer player) {
        return ContentSystem.usesRecords()
            ? drawn(new FormBook(Content.CLIENT_RESOLVER).form(form), ClientRecords.of(player)) : null;
    }

    /** With the colours the player gave the form, as far as this client was told them. */
    private static DrawnForm drawn(RecordForm form, PlayerRecords player) {
        return form == null ? null : new DrawnForm(
            form.appearance().customized(part -> FormBook.color(player, form.id(), part).orElse(-1)),
            form.stacking().vanilla());
    }

    /** The aura record a player has on: their form's, or else the one they selected. Null without either. */
    public static RecordAura aura(PlayerRecords player, Resolver resolver) {
        RecordForm form = new FormBook(resolver).active(player);
        RecordAura own = form == null ? null : form.appearance().aura();
        return own != null ? own : SelectableBook.selected(RecordAura.SHELF, player, resolver);
    }

    /** By the names of overlay color types. -1 where the form leaves the color alone. */
    public int color(String type) {
        FormAppearance.Colors colors = looks.colors();
        return switch (type.toLowerCase()) {
            case "bodycm" -> colors.bodyCM();
            case "bodyc1" -> colors.bodyC1();
            case "bodyc2" -> colors.bodyC2();
            case "bodyc3" -> colors.bodyC3();
            case "hair" -> colors.hair();
            case "eye" -> colors.eye();
            case "fur" -> colors.fur();
            default -> -1;
        };
    }

    /** DBC's size with {@code own} of the form in it. */
    public float size(float dbc, float own) {
        return looks.body().keepOriginalSize() && vanillaStackable ? dbc * own : own;
    }

    /** The form's fur color, or else the player's own where they have one. */
    public int furColor(String dns, int skinType) {
        if (looks.colors().fur() != -1)
            return looks.colors().fur();
        int own = skinType == 1 ? JRMCoreH.dnsBodyC1(dns) : JRMCoreH.dnsBodyC1_0(dns);
        return own != 6498048 ? own : 0xDA152C;
    }

    public boolean hairType(String type) {
        return looks.hair().type().equals(type);
    }

    /** Whether DBC draws fur and a fur tail for it. */
    public boolean furred() {
        return looks.body().fur() || looks.needsTail();
    }
}
