package kamkeel.npcdbc.fixtures;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.List;

/** Checks the first player who joins a dedicated server, and stops it when they leave. */
public class StartServerRunner {
    private static final int GIVE_UP_AFTER = 20 * 60 * 6;

    private final List<String> report = new ArrayList<>();
    private final StartChecks checks = new StartChecks(report);
    private int ticks, playedTicks, emptyTicks;
    private boolean stopping;

    StartServerRunner() {
        FixtureMod.started("start");
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || stopping)
            return;
        MinecraftServer server = MinecraftServer.getServer();
        ticks++;
        if (!server.getConfigurationManager().playerEntityList.isEmpty()) {
            if (++playedTicks == 60)
                checks.player(server);
        } else if (playedTicks > 0)
            emptyTicks++;
        if (emptyTicks > 100 || ticks > GIVE_UP_AFTER) {
            stopping = true;
            checks.check("a player stayed long enough", playedTicks >= 60 && emptyTicks > 0);
            checks.loadedClasses();
            FixtureMod.finish(report, "start");
            server.initiateShutdown();
        }
    }
}
