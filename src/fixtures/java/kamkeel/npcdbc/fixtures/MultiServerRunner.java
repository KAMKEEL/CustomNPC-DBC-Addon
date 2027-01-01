package kamkeel.npcdbc.fixtures;

import JinRyuu.JRMCore.JRMCoreH;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import kamkeel.npcdbc.ContentSystem;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.form.FormBook;
import kamkeel.npcdbc.core.form.FormColor;
import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.Embed;
import kamkeel.npcdbc.core.record.EntryChange;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.Value;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.data.dbcdata.DBCPlayerData;
import kamkeel.npcdbc.form.PlayerForms;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.storage.FileRecordStore;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import static kamkeel.npcdbc.fixtures.MultiScene.SUBJECT;
import static kamkeel.npcdbc.fixtures.MultiScene.VIEWER;

/**
 * The server of the two-player run: drives both clients through one scene. The second server of a run, on the same
 * world, checks what was read back and lets the same clients look again.
 */
public class MultiServerRunner {
    /** A step's limit in ticks. The clients take the longest to start. */
    private static final int STEP_TICKS = 20 * 240, START_TICKS = 20 * 480, SETTLE = 60;
    private static final int PLATFORM_Y = 200;
    private static final String STATE = "state.txt";

    private record Step(String name, int limit, BooleanSupplier done) {
    }

    private final List<String> report = Collections.synchronizedList(new ArrayList<String>());
    private final Deque<Step> steps = new ArrayDeque<>();
    private final boolean restarted;
    private final String name;
    private final MultiFiles files = new MultiFiles(new File("fixture-reports", "multi"));
    private int ticks, stepTicks;
    private boolean stopping;

