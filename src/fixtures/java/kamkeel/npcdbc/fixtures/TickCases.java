package kamkeel.npcdbc.fixtures;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.ASMEventHandler;
import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.EventBus;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.IEventListener;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;
import kamkeel.npcdbc.config.ConfigDBCEffects;
import kamkeel.npcdbc.config.ConfigDBCGameplay;
import kamkeel.npcdbc.constants.Effects;
import kamkeel.npcdbc.controllers.DBCEffectController;
import kamkeel.npcdbc.data.PlayerDBCInfo;
import kamkeel.npcdbc.data.effects.SenzuConsumptionData;
import kamkeel.npcdbc.data.form.Form;
import kamkeel.npcdbc.data.npc.DBCDisplay;
import kamkeel.npcdbc.mixins.late.INPCDisplay;
import kamkeel.npcdbc.mixins.late.IPlayerDBCInfo;
import kamkeel.npcdbc.util.PlayerDataUtil;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import noppes.npcs.controllers.data.PlayerAbilityData;
import noppes.npcs.controllers.data.PlayerData;
import noppes.npcs.scripted.NpcAPI;
import noppes.npcs.scripted.event.player.PlayerEvent;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * What our listeners do when a player ticks, joins, changes the profile or dies, and when an NPC ticks.
 * Only our listeners get the event, found on the bus where they were registered: DBC and CustomNPC+ do more on each tick, some of it by time.
 */
class TickCases {
    /** Everything that runs every so many ticks runs on EVERYTHING, and nothing of it on NOTHING. */
    private static final int EVERYTHING = 4800, NOTHING = 4801, EVERY_10 = 4810, EVERY_20 = 4820;

    private final CombatSteps combat;
    private final EntityPlayerMP player;
    private NBTTagCompound form;
    private SentPackets sent;

    TickCases(CombatSteps combat) {
        this.combat = combat;
        this.player = combat.player;
    }

    void run() {
        form = CombatSteps.form().writeToNBT();
        sent = new SentPackets(player);
        try {
            values();
            form();
            charging();
            earrings();
            switchedOff();
            fakePlayer();
            others();
        } finally {
            sent.remove();
            CombatSteps.form().readFromNBT(form);
        }
    }

