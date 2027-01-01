package kamkeel.npcdbc.fixtures;

import kamkeel.npcdbc.api.aura.IAura;
import kamkeel.npcdbc.api.client.overlay.IOverlay;
import kamkeel.npcdbc.constants.enums.EnumHealthCapsules;
import kamkeel.npcdbc.constants.enums.EnumKiCapsules;
import kamkeel.npcdbc.constants.enums.EnumMiscCapsules;
import kamkeel.npcdbc.constants.enums.EnumPotaraTypes;
import kamkeel.npcdbc.constants.enums.EnumRegenCapsules;
import kamkeel.npcdbc.constants.enums.EnumStaminaCapsules;
import kamkeel.npcdbc.controllers.AuraController;
import kamkeel.npcdbc.controllers.BonusController;
import kamkeel.npcdbc.controllers.DBCEffectController;
import kamkeel.npcdbc.controllers.FormController;
import kamkeel.npcdbc.controllers.OutlineController;
import kamkeel.npcdbc.controllers.SkillController;
import kamkeel.npcdbc.controllers.TransformController;
import kamkeel.npcdbc.data.FormWheelData;
import kamkeel.npcdbc.data.PlayerBonus;
import kamkeel.npcdbc.data.PlayerDBCInfo;
import kamkeel.npcdbc.data.ability.DBCAbilityStats;
import kamkeel.npcdbc.data.ability.DBCConditions;
import kamkeel.npcdbc.data.aura.Aura;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.data.form.FacePartData;
import kamkeel.npcdbc.data.form.Form;
import kamkeel.npcdbc.data.form.FormDisplay;
import kamkeel.npcdbc.data.form.FormStack;
import kamkeel.npcdbc.data.npc.DBCDisplay;
import kamkeel.npcdbc.data.outline.Outline;
import kamkeel.npcdbc.data.overlay.Overlay;
import kamkeel.npcdbc.data.skill.CustomSkill;
import kamkeel.npcdbc.items.ModItems;
import kamkeel.npcdbc.mixins.late.INPCDisplay;
import kamkeel.npcdbc.mixins.late.INPCStats;
import kamkeel.npcdbc.util.PlayerDataUtil;
import kamkeel.npcs.CustomAttributes;
import kamkeel.npcs.controllers.AbilityController;
import kamkeel.npcs.controllers.ProfileController;
import kamkeel.npcs.controllers.data.ability.Ability;
import kamkeel.npcs.controllers.data.ability.conditions.AbilityCondition;
import kamkeel.npcs.util.AttributeItemUtil;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.world.World;
import noppes.npcs.CustomItems;
import noppes.npcs.config.ConfigMain;
import noppes.npcs.controllers.LinkedNpcController;
import noppes.npcs.controllers.ServerCloneController;
import noppes.npcs.controllers.TagController;
import noppes.npcs.controllers.data.PlayerData;
import noppes.npcs.entity.EntityCustomNpc;

import java.util.ArrayList;
import java.util.List;

public class FixtureSteps {
    private static final String PERSISTED = EntityPlayer.PERSISTED_NBT_TAG;
    static final String DNS = "01" + "0" + "05" + "01" + "01234" + "2" + "0" + "00" + "02345" + "03456" + "04567" + "05678" + "01" + "02" + "03" + "06789" + "07890";

    private final EntityPlayerMP player;
    private final World world;
    private final List<String> report;
    private final List<Step> steps = new ArrayList<>();
    private EntityCustomNpc npc;

    public FixtureSteps(EntityPlayerMP player, List<String> report) {
        this.player = player;
        this.world = player.worldObj;
        this.report = report;
    }

