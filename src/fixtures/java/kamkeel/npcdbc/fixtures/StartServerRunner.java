package kamkeel.npcdbc.fixtures;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Checks the first player who joins a dedicated server, and stops it when they leave. */
public class StartServerRunner {
    private static final int GIVE_UP_AFTER = 20 * 60 * 6, FIRST_LOGIN = 20 * 300;

    private final List<String> report = Collections.synchronizedList(new ArrayList<String>());
    private final StartChecks checks = new StartChecks(report);
    private int ticks, playedTicks, emptyTicks;
    private boolean stopping;

    StartServerRunner() {
        FixtureMod.started("start");
        Watchdog.watching(report, "start", Watchdog.STEP);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || stopping)
            return;
        MinecraftServer server = MinecraftServer.getServer();
        if (++ticks == 1)
            FixtureMod.serverReady(true);
        Watchdog.alive(Watchdog.STEP);
        if (!server.getConfigurationManager().playerEntityList.isEmpty()) {
            if (playedTicks == 0)
                Watchdog.progress("a player joined", Watchdog.STEP);
            if (++playedTicks == 60)
                checks.player(server);
        } else if (playedTicks > 0)
            emptyTicks++;
        if (emptyTicks > 100 || playedTicks == 0 && ticks > FIRST_LOGIN || ticks > GIVE_UP_AFTER) {
            stopping = true;
            checks.check("a player stayed long enough", playedTicks >= 60 && emptyTicks > 0);
            checks.loadedClasses();
            FixtureMod.finish(report, "start");
            FixtureMod.serverReady(false);
            server.initiateShutdown();
        }
    }
}
