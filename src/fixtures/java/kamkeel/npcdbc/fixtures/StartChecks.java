package kamkeel.npcdbc.fixtures;

import JinRyuu.DragonBC.common.Items.ItemsDBC;
import JinRyuu.JRMCore.JRMCoreH;
import JinRyuu.JRMCore.JRMCorePacHanS;
import JinRyuu.JRMCore.p.DBC.DBCPacketHandlerServer;
import JinRyuu.JRMCore.server.JGPlayerMP;
import JinRyuu.JRMCore.server.config.dbc.JGConfigDBCFormMastery;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.ReflectionHelper;
import kamkeel.npcdbc.client.render.DrawnForm;
import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.ContentSystem;
import kamkeel.npcdbc.api.AbstractDBCAPI;
import kamkeel.npcdbc.config.ConfigDBCEffects;
import kamkeel.npcdbc.constants.DBCRace;
import kamkeel.npcdbc.controllers.CapsuleController;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.aura.RecordAura;
import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.outline.RecordOutline;
import kamkeel.npcdbc.core.overlay.RecordOverlay;
import kamkeel.npcdbc.core.record.EntryChange;
import kamkeel.npcdbc.core.record.ChildPolicy;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.SelectableBook;
import kamkeel.npcdbc.core.record.Value;
import kamkeel.npcdbc.core.skill.SkillBook;
import kamkeel.npcdbc.data.dbcdata.DBCPlayerData;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.items.ItemPotara;
import kamkeel.npcdbc.items.ModItems;
import kamkeel.npcdbc.network.packets.player.LoginInfo;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.launchwrapper.Launch;
import net.minecraft.launchwrapper.LaunchClassLoader;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.ItemInWorldManager;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/**
 * What must be the same with and without CustomNPC+: our items and the player's DBC values. Without it, also that nothing
 * looked for its classes.
 */
final class StartChecks {
    private static final String[] CUSTOM_NPCS_TAGS = {"customSkills", "addonFormID", "addonFormLevel", "addonCurrentHeat", "auraID", "outlineID"};

    private final List<String> report;
    int uses;

    StartChecks(List<String> report) {
        this.report = report;
    }

    static boolean hasCustomNpcs() {
        return Loader.isModLoaded("customnpcs");
    }

    void check(String what, boolean met) {
        report.add((met ? "OK    " : "ERROR ") + what);
    }

    void player(MinecraftServer server) {
        try {
            EntityPlayerMP player = (EntityPlayerMP) server.getConfigurationManager().playerEntityList.get(0);
            List<ItemStack> chests = chests(player);
            if (stacks(player.inventory, "").isEmpty())
                for (ItemStack stack : chests)
                    player.inventory.addItemStackToInventory(stack.copy());
            report.addAll(new TreeSet<>(lines(player)));
            check("items in a chest: " + chests.size(), !chests.isEmpty());
            check("items in the inventory: " + stacks(player.inventory, "").size(), !stacks(player.inventory, "").isEmpty());
            savesValues(player);
            divineMultiplier();
            for (Map.Entry<String, String> value : NbtFiller.flatten(player.getEntityData().getCompoundTag("PlayerPersisted")).entrySet())
                report.add("DATA  " + value.getKey() + " = " + value.getValue());
            if (!hasCustomNpcs()) {
                for (ItemStack stack : chests)
                    refuses(stack, player);
                dbcActions(player);
                skillRecords(player);
            }
            if (!hasCustomNpcs() || ContentSystem.configured()) {
                outline(player);
                overlay(player);
                aura(player);
            }
            if (!hasCustomNpcs())
                form(player);
        } catch (Exception e) {
            e.printStackTrace();
            report.add("ERROR " + e);
        }
    }

    /** Selects an outline for the client to draw, see {@link StartRunner}. */
    private void outline(EntityPlayerMP player) {
        SelectableBook<RecordOutline> book = new SelectableBook<>(RecordOutline.SHELF, Content.records(), Content.resolver(), Content.players());
        if (book.find("fixture") == null)
            Content.records().put(new ContentRecord(RecordId.random(), ContentKind.OUTLINE, ResourceKey.custom("fixture"), null,
                Fields.builder().set("innerColor", Value.color(0xff00ff)).set("outerColor", Value.color(0xff00ff)).build()));
        RecordOutline outline = book.find("fixture");
        book.give(player.getUniqueID(), outline);
        check("an outline is selected", book.select(player.getUniqueID(), outline));
    }