    public List<Step> forMode(String mode) {
        if (mode.equals("combat"))
            return new CombatSteps(player, report).all();
        if (mode.equals("guis"))
            return new GuiSteps(player, report).all();
        if (mode.equals("descend"))
            return new DescendSteps(player, report).all();
        if (mode.equals("looks"))
            return new LooksSteps(player, report).all();
        if (ConvertSteps.handles(mode))
            return new ConvertSteps(player, report).forMode(mode);
        if (mode.equals("create")) {
            add("outlines", this::outlines);
            add("auras", this::auras);
            add("skills", this::skills);
            add("forms", this::forms);
            add("effects and bonuses", this::effects);
            add("abilities", this::abilities);
            add("character slot 0", () -> character(0));
            add("npc placed", this::npc);
            add("npc clone, linked, soulstone", this::npcCopies);
            add("chest", this::chest);
            add("profile create slot 1", () -> report.add("      " + ProfileController.Instance.createSlotInternal(ProfileController.Instance.getProfile(player)).getMessage()));
            add("profile change to 1", () -> changeSlot(1));
            add("character slot 1", () -> character(1));
            add("profile change to 0", () -> changeSlot(0));
            add("player saved as dat", this::saveAsDat);
            // The save thread reads the format again, so it is restored one step later
            add("dat format off", () -> ConfigMain.DatFormat = false);
        } else if (mode.equals("formnumbers")) {
            FormNumbers numbers = new FormNumbers(player, report);
            add("mastery scaling", numbers::scaling);
            add("mastery gains", numbers::gains);
            add("attributes", () -> GameClient.whileClientWaits(numbers::attributes));
            add("heat, pain and ki drain", () -> GameClient.whileClientWaits(numbers::upkeep));
            add("kaioken", () -> GameClient.whileClientWaits(numbers::kaioken));
            add("transitions", numbers::transitions);
            return steps;
        } else if (mode.equals("resave")) {
            add("resave everything", this::resave);
        } else if (mode.equals("stack")) {
            add("stack prepared", this::prepareStack);
            add("stacks into the linked form", () -> selectWhileIn("fx_full", "fx_a_target", "fx_z_target"));
            add("linked form deleted", this::deleteLinkedForm);
            add("ignores a pair without its form", () -> selectWhileIn("fx_full", "fx_a_target", "fx_a_target"));
        }
        add("live state", this::liveState);
        return steps;
    }

    private void prepareStack() {
        form("fx_full").customStackable.customStackable = true;
        for (String name : new String[]{"fx_a_target", "fx_z_target"}) {
            form(name).requiredForm.clear();
            form(name).fromParentOnly = false;
        }
        PlayerDataUtil.getDBCInfo(player).addForm(form("fx_a_target"));
    }

    private void selectWhileIn(String current, String selected, String expected) {
        PlayerDBCInfo info = PlayerDataUtil.getDBCInfo(player);
        info.currentForm = form(current).id;
        // The game reads the current form from the saved player data
        DBCData.get(player).saveNBTData(true);
        TransformController.handleFormAscend(player, form(selected).id);
        if (info.currentForm != form(expected).id)
            throw new IllegalStateException("in form " + info.currentForm + " instead of " + form(expected).id);
    }

    private void deleteLinkedForm() {
        int id = form("fx_z_target").id;
        FormController.getInstance().delete(id);
        for (String name : new String[]{"fx_full", "fx_stacker"})
            for (FormStack stack : form(name).customStackable.formStacks.values())
                if (stack.getFromID() == id || stack.getToID() == id)
                    throw new IllegalStateException(name + " still links to " + id);
    }

    private void add(String name, Runnable action) {
        steps.add(new Step(name, action));
    }

    private void compare(String record, NBTTagCompound wanted, NBTTagCompound actual) {
        List<String> lines = NbtFiller.diff(wanted, actual);
        report.add("ROUNDTRIP " + record + ": " + NbtFiller.flatten(wanted).size() + " values, " + lines.size() + " changed");
        for (String line : lines)
            report.add("      " + line);
    }

    // Records

    private void outlines() {
        OutlineController controller = OutlineController.getInstance();
        controller.createOutline("fx_default");
        Outline outline = (Outline) controller.createOutline("fx_full");
        NBTTagCompound wanted = new NbtFiller().keep("ID", "name", "menuName").fill(outline.writeToNBT());
        outline.readFromNBT(wanted);
        compare("outline", wanted, outline.writeToNBT());
        controller.moveItemToCategory(outline.id, controller.createCategory("fx_outlines").id);
        controller.saveOutline(outline);
    }

