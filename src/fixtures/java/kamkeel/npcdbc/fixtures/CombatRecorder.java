package kamkeel.npcdbc.fixtures;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import noppes.npcs.api.IDamageSource;
import noppes.npcs.controllers.ScriptController;
import noppes.npcs.controllers.data.PlayerDataScript;
import noppes.npcs.scripted.NpcAPI;
import noppes.npcs.scripted.event.CustomNPCsEvent;
import noppes.npcs.scripted.event.player.PlayerEvent;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

/**
 * Writes down the script and Forge events of one case in order, and can change or cancel them the way a script would.
 */
public class CombatRecorder {
    private final List<String> lines = new ArrayList<>();
    private final List<Event> scripted = new ArrayList<>();
    private Class<? extends Event> changed;
    private Consumer<Event> change;
    private boolean recording;
    private PlayerDataScript original;

    void install() {
        original = ScriptController.Instance.playerScripts;
        PlayerDataScript scripts = new PlayerDataScript((EntityPlayer) null) {
            @Override
            public void callScript(String hook, Event event) {
                if (skips(event))
                    return;
                scripted.add(event);
                record("script " + hook, event);
            }
        };
        ScriptController.Instance.playerScripts = scripts;
        scripts.setEnabled(true);
        MinecraftForge.EVENT_BUS.register(this);
        NpcAPI.EVENT_BUS.register(this);
    }

    void remove() {
        ScriptController.Instance.playerScripts = original;
        MinecraftForge.EVENT_BUS.unregister(this);
        NpcAPI.EVENT_BUS.unregister(this);
    }

    void start(Class<? extends Event> type, Consumer<Event> change) {
        lines.clear();
        scripted.clear();
        this.changed = type;
        this.change = change;
        recording = true;
    }

    List<String> stop() {
        recording = false;
        return new ArrayList<>(lines);
    }

    /** Sounds have a random pitch. */
    private boolean skips(Event event) {
        return !recording || event instanceof PlayerEvent.SoundEvent;
    }

    void line(String line) {
        if (recording)
            lines.add(line);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public void script(CustomNPCsEvent event) {
        if (skips(event))
            return;
        for (Event called : scripted) {
            if (called == event) {
                lines.add("bus    " + event.getClass().getSimpleName());
                return;
            }
        }
        record("bus   ", event);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public void attack(LivingAttackEvent event) {
        living(event, "LivingAttack " + of(event.entity) + " from " + of(event.source) + " " + event.ammount + canceled(event));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public void hurt(LivingHurtEvent event) {
        living(event, "LivingHurt " + of(event.entity) + " from " + of(event.source) + " " + event.ammount + canceled(event));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public void death(LivingDeathEvent event) {
        living(event, "LivingDeath " + of(event.entity) + " from " + of(event.source) + canceled(event));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public void fall(LivingFallEvent event) {
        living(event, "LivingFall " + of(event.entity) + " " + event.distance + canceled(event));
    }

    /** The client posts its own events on the same bus. */
    private void living(LivingEvent event, String line) {
        if (!event.entity.worldObj.isRemote)
            line("forge  " + line);
    }

    private void record(String how, Event event) {
        String before = values(event);
        lines.add(how + " " + event.getClass().getEnclosingClass().getSimpleName() + "." + event.getClass().getSimpleName() + before);
        if (changed != null && changed.isInstance(event)) {
            change.accept(event);
            lines.add("       changed to" + values(event));
        }
    }

    private static String values(Event event) {
        Map<String, String> values = new TreeMap<>();
        for (Class<?> type = event.getClass(); type != CustomNPCsEvent.class && type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()))
                    continue;
                try {
                    field.setAccessible(true);
                    Object value = field.get(event);
                    if (value instanceof IDamageSource)
                        values.put("source", of(((IDamageSource) value).getMCDamageSource()));
                    else if (value instanceof Number || value instanceof Boolean || value instanceof String)
                        values.put(field.getName(), value.toString());
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        return " " + values + canceled(event);
    }

    private static String canceled(Event event) {
        return event.isCanceled() ? " CANCELED" : "";
    }

    static String of(Entity entity) {
        return entity == null ? "nothing" : entity instanceof EntityPlayer ? entity.getCommandSenderName() : entity.getClass().getSimpleName();
    }

    private static String of(DamageSource source) {
        return source.getDamageType() + "/" + of(source.getEntity());
    }
}