    /** Selects an overlay for the client to draw: green over the whole body, and no nose. */
    private void overlay(EntityPlayerMP player) {
        SelectableBook<RecordOverlay> book = new SelectableBook<>(RecordOverlay.SHELF, Content.records(), Content.resolver(), Content.players());
        if (book.find("fixture") == null) {
            Fields layer = Fields.builder().set("part", Value.constant("Chest")).set("color", Value.color(0x00ff00))
                .set("texture", Value.constant("minecraft:textures/blocks/wool_colored_white.png")).build();
            Content.records().put(new ContentRecord(RecordId.random(), ContentKind.OVERLAY, ResourceKey.custom("fixture"), null,
                Fields.builder().change("layers", EntryChange.add("body", layer)).set("hideNose", Value.constant(true)).build()));
        }
        RecordOverlay overlay = book.find("fixture");
        book.give(player.getUniqueID(), overlay);
        check("an overlay is selected", book.select(player.getUniqueID(), overlay));
    }

    /** Selects an aura and switches DBC's on, for the client to draw. */
    private void aura(EntityPlayerMP player) {
        SelectableBook<RecordAura> book = new SelectableBook<>(RecordAura.SHELF, Content.records(), Content.resolver(), Content.players());
        if (book.find("fixture") == null)
            Content.records().put(new ContentRecord(RecordId.random(), ContentKind.AURA, ResourceKey.custom("fixture"), null,
                Fields.builder().set("color1", Value.color(0x00ff00)).set("size", Value.constant(1.5))
                    .set("hasLightning", Value.constant(true)).build()));
        RecordAura aura = book.find("fixture");
        book.give(player.getUniqueID(), aura);
        check("an aura is selected", book.select(player.getUniqueID(), aura));
        Hooks.PLAYER_DATA.get().apply(player).setSE(4, true);
    }

    /** Puts the player in a form record, for the client to draw. */
    private void form(EntityPlayerMP player) throws Exception {
        SelectableBook<RecordForm> book = new SelectableBook<>(new SelectableBook.Shelf<>(ContentKind.FORM, DrawnForm.ACTIVE_SLOT, RecordForm.TYPE),
            Content.records(), Content.resolver(), Content.players());
        if (book.find("fixture") == null)
            Content.records().put(new ContentRecord(RecordId.random(), ContentKind.FORM, ResourceKey.custom("fixture"), null,
                Fields.builder().set("hairType", Value.constant("ssj3")).set("hairColor", Value.color(0xff20ff))
                    .set("formSize", Value.constant(1.4f)).set("formWidth", Value.constant(1.4f)).build()));
        RecordForm form = book.find("fixture");
        book.give(player.getUniqueID(), form);
        check("a form is active", book.select(player.getUniqueID(), form));
    }

    /** Only main multiplies, so a server without it must not tell clients to. */
    private void divineMultiplier() {
        float before = ConfigDBCEffects.getDivineMulti();
        ReflectionHelper.setPrivateValue(ConfigDBCEffects.class, null, 3f, "divineMulti");
        float sent = new LoginInfo().divineMulti;
        ReflectionHelper.setPrivateValue(ConfigDBCEffects.class, null, before, "divineMulti");
        check("divine multiplier sent for 3: " + sent, sent == (hasCustomNpcs() ? 3 : 1));
    }