    private void auras() {
        AuraController controller = AuraController.getInstance();
        IAura plain = controller.createAura("fx_default");
        IAura secondary = controller.createAura("fx_secondary");
        Aura aura = (Aura) controller.createAura("fx_full");
        NBTTagCompound wanted = new NbtFiller().keep("ID", "name")
            .set("secondaryAuraID", secondary.getID())
            .set("rendering.type", "ssb").set("rendering.type2D", "jiren")
            .set("rendering.outlineID", OutlineController.getInstance().get("fx_full").getID())
            .set("rendering.lightningIntensity", 5)
            .fill(aura.writeToNBT());
        aura.readFromNBT(wanted);
        compare("aura", wanted, aura.writeToNBT());
        controller.moveItemToCategory(aura.id, controller.createCategory("fx_auras").id);
        controller.saveAura(aura);
        report.add("      aura ids " + plain.getID() + " " + secondary.getID() + " " + aura.id);
    }

    private void skills() {
        SkillController controller = SkillController.Instance;
        controller.createSkill("fx_default");
        CustomSkill skill = (CustomSkill) controller.createSkill("fx_full", 5, new int[]{11, 12, 13, 14, 15}, new int[]{21, 22, 23, 24, 25});
        skill.displayName = "Fixture skill";
        skill.description = "Fixture description";
        NBTTagCompound wanted = skill.writeToNBT();
        CustomSkill copy = new CustomSkill();
        copy.readFromNBT(wanted);
        compare("skill", wanted, copy.writeToNBT());
        controller.saveSkill(skill);
    }

    private void forms() {
        FormController controller = FormController.getInstance();
        int category = controller.createCategory("fx_forms").id;
        Form plain = form("fx_default");
        Form parent = form("fx_parent");
        Form child = form("fx_child");
        Form full = form("fx_full");
        // Sorted around fx_stacker on purpose: one target loads before it, one after
        Form early = form("fx_a_target");
        Form late = form("fx_z_target");
        Form stacker = form("fx_stacker");

        full.requiredForm.put(1, (byte) 4);
        full.requiredForm.put(5, (byte) 2);
        full.mastery.masteryLink.setCustomFormLink(plain.id, 1);
        full.mastery.masteryLink.setDBCFormLink(6, 0);
        for (int stat = 0; stat < 32; stat++) {
            if (full.advanced.getStat(stat) == null)
                break;
            full.advanced.setStatEnabled(stat, true);
        }
        full.customAttributes.setAttribute("dbc.Strength", 3f);
        full.customAttributes.setAttribute("dbc.Spirit.Multi", 4f);
        full.customAttributes.applyMagicAttribute(CustomAttributes.MAGIC_DAMAGE_KEY, 1, 5f);
        full.magicData.addMagic(1, 2f, 0.25f);
        full.tagUUIDs.add(TagController.getInstance().create("fx_tag", 0x123456).uuid);
        full.display.faceData.disable(FacePartData.Part.Nose, 2, true);
        full.display.faceData.disable(FacePartData.Part.Mouth, 6, true);
        full.display.disabledOverlayTypes.add(IOverlay.Type.Chest);
        full.display.disabledOverlayTypes.add(IOverlay.Type.Nose);
        full.display.overlays.disabledParts.add(FacePartData.Part.LeftEye);
        for (IOverlay.Type type : IOverlay.Type.values()) {
            Overlay overlay = full.display.overlays.add(type);
            overlay.texture = "customnpcs:textures/fx_" + type.name() + ".png";
            overlay.colorType(IOverlay.ColorType.values()[type.ordinal() % IOverlay.ColorType.values().length]);
            overlay.color = overlay.colorType == IOverlay.ColorType.Custom ? 0x203040 + type.ordinal() : 0xffffff;
        }
        stack(full, 0, early, late);
        stack(full, 3, plain, late);

        NbtFiller filler = new NbtFiller()
            .keep("ID", "name", "requiredForm", "TagUUIDs", "overlayTypes")
            .set("race", 1).set("parentID", parent.id).set("childID", child.id)
            .set("menuName", "§aFixture form")
            .set("rendering.auraID", AuraController.getInstance().get("fx_full").getID())
            .set("rendering.outlineID", OutlineController.getInstance().get("fx_full").getID())
            .set("rendering.furType", 1).set("rendering.hairType", "ssj").set("rendering.bodyType", "golden")
            .set("rendering.formSize", 1.25f).set("rendering.formWidth", 1.5f)
            .keep("stackableCustomForms.stack0", "stackableCustomForms.stack3")
            .set("stackableForms.legendaryID", early.id).set("stackableForms.divineID", late.id)
            .set("stackableForms.majinID", plain.id).set("stackableForms.fusionID", child.id);
        NBTTagCompound source = full.writeToNBT();
        for (String path : NbtFiller.flatten(source).keySet()) {
            if (path.contains("masteryLinkData") || path.startsWith("rendering.overlayData") && (path.endsWith(".type") || path.endsWith(".colorType") || path.endsWith(".texture") || path.endsWith(".color") || path.contains("cript"))
                || path.startsWith("rendering.faceData") || path.endsWith("disabledParts") || path.startsWith("formAdvanced") && path.endsWith(".enabled"))
                filler.keep(path);
        }
        NBTTagCompound wanted = filler.fill(source);
        full.readFromNBT(wanted);
        compare("form", wanted, full.writeToNBT());

        parent.childID = full.id;
        child.parentID = full.id;
        stack(stacker, 0, early, plain);
        stack(stacker, 1, late, plain);
        stacker.customStackable.customStackable = true;
        for (Form form : new Form[]{parent, child, stacker})
            form.save();
        controller.moveItemToCategory(full.id, category);
        controller.moveItemToCategory(late.id, category);
        full.save();
        late.save();
        report.add("      stacker saved: " + NbtFiller.flatten(stacker.writeToNBT().getCompoundTag("stackableCustomForms")));
    }

