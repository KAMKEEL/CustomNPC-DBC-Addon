package kamkeel.npcdbc.fixtures;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import kamkeel.npcdbc.constants.Capsule;
import kamkeel.npcdbc.controllers.CapsuleController;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.ServerConfigurationManager;
import noppes.npcs.config.ConfigMain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Reports what a dedicated server has in memory for the first player, and stops it after that player's second visit.
 */
public class DedicatedRunner {
    private static final int GIVE_UP_AFTER = 20 * 60 * 6, FIRST_LOGIN = 20 * 300, AWAY = 20 * 60;

    private final List<String> report = Collections.synchronizedList(new ArrayList<String>());
    private int ticks, joinedAt = -1, logins, emptyTicks;
    private List<String> content;
    private long memory;
    private boolean stopping, forbiddenSet;
    private int highestRage;
    private final ForgedPackets forged = new ForgedPackets();
    private AdminPackets admin;
    private final SyncedRecords records = new SyncedRecords();

    @SubscribeEvent
    public void login(PlayerEvent.PlayerLoggedInEvent event) {
        ServerConfigurationManager players = MinecraftServer.getServer().getConfigurationManager();
        logins++;
        Watchdog.progress("login " + logins, Watchdog.STEP);
        if (joinedAt < 0) {
            joinedAt = ticks;
            players.func_152610_b(event.player.getGameProfile());
        } else if (logins == 2) {
            check("content recorded before the second login", content != null);
            if (content == null)
                return;
            check("no admin packet missing here: " + admin.missing(), admin.missing().isEmpty());
            check("admin packets arrived from a player without op", admin.allArrived());
            check("none of them had an effect: " + admin.withEffect(true), admin.withEffect(true).isEmpty());
            check("content unchanged by forged and admin packets", SyncedContent.describe(event.player.getUniqueID()).equals(content));
            players.func_152605_a(event.player.getGameProfile());
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END)
            return;
        MinecraftServer server = MinecraftServer.getServer();
        List<?> players = server.getConfigurationManager().playerEntityList;
        ticks++;
        Watchdog.alive(Watchdog.STEP);
        // Replaces the report of an earlier run.
        if (ticks == 1) {
            Watchdog.watching(report, "dedicated", Watchdog.STEP);
            Watchdog.progress("waiting for the client", Watchdog.STEP);
            forged.listen();
            records.create();
            ConfigMain.OpsOnly = true;
            FixtureMod.write(Collections.singletonList("ERROR no player stayed long enough"), "dedicated");
            // Differs from the defaults the client has, so it only matches if it was sent.
            CapsuleController.getInstance().capsuleCooldowns.get(Capsule.HP).put(99, 12345);
            FixtureMod.serverReady(true);
        }
        if (joinedAt >= 0 && ticks == joinedAt + 60 && !players.isEmpty()) {
            for (FixtureSteps.Step step : new FixtureSteps((EntityPlayerMP) players.get(0), report).forMode("reload"))
                step.run(report);
            admin = new AdminPackets();
            admin.listen();
            // The player has had everything by now, so these arrive as single changes.
            UUID id = ((EntityPlayerMP) players.get(0)).getUniqueID();
            records.change(id);
            content = SyncedContent.describe(id);
            check("records among the content", content.stream().anyMatch(line -> line.startsWith("SYNC record")));
            check("player data among the content", content.stream().anyMatch(line -> line.startsWith("SYNC player") && line.contains("fixture")));
            report.addAll(content);
            memory = usedMemory();
            DBCData.get((EntityPlayerMP) players.get(0)).getRawCompound().setInteger("jrmcSaiRg", 0);
            FixtureMod.write(report, "dedicated");
        }
        for (Object player : content == null ? Collections.emptyList() : players) {
            NBTTagCompound values = DBCData.get((EntityPlayerMP) player).getRawCompound();
            highestRage = Math.max(highestRage, values.getInteger("jrmcSaiRg"));
            forbiddenSet |= values.hasKey(ForgedPackets.FORBIDDEN_TAG);
        }
        emptyTicks = players.isEmpty() ? emptyTicks + 1 : 0;
        boolean gone = logins >= 2 && emptyTicks > 100 || logins == 1 && emptyTicks > AWAY || logins == 0 && ticks > FIRST_LOGIN;
        if (!stopping && (gone || ticks > GIVE_UP_AFTER)) {
            stopping = true;
            long grown = (usedMemory() - memory) >> 20;
            check("forged packets arrived", forged.allArrived());
            check("memory not reserved for a forged packet, grew " + grown + " MB", grown < ForgedPackets.CLAIMED_SIZE / 2 >> 20);
            check("client can't set other values", !forbiddenSet);
            check("client sets only its own rage, up to 100, was " + highestRage, highestRage == 100);
            check("player visited twice", logins >= 2);
            if (admin != null) {
                check("admin packets arrived from an op", admin.allArrived());
                check("all of them had an effect, except " + admin.withEffect(false), admin.withEffect(false).isEmpty());
            }
            FixtureMod.finish(report, "dedicated");
            FixtureMod.serverReady(false);
            server.initiateShutdown();
        }
    }

    private void check(String what, boolean met) {
        report.add((met ? "OK    " : "ERROR ") + what);
    }

    private static long usedMemory() {
        System.gc();
        return Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
    }
}