    private void values() {
        for (int tick : new int[]{EVERYTHING, NOTHING, EVERY_10, EVERY_20})
            run("tick " + tick, () -> {
            }, () -> tick(tick));
        run("tick ends", () -> {
        }, () -> post(FMLCommonHandler.instance().bus(), new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player)));
        run("tick with a bonus", () -> combat.bonus((byte) 1, 500), () -> tick(EVERYTHING));
        run("tick after the form changed", () -> PlayerDataUtil.getDBCInfo(player).updateClient(), () -> tick(NOTHING));
        for (int body : new int[]{1, 20000})
            run("tick of a namekian, body " + body, () -> namekian(body), () -> tick(EVERYTHING));
        run("tick of a human after much damage", this::hurtHuman, () -> tick(EVERYTHING));
        run("tick " + NOTHING + " of a namekian, body 1", () -> namekian(1), () -> tick(NOTHING));
        run("tick " + NOTHING + " of a human after much damage", this::hurtHuman, () -> tick(NOTHING));
        run("tick of an exhausted human after much damage", () -> {
            hurtHuman();
            DBCEffectController.getInstance().applyEffect(player, Effects.EXHAUSTED, 600);
        }, () -> tick(EVERYTHING));
        for (int tick : new int[]{EVERYTHING, NOTHING})
            run("tick " + tick + " after three senzus", this::eatSenzus, () -> {
                tick(tick);
                countSenzus();
            });
    }

    private void eatSenzus() {
        for (int i = 0; i < 3; i++)
            DBCEffectController.getInstance().allowSenzuConsumption(player);
    }

    private void countSenzus() {
        Map<UUID, SenzuConsumptionData> eaten = ReflectionHelper.getPrivateValue(DBCEffectController.class, DBCEffectController.getInstance(), "playerSenzuConsumption");
        combat.result("senzus counted", eaten.get(player.getUniqueID()).getCurrentConsumption());
    }

    private void namekian(int body) {
        combat.character("jrmcRace", 3);
        combat.character("jrmcBdy", body);
    }

    private void hurtHuman() {
        combat.character("jrmcRace", 0);
        DBCEffectController.getInstance().recordDamage(player, 1000000);
    }

    private void form() {
        Consumer<Form> heats = form -> {
            form.mastery.maxHeat = 100;
            form.mastery.painTime = 2;
        };
        for (int tick : new int[]{EVERYTHING, NOTHING, EVERY_20})
            inForm("tick " + tick, form -> {
            }, () -> {
            }, tick);
        inForm("creative", form -> {
        }, () -> player.capabilities.isCreativeMode = true, EVERYTHING);
        player.capabilities.isCreativeMode = false;
        inForm("same tick twice", form -> {
        }, () -> {
        }, EVERYTHING, EVERYTHING);
        inForm("no ki", form -> {
        }, () -> raw().setInteger("jrmcEnrgy", 0), EVERYTHING);
        inForm("no release", form -> {
        }, () -> raw().setByte("jrmcRelease", (byte) 0), EVERYTHING);
        inForm("timer", form -> {
        }, () -> PlayerDataUtil.getDBCInfo(player).addTimer(CombatSteps.form().id, 2), EVERYTHING, NOTHING, NOTHING + 1, NOTHING + 2);
        inForm("heat", heats, () -> {
        }, EVERYTHING, NOTHING, EVERY_20);
        inForm("too much heat", heats, () -> raw().setFloat("addonCurrentHeat", 99.9f), EVERYTHING);
        inForm("heat of another form", form -> {
        }, () -> raw().setFloat("addonCurrentHeat", 42), EVERYTHING, NOTHING);
        inForm("not with kaioken", form -> form.stackable.kaiokenStackable = false, () -> {
            combat.status(5);
            combat.character("jrmcState2", 2);
        }, EVERYTHING);
        inForm("not with ultra instinct", form -> form.stackable.uiStackable = false, () -> {
            combat.status(19);
            combat.character("jrmcState2", 2);
        }, EVERYTHING);
        inForm("not with god of destruction", form -> form.stackable.godStackable = false, () -> combat.status(20), EVERYTHING);
        inForm("not with mystic", form -> form.stackable.mysticStackable = false, () -> combat.status(13), EVERYTHING);
        for (int tail : new int[]{0, 2})
            inForm("ssj4 hair, tail " + tail, form -> form.display.hairType = "ssj4", () -> combat.character("jrmcTlmd", tail), EVERYTHING);
        run("tick with heat left", () -> raw().setFloat("addonCurrentHeat", 7), () -> {
            for (int tick : new int[]{EVERYTHING, NOTHING, EVERY_20}) {
                tick(tick);
                combat.result("heat", raw().getFloat("addonCurrentHeat"));
            }
        });
        run("death in a form", combat::inForm, () -> {
            post(MinecraftForge.EVENT_BUS, new LivingDeathEvent(player, DamageSource.generic));
            combat.result("form", PlayerDataUtil.getDBCInfo(player).currentForm);
        });
    }

    private void inForm(String name, Consumer<Form> change, Runnable before, int... ticks) {
        run("tick in a form, " + name, () -> {
            combat.inForm();
            change.accept(CombatSteps.form());
            before.run();
        }, () -> {
            PlayerDBCInfo info = PlayerDataUtil.getDBCInfo(player);
            for (int tick : ticks) {
                tick(tick);
                combat.result("form " + info.currentForm + ", timer " + info.getTimer(CombatSteps.form().id) + ", ki", raw().getInteger("jrmcEnrgy") + ", heat " + raw().getFloat("addonCurrentHeat"));
            }
        });
    }

    private void charging() {
        for (boolean down : new boolean[]{false, true})
            for (int release : new int[]{5, 40, 50, 60})
                charging((down ? "down" : "up") + " from " + release, () -> {
                    raw().setBoolean("DBCIsFnPressed", down);
                    raw().setByte("jrmcRelease", (byte) release);
                }, EVERYTHING);
        charging("on a tick without", () -> {
        }, NOTHING);
        charging("overpowered", () -> DBCEffectController.getInstance().applyEffect(player, Effects.OVERPOWER, 600), EVERYTHING);
        charging("in a form", combat::inForm, EVERYTHING);
    }

    private void charging(String name, Runnable before, int tick) {
        run("tick while charging, " + name, () -> {
            combat.status(4);
            before.run();
        }, () -> tick(tick));
    }

    private void earrings() {
        earrings("worn", () -> {
        }, EVERYTHING);
        earrings("worn, partner sneaks", () -> combat.rival.setSneaking(true), EVERYTHING);
        earrings("worn, partner sneaks, tick " + EVERY_20, () -> combat.rival.setSneaking(true), EVERY_20);
        earrings("worn, no fusion yet", () -> {
            combat.rival.setSneaking(true);
            raw().setString("jrmcFuzion", "100");
        }, EVERYTHING);
        combat.rival.setSneaking(false);
    }

    private void earrings(String name, Runnable before, int tick) {
        run("tick with earrings " + name, () -> {
            combat.earrings(0, "RIGHT", true);
            for (EntityPlayer each : new EntityPlayer[]{player, combat.rival}) {
                each.inventory.armorInventory[3] = each.inventory.mainInventory[0];
                each.inventory.mainInventory[0] = null;
            }
            before.run();
        }, () -> {
            Chunk chunk = combat.world.getChunkFromBlockCoords((int) Math.floor(combat.rival.posX), (int) Math.floor(combat.rival.posZ));
            chunk.addEntity(combat.rival);
            try {
                tick(tick);
            } finally {
                chunk.removeEntity(combat.rival);
            }
        });
    }

    private void switchedOff() {
        boolean bloated = ConfigDBCEffects.AUTO_BLOATED, earrings = ConfigDBCGameplay.WearableEarrings, namekian = ConfigDBCGameplay.EnableNamekianRegen;
        boolean human = ConfigDBCGameplay.EnableHumanSpirit, charging = ConfigDBCGameplay.RevampKiCharging;
        run("tick, all switched off, namekian who ate senzus and charges", () -> {
            namekian(1);
            combat.status(4);
            eatSenzus();
            switches(false, false, false, false, false);
        }, () -> {
            tick(EVERYTHING);
            countSenzus();
        });
        switches(bloated, earrings, namekian, human, charging);
        run("tick, all switched off, hurt human", () -> {
            hurtHuman();
            switches(false, false, false, false, false);
        }, () -> tick(EVERYTHING));
        switches(bloated, earrings, namekian, human, charging);
        earrings("worn, partner sneaks, all switched off", () -> {
            combat.rival.setSneaking(true);
            switches(false, false, false, false, false);
        }, EVERYTHING);
        combat.rival.setSneaking(false);
        switches(bloated, earrings, namekian, human, charging);
    }

    private static void switches(boolean bloated, boolean earrings, boolean namekian, boolean human, boolean charging) {
        ConfigDBCEffects.AUTO_BLOATED = bloated;
        ConfigDBCGameplay.WearableEarrings = earrings;
        ConfigDBCGameplay.EnableNamekianRegen = namekian;
        ConfigDBCGameplay.EnableHumanSpirit = human;
        ConfigDBCGameplay.RevampKiCharging = charging;
    }

    /** Our listeners must leave one alone: neither the heat may fall nor the new body value be loaded. */
    private void fakePlayer() {
        Runnable changed = () -> {
            NBTTagCompound values = combat.rival.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
            values.setFloat("addonCurrentHeat", 42);
            values.setInteger("jrmcBdy", 777);
        };
        run("tick of a fake player", changed, () -> tick(combat.rival, EVERYTHING));
        run("login of a fake player", changed, () -> post(FMLCommonHandler.instance().bus(), new PlayerLoggedInEvent(combat.rival)));
    }

    private void others() {
        PlayerAbilityData abilities = PlayerData.get(player).abilityData;
        List<String> before = abilities.getUnlockedAbilityList();
        Runnable changed = () -> {
            abilities.setUnlockedAbilities(Arrays.asList("swoop", "npcdbc:kaioken"));
            raw().setInteger("jrmcBdy", 777);
        };
        run("login", () -> {
        }, () -> login(abilities));
        run("login with old abilities", changed, () -> login(abilities));
        for (boolean post : new boolean[]{false, true})
            run("profile changed, " + (post ? "after" : "before"), changed, () -> {
                post(NpcAPI.EVENT_BUS, new PlayerEvent.ProfileEvent.Changed(PlayerDataUtil.getIPlayer(player), null, 0, 0, post));
                combat.result("abilities", abilities.getUnlockedAbilityList());
            });
        abilities.setUnlockedAbilities(before);

        run("npc transforms", () -> {
            DBCDisplay display = display();
            display.enabled = display.isTransforming = true;
            display.selectedForm = CombatSteps.form().id;
        }, () -> npcTicks(200));
        run("npc stops transforming", () -> {
            DBCDisplay display = display();
            display.enabled = true;
            display.rage = 60;
            display.rageValue = 7;
            display.selectedForm = CombatSteps.form().id;
        }, () -> npcTicks(20));
    }

    private void login(PlayerAbilityData abilities) {
        post(FMLCommonHandler.instance().bus(), new PlayerLoggedInEvent(player));
        combat.result("abilities", abilities.getUnlockedAbilityList());
    }

    private DBCDisplay display() {
        return ((INPCDisplay) combat.npc.display).getDBCDisplay();
    }

    private void npcTicks(int count) {
        list(ours(MinecraftForge.EVENT_BUS, new LivingEvent.LivingUpdateEvent(combat.npc)));
        String last = "";
        for (int i = 1; i <= count; i++) {
            for (IEventListener listener : ours(MinecraftForge.EVENT_BUS, new LivingEvent.LivingUpdateEvent(combat.npc)))
                listener.invoke(new LivingEvent.LivingUpdateEvent(combat.npc));
            DBCDisplay display = display();
            String now = "form " + display.formID + ", selected " + display.selectedForm + ", transforming " + display.isTransforming;
            if (!now.equals(last) || i == count)
                combat.result("tick " + i, now + ", rage " + display.rage);
            last = now;
        }
    }

    private NBTTagCompound raw() {
        return player.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }

    private void run(String name, Runnable before, Runnable action) {
        combat.run(name, () -> {
            CombatSteps.form().readFromNBT(form);
            // Left over from the case before
            ((IPlayerDBCInfo) PlayerData.get(player)).endDBCInfo();
            before.run();
            combat.waitForClient();
            sent.clear();
        }, () -> {
            action.run();
            combat.waitForClient();
            try {
                sent.describe(CombatSteps.MARKER).forEach(combat::line);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    private void tick(int ticksExisted) {
        tick(player, ticksExisted);
    }

    private void tick(EntityPlayer player, int ticksExisted) {
        int before = player.ticksExisted;
        player.ticksExisted = ticksExisted;
        try {
            post(FMLCommonHandler.instance().bus(), new TickEvent.PlayerTickEvent(TickEvent.Phase.START, player));
        } finally {
            player.ticksExisted = before;
        }
    }

    private void post(EventBus bus, Event event) {
        IEventListener[] ours = ours(bus, event);
        list(ours);
        for (IEventListener listener : ours)
            listener.invoke(event);
    }

    /** A listener registered twice, or not at all, shows here even if it changes nothing. */
    private void list(IEventListener[] ours) {
        combat.line("listeners " + Arrays.toString(Arrays.stream(ours).map(TickCases::method).sorted().toArray()));
    }

    private static IEventListener[] ours(EventBus bus, Event event) {
        int id = ReflectionHelper.<Integer, EventBus>getPrivateValue(EventBus.class, bus, "busID");
        return Arrays.stream(event.getListenerList().getListeners(id))
            .filter(listener -> listener.toString().startsWith("ASM: kamkeel.npcdbc.") && !listener.toString().startsWith("ASM: kamkeel.npcdbc.fixtures."))
            .toArray(IEventListener[]::new);
    }

    /** From "ASM: object method(event)", with the priority if it isn't the usual one */
    private static String method(IEventListener listener) {
        String[] words = listener.toString().split(" ");
        EventPriority priority = ((ASMEventHandler) listener).getPriority();
        return words[words.length - 1].replaceAll("\\(.*", "") + (priority == EventPriority.NORMAL ? "" : " " + priority);
    }
}