    private Form form(String name) {
        return (Form) FormController.getInstance().createForm(name);
    }

    private void stack(Form owner, int slot, Form from, Form to) {
        FormStack stack = new FormStack(owner);
        if (!stack.setForm(from, to))
            report.add("      stack refused: " + owner.name + " " + slot);
        owner.customStackable.setFormStack(slot, stack);
    }

    private void effects() {
        BonusController.getInstance().applyBonus(player, new PlayerBonus("fx_multi", (byte) 0, 0.1f, 0.2f, 0.3f, 0.4f, 0.5f));
        BonusController.getInstance().applyBonus(player, new PlayerBonus("fx_flat", (byte) 1, 11, 12, 13, 14, 15));
        for (int id : new int[]{1, 5, 7, 11, 13})
            DBCEffectController.Instance.applyEffect(player, id, 36000, (byte) 2);
        report.add("      bonuses " + BonusController.getInstance().getPlayerBonus(player).keySet());
    }

    private void abilities() {
        AbilityController controller = AbilityController.Instance;
        AbilityCondition[] conditions = {DBCConditions.KI_THRESHOLD, DBCConditions.STAMINA_THRESHOLD, DBCConditions.FORM, DBCConditions.RACE, DBCConditions.STAT,
            DBCConditions.LEVEL, DBCConditions.CLASS, DBCConditions.DBC_EFFECT, DBCConditions.SKILL, DBCConditions.FUSED, DBCConditions.LOCKED_ON};
        Ability ability = controller.create("ability.cnpc.beam");
        ability.setName("fx_ability");

        DBCAbilityStats stats = DBCAbilityStats.fromAbility(ability);
        stats.scalingSetCount = 3;
        NBTTagCompound source = new NBTTagCompound();
        stats.writeToNBT(source);
        NBTTagCompound wanted = new NbtFiller().set("PlayerDamageType", 4).set("ScalingAttribute", 3).set("HealingMode", 1).keep("ScalingSetCount", "ScalingSets").fill(source);
        NBTTagList sets = new NBTTagList();
        for (int i = 0; i < 3; i++)
            sets.appendTag(new NbtFiller().set("Attribute", i + 1).set("StatType", i + 2).fill(source.getTagList("ScalingSets", 10).getCompoundTagAt(i)));
        wanted.setTag("ScalingSets", sets);
        stats.readFromNBT(wanted);
        NBTTagCompound actual = new NBTTagCompound();
        stats.writeToNBT(actual);
        compare("ability stats", wanted, actual);
        stats.save();

        NBTTagCompound nbt = ability.writeNBT(true);
        NBTTagList list = new NBTTagList();
        for (AbilityCondition condition : conditions) {
            NBTTagCompound tag = condition.writeNBT();
            for (String key : new String[]{"race", "dbcClass", "statType", "compareType", "effectType"})
                if (tag.hasKey(key))
                    tag.setInteger(key, 1);
            if (tag.hasKey("formID")) {
                tag.setInteger("formID", form("fx_full").id);
                tag.setBoolean("transformed", true);
                tag.setBoolean("formUnlocked", true);
                tag.setBoolean("isDBC", false);
            }
            if (tag.hasKey("skillId")) {
                tag.setInteger("skillId", SkillController.Instance.getSkill("fx_full").getId());
                tag.setInteger("skillLevel", 3);
                tag.setBoolean("isCustom", true);
            }
            if (tag.hasKey("effectId"))
                tag.setInteger("effectId", 5);
            if (tag.hasKey("level"))
                tag.setInteger("level", 42);
            list.appendTag(tag);
        }
        nbt.setTag("conditions", list);
        ability.readNBT(nbt);
        compare("ability", nbt, ability.writeNBT(true));
        report.add("      saved " + controller.saveCustomAbility(ability));
        PlayerData.get(player).abilityData.unlockAbility(ability.getId());
    }

