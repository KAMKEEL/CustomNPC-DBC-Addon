package kamkeel.npcdbc.client;

import JinRyuu.JRMCore.JRMCoreH;
import JinRyuu.JRMCore.JRMCoreKeyHandler;
import kamkeel.npcdbc.ContentSystem;
import kamkeel.npcdbc.data.dbcdata.DBCPlayerData;
import kamkeel.npcdbc.constants.DBCRace;
import kamkeel.npcdbc.core.form.FormBook;
import kamkeel.npcdbc.core.form.FormMasteryRules;
import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.form.FormRefusals;
import kamkeel.npcdbc.form.PlayerForms;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.network.DBCNetwork;
import kamkeel.npcdbc.network.packets.player.FormRequest;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import org.lwjgl.input.Keyboard;

/**
 * DBC's ascend and descend keys for record forms, as 1.2.1 uses them for its forms. The rage charge is timed here
 * only; everything else the server decides again.
 */
public final class FormKeys {
    /** DBC's status effects. */
    private static final int TURBO = 1, KAIOKEN = 5, MYSTIC = 13, ULTRA_INSTINCT = 19, GOD = 20;

    private static float rage, step;
    private static int time, releaseTime;
    private static boolean held, ascending, transformed;

    private FormKeys() {
    }

    public static void reset() {
        rage = step = 0;
        time = releaseTime = 0;
        held = ascending = transformed = false;
    }

    /** Whether the rage meter is filling. */
    public static boolean charging() {
        return ascending;
    }

    static void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.currentScreen != null || !ContentSystem.usesRecords())
            return;
        if (JRMCoreKeyHandler.KiAscend.getIsKeyPressed()) {
            boolean pressed = !held;
            held = true;
            charge(mc.thePlayer, pressed);
        } else {
            held = false;
            cool();
        }
    }

    private static void charge(EntityPlayer player, boolean pressed) {
        FormBook book = PlayerForms.book(player);
        PlayerRecords records = PlayerForms.records(player);
        RecordForm target = book.target(records);
        if (target == null)
            return;
        RecordForm current = book.active(records);
        if (current != null && current.id().equals(target.id()))
            return;
        // Until the meter has run empty after a transformation
        if (transformed) {
            if (pressed && current != null)
                say(player, "npcdbc.cooldown");
            return;
        }
        if (JRMCoreH.curRelease <= 0 || JRMCoreH.curEnergy <= 0)
            return;

        float level = FormBook.level(records, target.id());
        FormBook.Refusal refusal = book.ascend(records.copy(), target, PlayerForms.counting(player), body(), null,
            Hooks.SERVER_VALUES.get().transformBypass()).refusal();
        if (refusal != null) {
            if (pressed)
                FormRefusals.say(player, refusal, target, level);
            return;
        }

        time++;
        releaseTime++;
        ascending = true;
        if (time == 1)
            JRMCoreH.Skll((byte) 5, (byte) 0, (byte) 1);
        step = FormMasteryRules.rageStep(level, target.mastery().maxLevel(), target.mastery().instantUnlockLevel());
        rage += step;
        JRMCoreH.TransSaiCurRg = (byte) rage;
        if (JRMCoreH.curRelease < 50 && releaseTime >= 10)
            raiseRelease();
        if (rage >= 100) {
            DBCNetwork.sendToServer(FormRequest.transform());
            time = releaseTime = 0;
            transformed = true;
        }
    }

    /** DBC's own rule for how far charging raises release. */
    private static void raiseRelease() {
        float energy = Math.min(75, 100.0F / JRMCoreH.maxEnergy * JRMCoreH.curEnergy);
        float release = JRMCoreH.curRelease;
        if (release >= 50 ? release - 50 < (energy - 50) * 2 : release < (energy <= 10 ? energy * 5 : 50))
            JRMCoreH.Rls((byte) 1);
        releaseTime = 0;
    }

    private static void cool() {
        if (rage <= 0)
            return;
        rage = Math.max(0, Math.min(rage, 100) - step);
        if (step <= 0)
            rage = 0;
        if (rage <= 50 && JRMCoreH.StusEfctsMe(TURBO))
            JRMCoreH.Skll((byte) 5, (byte) 1, (byte) 1);
        if (rage == 0) {
            JRMCoreH.Skll((byte) 5, (byte) 1, (byte) 1);
            reset();
        }
        JRMCoreH.TransSaiCurRg = (byte) rage;
    }

    /** What the client knows of its player. Pain and fusion are left to the server. */
    private static FormBook.Body body() {
        float health = JRMCoreH.maxBody > 0 ? 100.0F * JRMCoreH.curBody / JRMCoreH.maxBody : 100;
        return new FormBook.Body(JRMCoreH.Race, JRMCoreH.State, health, JRMCoreH.curRelease, JRMCoreH.curEnergy, 0,
            false, on(KAIOKEN), on(ULTRA_INSTINCT) && !on(KAIOKEN), on(MYSTIC), on(GOD),
            DBCRace.isSaiyan(JRMCoreH.Race) && !DBCPlayerData.isGrown(JRMCoreH.TlMd));
    }

    private static boolean on(int status) {
        return JRMCoreH.StusEfctsMe(status);
    }

    /** Whether DBC's ascend key stays with record forms, so it must not transform into one of DBC's. */
    public static boolean keepsDbcFromAscending() {
        EntityPlayer player = Minecraft.getMinecraft().thePlayer;
        if (player == null || !ContentSystem.usesRecords())
            return false;
        FormBook book = PlayerForms.book(player);
        PlayerRecords records = PlayerForms.records(player);
        if (book.selected(records) != null)
            return true;
        RecordForm form = book.active(records);
        if (form == null)
            return false;
        RecordForm.Stacking stacking = form.stacking();
        return JRMCoreH.PlyrSettingsB(0) && !stacking.kaioken() || JRMCoreH.PlyrSettingsB(11) && !stacking.ui()
            || JRMCoreH.PlyrSettingsB(16) && !stacking.god() || JRMCoreH.PlyrSettingsB(6) && !stacking.mystic();
    }

    public static boolean rulesOutOozaru() {
        EntityPlayer player = Minecraft.getMinecraft().thePlayer;
        RecordForm form = player == null || !ContentSystem.usesRecords() ? null : PlayerForms.active(player);
        return form != null && !form.stacking().vanilla();
    }

    /** DBC's descend key: true if it was for a record form. With Ctrl every form is left. */
    public static boolean descend() {
        EntityPlayer player = Minecraft.getMinecraft().thePlayer;
        if (player == null || !ContentSystem.usesRecords())
            return false;
        FormBook book = PlayerForms.book(player);
        PlayerRecords records = PlayerForms.records(player);
        if (book.active(records) == null || book.selected(records) == null && dbcStateToLeave())
            return false;
        DBCNetwork.sendToServer(FormRequest.revert(Keyboard.isKeyDown(Keyboard.KEY_LCONTROL)));
        return true;
    }

    /** As 1.2.1: the DBC state set to be used goes first. */
    private static boolean dbcStateToLeave() {
        if (JRMCoreH.PlyrSettingsB(0))
            return on(KAIOKEN);
        if (JRMCoreH.PlyrSettingsB(11))
            return on(ULTRA_INSTINCT);
        if (JRMCoreH.PlyrSettingsB(16))
            return on(GOD);
        return JRMCoreH.PlyrSettingsB(6) && on(MYSTIC);
    }

    private static void say(EntityPlayer player, String key) {
        ChatComponentText message = new ChatComponentText("§c");
        message.appendSibling(new ChatComponentTranslation(key));
        player.addChatMessage(message);
    }
}
