package kamkeel.npcdbc.client.render;

import JinRyuu.JRMCore.JRMCoreH;
import kamkeel.npcdbc.ContentSystem;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.form.FormAppearance;
import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.record.SelectableBook;
import net.minecraft.entity.player.EntityPlayer;

/**
 * The form a player is drawn in, old or new. Its colors already have what the player customized.
 */
public record DrawnForm(FormAppearance looks, boolean vanillaStackable) {
    private static final SelectableBook.Shelf<RecordForm> ACTIVE = new SelectableBook.Shelf<>(ContentKind.FORM, "activeForm", RecordForm.TYPE);

    /** The player's active form record. Null without one, or while records aren't live. */
    public static DrawnForm selected(EntityPlayer player) {
        if (!ContentSystem.usesRecords())
            return null;
        RecordForm form = SelectableBook.selected(ACTIVE, ClientRecords.of(player), Content.CLIENT_RESOLVER);
        return form == null ? null : new DrawnForm(form.appearance(), form.stacking().vanilla());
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