    // Player

    private void character(int slot) {
        NBTTagCompound nbt = player.getEntityData().getCompoundTag(PERSISTED);
        player.getEntityData().setTag(PERSISTED, nbt);
        String[] stats = {"jrmcStrI", "jrmcDexI", "jrmcCnsI", "jrmcWilI", "jrmcIntI", "jrmcCncI"};
        for (int i = 0; i < stats.length; i++)
            nbt.setInteger(stats[i], 1000 * (slot + 1) + i);
        nbt.setInteger("jrmcTpint", 5000 + slot);
        nbt.setInteger("jrmcBdy", 5000);
        nbt.setInteger("jrmcEnrgy", 5000);
        nbt.setInteger("jrmcStamina", 5000);
        nbt.setInteger("jrmcAuraColor", 0x112233 + slot);
        nbt.setByte("jrmcRace", (byte) (slot == 0 ? 1 : 0));
        nbt.setByte("jrmcPwrtyp", (byte) 1);
        nbt.setByte("jrmcClass", (byte) slot);
        nbt.setByte("jrmcRelease", (byte) 50);
        nbt.setByte("jrmcAlign", (byte) 80);
        nbt.setByte("jrmcTlmd", (byte) 0);
        nbt.setString("jrmcDNS", slot == 0 ? DNS : "00" + DNS.substring(2));
        nbt.setString("jrmcSSltX", "TR5");
        nbt.setString("jrmcSSlts", "FL5,JP3,");
        nbt.setByte("jrmcAccept", (byte) 1);

        PlayerDBCInfo info = PlayerDataUtil.getDBCInfo(player);
        FormController forms = FormController.getInstance();
        AuraController auras = AuraController.getInstance();
        String[] unlocked = slot == 0 ? new String[]{"fx_default", "fx_parent", "fx_child", "fx_full"} : new String[]{"fx_default", "fx_stacker"};
        float level = 10.5f + slot;
        for (String name : unlocked) {
            info.addForm((Form) forms.get(name));
            info.formLevels.put(forms.get(name).getID(), level++);
        }
        Form main = (Form) forms.get(unlocked[unlocked.length - 1]);
        Form plain = (Form) forms.get("fx_default");
        info.selectedForm = main.id;
        info.currentForm = plain.id;
        info.lastFormBeforeStack = plain.id;
        info.selectedDBCForm = slot == 0 ? 1 : -1;
        info.formTimers.put(main.id, 600 + slot);
        info.unlockedAuras.add(auras.get("fx_full").getID());
        info.unlockedAuras.add(auras.get("fx_default").getID());
        info.currentAura = auras.get("fx_default").getID();
        info.selectedAura = auras.get("fx_full").getID();
        FormDisplay.BodyColor color = new FormDisplay.BodyColor();
        String[] types = {"hair", "eye", "bodycm", "bodyc1", "bodyc2", "bodyc3", "fur"};
        for (int i = 0; i < types.length; i++)
            color.setColor(types[i], 0x100000 * (slot + 1) + i);
        info.configuredFormColors.put(main.id, color);
        for (int i = 0; i < 6; i++) {
            // Not addFormWheel: in 1.2.1 it always stores form 0
            FormWheelData wheel = info.formWheel[i];
            wheel.formID = i < unlocked.length ? forms.get(unlocked[i]).getID() : i == 5 ? 1 : -1;
            wheel.isDBC = i == 5;
        }

        DBCData data = DBCData.get(player);
        data.loadNBTData(false);
        data.outlineID = OutlineController.getInstance().get("fx_full").getID();
        data.baseFlightSpeed = 0.5f;
        data.dynamicFlightSpeed = 0.625f;
        data.sprintSpeed = 0.75f;
        data.flightSpeedRelease = 60 + slot;
        data.flightGravity = false;
        data.saveNBTData(true);
        SkillController.Instance.getSkill("fx_full").teachPlayerSkill(PlayerDataUtil.getIPlayer(player), 3 + slot);
        PlayerData.get(player).save();
    }

