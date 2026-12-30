package kamkeel.npcdbc.fixtures;

import JinRyuu.DragonBC.common.Items.ItemsDBC;
import JinRyuu.DragonBC.common.DBCConfig;
import JinRyuu.JRMCore.Ds;
import JinRyuu.JRMCore.JRMCoreConfig;
import JinRyuu.JRMCore.JRMCoreH;
import JinRyuu.JRMCore.JRMCorePacHanS;
import JinRyuu.JRMCore.entity.EntityEnergyAtt;
import JinRyuu.JRMCore.i.ExtendedPlayer;
import JinRyuu.JRMCore.p.DBC.DBCPacketHandlerServer;
import JinRyuu.JRMCore.server.JGPlayerMP;
import JinRyuu.JRMCore.server.config.dbc.JGConfigDBCFormMastery;
import com.mojang.authlib.GameProfile;
import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.relauncher.ReflectionHelper;
import io.netty.channel.embedded.EmbeddedChannel;
import kamkeel.npcdbc.api.event.IDBCEvent;
import kamkeel.npcdbc.api.skill.ICustomSkill;
import kamkeel.npcdbc.constants.DBCRace;
import kamkeel.npcdbc.constants.DBCSettings;
import kamkeel.npcdbc.constants.Effects;
import kamkeel.npcdbc.constants.enums.EnumHealthCapsules;
import kamkeel.npcdbc.constants.enums.EnumKiCapsules;
import kamkeel.npcdbc.constants.enums.EnumMiscCapsules;
import kamkeel.npcdbc.constants.enums.EnumPotaraTypes;
import kamkeel.npcdbc.constants.enums.EnumRegenCapsules;
import kamkeel.npcdbc.constants.enums.EnumStaminaCapsules;
import kamkeel.npcdbc.controllers.AuraController;
import kamkeel.npcdbc.controllers.BonusController;
import kamkeel.npcdbc.controllers.CapsuleController;
import kamkeel.npcdbc.controllers.DBCEffectController;
import kamkeel.npcdbc.controllers.FormController;
import kamkeel.npcdbc.controllers.FusionHandler;
import kamkeel.npcdbc.controllers.OutlineController;
import kamkeel.npcdbc.constants.DBCSkills;
import kamkeel.npcdbc.controllers.SkillController;
import kamkeel.npcdbc.data.DBCDamageCalc;
import kamkeel.npcdbc.data.PlayerBonus;
import kamkeel.npcdbc.data.PlayerDBCInfo;
import kamkeel.npcdbc.data.ability.DBCAbilityStats;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.data.form.Form;
import kamkeel.npcdbc.data.form.FormDisplay;
import kamkeel.npcdbc.data.npc.DBCStats;
import kamkeel.npcdbc.items.ModItems;
import kamkeel.npcdbc.mixins.late.INPCStats;
import kamkeel.npcdbc.network.DBCPacketHandler;
import kamkeel.npcdbc.network.packets.player.PingPacket;
import kamkeel.npcdbc.scripted.DBCPlayerEvent;
import kamkeel.npcdbc.util.DBCUtils;
import kamkeel.npcdbc.util.PlayerDataUtil;
import kamkeel.npcs.CustomAttributes;
import kamkeel.npcs.controllers.AbilityController;
import kamkeel.npcs.controllers.AttributeController;
import kamkeel.npcs.controllers.data.ability.Ability;
import kamkeel.npcs.controllers.data.ability.type.AbilityGuard;
import kamkeel.npcs.util.AttributeAttackUtil;
import kamkeel.npcs.util.AttributeItemUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.common.util.FakePlayer;
import noppes.npcs.AbstractDataAbilities;
import noppes.npcs.controllers.CustomEffectController;
import noppes.npcs.controllers.data.PlayerData;
import noppes.npcs.entity.EntityCustomNpc;
import noppes.npcs.scripted.event.NpcEvent;
import noppes.npcs.scripted.event.player.PlayerEvent;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * Records what combat does to a fixed character, for comparing the report before and after a change.
 * A case resets the player, does one thing and reports the events and every value that changed. All of it happens within one tick.
 */
public class CombatSteps {
    private static final String PERSISTED = EntityPlayer.PERSISTED_NBT_TAG;
    private static final int HIT = 15000;
    private static final Pattern SECONDS = Pattern.compile("\\b1[789]\\d{8}\\b");

    static final String MARKER = "fixture";
    final EntityPlayerMP player;
    final WorldServer world;
    private final List<String> report;
    private final CombatRecorder recorder = new CombatRecorder();
    private final List<FixtureSteps.Step> steps = new ArrayList<>();
    private final Map<String, Runnable> conditions = new LinkedHashMap<>();
    private final Map<String, Runnable> hits = new LinkedHashMap<>();
    FakePlayer rival;
    EntityCustomNpc npc;
    private NBTTagCompound character, records;
    private double x, y, z;
    private ICustomSkill deleted;
    private int markers;

    CombatSteps(EntityPlayerMP player, List<String> report) {
        this.player = player;
        this.world = player.getServerForPlayer();
        this.report = report;
    }

    List<FixtureSteps.Step> all() {
        hits();
        conditions();
        add("combat prepared", this::prepare);
        for (String hit : hits.keySet())
            add("hit: " + hit, () -> conditions.forEach((name, condition) -> run(hit + ", " + name, condition, hits.get(hit))));
        add("npc settings", this::npcSettings);
        add("knockouts", this::knockouts);
        add("amounts", this::amounts);
        add("changed events", this::changedEvents);
        add("DBCUtils", this::utils);
        add("saved values", this::savedValues);
        add("deleted skill", this::deletedSkill);
        add("deleted skill, ticks later", this::deletedSkillLater);
        add("capsules", this::capsules);
        add("fruit and senzu", this::food);
        add("potara", this::potara);
        add("DBC forms, skills and revival", this::dbcActions);
        add("ticks and login", () -> new TickCases(this).run());
        add("combat ended", () -> {
            reset();
            recorder.remove();
        });
        return steps;
    }

    private void add(String name, Runnable action) {
        steps.add(new FixtureSteps.Step(name, action));
    }

    // Preparation

    private void prepare() {
        world.getGameRules().setOrCreateGameRule("doMobSpawning", "false");
        for (Object entity : new ArrayList<Object>(world.loadedEntityList))
            if (entity instanceof EntityLiving)
                ((Entity) entity).setDead();
        x = Math.floor(player.posX) + 0.5;
        y = player.posY;
        z = Math.floor(player.posZ) + 0.5;

        ReflectionHelper.<Random, AttributeAttackUtil>getPrivateValue(AttributeAttackUtil.class, null, "random").setSeed(1);
        player.theItemInWorldManager.setGameType(WorldSettings.GameType.SURVIVAL);
        player.capabilities.isCreativeMode = false;
        player.capabilities.disableDamage = false;

        clearPlayer();
        character = character(1000);
        player.getEntityData().setTag(PERSISTED, character.copy());
        PlayerDBCInfo info = PlayerDataUtil.getDBCInfo(player);
        info.currentForm = info.currentAura = -1;
        info.addForm(form());
        info.formLevels.clear();
        info.formLevels.put(form().id, 50f);
        records = new NBTTagCompound();
        info.saveNBTData(records);

        rival = new FakePlayer(world, new GameProfile(UUID.fromString("00000000-0000-0000-0000-0000000000f1"), "FixtureRival"));
        NetworkManager connection = new NetworkManager(false);
        new EmbeddedChannel(connection);
        new NetHandlerPlayServer(player.mcServer, connection, rival);
        rival.setPosition(x + 2, y, z);

        recorder.install();
        reset();
        DBCData data = DBCData.get(player);
        report.add("      max body " + data.stats.getMaxBody() + ", ki " + data.stats.getMaxKi() + ", stamina " + data.stats.getMaxStamina()
            + ", stats " + Arrays.toString(data.stats.getAllFullAttributes()) + ", form " + form().id);
    }

