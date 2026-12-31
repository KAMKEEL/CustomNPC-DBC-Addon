package kamkeel.npcdbc.fixtures;

import JinRyuu.JRMCore.JRMCoreGuiScreen;
import kamkeel.npcdbc.ContentSystem;
import kamkeel.npcdbc.client.gui.dbc.StatSheetGui;
import kamkeel.npcdbc.client.model.part.hair.DBCHair;
import kamkeel.npcdbc.client.render.PlayerAuras;
import kamkeel.npcdbc.client.render.PlayerOutlines;
import kamkeel.npcdbc.client.render.PlayerOverlays;
import kamkeel.npcdbc.client.sound.FormSounds;
import kamkeel.npcdbc.constants.DBCRace;
import kamkeel.npcdbc.controllers.FormController;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.form.FormBook;
import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.Embed;
import kamkeel.npcdbc.core.record.EntryChange;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.Value;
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
import java.util.StringJoiner;
import java.util.function.Consumer;

/**
 * Screenshots of the player in one form after another, to compare before and after a change to drawing. While records
 * are live each form is a record with the same settings as the old one, to compare old and new.
 */
class LooksSteps {
    private final EntityPlayerMP player;
    private final List<String> report;
    private final List<FixtureSteps.Step> steps = new ArrayList<>();
    /** What a form record gets besides what an old form could have. */
    private Consumer<Fields.Builder> parts = fields -> {
    };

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
        if (ContentSystem.usesRecords())
            embedded();
        else
            statSheet();
        return steps;
    }

    /** Our stat sheet in place of DBC's, showing an old form. */
    private void statSheet() {
        add("sheet", DBCRace.HUMAN, look -> look.bodyColors.hairColor = 0xff0000);
        step("sheet open", () -> client(() -> Minecraft.getMinecraft().displayGuiScreen(new JRMCoreGuiScreen(10))));
        step("sheet done", () -> client(() -> {
            Minecraft mc = Minecraft.getMinecraft();
            report.add((mc.currentScreen instanceof StatSheetGui ? "      " : "ERROR ") + "stat sheet: " + mc.currentScreen);
            save("looks_statsheet.png");
            mc.displayGuiScreen(null);
        }));
    }

    private void add(String name, int race, Consumer<FormDisplay> look) {
        step(name + " set", () -> set(race, look));
        step(name + " front", () -> {
            checkForm(name, look != null);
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

    /** What only a record has: an aura, an outline and an overlay inside the form, and sounds when it is taken. */
    private void embedded() {
        int[] heard = new int[1];
        step("embedded set", () -> {
            heard[0] = FormSounds.played();
            parts = fields -> fields
                .embed("aura", Embed.of(part(ContentKind.AURA, Fields.builder().set("color1", Value.color(0x00ff00))
                    .set("size", Value.constant(1.5))), Fields.EMPTY))
                .embed("outline", Embed.of(part(ContentKind.OUTLINE, Fields.builder().set("innerColor", Value.color(0xff00ff))
                    .set("outerColor", Value.color(0xff00ff))), Fields.EMPTY))
                .embed("overlay", Embed.of(part(ContentKind.OVERLAY, Fields.builder().set("hideNose", Value.constant(true))
                    .change("layers", EntryChange.add("body", Fields.builder().set("part", Value.constant("Chest"))
                        .set("color", Value.color(0xffff00))
                        .set("texture", Value.constant("minecraft:textures/blocks/wool_colored_white.png")).build()))), Fields.EMPTY));
            set(DBCRace.HUMAN, look -> {
            });
            DBCData.get(player).setSE(4, true);
        });
        step("embedded front", () -> client(() -> camera(2, true)));
        step("embedded back", () -> client(() -> {
            EntityPlayer self = Minecraft.getMinecraft().thePlayer;
            check("the form's aura is on the player", PlayerAuras.selected(self) != null);
            check("the form's outline was drawn", PlayerOutlines.selected(self, true) != null && PlayerOutlines.drawn() > 0);
            check("the form's overlay is on the player", PlayerOverlays.shown(self).size() == 1);
            check("the form's sound was played", FormSounds.played() > heard[0]);
            save("looks_embedded_front.png");
            camera(1, true);
        }));
        step("embedded done", () -> client(() -> save("looks_embedded_back.png")));
    }

    private RecordId part(ContentKind kind, Fields.Builder fields) {
        RecordId id = RecordId.random();
        Content.records().put(new ContentRecord(id, kind, ResourceKey.custom("looks_" + System.nanoTime()), null, fields.build()));
        return id;
    }

    private void check(String what, boolean right) {
        report.add((right ? "      " : "ERROR ") + what);
    }

    private void step(String name, Runnable action) {
        steps.add(new FixtureSteps.Step(name, action));
    }

    private void set(int race, Consumer<FormDisplay> look) {
        // On top of what the player has: DBC reads keys a new character doesn't list
        NBTTagCompound nbt = player.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        NBTTagCompound character = Characters.character(1000);
        for (Object key : character.func_150296_c())
            nbt.setTag((String) key, character.getTag((String) key).copy());
        nbt.setByte("jrmcRace", (byte) race);
        nbt.setByte("jrmcTlmd", (byte) 0);
        // With a skin of DBC's own, or body colors don't show
        nbt.setString("jrmcDNS", FixtureSteps.DNS.substring(0, 13) + "1" + FixtureSteps.DNS.substring(14));
        player.getEntityData().setTag(EntityPlayer.PERSISTED_NBT_TAG, nbt);

        PlayerDBCInfo info = PlayerDataUtil.getDBCInfo(player);
        if (ContentSystem.usesRecords()) {
            info.currentForm = -1;
            wear(look == null ? null : record(look));
        } else if (look == null) {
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

    private void checkForm(String name, boolean expected) {
        boolean right;
        Object form;
        if (ContentSystem.usesRecords()) {
            form = Content.players().load(player.getUniqueID()).selected(FormBook.ACTIVE);
            right = (form != null) == expected;
        } else {
            int id = DBCData.get(player).addonFormID;
            right = id == PlayerDataUtil.getDBCInfo(player).currentForm && (id > -1) == expected;
            form = id;
        }
        report.add((right ? "      " : "ERROR ") + name + " is in form " + form);
    }

    private void wear(RecordId form) {
        PlayerRecords records = Content.players().load(player.getUniqueID());
        if (form != null)
            records.add(form);
        records.select(FormBook.ACTIVE, form);
        Content.players().save(player.getUniqueID(), records);
    }

    /** A form record with what {@code look} sets on a new form. */
    private RecordId record(Consumer<FormDisplay> look) {
        FormDisplay display = new FormDisplay(null);
        look.accept(display);
        Fields.Builder fields = Fields.builder();
        fields.set("hairType", Value.constant(display.hairType)).set("hairCode", Value.constant(display.hairCode))
            .set("bodyType", Value.constant(display.bodyType)).set("hasBodyFur", Value.constant(display.hasBodyFur))
            .set("furType", Value.constant(display.furType)).set("hasArcoMask", Value.constant(display.hasArcoMask))
            .set("effectMajinHair", Value.constant(display.effectMajinHair)).set("isBerserk", Value.constant(display.isBerserk))
            .set("hasEyebrows", Value.constant(display.hasEyebrows)).set("formSize", Value.constant(display.formSize))
            .set("formWidth", Value.constant(display.formWidth))
            .set("keepOriginalSize", Value.constant(display.keepOriginalSize));
        String[] colors = {"hair", "eye", "bodycm", "bodyc1", "bodyc2", "bodyc3", "fur", "kibar", "aura"};
        String[] names = {"hairColor", "eyeColor", "bodyCM", "bodyC1", "bodyC2", "bodyC3", "furColor", "kiBarColor", "auraColor"};
        for (int i = 0; i < colors.length; i++) {
            if (display.getColor(colors[i]) != -1)
                fields.set(names[i], Value.color(display.getColor(colors[i])));
        }
        if (display.faceData.enabled) {
            fields.set("faceEnabled", Value.constant(true));
            StringJoiner all = new StringJoiner(",");
            for (FacePartData.Part part : display.faceData.getDisabledParts(6))
                all.add(part.name());
            fields.set("face.all", Value.constant(all.toString()));
        }
        parts.accept(fields);
        return part(ContentKind.FORM, fields);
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