    private void changeSlot(int slot) {
        report.add("      " + ProfileController.Instance.changeSlot(player, slot).getMessage()
            + ", now " + ProfileController.Instance.getProfile(player).currentSlotId);
    }

    private void saveAsDat() {
        ConfigMain.DatFormat = true;
        PlayerData.get(player).save();
    }

    // NPCs and items

    private void npc() {
        npc = new EntityCustomNpc(world);
        int x = (int) player.posX + 3, y = (int) player.posY, z = (int) player.posZ;
        npc.setPosition(x + 0.5, y, z + 0.5);
        npc.ais.startPos = new int[]{x, y, z};
        npc.display.name = "Fixture NPC";

        DBCDisplay display = ((INPCDisplay) npc.display).getDBCDisplay();
        display.enabled = true;
        display.faceData.disable(FacePartData.Part.Eyebrows, 1, true);
        NBTTagCompound source = display.writeToNBT(new NBTTagCompound());
        NbtFiller filler = new NbtFiller().keep("DBCDisplayEnabled", "DBCDisplay.DBCFaceData", "DBCOverlayManager")
            .set("DBCDisplay.DBCRace", 1).set("DBCDisplay.DBCHairType", "ssj").set("DBCDisplay.DBCEyeType", 2).set("DBCDisplay.DBCMouthType", 2)
            .set("DBCDisplay.DBCNoseType", 2).set("DBCDisplay.DBCBodyType", 1).set("DBCDisplay.DBCTailState", 1).set("DBCDisplay.DBCFurType", 1)
            .set("DBCDisplay.DBCArcoState", 2).set("DBCDisplay.DBCFemaleBreastSize", 3).set("DBCDisplay.DBCHair", "")
            .set("DBCDisplay.DBCFormID", form("fx_default").id).set("DBCDisplay.DBCSelectedForm", form("fx_full").id).set("DBCDisplay.DBCFormLevel", 33f)
            .set("DBCDisplay.DBCAuraID", AuraController.getInstance().get("fx_full").getID())
            .set("DBCDisplay.DBCOutlineID", OutlineController.getInstance().get("fx_full").getID())
            .set("DBCDisplay.kiWeaponLeft.weaponType", 1).set("DBCDisplay.kiWeaponRight.weaponType", 2);
        NBTTagCompound wanted = filler.fill(source);
        display.readFromNBT((NBTTagCompound) wanted.copy());
        compare("npc display", wanted, display.writeToNBT(new NBTTagCompound()));

        NBTTagCompound stats = new NBTTagCompound();
        ((INPCStats) npc.stats).getDBCStats().enabled = true;
        ((INPCStats) npc.stats).getDBCStats().writeToNBT(stats);
        NBTTagCompound wantedStats = new NbtFiller().keep("DBCStatsEnabled").set("DBCStats.DBCRelease", 70).set("DBCStats.DBCFriendlyFistTime", 17).fill(stats);
        ((INPCStats) npc.stats).getDBCStats().readFromNBT((NBTTagCompound) wantedStats.copy());
        NBTTagCompound actual = new NBTTagCompound();
        ((INPCStats) npc.stats).getDBCStats().writeToNBT(actual);
        compare("npc stats", wantedStats, actual);

        npc.abilities.addAbilityReference(AbilityController.Instance.getCustomAbilityByName("fx_ability").getId());
        world.spawnEntityInWorld(npc);
    }

