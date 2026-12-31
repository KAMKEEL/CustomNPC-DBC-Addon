package kamkeel.npcdbc.data.aura;

import kamkeel.npcdbc.api.aura.IAura;
import kamkeel.npcdbc.client.render.ClientRecords;
import kamkeel.npcdbc.client.render.DrawnForm;
import kamkeel.npcdbc.constants.enums.EnumAuraTypes2D;
import kamkeel.npcdbc.constants.enums.EnumAuraTypes3D;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.aura.RecordAura;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.Resolver;
import kamkeel.npcdbc.core.record.SelectableBook;
import net.minecraft.entity.player.EntityPlayer;

import java.util.Map;
import java.util.WeakHashMap;

/** An aura record as an old aura, for the old drawing with CustomNPC+. Don't change or save it. */
public final class RecordBackedAura extends Aura {
    // One per side: in singleplayer both run in one game and their records are equal
    private static final Map<RecordAura, RecordBackedAura> CLIENT = new WeakHashMap<>();
    private static final Map<RecordAura, RecordBackedAura> SERVER = new WeakHashMap<>();

    private final RecordId secondary;
    private final boolean client;

    private RecordBackedAura(RecordAura record, boolean client) {
        this.secondary = record.secondaryAura();
        this.client = client;
        // Below -1, which marks DBC's own aura; the old code tells auras apart by this
        id = -2 - Math.floorMod(record.id().hashCode(), 1_000_000_000);
        name = record.name();

        RecordAura.Shape shape = record.shape();
        EnumAuraTypes3D type = EnumAuraTypes3D.getEnumFromName(shape.type());
        display.type = type == null ? EnumAuraTypes3D.Base : type;
        EnumAuraTypes2D type2D = EnumAuraTypes2D.getEnumFromName(shape.type2D());
        display.type2D = type2D == null ? EnumAuraTypes2D.Default : type2D;
        display.texture1 = shape.texture1();
        display.texture2 = shape.texture2();
        display.texture3 = shape.texture3();
        display.color1 = shape.color1();
        display.color2 = shape.color2();
        display.color3 = shape.color3();
        display.alpha = shape.alpha();
        display.speed = shape.speed();
        display.size = shape.size();
        display.copyDBCSuperformColors = shape.copyDBCSuperformColors();
        display.overrideDBCAura = shape.overrideDBCAura();
        display.kettleModeCharging = shape.kettleModeCharging();
        display.kettleModeEnabled = shape.kettleMode();

        RecordAura.Lightning lightning = record.lightning();
        display.hasLightning = lightning.enabled();
        display.lightningColor = lightning.color();
        display.lightningAlpha = lightning.alpha();
        display.lightningSpeed = lightning.speed();
        display.lightningIntensity = lightning.intensity();

        RecordAura.Kaioken kaioken = record.kaioken();
        display.hasKaiokenAura = kaioken.enabled();
        display.kaiokenOverrides = kaioken.overrides();
        display.kaiokenColor = kaioken.color();
        display.kaiokenAlpha = kaioken.alpha();
        display.kaiokenSize = kaioken.size();

        display.auraSound = record.sound().aura();
        display.kaiokenSound = record.sound().kaioken();
        display.outlineAlwaysOn = record.outlineAlwaysOn();
    }

    /** The aura record the player has on, on either side. Null without one. */
    public static RecordBackedAura selected(EntityPlayer player) {
        boolean client = player.worldObj.isRemote;
        PlayerRecords records = client ? ClientRecords.of(player) : Content.players().load(player.getUniqueID());
        return of(DrawnForm.aura(records, resolver(client)), client);
    }

    private static Resolver resolver(boolean client) {
        return client ? Content.CLIENT_RESOLVER : Content.resolver();
    }

    private static synchronized RecordBackedAura of(RecordAura record, boolean client) {
        return record == null ? null : (client ? CLIENT : SERVER).computeIfAbsent(record, made -> new RecordBackedAura(made, client));
    }

    @Override
    public boolean hasSecondaryAura() {
        return getSecondaryAur() != null;
    }

    @Override
    public Aura getSecondaryAur() {
        return secondary == null ? null : of(SelectableBook.read(RecordAura.SHELF, resolver(client), secondary), client);
    }

    /** It only mirrors a record; scripts that save it change nothing. */
    @Override
    public IAura save() {
        return this;
    }
}