    private static NBTTagCompound character(int stat) {
        NBTTagCompound nbt = new NBTTagCompound();
        String[] stats = {"jrmcStrI", "jrmcDexI", "jrmcCnsI", "jrmcWilI", "jrmcIntI", "jrmcCncI"};
        for (int i = 0; i < stats.length; i++)
            nbt.setInteger(stats[i], stat + i);
        nbt.setInteger("jrmcBdy", 20000);
        nbt.setInteger("jrmcEnrgy", 5000);
        nbt.setInteger("jrmcStamina", 3000);
        nbt.setByte("jrmcRace", (byte) 1);
        nbt.setByte("jrmcPwrtyp", (byte) 1);
        nbt.setByte("jrmcClass", (byte) 0);
        nbt.setByte("jrmcRelease", (byte) 50);
        nbt.setByte("jrmcAlign", (byte) 80);
        nbt.setString("jrmcDNS", FixtureSteps.DNS);
        nbt.setString("jrmcSSltX", "SS5");
        // Without fly and jump, which take away fall damage
        nbt.setString("jrmcSSlts", "EN3,KP4,KF3,KK5,FZ5,DF3,KB2,");
        nbt.setByte("jrmcAccept", (byte) 1);
        // DBC gives points for a hit at random, and none above the maximum
        nbt.setInteger("jrmcTpint", JRMCoreH.getMaxTP());
        return nbt;
    }

    private void clearPlayer() {
        using(PlayerData.get(player).abilityData, null);
        for (EntityPlayer each : rival == null ? new EntityPlayer[]{player} : new EntityPlayer[]{player, rival}) {
            CustomEffectController.getInstance().playerEffects.remove(each.getUniqueID());
            BonusController.getInstance().playerBonus.remove(each.getUniqueID());
            // Minecraft does this on the player's next tick, which may come after the next case.
            if (each.getHeldItem() != null)
                each.getAttributeMap().removeAttributeModifiers(each.getHeldItem().getAttributeModifiers());
            Arrays.fill(each.inventory.mainInventory, null);
            Arrays.fill(each.inventory.armorInventory, null);
            each.inventory.currentItem = 0;
            AttributeController.getTracker(each).recalcAttributes(each);
        }
    }

    private void reset() {
        player.getEntityData().setTag(PERSISTED, character.copy());
        rival.getEntityData().setTag(PERSISTED, character(3000));
        PlayerDataUtil.getDBCInfo(player).loadNBTData((NBTTagCompound) records.copy());
        forget(player);
        forget(rival);
        clearPlayer();
        // Set here because the client's difficulty and the world's rules apply again between steps
        world.difficultySetting = EnumDifficulty.NORMAL;
        player.mcServer.setAllowPvp(true);

        for (int stat : new int[]{0, 1, 3})
            form().setAttributeMulti(stat, 2);
        form().mastery.dodgeChance = form().mastery.damageNegation = 0;
        for (EntityPlayer each : new EntityPlayer[]{player, rival}) {
            ExtendedPlayer extended = ExtendedPlayer.get(each);
            extended.setBlocking(0);
            extended.setAnimKiShoot(0);
            extended.setAnimKiShootOn(0);
            DBCData.get(each).loadNBTData(false);
        }

        player.setHealth(player.getMaxHealth());
        player.getFoodStats().addStats(20, 1);
        player.clearActivePotions();
        player.clearItemInUse();
        player.extinguish();
        player.hurtResistantTime = 0;
        player.fallDistance = 0;
        player.onGround = true;
        player.motionX = player.motionY = player.motionZ = 0;
        if (player.getDistanceSq(x, y, z) > 0)
            player.playerNetServerHandler.setPlayerLocation(x, y, z, 0, 0);

        DBCUtils.lastSetDamage = null;
        DBCUtils.npcLastSetDamage = DBCUtils.entityLastSetDamage = DBCUtils.abilityDamageAmount = DBCUtils.preCalculatedAttackerDamage = null;
        DBCUtils.damageEntityCalled = DBCUtils.abilityDamageHandled = DBCUtils.insideAttackEntityFrom = false;
        clearMaps(CapsuleController.Instance, "lastUsed", "lastIndividual", "lastRegen", "miscCapsule");
        clearMaps(DBCEffectController.getInstance(), "playerSenzu", "damageTrackers");
        FusionHandler.fuseRequest.clear();
        npc = npc();
    }

    private static void forget(EntityPlayer player) {
        synchronized (DBCData.dbcDataCache) {
            DBCData.dbcDataCache.remove(player.getCommandSenderName());
        }
    }