    private void npcCopies() {
        NBTTagCompound nbt = new NBTTagCompound();
        if (!npc.writeToNBTOptional(nbt))
            throw new IllegalStateException("NPC is not in the world");
        ServerCloneController.Instance.addClone((NBTTagCompound) nbt.copy(), "fx_clone", 1);
        ServerCloneController.Instance.createFolder("fx_folder");
        ServerCloneController.Instance.addClone((NBTTagCompound) nbt.copy(), "fx_clone_folder", "fx_folder");

        LinkedNpcController.Instance.addData("fx_linked");
        npc.linkedName = "fx_linked";
        npc.linkedData = LinkedNpcController.Instance.getData("fx_linked");
        LinkedNpcController.Instance.saveNpcData(npc);

        ServerCloneController.Instance.cleanTags(nbt);
        ItemStack stone = new ItemStack(CustomItems.soulstoneFull);
        stone.stackTagCompound = new NBTTagCompound();
        stone.stackTagCompound.setTag("Entity", nbt);
        stone.stackTagCompound.setString("Name", "entity.customnpcs.CustomNpc.name");
        stone.stackTagCompound.setString("DisplayName", "Fixture NPC");
        player.inventory.addItemStackToInventory(stone);
    }

    private void chest() {
        List<ItemStack> items = new ArrayList<>();
        capsules(items, ModItems.KiCapsules, EnumKiCapsules.values().length);
        capsules(items, ModItems.HealthCapsules, EnumHealthCapsules.values().length);
        capsules(items, ModItems.StaminaCapsules, EnumStaminaCapsules.values().length);
        capsules(items, ModItems.MiscCapsules, EnumMiscCapsules.values().length);
        capsules(items, ModItems.RegenCapsules, EnumRegenCapsules.values().length);
        items.add(new ItemStack(ModItems.FruitOfMight, 3));
        capsules(items, ModItems.Potaras, EnumPotaraTypes.values().length);

        ItemStack potara = new ItemStack(ModItems.Potaras, 1, 1);
        ModItems.Potaras.onItemRightClick(potara, world, player);

        ItemStack sword = new ItemStack(Items.diamond_sword);
        String[] keys = {"dbc.Strength", "dbc.Dexterity", "dbc.Constitution", "dbc.WillPower", "dbc.Spirit"};
        for (int i = 0; i < keys.length; i++) {
            AttributeItemUtil.applyAttribute(sword, keys[i], 10 + i);
            AttributeItemUtil.applyAttribute(sword, keys[i] + ".Multi", 20 + i);
        }
        AttributeItemUtil.applyRequirement(sword, "dbc_level", 5);
        AttributeItemUtil.applyRequirement(sword, "dbc_race", 1);
        AttributeItemUtil.applyRequirement(sword, "dbc_class", 1);
        items.add(sword);

        for (int i = 0; i < player.inventory.mainInventory.length; i++) {
            ItemStack stack = player.inventory.mainInventory[i];
            if (stack != null && stack.getItem() == ModItems.Potaras && stack.hasTagCompound()) {
                items.add(stack);
                player.inventory.mainInventory[i] = null;
            }
        }
        int x = (int) player.posX, y = (int) player.posY, z = (int) player.posZ + 3;
        for (int start = 0; start < items.size(); start += 27, x += 2) {
            world.setBlock(x, y, z, Blocks.chest);
            TileEntityChest chest = (TileEntityChest) world.getTileEntity(x, y, z);
            for (int i = 0; i < 27 && start + i < items.size(); i++)
                chest.setInventorySlotContents(i, items.get(start + i));
        }
        report.add("      stacks " + items.size() + ", sword " + sword.getTagCompound());
    }