    MultiServerRunner(boolean restarted) {
        this.restarted = restarted;
        name = restarted ? "multi-restart" : "multi";
        FixtureMod.started(name);
        Watchdog.watching(report, name, STEP_TICKS / 20);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || stopping)
            return;
        if (++ticks == 1) {
            if (restarted)
                afterRestart();
            else
                firstRun();
            FixtureMod.serverReady(true);
        }
        Step step = steps.peek();
        if (step == null) {
            stop();
            return;
        }
        Watchdog.alive(step.limit() / 20 + 30);
        try {
            if (stepTicks == 0)
                Watchdog.progress(step.name(), step.limit() / 20 + 30);
            if (step.done().getAsBoolean()) {
                steps.poll();
                stepTicks = 0;
                FixtureMod.write(report, name);
            } else if (++stepTicks > step.limit()) {
                report.add("ERROR gave up waiting: " + step.name());
                stop();
            }
        } catch (Throwable t) {
            report.add("ERROR " + step.name() + ": " + t + " at " + (t.getStackTrace().length > 0 ? t.getStackTrace()[0] : ""));
            t.printStackTrace();
            stop();
        }
    }

    private void stop() {
        stopping = true;
        FixtureMod.finish(report, name);
        FixtureMod.serverReady(false);
        MinecraftServer.getServer().initiateShutdown();
    }

    private void firstRun() {
        checkContentSystem();
        records();
        joins(SUBJECT, START_TICKS);
        joins(VIEWER, START_TICKS);
        run("set up the scene", () -> {
            scene();
            command("npcdbcform give " + SUBJECT + " " + MultiScene.FORM);
            PlayerRecords has = PlayerForms.records(player(SUBJECT));
            FormBook.setColor(has, FormPlay.form(MultiScene.FORM).id(), FormColor.HAIR, MultiScene.HAIR);
            PlayerForms.save(player(SUBJECT), has);
        });
        pause(SETTLE);
        // Moved far as they join, the viewer doesn't get to see the subject. Joining again where both stand does.
        ask(VIEWER, "leave");
        gone(VIEWER);
        ask(VIEWER, "join");
        joins(VIEWER, STEP_TICKS);
        run("place the players", this::place);
        pause(SETTLE);
        look("before", "plain", false, MultiScene.HAIR);

        // A later joiner: the form is taken while the viewer is away.
        ask(VIEWER, "leave");
        gone(VIEWER);
        run("transform", this::transform);
        pause(SETTLE);
        ask(VIEWER, "join");
        joins(VIEWER, STEP_TICKS);
        run("place the players", this::place);
        pause(SETTLE);
        looks("late-joiner", MultiScene.HAIR);

        run("revert", () -> {
            command("npcdbcform give " + SUBJECT + " " + MultiScene.FORM);
            PlayerForms.drop(player(SUBJECT));
            DBCData.get(player(SUBJECT)).setSE(4, false);
        });
        pause(SETTLE);
        look("reverted", "plain", false, MultiScene.HAIR);
        run("transform again", this::transform);
        pause(SETTLE);
        looks("while-watching", MultiScene.HAIR);

        run("change the files and read them again", () -> {
            PlayerForms.flushAll();
            File world = MinecraftServer.getServer().worldServers[0].getSaveHandler().getWorldDirectory();
            edit(new File(world, "npcdbc/records/form/npcdbc/custom/" + MultiScene.FORM + ".json"), "\"values\": {",
                "\"values\": {\"menuName\": {\"constant\": \"" + MultiScene.EDITED_NAME + "\"},");
            edit(new File(world, "npcdbc/players/" + offline(SUBJECT) + ".json"), "\"color\": " + MultiScene.HAIR,
                "\"color\": " + MultiScene.EDITED_HAIR);
            command("npcdbcform reload");
        });
        pause(SETTLE);
        looks("after-reload", MultiScene.EDITED_HAIR);

        run("remember what the server holds", () -> {
            PlayerForms.flushAll();
            files.write(STATE, state());
        });
        ask(VIEWER, "leave");
        ask(SUBJECT, "leave");
        gone(VIEWER);
        gone(SUBJECT);
    }

    private void afterRestart() {
        checkContentSystem();
        run("compare with before the restart", () -> {
            List<String> before = files.read(STATE), after = state();
            List<String> lost = new ArrayList<>(before), added = new ArrayList<>(after);
            lost.removeAll(after);
            added.removeAll(before);
            check("the subject's form and colour were among them", before.stream()
                .anyMatch(line -> line.startsWith("SYNC player") && line.contains("color.hair") && line.endsWith(" of " + SUBJECT)));
            check(before.size() + " records and players were read back as they were", lost.isEmpty() && added.isEmpty() && !before.isEmpty());
            lost.forEach(line -> report.add("      lost: " + line));
            added.forEach(line -> report.add("      new: " + line));
        });
        ask(SUBJECT, "join");
        ask(VIEWER, "join");
        joins(SUBJECT, START_TICKS);
        joins(VIEWER, STEP_TICKS);
        run("set up the scene again", () -> {
            scene();
            check("the subject is still in the form", PlayerForms.active(player(SUBJECT)) != null);
        });
        pause(SETTLE);
        looks("after-restart", MultiScene.EDITED_HAIR);
        ask(VIEWER, "quit");
        ask(SUBJECT, "quit");
    }

    private void checkContentSystem() {
        check("the config says the content system is new", ContentSystem.configured() && ContentSystem.usesRecords());
        check("records and players are files of the world", Content.records() instanceof FileRecordStore && Content.players() != null);
    }

    private void records() {
        run("make the records", () -> {
            Fields.Builder overlay = Fields.builder().change("layers", EntryChange.add("body", Fields.builder()
                .set("part", Value.constant("Chest")).set("color", Value.color(MultiScene.OVERLAY))
                .set("texture", Value.constant("minecraft:textures/blocks/wool_colored_white.png")).build()));
            FormPlay.record(MultiScene.FORM, Fields.builder().set("hairType", Value.constant("ssj"))
                .set("isCustomizable", Value.constant(true)).set("hairColor", Value.color(MultiScene.FORM_HAIR))
                .embed("aura", Embed.of(part(ContentKind.AURA, Fields.builder().set("color1", Value.color(MultiScene.AURA))
                    .set("size", Value.constant(1.5))), Fields.EMPTY))
                .embed("outline", Embed.of(part(ContentKind.OUTLINE, Fields.builder()
                    .set("innerColor", Value.color(MultiScene.OUTLINE)).set("outerColor", Value.color(MultiScene.OUTLINE))),
                    Fields.EMPTY))
                .embed("overlay", Embed.of(part(ContentKind.OVERLAY, overlay), Fields.EMPTY)));
        });
    }

    private static RecordId part(ContentKind kind, Fields.Builder fields) {
        RecordId id = RecordId.random();
        Content.records().put(new ContentRecord(id, kind, ResourceKey.custom("multi_" + kind.getName()), null, fields.build()));
        return id;
    }

    private void transform() {
        command("npcdbcform transform " + SUBJECT + " " + MultiScene.FORM);
        RecordForm active = PlayerForms.active(player(SUBJECT));
        check("the server has the subject in the form", active != null && active.name().equals(MultiScene.FORM));
    }

    /** The viewer looks at the form, first without the aura, which would tint the other colors, then with it. */
    private void looks(String label, int hair) {
        aura(false);
        pause(SETTLE);
        look(label, "form", false, hair);
        aura(true);
        pause(SETTLE);
        look(label + "-aura", "form", true, hair);
    }

    private void look(String label, String state, boolean aura, int hair) {
        ask(VIEWER, "look", label, state, Boolean.toString(aura), Integer.toString(hair),
            hair == MultiScene.EDITED_HAIR ? MultiScene.EDITED_NAME : "");
    }

    private void aura(boolean on) {
        run("aura " + (on ? "on" : "off"), () -> DBCData.get(player(SUBJECT)).setSE(4, on));
    }

    private void edit(File file, String from, String to) {
        try {
            String text = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
            check(file.getName() + " holds " + from, text.contains(from));
            Files.write(file.toPath(), text.replace(from, to).getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static UUID offline(String name) {
        return UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
    }

    /** Both are characters, on a platform in the sky at noon, facing each other. */
    private void scene() {
        WorldServer world = MinecraftServer.getServer().worldServers[0];
        world.getGameRules().setOrCreateGameRule("doDaylightCycle", "false");
        world.getGameRules().setOrCreateGameRule("doMobSpawning", "false");
        world.setWorldTime(6000);
        world.getWorldInfo().setRaining(false);
        world.getWorldInfo().setThundering(false);
        for (int x = -4; x <= 4; x++)
            for (int z = -4; z <= 8; z++)
                world.setBlock(x, PLATFORM_Y, z, Blocks.stone);
        character(player(SUBJECT));
        character(player(VIEWER));
        place();
    }

    private void place() {
        move(player(SUBJECT), 0.5, 0);
        move(player(VIEWER), 3.5, 180);
    }

    private static void move(EntityPlayerMP player, double z, float yaw) {
        player.setGameType(WorldSettings.GameType.CREATIVE);
        Arrays.fill(player.inventory.mainInventory, null);
        player.inventoryContainer.detectAndSendChanges();
        player.playerNetServerHandler.setPlayerLocation(0.5, PLATFORM_Y + 1, z, yaw, 0);
    }

    private static void character(EntityPlayerMP player) {
        NBTTagCompound persisted = player.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        NBTTagCompound character = Characters.character(1000);
        for (Object key : character.func_150296_c())
            persisted.setTag((String) key, (NBTBase) character.getTag((String) key).copy());
        player.getEntityData().setTag(EntityPlayer.PERSISTED_NBT_TAG, persisted);
        JRMCoreH.setByte(50, player, "jrmcRelease");
        DBCPlayerData data = Hooks.PLAYER_DATA.get().apply(player);
        JRMCoreH.setInt(data.stats.getMaxBody(), player, "jrmcBdy");
        JRMCoreH.setInt(data.stats.getMaxKi(), player, "jrmcEnrgy");
    }

    /** What must be the same after a restart. */
    private List<String> state() {
        List<String> state = new ArrayList<>();
        for (String name : new String[]{SUBJECT, VIEWER}) {
            SyncedContent.describe(offline(name)).stream()
                .filter(line -> line.startsWith("SYNC record") || line.startsWith("SYNC player"))
                .map(line -> line.startsWith("SYNC player") ? line + " of " + name : line)
                .filter(line -> !state.contains(line))
                .forEach(state::add);
        }
        Collections.sort(state);
        return state;
    }

    private static EntityPlayerMP player(String name) {
        return MinecraftServer.getServer().getConfigurationManager().func_152612_a(name);
    }

    private void command(String command) {
        if (MinecraftServer.getServer().getCommandManager().executeCommand(MinecraftServer.getServer(), "/" + command) == 0)
            report.add("ERROR the command failed: " + command);
    }

    private void run(String name, Runnable action) {
        steps.add(new Step(name, STEP_TICKS, () -> {
            report.add("STEP  " + name);
            action.run();
            return true;
        }));
    }

    private void pause(int ticks) {
        int[] waited = new int[1];
        steps.add(new Step("pause", STEP_TICKS, () -> ++waited[0] >= ticks));
    }

    private void joins(String name, int limit) {
        int[] here = new int[1];
        // A moment after the login, when the client has the world
        steps.add(new Step(name + " joins", limit, () -> player(name) != null && ++here[0] >= SETTLE));
    }

    private void gone(String name) {
        steps.add(new Step(name + " leaves", STEP_TICKS, () -> player(name) == null));
    }

    /** Has a client do something, and takes over what it reports. */
    private void ask(String player, String... command) {
        long[] number = new long[1];
        String what = player + " " + String.join(" ", command);
        steps.add(new Step(what, START_TICKS, () -> {
            if (number[0] == 0) {
                report.add("STEP  " + what);
                number[0] = files.command(player, Arrays.asList(command));
            }
            List<String> answer = files.answer(player, number[0]);
            if (answer == null)
                return false;
            for (String line : answer)
                report.add(line.startsWith("ERROR ") ? "ERROR " + player + ": " + line.substring(6) : "      " + player + ": " + line);
            return true;
        }));
    }

    private void check(String what, boolean met) {
        report.add((met ? "OK    " : "ERROR ") + what);
    }
}
