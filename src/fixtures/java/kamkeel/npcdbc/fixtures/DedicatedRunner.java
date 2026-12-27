package kamkeel.npcdbc.fixtures;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Reports what a dedicated server has in memory for the first player, and stops it after that player's second visit.
 */
public class DedicatedRunner {
    private static final int GIVE_UP_AFTER = 20 * 60 * 6;

    private final List<String> report = new ArrayList<>();
    private int ticks, joinedAt = -1, logins, emptyTicks;

    @SubscribeEvent
    public void login(PlayerEvent.PlayerLoggedInEvent event) {
        logins++;
        if (joinedAt < 0)
            joinedAt = ticks;
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END)
            return;
        MinecraftServer server = MinecraftServer.getServer();
        List<?> players = server.getConfigurationManager().playerEntityList;
        ticks++;
        // Replaces the report of an earlier run.
        if (ticks == 1)
            FixtureMod.write(Collections.singletonList("ERROR no player stayed long enough"), "dedicated");
        if (joinedAt >= 0 && ticks == joinedAt + 60 && !players.isEmpty()) {
            for (FixtureSteps.Step step : new FixtureSteps((EntityPlayerMP) players.get(0), report).forMode("reload"))
                step.run(report);
            report.addAll(SyncedContent.describe());
            FixtureMod.write(report, "dedicated");
        }
        emptyTicks = players.isEmpty() ? emptyTicks + 1 : 0;
        if (logins >= 2 && emptyTicks > 100 || ticks > GIVE_UP_AFTER)
            server.initiateShutdown();
    }
}