    private static void clearMaps(Object owner, String... names) {
        for (Field field : owner.getClass().getDeclaredFields()) {
            if (Arrays.stream(names).noneMatch(field.getName()::startsWith))
                continue;
            try {
                field.setAccessible(true);
                ((Map<?, ?>) field.get(owner)).clear();
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    private EntityCustomNpc npc() {
        EntityCustomNpc npc = new EntityCustomNpc(world);
        npc.setPosition(x, y, z + 2);
        npc.display.name = "Fixture NPC";
        npc.ais.startPos = new int[]{(int) x, (int) y, (int) z + 2};
        faction(npc, 2);
        npc.stats.setMaxHealth(200000);
        npc.setHealth(200000);
        npc.stats.setAttackStrength(HIT);
        dbc(npc).enabled = true;
        return npc;
    }

    private static void faction(EntityCustomNpc npc, int id) {
        npc.setFaction(id);
        // Otherwise the npc notices it on its next tick
        npc.faction = npc.getFaction();
    }

    private static DBCStats dbc(EntityCustomNpc npc) {
        return ((INPCStats) npc.stats).getDBCStats();
    }

    // Cases

    void run(String name, Runnable before, Runnable action) {
        run(name, before, action, null, null);
    }

    private void run(String name, Runnable before, Runnable action, Class<? extends Event> changed, Consumer<Event> change) {
        List<String> lines = new ArrayList<>();
        Form used;
        do {
            used = form();
            lines.clear();
            attempt(lines, before, action, changed, change);
        } while (used != form());
        report.add("CASE  " + name);
        report.addAll(lines);
    }

    private void attempt(List<String> lines, Runnable before, Runnable action, Class<? extends Event> changed, Consumer<Event> change) {
        try {
            reset();
            before.run();
            Map<String, String> old = state();
            DBCData mine = DBCData.getData(player), theirs = DBCData.getData(rival);
            recorder.start(changed, change);
            String error = null;
            try {
                action.run();
            } catch (Throwable t) {
                error = "THROWS " + t + at(t);
            }
            for (String line : recorder.stop())
                lines.add("      " + line);
            if (error != null)
                lines.add("      " + error);
            Map<String, String> now = state();
            TreeSet<String> paths = new TreeSet<>(old.keySet());
            paths.addAll(now.keySet());
            for (String path : paths)
                if (!Objects.equals(old.get(path), now.get(path)))
                    lines.add("      " + path + ": " + timeless(old.get(path)) + " -> " + timeless(now.get(path)));
            if (!oneObject(player, mine) || !oneObject(rival, theirs))
                lines.add("ERROR more than one DBCData for a player");
        } catch (Throwable t) {
            recorder.stop();
            lines.add("ERROR " + t + at(t));
        }
    }

    private static String at(Throwable t) {
        for (StackTraceElement element : t.getStackTrace())
            // A lambda's number changes with every new lambda in the file
            if (element.getClassName().startsWith("kamkeel.npcdbc"))
                return " at " + element.getClassName() + "." + element.getMethodName().replaceAll("\\$\\d+$", "");
        return "";
    }

    private Map<String, String> state() {
        NBTTagCompound all = new NBTTagCompound();
        for (EntityPlayer each : new EntityPlayer[]{player, rival}) {
            NBTTagCompound values = new NBTTagCompound();
            values.setTag("nbt", each.getEntityData().getCompoundTag(PERSISTED).copy());
            PlayerDataUtil.getDBCInfo(each).saveNBTData(values);
            values.setFloat("health", each.getHealth());
            CustomEffectController.getInstance().getPlayerEffects(each).values().forEach(effect ->
                values.setString("effect " + effect.index + ":" + effect.id, "level " + effect.level + " for " + effect.duration));
            for (int i = 0; i < 40; i++) {
                ItemStack stack = each.inventory.getStackInSlot(i);
                if (stack != null)
                    values.setString("slot " + i, stack + " " + stack.getTagCompound());
            }
            values.setTag("memory", memory(each));
            all.setTag(each == player ? "player" : "rival", values);
        }
        all.setFloat("npc.health", npc.getHealth());
        all.setString("food", player.getFoodStats().getFoodLevel() + " " + player.getFoodStats().getSaturationLevel());
        for (Field field : DBCUtils.class.getDeclaredFields()) {
            boolean simple = field.getType() == Float.class || field.getType() == boolean.class || field.getType() == DBCDamageCalc.class;
            if (!simple || !Modifier.isStatic(field.getModifiers()))
                continue;
            Object value = valueOf(field, null);
            all.setString("DBCUtils." + field.getName(), value instanceof DBCDamageCalc ? calc((DBCDamageCalc) value) : "" + value);
        }
        return NbtFiller.flatten(all);
    }

    /** Read without {@link DBCData#get}, which loads the saved values again. */
    private static NBTTagCompound memory(EntityPlayer player) {
        NBTTagCompound values = new NBTTagCompound();
        DBCData data = DBCData.getData(player);
        for (Class<?> type = data.getClass(); type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || !field.getType().isPrimitive() && field.getType() != String.class)
                    continue;
                String name = field.getName();
                values.setString(values.hasKey(name) ? name + " of " + type.getSimpleName() : name, "" + valueOf(field, data));
            }
        }
        return values;
    }

    private static Object valueOf(Field field, Object owner) {
        try {
            field.setAccessible(true);
            return field.get(owner);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Every way to a player's data must lead to the object from before the case, or a value set in one is missing in the other. */
    private boolean oneObject(EntityPlayer player, DBCData data) {
        return DBCData.getData(player) == data && DBCData.get(player) == data && owner(data.stats) == data && owner(data.bonus) == data;
    }

    private static Object owner(Object part) {
        return ReflectionHelper.getPrivateValue((Class<Object>) part.getClass(), part, "data");
    }

    private static String calc(DBCDamageCalc calc) {
        return "damage " + calc.damage + ", stamina " + calc.stamina + ", ki " + calc.ki + ", ko " + calc.ko;
    }

    private static String timeless(String value) {
        return value == null ? null : SECONDS.matcher(value).replaceAll("<time>");
    }

    void line(String line) {
        recorder.line(line);
    }

    void result(String name, Object value) {
        recorder.line(name + " = " + (value instanceof DBCDamageCalc ? calc((DBCDamageCalc) value) : value));
    }

    // Hits

    private void hits() {
        hits.put("mob", () -> {
            EntityZombie zombie = new EntityZombie(world);
            zombie.setPosition(x, y, z + 2);
            zombie.setCurrentItemOrArmor(0, new ItemStack(Items.stick));
            zombie.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(HIT);
            result("hit", zombie.attackEntityAsMob(player));
        });
        hits.put("npc", () -> result("hit", npc.attackEntityAsMob(player)));
        hits.put("npc without dbc stats", () -> {
            dbc(npc).enabled = false;
            result("hit", npc.attackEntityAsMob(player));
        });
        hits.put("player", () -> rival.attackTargetEntityWithCurrentItem(player));
        hits.put("ki of a player", () -> ki(rival));
        hits.put("ki of an npc", () -> ki(npc));
        hits.put("ability", () -> ability(npc, player, abilityStats(0)));
        hits.put("ability, default defense", () -> {
            DBCAbilityStats stats = abilityStats(0);
            stats.enabled = false;
            ability(npc, player, stats);
        });
        hits.put("fall", () -> {
            player.fallDistance = 60;
            player.handleFalling(0, true);
        });
        hits.put("on an npc", () -> player.attackTargetEntityWithCurrentItem(npc));
        hits.put("on a mob", () -> {
            EntityZombie zombie = new EntityZombie(world);
            zombie.setPosition(x, y, z + 2);
            zombie.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(200000);
            zombie.setHealth(200000);
            player.attackTargetEntityWithCurrentItem(zombie);
            result("health", zombie.getHealth());
        });
    }

    private void ki(EntityLivingBase shooter) {
        result("hit", player.attackEntityFrom(Ds.causeEntityEnergyAttDamage(kiBlast(shooter), shooter), HIT));
    }

    private static EntityEnergyAtt kiBlast(EntityLivingBase shooter) {
        byte none = 0;
        return new EntityEnergyAtt(shooter, (byte) 1, (byte) 1, HIT, none, (byte) 2, none, none, none, none, (byte) 50, HIT, 100, new byte[10], none);
    }

    private static DBCAbilityStats abilityStats(int damageType) {
        DBCAbilityStats stats = DBCAbilityStats.fromAbility(AbilityController.Instance.create("ability.cnpc.beam"));
        stats.enabled = true;
        stats.playerDamageType = damageType;
        stats.flatDamage = 9000;
        return stats;
    }

    private void ability(EntityLivingBase caster, EntityLivingBase target, DBCAbilityStats stats) {
        Ability ability = AbilityController.Instance.create("ability.cnpc.beam");
        NBTTagCompound nbt = ability.writeNBT(true);
        stats.writeToNBT(nbt);
        ability.readNBT(nbt);
        DBCAbilityStats used = DBCAbilityStats.fromAbility(ability);
        used.readFromNBT(nbt);
        used.save();
        result("handled", AbilityController.Instance.fireOnAbilityDamage(ability, caster, target, HIT, 1, 0.5f, 0, 1, 1));
    }

    private void conditions() {
        conditions.put("plain", () -> {
        });
        conditions.put("blocking", () -> ExtendedPlayer.get(player).setBlocking(1));
        conditions.put("guard", () -> using(PlayerData.get(player).abilityData, new AbilityGuard()));
        conditions.put("form", this::inForm);
        conditions.put("form that negates damage", () -> {
            form().mastery.damageNegation = 30;
            inForm();
        });
        conditions.put("form that dodges", () -> {
            form().mastery.dodgeChance = 100;
            inForm();
        });
        conditions.put("super saiyan", () -> character("jrmcState", 1));
        conditions.put("kaioken", () -> {
            status(5);
            character("jrmcState2", 2);
        });
        conditions.put("majin", () -> status(12));
        conditions.put("mystic", () -> status(13));
        conditions.put("legendary", () -> status(14));
        conditions.put("bonus percent", () -> bonus((byte) 0, 0.5f));
        conditions.put("bonus flat", () -> bonus((byte) 1, 500));
        int[] effects = {Effects.FRUIT_OF_MIGHT, Effects.BLOATED, Effects.OVERPOWER, Effects.CHOCOLATED, Effects.DARKNESS, Effects.ZENKAI, Effects.EXHAUSTED,
            Effects.HUMAN_SPIRIT, Effects.COLD_BLOODED, Effects.KI_DEFENSE};
        for (int effect : effects)
            conditions.put("effect " + effect, () -> DBCEffectController.getInstance().applyEffect(player, effect, 600, (byte) 2));
        conditions.put("ki protection off", () -> JRMCoreH.PlyrSettingsOn(player, DBCSettings.KI_PROTECTION));
        conditions.put("ki fist on", () -> JRMCoreH.PlyrSettingsOn(player, DBCSettings.KI_FIST));
        conditions.put("ki blade on", () -> JRMCoreH.PlyrSettingsSet(player, DBCSettings.KI_WEAPON_TOGGLE, 1));
        conditions.put("friendly fist on", () -> JRMCoreH.PlyrSettingsOn(player, DBCSettings.FRIENDLY_FIST));
        conditions.put("no ki", () -> character("jrmcEnrgy", 0));
        conditions.put("no stamina", () -> character("jrmcStamina", 0));
        conditions.put("full release", () -> character("jrmcRelease", 100));
        conditions.put("charging ki", () -> {
            ExtendedPlayer.get(player).setAnimKiShoot(1);
            ExtendedPlayer.get(player).setAnimKiShootOn(1);
        });
        conditions.put("knocked out", () -> character("jrmcHar4va", 5));
        conditions.put("not a dbc character", () -> {
            character("jrmcAccept", 0);
            character("jrmcPwrtyp", 0);
        });
        conditions.put("critical sword", () -> {
            holdCriticalSword();
            AttributeController.getTracker(player).recalcAttributes(player);
        });
    }

    private static void using(AbstractDataAbilities abilities, Ability ability) {
        if (ability != null)
            ability.start(null);
        ReflectionHelper.setPrivateValue(AbstractDataAbilities.class, abilities, ability, "currentAbility");
    }

    /** Not kept: in single-player the client's copy replaces it when the login data arrives, which can take seconds. */
    static Form form() {
        return (Form) FormController.getInstance().get("fx_default");
    }

    void inForm() {
        PlayerDataUtil.getDBCInfo(player).currentForm = form().id;
        DBCData.get(player).saveNBTData(false);
    }

    private void holdCriticalSword() {
        ItemStack sword = new ItemStack(Items.diamond_sword);
        AttributeItemUtil.applyAttribute(sword, CustomAttributes.CRITICAL_CHANCE_KEY, 100);
        AttributeItemUtil.applyAttribute(sword, CustomAttributes.CRITICAL_DAMAGE_KEY, 50);
        AttributeItemUtil.applyAttribute(sword, "dbc.Strength", 100);
        AttributeItemUtil.applyAttribute(sword, "dbc.Dexterity.Multi", 20);
        player.inventory.mainInventory[0] = sword;
    }

    void bonus(byte type, float amount) {
        BonusController.getInstance().applyBonus(player, new PlayerBonus("fx_combat", type, amount, amount, amount, amount, amount));
    }

    void status(int id) {
        DBCData.get(player).setSE(id, true);
        DBCData.get(player).loadNBTData(false);
    }

    void character(String key, int value) {
        NBTTagCompound nbt = player.getEntityData().getCompoundTag(PERSISTED);
        if (nbt.getTag(key) != null && nbt.func_150299_b(key) == 3 || Arrays.asList("jrmcHar4va", "jrmcBdy").contains(key))
            nbt.setInteger(key, value);
        else
            nbt.setByte(key, (byte) value);
        DBCData.get(player).loadNBTData(false);
    }

    // Single settings

    private void npcSettings() {
        Map<String, Consumer<DBCStats>> settings = new LinkedHashMap<>();
        settings.put("ignores dexterity", stats -> stats.ignoreDex = true);
        settings.put("ignores blocking", stats -> stats.ignoreBlock = true);
        settings.put("ignores endurance", stats -> stats.ignoreEndurance = true);
        settings.put("ignores ki protection", stats -> stats.ignoreKiProtection = true);
        settings.put("ignores form reduction", stats -> stats.ignoreFormReduction = true);
        settings.put("penetrates defense", stats -> {
            stats.hasDefensePenetration = true;
            stats.defensePenetration = 95;
        });
        settings.forEach((name, setting) -> {
            for (String condition : new String[]{"plain", "blocking", "form"})
                run("npc that " + name + ", " + condition, () -> {
                    conditions.get(condition).run();
                    setting.accept(dbc(npc));
                }, hits.get("npc"));
        });
        run("on an npc that dodges", () -> dbc(npc).dodgeChance = 100, hits.get("on an npc"));
        run("on an npc that guards", () -> using(npc.abilities, new AbilityGuard()), hits.get("on an npc"));
        run("on an npc without dbc stats", () -> dbc(npc).enabled = false, hits.get("on an npc"));
        run("on a friendly npc", () -> faction(npc, 0), hits.get("on an npc"));
        for (int type = 0; type <= 4; type++) {
            DBCAbilityStats stats = abilityStats(type);
            run("ability of a player, damage type " + type, () -> {
            }, () -> ability(rival, player, stats));
            run("ability on an npc, damage type " + type, () -> {
            }, () -> ability(player, npc, stats));
        }
    }

    private void knockouts() {
        Consumer<DBCStats> friendly = stats -> {
            stats.friendlyFist = true;
            stats.friendlyFistTime = 17;
        };
        for (int body : new int[]{30, 20000}) {
            run("friendly npc, body " + body, () -> {
                friendly.accept(dbc(npc));
                character("jrmcBdy", body);
            }, hits.get("npc"));
            run("friendly player, body " + body, () -> {
                JRMCoreH.PlyrSettingsOn(rival, DBCSettings.FRIENDLY_FIST);
                character("jrmcBdy", body);
            }, hits.get("player"));
            run("npc, body " + body, () -> character("jrmcBdy", body), hits.get("npc"));
        }
        run("friendly npc in a transformed player", () -> {
            friendly.accept(dbc(npc));
            character("jrmcBdy", 30);
            character("jrmcState", 1);
            status(5);
        }, hits.get("npc"));
        run("friendly npc, already knocked out", () -> {
            friendly.accept(dbc(npc));
            character("jrmcBdy", 30);
            character("jrmcHar4va", 5);
        }, hits.get("npc"));
        DBCAbilityStats stats = abilityStats(0);
        stats.friendlyFist = true;
        run("friendly ability", () -> character("jrmcBdy", 30), () -> ability(npc, player, stats));
        run("much damage gives human spirit", () -> {
        }, () -> {
            DBCEffectController.getInstance().recordDamage(player, 1000000);
            DBCEffectController.getInstance().checkHumanSpirit(player);
        });
    }

    private void amounts() {
        for (int amount : new int[]{1, 10, 1000, 20000, 100000}) {
            run("npc with strength " + amount, () -> npc.stats.setAttackStrength(amount), hits.get("npc"));
            run("arrow of " + amount, () -> {
            }, () -> result("hit", player.attackEntityFrom(DamageSource.causeMobDamage(npc).setProjectile(), amount)));
        }
        run("two hits at once", () -> {
        }, () -> {
            hits.get("npc").run();
            hits.get("npc").run();
        });
        for (int distance : new int[]{4, 10, 25})
            run("fall of " + distance, () -> {
            }, () -> {
                player.fallDistance = distance;
                player.handleFalling(0, true);
            });
        run("fire", () -> {
        }, () -> result("hit", player.attackEntityFrom(DamageSource.inFire, 50)));
        run("creative player", () -> player.capabilities.isCreativeMode = player.capabilities.disableDamage = true, hits.get("npc"));
        player.capabilities.isCreativeMode = player.capabilities.disableDamage = false;
    }

    private void changedEvents() {
        change("npc", NpcEvent.MeleeAttackEvent.class, "damage 5000", event -> ((NpcEvent.MeleeAttackEvent) event).setDamage(5000));
        change("on an npc", NpcEvent.DamagedEvent.class, "damage 777", event -> ((NpcEvent.DamagedEvent) event).setDamage(777));
        for (String hit : new String[]{"npc", "mob", "player", "ki of a player", "ability", "fall"}) {
            change(hit, PlayerEvent.AttackedEvent.class, "damage 777", event -> ((PlayerEvent.AttackedEvent) event).damage = 777);
            change(hit, PlayerEvent.DamagedEvent.class, "damage 777", event -> ((PlayerEvent.DamagedEvent) event).damage = 777);
            change(hit, DBCPlayerEvent.DamagedEvent.class, "damage 777", event -> ((DBCPlayerEvent.DamagedEvent) event).setDamage(777));
            change(hit, DBCPlayerEvent.DamagedEvent.class, "costs", event -> {
                ((DBCPlayerEvent.DamagedEvent) event).setStaminaReduced(111);
                ((DBCPlayerEvent.DamagedEvent) event).setKiReduced(222);
            });
            change(hit, DBCPlayerEvent.DamagedEvent.class, "knockout", event -> ((DBCPlayerEvent.DamagedEvent) event).setKo(true));
            change(hit, DBCPlayerEvent.DamagedEvent.class, "negative damage", event -> ((DBCPlayerEvent.DamagedEvent) event).setDamage(-100));
            for (Class<? extends Event> type : Arrays.asList(PlayerEvent.AttackedEvent.class, PlayerEvent.DamagedEvent.class, DBCPlayerEvent.DamagedEvent.class))
                change(hit, type, "canceled", event -> event.setCanceled(true));
        }
        for (String hit : new String[]{"on an npc", "on a mob"}) {
            change(hit, PlayerEvent.AttackEvent.class, "damage 777", event -> ((PlayerEvent.AttackEvent) event).damage = 777);
            change(hit, PlayerEvent.DamagedEntityEvent.class, "damage 777", event -> ((PlayerEvent.DamagedEntityEvent) event).damage = 777);
            change(hit, PlayerEvent.AttackEvent.class, "canceled", event -> event.setCanceled(true));
            change(hit, PlayerEvent.DamagedEntityEvent.class, "canceled", event -> event.setCanceled(true));
        }
        change("npc", NpcEvent.MeleeAttackEvent.class, "canceled", event -> event.setCanceled(true));
        change("on an npc", NpcEvent.DamagedEvent.class, "canceled", event -> event.setCanceled(true));
        for (String kind : new String[]{"npc", "player"}) {
            Runnable friendly = () -> {
                dbc(npc).friendlyFist = true;
                JRMCoreH.PlyrSettingsOn(rival, DBCSettings.FRIENDLY_FIST);
                character("jrmcBdy", 30);
            };
            run("friendly " + kind + ", KnockoutEvent canceled", friendly, hits.get(kind), DBCPlayerEvent.KnockoutEvent.class, event -> event.setCanceled(true));
            run("friendly " + kind + ", no knockout", friendly, hits.get(kind), DBCPlayerEvent.DamagedEvent.class, event -> ((DBCPlayerEvent.DamagedEvent) event).setKo(false));
        }
    }

    private void change(String hit, Class<? extends Event> type, String name, Consumer<Event> change) {
        run(hit + ", " + type.getEnclosingClass().getSimpleName() + "." + type.getSimpleName() + " " + name, () -> {
        }, hits.get(hit), type, change);
    }

    // DBCUtils

    private void utils() {
        DamageSource byNpc = new EntityDamageSource("mob", npc), byRival = DamageSource.causePlayerDamage(rival);
        DamageSource byPlayer = DamageSource.causePlayerDamage(player);
        for (String condition : conditions.keySet()) {
            run("DBCUtils, " + condition, conditions.get(condition), () -> {
                for (int damage : new int[]{1, 5000, HIT}) {
                    result("fromSource npc " + damage, DBCUtils.calculateDBCDamageFromSource(player, damage, byNpc));
                    result("fromSource player " + damage, DBCUtils.calculateDBCDamageFromSource(player, damage, byRival));
                    result("fromSource fall " + damage, DBCUtils.calculateDBCDamageFromSource(player, damage, DamageSource.fall));
                    result("statDamage " + damage, DBCUtils.calculateDBCStatDamage(player, damage, dbc(npc), byNpc));
                    result("guardReduction " + damage, DBCUtils.applyGuardReduction(player, npc, byNpc, damage));
                    result("negation " + damage, DBCUtils.calculateDamageNegation(player, damage));
                    result("knockout npc " + damage, DBCUtils.checkKnockout(player, byNpc, damage));
                    result("knockout player " + damage, DBCUtils.checkKnockout(player, byRival, damage));
                }
                result("attackStat", DBCUtils.calculateAttackStat(player, 7, byPlayer));
                result("attackStat arrow", DBCUtils.calculateAttackStat(player, 7, DamageSource.causeArrowDamage(new EntityArrow(world), player)));
                for (int type = 0; type <= 4; type++)
                    for (int attribute = 0; attribute < 6; attribute += 5) {
                        DBCAbilityStats stats = scaling(type);
                        stats.scalingAttribute = attribute;
                        result("abilityAttack type " + type + " attribute " + attribute, DBCUtils.calculateAbilityAttackDamage(player, stats));
                        stats.usePlayerSettings = false;
                        result("abilityAttack type " + type + " attribute " + attribute + " forced", DBCUtils.calculateAbilityAttackDamage(player, stats));
                    }
                DBCAbilityStats stats = scaling(4);
                String[] names = {"0", "1", "2", "3", "4", "5"};
                for (int set = 0; set < 3; set++)
                    result("preview " + set, DBCUtils.getCNPCSetPreviewLine(player, stats, set, names, names));
                result("scalingSets", DBCUtils.calculateScalingSets(player, stats));
                result("barrier", DBCUtils.calculateBarrierHealth(player, stats));
                result("healing", DBCUtils.calculateHealingAmount(player, stats));
                result("kiDrainMight", DBCUtils.calculateKiDrainMight(DBCData.get(player), player));
                result("hasMUI", DBCUtils.hasMUI(player));
                result("formMastery", DBCUtils.getFormMasteryValue(player, 1, "SS") + " " + DBCUtils.isFM(player, "SS", 1, 50) + " " + DBCUtils.isFMMax(player, "SS", 1));
                result("lastUIlvl", DBCUtils.lastUIlvl(false, player) + " " + DBCUtils.lastUIlvl(true, player));
            });
        }

        BiConsumer<String, Runnable> applied = (name, action) -> {
            for (String condition : new String[]{"plain", "blocking", "guard", "form that negates damage"})
                run("DBCUtils " + name + ", " + condition, conditions.get(condition), action);
        };
        applied.accept("doDBCDamage of an npc", () -> DBCUtils.doDBCDamage(player, 700, dbc(npc), byNpc));
        applied.accept("doDBCDamage of a player", () -> DBCUtils.doDBCDamage(player, 700, null, byRival));
        applied.accept("applyDBCDamageToPlayer", () -> DBCUtils.applyDBCDamageToPlayer(player, HIT, abilityStats(0), byNpc, npc));
        applied.accept("applyDBCDamageToPlayerDefault", () -> DBCUtils.applyDBCDamageToPlayerDefault(player, HIT, abilityStats(0), byNpc, npc));
        applied.accept("applyDBCDamageToPlayerDefault without attacker", () -> DBCUtils.applyDBCDamageToPlayerDefault(player, HIT, abilityStats(0), byRival, null));

        run("DBCUtils tables", () -> {
        }, () -> {
            result("maxAbsorption", DBCUtils.getMaxAbsorptionLevel());
            for (int skill = 0; skill < JRMCoreH.DBCSkillNames.length; skill++) {
                StringBuilder costs = new StringBuilder("index " + DBCUtils.getDBCSkillIndex(JRMCoreH.DBCSkillNames[skill]));
                for (int level = 0; level <= 11; level++)
                    costs.append(" | ").append(DBCUtils.calculateDBCSkillMindCost(skill, level)).append(' ').append(DBCUtils.calculateDBCSkillTPCost(skill, level))
                        .append(' ').append(DBCUtils.calculateDBCSkillMindCostRecursively(skill, level)).append(' ').append(DBCUtils.calculateDBCSkillTPCostRecursively(skill, level));
                result("skill " + skill, costs);
            }
            for (int race = 0; race < JRMCoreH.Races.length; race++) {
                StringBuilder costs = new StringBuilder();
                for (int level = 0; level <= 8; level++)
                    costs.append(" | ").append(DBCUtils.calculateDBCRacialSkillMindCost(race, level)).append(' ').append(DBCUtils.calculateDBCRacialSkillTPCost(race, level))
                        .append(' ').append(DBCUtils.calculateDBCRacialSkillMindCostRecursively(race, level)).append(' ').append(DBCUtils.calculateDBCRacialSkillTPCostRecursively(race, level));
                result("racial skill " + race, costs);
                StringBuilder names = new StringBuilder();
                for (int state = 0; state < 17; state++)
                    names.append(" | ").append(DBCUtils.getFormattedStateName(race, state));
                result("states " + race, names);
                for (int state = 0; state < 5; state++)
                    result("maxMastery " + race + " " + state, DBCUtils.getMaxFormMasteryLvl(state, race));
            }
            for (int level = 0; level < 10; level++)
                result("isUIWhite " + level, DBCUtils.isUIWhite(true, level) + " " + DBCUtils.isUIWhite(false, level));
        });
    }

    private static DBCAbilityStats scaling(int type) {
        DBCAbilityStats stats = abilityStats(type);
        stats.barrierScalingEnabled = stats.healScalingEnabled = true;
        stats.scalingSetCount = 3;
        for (int i = 0; i < 3; i++) {
            stats.getSet(i).attribute = i * 2;
            stats.getSet(i).statType = i * 2;
            stats.getSet(i).multiplier = 0.5f + i;
        }
        stats.getSet(0).kiFist = stats.getSet(1).kiWeapon = stats.getSet(2).kiInfuse = true;
        return stats;
    }

    // DBCData

    private void savedValues() {
        report.add("CASE  new player");
        reset();
        PlayerDBCInfo info = PlayerDataUtil.getDBCInfo(player);
        player.getEntityData().setTag(PERSISTED, new NBTTagCompound());
        forget(player);
        raw("before load");
        DBCData.get(player);
        raw("after load");
        DBCData.get(player).saveNBTData(false);
        raw("after save");

        report.add("CASE  every value set");
        reset();
        DBCData data = DBCData.get(player);
        info.currentForm = form().id;
        info.currentAura = AuraController.getInstance().get("fx_full").getID();
        data.outlineID = OutlineController.getInstance().get("fx_full").getID();
        SkillController.Instance.getSkill("fx_full").teachPlayerSkill(PlayerDataUtil.getIPlayer(player), 3);
        data.saveNBTData(false);
        raw("after save");
        NBTTagCompound wanted = new NbtFiller().keep("jrmcRace", "jrmcPwrtyp", "addonFormID", "auraID", "outlineID", "addonFormLevel", "customSkills")
            .fill(player.getEntityData().getCompoundTag(PERSISTED));
        player.getEntityData().setTag(PERSISTED, wanted.copy());
        data.loadNBTData(false);
        diff("changed by load", wanted);
        data.saveNBTData(false);
        diff("changed by save", wanted);
        data.saveNBTData(true);
        data.loadNBTData(true);
        diff("changed with sync", wanted);
        sentValues(data);

        report.add("CASE  missing records");
        reset();
        data = DBCData.get(player);
        data.saveNBTData(false);
        NBTTagCompound broken = player.getEntityData().getCompoundTag(PERSISTED);
        for (String key : new String[]{"addonFormID", "auraID", "outlineID"})
            broken.setInteger(key, 99999);
        wanted = (NBTTagCompound) broken.copy();
        data.loadNBTData(false);
        diff("changed by load", wanted);
        info.currentForm = info.currentAura = 99999;
        data.saveNBTData(false);
        diff("changed by save", wanted);
        report.add("      form " + data.getForm() + ", aura " + data.getAura() + ", outline " + data.getOutline());

    }

    private void deletedSkill() {
        deleted = SkillController.Instance.createSkill("fx_deleted", 5);
        waitForClient();
        run("learned skill was deleted", this::learnAndDelete, () -> {
            result("level while deleted", DBCData.get(player).getCustomSkillLevel(deleted.getId()));
            DBCData.get(player).saveNBTData(false);
            SkillController.Instance.saveSkill(deleted);
            waitForClient();
            result("level when it is back", DBCData.get(player).getCustomSkillLevel(deleted.getId()));
        });
        reset();
        learnAndDelete();
    }

    private void learnAndDelete() {
        deleted.teachPlayerSkill(PlayerDataUtil.getIPlayer(player), 3);
        SkillController.Instance.delete(deleted);
        waitForClient();
    }

    private void deletedSkillLater() {
        report.add("CASE  skill deleted while the player is online, ticks later");
        report.add("      level " + DBCData.get(player).getCustomSkillLevel(deleted.getId()) + ", saved "
            + NbtFiller.flatten(DBCData.get(player).getRawCompound().getTag("customSkills")));
        reset();
    }

    /** In single-player the client shares the controllers, so a packet it handles late could undo a change. */
    void waitForClient() {
        String marker = MARKER + ++markers;
        NBTTagCompound values = new NBTTagCompound();
        values.setBoolean(MARKER, true);
        values.setBoolean(marker, true);
        DBCPacketHandler.Instance.sendToPlayer(new PingPacket(DBCData.getData(player), values), player);
        for (int i = 0; recorder.pingsWith(marker).isEmpty(); i++) {
            if (i == 1000)
                throw new IllegalStateException("The client didn't answer in 10 seconds");
            try {
                Thread.sleep(10);
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    /** With everything the client gets besides the saved values. */
    private void sentValues(DBCData data) {
        bonus((byte) 1, 500);
        DBCEffectController.getInstance().applyEffect(player, Effects.POTARA, 600, (byte) 2);
        FormDisplay.BodyColor colors = new FormDisplay.BodyColor();
        colors.readFromNBT(new NbtFiller().fill(colors.writeToNBT(new NBTTagCompound())));
        data.getDBCInfo().setFormColorConfig(form(), colors);
        boolean customizable = form().display.isCustomizable();
        form().display.isCustomizable = true;
        data.syncTracking();
        form().display.isCustomizable = customizable;

        waitForClient();
        List<NBTTagCompound[]> pings = recorder.pingsWith("CustomFormColors");
        if (pings.size() != 1)
            throw new IllegalStateException(pings.size() + " packets arrived instead of 1");
        report.add("CASE  every value sent");
        NbtFiller.flatten(pings.get(0)[0]).forEach((path, value) -> report.add("      saved " + path + " = " + value));
        NbtFiller.flatten(pings.get(0)[1]).forEach((path, value) -> report.add("      client " + path + " = " + value));
    }

    private void raw(String when) {
        NbtFiller.flatten(player.getEntityData().getCompoundTag(PERSISTED)).forEach((path, value) -> report.add("      " + when + " " + path + " = " + value));
    }

    private void diff(String when, NBTTagCompound wanted) {
        List<String> lines = NbtFiller.diff(wanted, player.getEntityData().getCompoundTag(PERSISTED));
        report.add("      " + when + ": " + lines.size() + " of " + NbtFiller.flatten(wanted).size());
        for (String line : lines)
            report.add("        " + line);
    }

    // Items

    private void capsules() {
        Map<Item, Integer> kinds = new LinkedHashMap<>();
        kinds.put(ModItems.KiCapsules, EnumKiCapsules.values().length);
        kinds.put(ModItems.HealthCapsules, EnumHealthCapsules.values().length);
        kinds.put(ModItems.StaminaCapsules, EnumStaminaCapsules.values().length);
        kinds.put(ModItems.RegenCapsules, EnumRegenCapsules.values().length);
        kinds.put(ModItems.MiscCapsules, EnumMiscCapsules.values().length);
        kinds.forEach((item, count) -> {
            for (int meta = 0; meta < count; meta++) {
                ItemStack stack = new ItemStack(item, 3, meta);
                String name = item.getUnlocalizedName(stack);
                Runnable use = () -> stack.getItem().onItemRightClick(player.getHeldItem(), world, player);
                run(name, () -> weak(stack), use);
                run(name + " twice", () -> {
                    weak(stack);
                    use.run();
                }, use);
                if (meta == 0)
                    run(name + " canceled", () -> weak(stack), use, DBCPlayerEvent.CapsuleUsedEvent.class, event -> event.setCanceled(true));
            }
        });
    }

    private void weak(ItemStack held) {
        for (String key : new String[]{"jrmcBdy", "jrmcEnrgy", "jrmcStamina"})
            player.getEntityData().getCompoundTag(PERSISTED).setInteger(key, 500);
        character("jrmcEf8slc", 50);
        player.inventory.mainInventory[0] = held.copy();
    }

    private void food() {
        ItemStack fruit = new ItemStack(ModItems.FruitOfMight, 3), senzu = new ItemStack(ItemsDBC.ItemSenzu, 5);
        Runnable eat = () -> fruit.getItem().onEaten(player.getHeldItem(), world, player);
        Runnable use = () -> senzu.getItem().onPlayerStoppedUsing(player.getHeldItem(), world, player, 0);
        run("fruit of might", () -> weak(fruit), eat);
        run("fruit of might twice", () -> {
            weak(fruit);
            eat.run();
        }, eat);
        run("fruit of might ends", () -> {
            weak(fruit);
            eat.run();
        }, () -> DBCEffectController.getInstance().removeEffect(player, Effects.FRUIT_OF_MIGHT));
        run("senzu", () -> weak(senzu), use);
        run("senzu while knocked out", () -> {
            weak(senzu);
            character("jrmcHar4va", 5);
        }, use);
        run("senzu while bloated", () -> {
            weak(senzu);
            DBCEffectController.getInstance().applyEffect(player, Effects.BLOATED, 600, (byte) 1);
        }, use);
        run("senzu canceled", () -> weak(senzu), use, DBCPlayerEvent.SenzuUsedEvent.class, event -> event.setCanceled(true));
        run("many senzus", () -> weak(new ItemStack(ItemsDBC.ItemSenzu, 5)), () -> {
            for (int i = 0; i < 12; i++) {
                player.getEntityData().getCompoundTag(PERSISTED).setInteger("jrmcSenzuCC", 0);
                player.inventory.mainInventory[0] = senzu.copy();
                use.run();
                result("bloated after " + (i + 1), DBCEffectController.getInstance().hasEffect(player, Effects.BLOATED));
            }
        });
    }

    /** Skill records, taught and raised by command. */
    private void recordSkills(Runnable rich) {
        String give = "give " + player.getCommandSenderName() + " fx_record";
        String take = "take " + player.getCommandSenderName() + " fx_record";
        Map<String, Consumer<Event>> scripts = new LinkedHashMap<>();
        scripts.put("", event -> {
        });
        scripts.put(", canceled", event -> event.setCanceled(true));
        scripts.put(", cost 5", event -> {
            if (event instanceof IDBCEvent.SkillEvent.Upgrade)
                ((IDBCEvent.SkillEvent.Upgrade) event).setCost(5);
        });
        scripts.put(", a script reads the player", event -> DBCData.get(player));
        try (MemorySkills skills = new MemorySkills()) {
            Runnable unknown = () -> {
                rich.run();
                MemorySkills.command(player.mcServer, take);
            };
            Runnable known = () -> {
                unknown.run();
                MemorySkills.command(player.mcServer, give);
            };
            scripts.forEach((script, change) -> {
                Consumer<Event> keyed = event -> {
                    result("key", ((IDBCEvent.SkillEvent) event).getSkillKey());
                    change.accept(event);
                };
                run("skill record, learned by command" + script, unknown, () -> {
                    MemorySkills.command(player.mcServer, give);
                    result("level", skills.level(player));
                }, DBCPlayerEvent.SkillEvent.class, keyed);
                for (String action : new String[]{"upgrade", "unlearn"})
                    run("skill record, " + action + " by command" + script, known, () -> {
                        MemorySkills.command(player, action + " fx_record");
                        result("level", skills.level(player));
                    }, DBCPlayerEvent.SkillEvent.class, keyed);
            });
            run("skill record, given by a player who is no operator", unknown, () -> {
                MemorySkills.command(rival, give);
                result("level", skills.level(player));
            });
        }
    }

    /** What DBC does with its own packets, called directly. */
    private void dbcActions() {
        Map<String, Runnable> forms = new LinkedHashMap<>();
        forms.put("state 1", () -> dbcPlayer().setState(1));
        forms.put("state2 1", () -> dbcPlayer().setState2(1));
        forms.put("descend", () -> new DBCPacketHandlerServer().handleDBCdescend((byte) -1, player));
        Runnable transformed = () -> {
            holdCriticalSword();
            character("jrmcState", 2);
        };
        // The sword counts only once the attributes are calculated again
        forms.forEach((name, form) -> {
            Runnable action = () -> {
                form.run();
                result("critical chance", AttributeController.getTracker(player).getAttributeValue(CustomAttributes.CRITICAL_CHANCE));
            };
            run(name, transformed, action);
            run(name + " canceled", transformed, action, DBCPlayerEvent.FormChangeEvent.class, event -> event.setCanceled(true));
        });

        // 1 learns a skill by ID, 2 unlearns and 3 upgrades one by its place in the player's list. 100 is the racial skill.
        for (byte[] skill : new byte[][]{{1, 1}, {2, 4}, {3, 2}, {3, 100}}) {
            Runnable click = () -> new JRMCorePacHanS().handleStats3(skill[0], skill[1], (byte) 1, player);
            String name = "skill action " + skill[0] + " on " + skill[1];
            Runnable before = () -> {
                character("jrmcTpint", 1000000);
                character("jrmcIntI", 10000);
            };
            run(name, before, click);
            run(name + " canceled", before, click, DBCPlayerEvent.SkillEvent.class, event -> event.setCanceled(true));
            for (int cost : new int[]{5, 2000000}) {
                run(name + ", cost " + cost, before, click, DBCPlayerEvent.SkillEvent.class, event -> {
                    if (event instanceof IDBCEvent.SkillEvent.Learn)
                        ((IDBCEvent.SkillEvent.Learn) event).setCost(cost);
                    if (event instanceof IDBCEvent.SkillEvent.Upgrade)
                        ((IDBCEvent.SkillEvent.Upgrade) event).setCost(cost);
                });
            }
        }

        ICustomSkill custom = SkillController.Instance.getSkill("fx_full");
        Runnable rich = () -> {
            character("jrmcTpint", 1000000);
            character("jrmcIntI", 10000);
        };
        Runnable learned = () -> {
            rich.run();
            custom.teachPlayerSkill(PlayerDataUtil.getIPlayer(player), 1);
        };
        Runnable levelUp = () -> {
            result("progressed", custom.tryToProgressLevel(PlayerDataUtil.getIPlayer(player), true));
            result("level", custom.getLevel(PlayerDataUtil.getIPlayer(player)));
        };
        recordSkills(rich);
        run("custom skill, level up by script", learned, levelUp);
        run("custom skill, level up while a script reads the player", learned, levelUp,
            DBCPlayerEvent.SkillEvent.class, event -> DBCData.get(player));
        run("DBC skill, learned by script with its cost", rich,
            () -> result("progressed", DBCSkills.byIndex(1).tryToProgressLevel(PlayerDataUtil.getIPlayer(player), true)));

        // An other world that doesn't exist stops the revival with an exception right before the player would leave this world
        Runnable revive = () -> {
            int dimension = player.dimension, otherWorld = DBCConfig.otherWorld;
            player.dimension = DBCConfig.otherWorld = 12345;
            try {
                new DBCPacketHandlerServer().handleDBCwish(1, "100", player);
            } finally {
                player.dimension = dimension;
                DBCConfig.otherWorld = otherWorld;
            }
        };
        for (int race : new int[]{DBCRace.HUMAN, DBCRace.SAIYAN, DBCRace.HALFSAIYAN})
            run("revival of race " + race, () -> character("jrmcRace", race), revive);
        run("revival while exhausted", () -> DBCEffectController.getInstance().applyEffect(player, Effects.EXHAUSTED, 600), revive);
        kaiokenAndMasteries();
    }

    private void kaiokenAndMasteries() {
        boolean multiplies = form().stackable.kaiokenData.kaiokenMultipliesCurrentFormDrain;
        // By default every form of a saiyan has 1 here, which hides whether it is multiplied
        float[] drains = JRMCoreConfig.KaiokenFormHealthCost[DBCRace.SAIYAN];
        float drain = drains[1];
        Map<String, Runnable> forms = new LinkedHashMap<>();
        forms.put("no form", () -> {
        });
        forms.put("a form", this::inForm);
        forms.put("a form that multiplies the drain", () -> {
            inForm();
            form().stackable.kaiokenData.kaiokenMultipliesCurrentFormDrain = true;
        });
        // DBC's own table ends at level 6
        forms.forEach((name, form) -> run("kaioken cost, " + name, () -> {
            character("jrmcState", 1);
            form.run();
            drains[1] = 2;
            form().stackable.kaiokenData.kaiokenDrainMulti = 3;
        }, () -> {
            for (int level : new int[]{0, 1, 6, 7}) {
                character("jrmcState2", level);
                result("cost at level " + level, JRMCoreH.KaiKCost(player));
            }
            drains[1] = drain;
            form().stackable.kaiokenData.kaiokenMultipliesCurrentFormDrain = multiplies;
            form().stackable.kaiokenData.kaiokenDrainMulti = 1;
        }));

        run("mastery text", () -> {
        }, () -> {
            for (String text : new String[]{"Base,1.256;SS,20.0", "Base,1.256;broken;SS,20.0", "broken"})
                result(text, JRMCoreH.convertFormMasteryToFormat(text, "#.#"));
        });
        String racial = JRMCoreH.getNBTFormMasteryRacialKey(DBCRace.SAIYAN), other = JRMCoreH.getNBTFormMasteryRacialKey(DBCRace.HUMAN);
        // Skill, level and the mastery it takes. The player has no jump, but kaioken 5.
        Object[] unlocks = JGConfigDBCFormMastery.FormMasteries[DBCRace.SAIYAN][0].data.get(JGConfigDBCFormMastery.DATA_ID_AUTO_LEARN_ON_LEVEL);
        Object unlock = unlocks[0];
        for (String text : new String[]{"Base,100;broken;SS,100", "Base,40;SS,100"})
            run("skills learned from " + text, () -> {
                player.getEntityData().getCompoundTag(PERSISTED).setString(racial, text);
                unlocks[0] = "JP,3,30;KK,8,50";
            }, () -> {
                JRMCoreH.autoLearnFormMastery(player, DBCRace.SAIYAN);
                unlocks[0] = unlock;
            });
        for (boolean keep : new boolean[]{false, true})
            run("character reset, masteries kept: " + keep, () -> {
                for (String key : new String[]{racial, other, "jrmcFormMasteryNonRacial"})
                    player.getEntityData().getCompoundTag(PERSISTED).setString(key, "Base,5");
            }, () -> JRMCoreH.resetChar(player, true, true, keep, 1));
    }

    private JGPlayerMP dbcPlayer() {
        JGPlayerMP dbcPlayer = new JGPlayerMP(player);
        dbcPlayer.setNBT(JRMCoreH.nbt(player, "pres"));
        return dbcPlayer;
    }

    @SuppressWarnings("unchecked")
    private void potara() {
        // Fusion finds the partner by name
        List<Object> online = player.mcServer.getConfigurationManager().playerEntityList;
        online.add(rival);
        try {
            run("potara splits", () -> player.inventory.mainInventory[0] = new ItemStack(ModItems.Potaras, 1, 1), () -> {
                player.getHeldItem().getItem().onItemRightClick(player.getHeldItem(), world, player);
                for (ItemStack stack : player.inventory.mainInventory)
                    if (stack != null && stack.hasTagCompound() && stack.getTagCompound().hasKey("Hash"))
                        stack.getTagCompound().setString("Hash", "random");
            });
            for (EnumPotaraTypes type : EnumPotaraTypes.values()) {
                run("potara " + type.getName() + " fuses", () -> earrings(type.getMeta(), "RIGHT", true), this::fuse);
                run("potara " + type.getName() + " unfuses", () -> {
                    earrings(type.getMeta(), "RIGHT", true);
                    fuse();
                    DBCData.get(player).loadNBTData(false);
                }, () -> DBCEffectController.getInstance().removeEffect(player, Effects.POTARA));
            }
            run("potara, same side", () -> earrings(0, "LEFT", true), this::fuse);
            run("potara, fusion is off", () -> earrings(0, "RIGHT", false), this::fuse);
            run("potara, waiting after a fusion", () -> {
                earrings(0, "RIGHT", true);
                player.getEntityData().getCompoundTag(PERSISTED).setString("jrmcFuzion", "100");
            }, this::fuse);
            for (String hit : new String[]{"npc", "player", "on an npc"})
                for (boolean spectates : new boolean[]{false, true})
                    run(hit + (spectates ? ", fusion spectator" : ", fused"), () -> {
                        earrings(0, "RIGHT", true);
                        DBCData leader = DBCData.get(spectates ? rival : player), other = DBCData.get(spectates ? player : rival);
                        leader.fuseWith(other, 10);
                        leader.loadNBTData(false);
                        other.loadNBTData(false);
                    }, hits.get(hit));
            run("fuses with themselves", () -> {
            }, () -> DBCData.get(player).fuseWith(DBCData.get(player), 10));
        } finally {
            online.remove(rival);
        }
    }

    void earrings(int tier, String rivalSide, boolean fusionOn) {
        for (EntityPlayer each : new EntityPlayer[]{player, rival}) {
            ItemStack earring = new ItemStack(ModItems.Potaras, 1, tier);
            earring.setTagCompound(new NBTTagCompound());
            earring.getTagCompound().setString("Side", each == player ? "LEFT" : rivalSide);
            earring.getTagCompound().setString("Hash", "random");
            each.inventory.mainInventory[0] = earring;
            if (fusionOn)
                JRMCoreH.PlyrSettingsOn(each, DBCSettings.FUSION_ENABLED);
        }
    }

    private void fuse() {
        ItemStack mine = player.getHeldItem(), theirs = rival.getHeldItem();
        mine.getItem().itemInteractionForEntity(mine, player, rival);
        result("requests", FusionHandler.fuseRequest.size());
        theirs.getItem().itemInteractionForEntity(theirs, rival, player);
        result("requests", FusionHandler.fuseRequest.size());
        result("fused", DBCData.get(player).getRawCompound().getString("jrmcFuzion"));
    }
}