    private void capsules(List<ItemStack> items, Item item, int count) {
        for (int meta = 0; item != null && meta < count; meta++)
            items.add(new ItemStack(item, 1, meta));
    }

    // Later runs

    private void resave() {
        for (Form form : new ArrayList<>(FormController.getInstance().customForms.values()))
            form.save();
        for (Aura aura : new ArrayList<>(AuraController.getInstance().customAuras.values()))
            AuraController.getInstance().saveAura(aura);
        for (Outline outline : new ArrayList<>(OutlineController.getInstance().customOutlines.values()))
            OutlineController.getInstance().saveOutline(outline);
        PlayerData.get(player).save();
    }

    private void liveState() {
        NBTTagCompound nbt = new NBTTagCompound();
        PlayerDataUtil.getDBCInfo(player).saveNBTData(nbt);
        live("DBCInfo", nbt);
        live("PlayerPersisted", player.getEntityData().getCompoundTag(PERSISTED));
        live("effects", PlayerData.get(player).getPlayerEffects());
        DBCData.get(player).customSkills.forEach((id, skill) -> report.add("LIVE skill " + id + " level " + skill.getLevel()));
        for (Form form : FormController.getInstance().customForms.values())
            report.add("LIVE form " + form.name + " id=" + form.id + " parent=" + form.parentID + " child=" + form.childID
                + " stacks=" + NbtFiller.flatten(form.writeToNBT().getCompoundTag("stackableCustomForms")));
        for (Aura aura : AuraController.getInstance().customAuras.values())
            report.add("LIVE aura " + aura.name + " id=" + aura.id + " secondary=" + aura.secondaryAuraID);
        for (Object entity : world.loadedEntityList) {
            if (!(entity instanceof EntityCustomNpc))
                continue;
            live("npc", ((INPCDisplay) ((EntityCustomNpc) entity).display).getDBCDisplay().writeToNBT(new NBTTagCompound()));
        }
    }

    private void live(String name, NBTTagCompound nbt) {
        NbtFiller.flatten(nbt).forEach((path, value) -> report.add("LIVE " + name + "." + path + " = " + value));
    }

    public static class Step {
        public final String name;
        public final Runnable action;

        public Step(String name, Runnable action) {
            this.name = name;
            this.action = action;
        }

        public void run(List<String> report) {
            int errors = Watchdog.stepStarted(name);
            try {
                fake(report);
                action.run();
                report.add("OK    " + name);
            } catch (Throwable t) {
                report.add("ERROR " + name + ": " + t);
                for (StackTraceElement element : t.getStackTrace())
                    if (element.getClassName().startsWith("kamkeel") || element.getClassName().startsWith("noppes"))
                        report.add("        at " + element);
            }
            Watchdog.stepDone(name, errors);
        }

        private static void fake(List<String> report) throws InterruptedException {
            if (Watchdog.FAKE.equals("block"))
                Thread.sleep(Long.MAX_VALUE);
            if (Watchdog.FAKE.equals("errors"))
                report.add("ERROR faked");
        }
    }
}
