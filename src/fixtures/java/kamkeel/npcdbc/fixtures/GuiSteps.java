package kamkeel.npcdbc.fixtures;

import JinRyuu.JRMCore.JRMCoreGuiScreen;
import kamkeel.npcdbc.client.gui.dbc.GuiFormCustomizer;
import kamkeel.npcdbc.client.gui.global.auras.GuiNPCManageAuras;
import kamkeel.npcdbc.client.gui.global.form.GuiNPCManageForms;
import kamkeel.npcdbc.client.gui.global.outline.GuiNPCManageOutlines;
import kamkeel.npcdbc.constants.DBCRace;
import kamkeel.npcdbc.controllers.FormController;
import kamkeel.npcdbc.data.PlayerDBCInfo;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.data.form.Form;
import kamkeel.npcdbc.util.PlayerDataUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import noppes.npcs.client.gui.util.GuiCustomScroll;
import noppes.npcs.client.gui.util.ICustomScrollListener;
import noppes.npcs.entity.EntityCustomNpc;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Opens the old editors and the player's screens on {@code fx_full}, and checks that drawing leaves the GL stacks as it
 * found them. CustomNPC+ swallows what an NPC's renderer throws, so a crash there shows only in the stacks.
 */
class GuiSteps {
    private final EntityPlayerMP player;
    private final List<String> report;
    private final List<FixtureSteps.Step> steps = new ArrayList<>();

    GuiSteps(EntityPlayerMP player, List<String> report) {
        this.player = player;
        this.report = report;
    }

    List<FixtureSteps.Step> all() {
        step("form set", this::takeForm);
        screen("auras", () -> new GuiNPCManageAuras(npc()), "scrollAuras");
        screen("outlines", () -> new GuiNPCManageOutlines(npc()), "scrollOutlines");
        // fx_full's hair code is too short to draw
        screen("forms", () -> new GuiNPCManageForms(npc()), "scrollForms");
        screen("customizer", () -> new GuiFormCustomizer((Form) FormController.getInstance().get("fx_full")), null);
        screen("stat sheet", () -> new JRMCoreGuiScreen(10), null);
        return steps;
    }

    private static EntityCustomNpc npc() {
        return new EntityCustomNpc(Minecraft.getMinecraft().theWorld);
    }

    private void screen(String name, Supplier<GuiScreen> screen, String scroll) {
        step(name + " open", () -> LooksSteps.client(() -> Minecraft.getMinecraft().displayGuiScreen(screen.get())));
        step(name + " select", () -> LooksSteps.client(() -> {
            if (scroll != null)
                select(scroll);
        }));
        step(name + " drawing", () -> {
        });
        step(name + " checked", () -> LooksSteps.client(() -> {
            LooksSteps.save("guis_" + name.replace(' ', '_') + ".png");
            checkStacks(name);
            Minecraft.getMinecraft().displayGuiScreen(null);
        }));
    }

    private void select(String field) {
        GuiScreen current = Minecraft.getMinecraft().currentScreen;
        try {
            GuiCustomScroll scroll = (GuiCustomScroll) current.getClass().getField(field).get(current);
            scroll.setSelected("fx_full");
            ((ICustomScrollListener) current).customScrollClicked(0, 0, 0, scroll);
        } catch (ReflectiveOperationException e) {
            report.add("ERROR " + e);
        }
    }

    private void checkStacks(String where) {
        int modelView = GL11.glGetInteger(GL11.GL_MODELVIEW_STACK_DEPTH);
        int attrib = GL11.glGetInteger(GL11.GL_ATTRIB_STACK_DEPTH);
        report.add((modelView == 1 && attrib == 0 ? "      " : "ERROR ") + where + ": modelview stack " + modelView
            + ", attrib stack " + attrib);
    }

    private void takeForm() {
        NBTTagCompound nbt = player.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        NBTTagCompound character = Characters.character(1000);
        for (Object key : character.func_150296_c())
            nbt.setTag((String) key, character.getTag((String) key).copy());
        nbt.setByte("jrmcRace", (byte) DBCRace.SAIYAN);
        player.getEntityData().setTag(EntityPlayer.PERSISTED_NBT_TAG, nbt);

        PlayerDBCInfo info = PlayerDataUtil.getDBCInfo(player);
        Form form = (Form) FormController.getInstance().get("fx_full");
        info.addForm(form);
        info.currentForm = info.selectedForm = form.id;
        DBCData.get(player).loadNBTData(true);
        info.updateClient();
    }

    private void step(String name, Runnable action) {
        steps.add(new FixtureSteps.Step(name, action));
    }
}
