package kamkeel.npcdbc.client.render;

import JinRyuu.DragonBC.common.Npcs.EntityAura2;
import JinRyuu.JRMCore.JRMCoreH;
import JinRyuu.JRMCore.JRMCoreHDBC;
import kamkeel.npcdbc.client.sound.AuraLoop;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.aura.RecordAura;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.SelectableBook;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Draws the aura records of players without CustomNPC+, in place of the aura DBC is about to spawn. With CustomNPC+
 * the old drawing does it.
 */
public final class PlayerAuras {
    /** DBC spawns its aura again and again while it is on; longer than this without one and it is off. */
    private static final long OFF_AFTER = 20;
    private static final Map<UUID, Long> SHOWN = new HashMap<>();
    private static int drawn;

    private PlayerAuras() {
    }

    /** How many auras were spawned since the game started, for tests. */
    public static int drawn() {
        return drawn;
    }

    /** The aura record the player has on. Null without one. */
    public static RecordAura selected(EntityPlayer player) {
        return DrawnForm.aura(ClientRecords.of(player), Content.CLIENT_RESOLVER);
    }

    /** Whether the player's aura record was drawn a moment ago. */
    public static boolean isOn(EntityPlayer player) {
        Long last = SHOWN.get(player.getUniqueID());
        return last != null && player.worldObj.getTotalWorldTime() - last <= OFF_AFTER;
    }

    /**
     * Called where DBC spawns its aura or, for {@code second}, the layer over it. False to let DBC's entity in.
     * {@code alignment}, {@code auraColor}, {@code state2} and {@code status} are what DBC was given for the player. The
     * entity DBC made may carry none of them: in some forms the first of its two is empty.
     */
    public static boolean replace(World world, Entity spawned, EntityPlayer player, int alignment, int auraColor, int state2,
                                  String status, boolean second) {
        RecordAura aura = selected(player);
        ClientDBCLook look = ClientDBCLook.of(player);
        if (aura == null || look == null || !(spawned instanceof EntityAura2 template))
            return false;

        boolean kaioken = state2 > 0 && JRMCoreH.StusEfcts(5, status);
        boolean base = look.state() == 0 && !kaioken && !JRMCoreH.StusEfcts(13, status)
            && !(state2 > 0 && JRMCoreH.StusEfcts(19, status)) && !JRMCoreH.StusEfcts(20, status);
        // As in 1.2.1, DBC's transformations keep their own aura unless this one overrides it
        if (!aura.shape().overrideDBCAura() && !base && !(kaioken && aura.kaioken().enabled() && look.state() == 0))
            return false;
        SHOWN.put(player.getUniqueID(), world.getTotalWorldTime());
        if (second)
            return true;

        boolean charging = JRMCoreH.StusEfcts(1, status) || JRMCoreH.StusEfcts(4, status);
        boolean kaiokenLayer = kaioken && aura.kaioken().enabled();
        DrawnForm form = DrawnForm.selected(player);
        int own = form != null && form.looks().colors().aura() != -1 ? form.looks().colors().aura()
            : auraColor > 0 ? auraColor : JRMCoreH.Algnmnt_rc(alignment);
        boolean transforming = JRMCoreH.StusEfcts(1, status);
        if (kaiokenLayer)
            addKaioken(world, player, template, aura, state2);
        if (kaiokenLayer && aura.kaioken().overrides())
            return true;
        add(world, player, template, aura, own, formColor(look, alignment, status), charging, transforming);
        RecordAura other = aura.secondaryAura() == null ? null : read(aura.secondaryAura());
        if (other != null)
            add(world, player, template, other, own, formColor(look, alignment, status), charging, transforming);
        return true;
    }

    /** The color of DBC's transformation, -1 in base. */
    private static int formColor(ClientDBCLook look, int alignment, String status) {
        if (look.state() <= 0)
            return -1;
        return JRMCoreHDBC.getPlayerColor2(2, JRMCoreH.Algnmnt_rc(alignment), 1, look.race(), look.state(),
            JRMCoreH.StusEfcts(17, status), JRMCoreH.StusEfcts(14, status), JRMCoreH.StusEfcts(19, status),
            JRMCoreH.StusEfcts(20, status));
    }

    private static RecordAura read(RecordId id) {
        return SelectableBook.read(RecordAura.SHELF, Content.CLIENT_RESOLVER, id);
    }

    private static void add(World world, EntityPlayer player, EntityAura2 template, RecordAura record, int own,
                            int formColor, boolean charging, boolean transforming) {
        RecordAura.Shape shape = record.shape();
        String type = shape.type().toLowerCase();
        EntityAura2 aura = copy(world, player, template, own, template.getState(), template.getState2());
        aura.setAlp(0.2F);

        int color = AuraPresets.color(type);
        if (color == -1)
            color = own;
        if (shape.copyDBCSuperformColors() && formColor != -1)
            color = formColor;
        if (shape.color1() != -1)
            color = shape.color1();
        AuraPresets.apply(aura, type, shape.type2D().toLowerCase());
        aura.setCol(color);
        if (shape.color2() != -1)
            aura.setColL2(shape.color2());
        if (shape.color3() != -1)
            aura.setColL3(shape.color3());
        if (shape.alpha() != -1)
            aura.setAlp(shape.alpha() / 255f);
        if (shape.speed() != -1)
            aura.setSpd(shape.speed());
        if (shape.kettleMode())
            aura.kettleMode = (byte) (!shape.kettleModeCharging() || charging ? 2 : 0);
        if (type.isEmpty())
            aura.setRendPass(-1);

        style(aura, shape.size(), record.lightning());
        AuraLoop.play(player, AuraPresets.sound(record.sound().aura(), type), transforming);
        spawn(world, aura);
    }

    private static void addKaioken(World world, EntityPlayer player, EntityAura2 template, RecordAura record, int state2) {
        RecordAura.Kaioken kaioken = record.kaioken();
        EntityAura2 aura = copy(world, player, template, 16646144, 2.0F + template.getState(), state2 * 1.5f);
        if (kaioken.overrides()) {
            aura.setAlp(0.2F);
            aura.setSpd(20);
        } else {
            aura.setAlp(0.4F);
            aura.setSpd(40);
            aura.setTex("aurak");
            aura.setInner(false);
            aura.setRendPass(0);
        }
        if (kaioken.alpha() != -1)
            aura.setAlp(kaioken.alpha() / 255f);
        if (kaioken.color() != -1)
            aura.setCol(kaioken.color());
        if (record.shape().speed() != -1)
            aura.setSpd(record.shape().speed());

        style(aura, record.shape().size() * kaioken.size(), record.lightning());
        AuraLoop.play(player, AuraPresets.kaiokenSound(record.sound().kaioken(), kaioken.overrides()), false);
        spawn(world, aura);
    }

    private static EntityAura2 copy(World world, EntityPlayer player, EntityAura2 template, int color, float state, float state2) {
        return new EntityAura2(world, player.getCommandSenderName(), color, state, state2, (int) template.getCRel(), template.getRot());
    }

    private static void style(EntityAura2 aura, float size, RecordAura.Lightning lightning) {
        if (aura instanceof StyledAura styled)
            styled.npcdbc$style(size, lightning.enabled() ? lightning : null);
    }

    private static void spawn(World world, EntityAura2 aura) {
        world.spawnEntityInWorld(aura);
        drawn++;
    }
}
