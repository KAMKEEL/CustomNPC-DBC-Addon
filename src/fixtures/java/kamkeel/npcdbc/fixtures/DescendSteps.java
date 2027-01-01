package kamkeel.npcdbc.fixtures;

import JinRyuu.JRMCore.JRMCoreKeyHandler;
import kamkeel.npcdbc.data.PlayerDBCInfo;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.util.PlayerDataUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;

import java.util.ArrayList;
import java.util.List;

/** Holds DBC's descend key in a DBC form, with the fixtures' character. */
class DescendSteps {
    private final EntityPlayerMP player;
    private final List<String> report;
    private final List<FixtureSteps.Step> steps = new ArrayList<>();

    DescendSteps(EntityPlayerMP player, List<String> report) {
        this.player = player;
        this.report = report;
    }

    List<FixtureSteps.Step> all() {
        for (int state : new int[]{1, 4}) {
            String name = "state " + state;
            step(name + " set", () -> set(state));
            step(name + " wait", () -> {
            });
            step(name + " press", () -> {
                // Or the check below passes without having been in a form
                if (nbt().getByte("jrmcState") != state)
                    report.add("ERROR " + name + " was not set: state " + nbt().getByte("jrmcState"));
                LooksSteps.client(() -> press(true));
            });
            step(name + " held", () -> {
            });
            step(name + " release", () -> LooksSteps.client(() -> press(false)));
            step(name + " check", () -> report.add((nbt().getByte("jrmcState") == 0 ? "      " : "ERROR ") + name
                + " after holding descend: state " + nbt().getByte("jrmcState")));
        }
        return steps;
    }

    private NBTTagCompound nbt() {
        return player.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }

    private static void press(boolean down) {
        // DBC reads its keys only in game with focus: it may have a screen of its own open, and a test window has none
        Minecraft mc = Minecraft.getMinecraft();
        mc.displayGuiScreen(null);
        mc.inGameHasFocus = true;
        KeyBinding.setKeyBindState(JRMCoreKeyHandler.KiDescend.getKeyCode(), down);
    }

    private void set(int state) {
        NBTTagCompound nbt = nbt();
        NBTTagCompound character = Characters.character(1000);
        for (Object key : character.func_150296_c())
            nbt.setTag((String) key, character.getTag((String) key).copy());
        nbt.setByte("jrmcState", (byte) state);
        nbt.setByte("jrmcState2", (byte) 0);
        nbt.setString("jrmcStatusEff", "");
        player.getEntityData().setTag(EntityPlayer.PERSISTED_NBT_TAG, nbt);
        // In a custom form the key would leave that instead
        PlayerDBCInfo info = PlayerDataUtil.getDBCInfo(player);
        info.currentForm = -1;
        info.updateClient();
        // The client sends the descend packet only when it knows it is in a form
        DBCData.get(player).loadNBTData(true);
    }

    private void step(String name, Runnable action) {
        steps.add(new FixtureSteps.Step(name, action));
    }
}