    /** Without CustomNPC+ its tags must survive a save, and must not appear if the player has none. */
    private void savesValues(EntityPlayer player) {
        NBTTagCompound saved = player.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        Map<String, String> before = NbtFiller.flatten(saved);
        DBCPlayerData data = Hooks.PLAYER_DATA.get().apply(player);
        check("max body from the stats: " + data.stats.getMaxBody(), data.stats.getMaxBody() > 0);
        data.bonus.calculateTotals();
        DBCPlayerData other = Hooks.PLAYER_DATA.get().apply(player);
        check("one object per player", data == other);
        int points = data.TP;
        other.TP = points + 5;
        other.saveNBTData(false);
        data.saveNBTData(false);
        check("a second save keeps the first one's value", Hooks.PLAYER_DATA.get().apply(player).TP == points + 5);
        data.TP = points;
        data.saveNBTData(false);
        data.stats.applyNamekianRegen();
        data.saveNBTData(false);
        Map<String, String> after = NbtFiller.flatten(player.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG));
        for (String tag : CUSTOM_NPCS_TAGS)
            check("the player has " + tag, saved.hasKey(tag));
        check("loading and saving changes no value: " + before.size() + changes(before, after), before.equals(after));
        if (hasCustomNpcs())
            return;
        EntityPlayerMP copy = new EntityPlayerMP(MinecraftServer.getServer(), (WorldServer) player.worldObj, player.getGameProfile(), new ItemInWorldManager(player.worldObj));
        copy.clonePlayer(player, true);
        check("leaving the End takes the object along", Hooks.PLAYER_DATA.get().apply(copy).player == copy);
        Hooks.PLAYER_DATA.get().apply(player);
        NBTTagCompound fresh = (NBTTagCompound) saved.copy();
        for (String tag : CUSTOM_NPCS_TAGS)
            fresh.removeTag(tag);
        player.getEntityData().setTag(EntityPlayer.PERSISTED_NBT_TAG, fresh);
        Hooks.PLAYER_DATA.get().apply(player).saveNBTData(false);
        fresh = player.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        for (String tag : CUSTOM_NPCS_TAGS)
            check("not written: " + tag, !fresh.hasKey(tag));
        player.getEntityData().setTag(EntityPlayer.PERSISTED_NBT_TAG, saved);
    }

    private static String changes(Map<String, String> before, Map<String, String> after) {
        StringBuilder result = new StringBuilder();
        Set<String> names = new TreeSet<>(before.keySet());
        names.addAll(after.keySet());
        for (String name : names)
            if (!Objects.equals(before.get(name), after.get(name)))
                result.append(", ").append(name).append(": ").append(before.get(name)).append(" -> ").append(after.get(name));
        return result.toString();
    }

    private List<ItemStack> chests(EntityPlayer player) {
        List<ItemStack> result = new ArrayList<>();
        for (Object tile : player.worldObj.loadedTileEntityList)
            if (tile instanceof IInventory)
                for (int i = 0; i < ((IInventory) tile).getSizeInventory(); i++)
                    if (isOurs(((IInventory) tile).getStackInSlot(i)))
                        result.add(((IInventory) tile).getStackInSlot(i));
        return result;
    }

    private List<String> lines(EntityPlayer player) {
        List<String> result = stacks(player.inventory, "inventory");
        for (Object tile : player.worldObj.loadedTileEntityList)
            if (tile instanceof IInventory)
                result.addAll(stacks((IInventory) tile, "chest " + ((TileEntity) tile).xCoord + " " + ((TileEntity) tile).yCoord + " " + ((TileEntity) tile).zCoord));
        return result;
    }

    /** By registry name, because the numeric ID may differ from start to start. */
    private static List<String> stacks(IInventory inventory, String where) {
        List<String> result = new ArrayList<>();
        for (int i = 0; i < inventory.getSizeInventory(); i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (isOurs(stack))
                result.add("ITEM  " + where + String.format(" slot %02d ", i) + name(stack) + ":" + stack.getItemDamage() + " x" + stack.stackSize + " " + stack.getTagCompound());
        }
        return result;
    }

    private static boolean isOurs(ItemStack stack) {
        return stack != null && name(stack).startsWith("npcdbc:");
    }

    private static String name(ItemStack stack) {
        return String.valueOf(Item.itemRegistry.getNameForObject(stack.getItem()));
    }

    private void refuses(ItemStack kind, EntityPlayer player) {
        InventoryState before = new InventoryState(player);
        ItemStack held = kind.copy();
        player.inventory.mainInventory[player.inventory.currentItem] = held;
        InventoryState holding = new InventoryState(player);
        held.getItem().onItemRightClick(held, player.worldObj, player);
        uses++;
        if (player.isUsingItem())
            held.getItem().onEaten(held, player.worldObj, player);
        if (held.getItem() instanceof ItemPotara)
            held.getItem().itemInteractionForEntity(held, player, player);
        player.clearItemInUse();
        boolean unchanged = holding.equals(new InventoryState(player));
        before.restore(player);
        String name = held.getUnlocalizedName() + " " + held.getTagCompound();
        check("not consumed: " + name, unchanged);
        if (held.getItem() != ModItems.FruitOfMight && held.getItem() != ModItems.Potaras)
            check("no cooldown: " + name, cooldown(held, player.getUniqueID()) <= 0);
    }

    private static long cooldown(ItemStack capsule, UUID player) {
        Item item = capsule.getItem();
        int tier = capsule.getItemDamage();
        if (item == ModItems.KiCapsules)
            return CapsuleController.canUseKiCapsule(player, tier);
        if (item == ModItems.HealthCapsules)
            return CapsuleController.canUseHealthCapsule(player, tier);
        if (item == ModItems.StaminaCapsules)
            return CapsuleController.canUseStaminaCapsule(player, tier);
        if (item == ModItems.RegenCapsules)
            return CapsuleController.canUseRegenCapsule(player, tier);
        if (item == ModItems.MiscCapsules)
            return CapsuleController.canUseMiscCapsule(player, tier);
        throw new IllegalArgumentException("Not a capsule: " + name(capsule));
    }

    private static final class InventoryState {
        private final ItemStack[] stacks;

        InventoryState(EntityPlayer player) {
            stacks = new ItemStack[player.inventory.mainInventory.length];
            for (int i = 0; i < stacks.length; i++)
                stacks[i] = ItemStack.copyItemStack(player.inventory.mainInventory[i]);
        }

        void restore(EntityPlayer player) {
            System.arraycopy(stacks, 0, player.inventory.mainInventory, 0, stacks.length);
        }

        boolean equals(InventoryState other) {
            for (int i = 0; i < stacks.length; i++)
                if (!ItemStack.areItemStacksEqual(stacks[i], other.stacks[i]))
                    return false;
            return true;
        }
    }

    /**
     * Reads the class loader's own lists, because a failed lookup is often caught and never logged. Only covers code that ran.
     */
    void loadedClasses() {
        // Otherwise a CustomNPC+ that loads by mistake would skip every check below.
        check("CustomNPC+ is " + (hasCustomNpcs() ? "there" : "missing") + ", as the build says", hasCustomNpcs() != Boolean.getBoolean("npcdbc.withoutCNPC"));
        if (hasCustomNpcs())
            return;
        LaunchClassLoader loader = Launch.classLoader;
        Set<String> missing = new TreeSet<>();
        for (String name : ReflectionHelper.<Set<String>, LaunchClassLoader>getPrivateValue(LaunchClassLoader.class, loader, "invalidClasses"))
            addCustomNpcs(missing, name);
        for (String name : ReflectionHelper.<Set<String>, LaunchClassLoader>getPrivateValue(LaunchClassLoader.class, loader, "negativeResourceCache"))
            addCustomNpcs(missing, name);
        for (String name : missing)
            report.add("ERROR looked for " + name);
        for (String name : loadedFromMain())
            report.add("ERROR loaded from main: " + name);
        apiIsNull();
        check("a class of main is noticed", loadedFromMain().contains(AbstractDBCAPI.class.getName()));
    }

    private static Set<String> loadedFromMain() {
        Set<String> result = new TreeSet<>();
        String[] folders = System.getProperty("npcdbc.mainClasses").split(File.pathSeparator);
        Map<String, Class<?>> loaded = ReflectionHelper.getPrivateValue(LaunchClassLoader.class, Launch.classLoader, "cachedClasses");
        for (String name : new ArrayList<>(loaded.keySet()))
            for (String folder : folders)
                if (new File(folder, name.replace('.', '/') + ".class").isFile())
                    result.add(name);
        return result;
    }

    /** Last, because it loads a class of {@code main}: addons ask for the API this way. */
    private void apiIsNull() {
        try {
            check("no script API", AbstractDBCAPI.Instance() == null);
        } catch (LinkageError e) {
            report.add("ERROR asking for the script API: " + e);
        }
    }

    private static void addCustomNpcs(Set<String> names, String name) {
        String dotted = name.replace('/', '.').replaceAll("\\.class$", "");
        if (dotted.startsWith("noppes.") || dotted.startsWith("kamkeel.npcs."))
            names.add(dotted);
    }

    /** Skill records work by command without CustomNPC+. */
    private void skillRecords(EntityPlayerMP player) {
        NBTTagCompound saved = player.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        NBTTagCompound nbt = (NBTTagCompound) saved.copy();
        player.getEntityData().setTag(EntityPlayer.PERSISTED_NBT_TAG, nbt);
        nbt.setInteger("jrmcIntI", 10000);
        nbt.setInteger("jrmcTpint", 1000);
        try (MemorySkills skills = new MemorySkills()) {
            MemorySkills.command(MinecraftServer.getServer(), "give " + player.getCommandSenderName() + " fx_record");
            check("a skill record is given by command", skills.level(player) == 1);
            MemorySkills.command(player, "upgrade fx_record");
            nbt = player.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
            check("and upgraded for TP: level " + skills.level(player) + ", TP " + nbt.getInteger("jrmcTpint"), skills.level(player) == 2 && nbt.getInteger("jrmcTpint") == 900);
            skills.records.delete(SkillBook.server().find("fx_record").id(), ChildPolicy.CASCADE);
            skills.add();
            check("a new skill under a deleted one's name is not learned", skills.level(player) == 0);
        }
        player.getEntityData().setTag(EntityPlayer.PERSISTED_NBT_TAG, saved);
    }

    /** What our mixins in {@code dbc} let DBC do when no hook is set. */
    private void dbcActions(EntityPlayerMP player) {
        NBTTagCompound saved = player.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        NBTTagCompound nbt = (NBTTagCompound) saved.copy();
        player.getEntityData().setTag(EntityPlayer.PERSISTED_NBT_TAG, nbt);
        nbt.setByte("jrmcRace", (byte) DBCRace.SAIYAN);
        nbt.setInteger("jrmcIntI", 10000);
        nbt.setString("jrmcSSlts", "EN3,KK5,");
        nbt.setString("jrmcStatusEff", "");
        nbt.setByte("jrmcState2", (byte) 0);

        JGPlayerMP dbcPlayer = new JGPlayerMP(player);
        dbcPlayer.setNBT(nbt);
        dbcPlayer.setState(1);
        check("DBC changes the form", nbt.getByte("jrmcState") == 1);
        new DBCPacketHandlerServer().handleDBCdescend((byte) -1, player);
        check("DBC leaves the form", nbt.getByte("jrmcState") == 0);

        JRMCorePacHanS skills = new JRMCorePacHanS();
        for (int action : new int[]{1, 3, 2}) {
            nbt.setInteger("jrmcTpint", 1000000);
            String before = nbt.getString("jrmcSSlts");
            skills.handleStats3((byte) action, (byte) 1, (byte) 1, player);
            check("skill action " + action + ": " + before + " -> " + nbt.getString("jrmcSSlts") + ", points " + nbt.getInteger("jrmcTpint"),
                !before.equals(nbt.getString("jrmcSSlts")) && nbt.getInteger("jrmcTpint") < 1000000 == (action != 2));
        }

        nbt.setInteger("jrmcBdy", 1);
        nbt.setInteger("jrmcHar4va", 0);
        nbt.setInteger("jrmcSenzuCC", 0);
        ItemStack senzu = new ItemStack(ItemsDBC.ItemSenzu, 2);
        boolean creative = player.capabilities.isCreativeMode;
        player.capabilities.isCreativeMode = false;
        senzu.getItem().onPlayerStoppedUsing(senzu, player.worldObj, player, 0);
        player.capabilities.isCreativeMode = creative;
        check("a senzu heals: " + nbt.getInteger("jrmcBdy"), nbt.getInteger("jrmcBdy") > 1);

        nbt.setByte("jrmcState2", (byte) 1);
        double cost = JRMCoreH.KaiKCost(player);
        check("kaioken costs " + cost, cost > 0);
        nbt.setByte("jrmcState2", (byte) 7);
        check("a level DBC doesn't know costs nothing", JRMCoreH.KaiKCost(player) == 0);
        check("broken masteries are skipped", JRMCoreH.convertFormMasteryToFormat("Base,1.5;broken;SS,2", "#.#").equals("Base,1.5;SS,2"));

        String racial = JRMCoreH.getNBTFormMasteryRacialKey(DBCRace.SAIYAN), other = JRMCoreH.getNBTFormMasteryRacialKey(DBCRace.HUMAN);
        nbt.setString(racial, "Base,100;broken");
        nbt.setString(other, "Base,5");
        nbt.setString("jrmcSSlts", "EN3,");
        Object[] unlocks = JGConfigDBCFormMastery.FormMasteries[DBCRace.SAIYAN][0].data.get(JGConfigDBCFormMastery.DATA_ID_AUTO_LEARN_ON_LEVEL);
        Object unlock = unlocks[0];
        unlocks[0] = "JP,3,30";
        JRMCoreH.autoLearnFormMastery(player, DBCRace.SAIYAN);
        unlocks[0] = unlock;
        check("a mastery teaches a skill: " + nbt.getString("jrmcSSlts"), nbt.getString("jrmcSSlts").equals("EN3,JP2,"));
        JRMCoreH.resetChar(player, true, true, true, 1);
        check("a reset can keep the masteries", nbt.hasKey(other));
        JRMCoreH.resetChar(player, true, true, false, 1);
        check("a reset deletes the masteries of every race", !nbt.hasKey(other));

        LoginInfo login = new LoginInfo();
        check("DBC keeps charging ki itself", !login.kiRevamp && !login.chargeDex);
        player.getEntityData().setTag(EntityPlayer.PERSISTED_NBT_TAG, saved);
    }
}
