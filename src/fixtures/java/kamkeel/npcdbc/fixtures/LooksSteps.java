package kamkeel.npcdbc.fixtures;

import kamkeel.npcdbc.client.model.part.hair.DBCHair;
import kamkeel.npcdbc.constants.DBCRace;
import kamkeel.npcdbc.controllers.FormController;
import kamkeel.npcdbc.data.PlayerDBCInfo;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.data.form.FacePartData;
import kamkeel.npcdbc.data.form.Form;
import kamkeel.npcdbc.data.form.FormDisplay;
import kamkeel.npcdbc.util.PlayerDataUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ScreenShotHelper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

/** Screenshots of the player in one old form after another, to compare before and after a change to drawing. */
class LooksSteps {
    private final EntityPlayerMP player;
    private final List<String> report;
    private final List<FixtureSteps.Step> steps = new ArrayList<>();

    LooksSteps(EntityPlayerMP player, List<String> report) {
        this.player = player;
        this.report = report;
    }

    List<FixtureSteps.Step> all() {
        add("base", DBCRace.SAIYAN, null);
        add("ssj", DBCRace.SAIYAN, look -> {
            look.hairType = "ssj";
            look.bodyColors.hairColor = 0xff2020;
            look.bodyColors.eyeColor = 0x20ff20;
        });
        add("ssj2", DBCRace.SAIYAN, look -> {
            look.hairType = "ssj2";
            look.bodyColors.hairColor = 0x20ffff;
        });
        add("ssj3", DBCRace.SAIYAN, look -> {
            look.hairType = "ssj3";
            look.bodyColors.hairColor = 0xff20ff;
        });
        add("raditz", DBCRace.HUMAN, look -> look.hairType = "raditz");
        add("ssj4", DBCRace.SAIYAN, look -> {
            look.hairType = "ssj4";
            look.hasBodyFur = true;
            look.bodyColors.furColor = 0x2040ff;
        });
        add("oozaru", DBCRace.SAIYAN, look -> {
            look.hairType = "oozaru";
            look.bodyColors.furColor = 0x208020;
        });
        add("code", DBCRace.HUMAN, look -> {
            look.hairCode = DBCHair.SSJ4_HAIR;
            look.bodyColors.hairColor = 0xffffff;
        });
        add("bald", DBCRace.SAIYAN, look -> look.hairType = "bald");
        add("fur_berserk", DBCRace.SAIYAN, look -> {
            look.hasBodyFur = true;
            look.furType = 2;
            look.isBerserk = true;
            look.hasEyebrows = false;
        });
        add("faceless", DBCRace.HUMAN, look -> {
            look.faceData.enabled = true;
            look.faceData.disableNose(6, true);
            look.faceData.disableMouth(6, true);
        });
        add("arcosian", DBCRace.ARCOSIAN, look -> {
            look.bodyType = "golden";
            look.hasArcoMask = true;
            look.bodyColors.bodyCM = 0xffd700;
            look.bodyColors.bodyC1 = 0xff0000;
            look.bodyColors.bodyC2 = 0x00ff00;
            look.bodyColors.bodyC3 = 0x0000ff;
        });
        add("namekian", DBCRace.NAMEKIAN, look -> {
            look.bodyColors.bodyCM = 0xff8000;
            look.bodyColors.bodyC1 = 0x8000ff;
        });
        add("majin", DBCRace.MAJIN, look -> {
            look.effectMajinHair = true;
            look.bodyColors.hairColor = 0x00ffff;
            look.bodyColors.bodyCM = 0x80ff80;
        });
        add("large", DBCRace.HUMAN, look -> {
            look.formSize = 1.5f;
            look.formWidth = 1.5f;
            look.kiBarColor = 0x00ff00;
        });
        return steps;
    }

    private void add(String name, int race, Consumer<FormDisplay> look) {
        step(name + " set", () -> set(race, look));
        step(name + " front", () -> {
            int form = DBCData.get(player).addonFormID, wanted = PlayerDataUtil.getDBCInfo(player).currentForm;
            report.add((form == wanted && (form > -1) == (look != null) ? "      " : "ERROR ") + name + " is in form " + form);
            client(() -> camera(2, true));
        });
        step(name + " back", () -> client(() -> {
            save("looks_" + name + "_front.png");
            camera(1, true);
        }));
        step(name + " arm", () -> client(() -> {
            save("looks_" + name + "_back.png");
            camera(0, false);
        }));
        step(name + " done", () -> client(() -> save("looks_" + name + "_arm.png")));
    }

    private void step(String name, Runnable action) {
        steps.add(new FixtureSteps.Step(name, action));
    }

    private void set(int race, Consumer<FormDisplay> look) {
        // On top of what the player has: DBC reads keys a new character doesn't list
        NBTTagCompound nbt = player.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        NBTTagCompound character = CombatSteps.character(1000);
        for (Object key : character.func_150296_c())
            nbt.setTag((String) key, character.getTag((String) key).copy());
        nbt.setByte("jrmcRace", (byte) race);
        nbt.setByte("jrmcTlmd", (byte) 0);
        // With a skin of DBC's own, or body colors don't show
        nbt.setString("jrmcDNS", FixtureSteps.DNS.substring(0, 13) + "1" + FixtureSteps.DNS.substring(14));
        player.getEntityData().setTag(EntityPlayer.PERSISTED_NBT_TAG, nbt);

        PlayerDBCInfo info = PlayerDataUtil.getDBCInfo(player);
        if (look == null) {
            info.currentForm = -1;
        } else {
            Form form = (Form) FormController.getInstance().createForm("fx_looks_" + System.nanoTime());
            look.accept(form.display);
            form.save();
            info.addForm(form);
            info.currentForm = form.id;
        }
        // Something held would hide the arm
        Arrays.fill(player.inventory.mainInventory, null);
        player.inventoryContainer.detectAndSendChanges();
        info.currentAura = info.selectedAura = -1;
        DBCData data = DBCData.get(player);
        data.outlineID = -1;
        data.loadNBTData(true);
        info.updateClient();
    }

    private static void client(Runnable action) {
        Minecraft.getMinecraft().func_152344_a(action);
    }

    private static void camera(int view, boolean hideGui) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.displayGuiScreen(null);
        mc.gameSettings.thirdPersonView = view;
        mc.gameSettings.hideGUI = hideGui;
        mc.thePlayer.rotationPitch = 0;
    }

    private static void save(String name) {
        Minecraft mc = Minecraft.getMinecraft();
        ScreenShotHelper.saveScreenshot(mc.mcDataDir, name, mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
    }
}
