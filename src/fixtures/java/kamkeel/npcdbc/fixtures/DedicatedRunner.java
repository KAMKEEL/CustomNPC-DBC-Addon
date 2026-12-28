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
    private List<String> content;
    private long memory;
    private boolean stopping, forbiddenSet;
    private int highestRage;
    private final ForgedPackets forged = new ForgedPackets();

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
        if (ticks == 1) {
            forged.listen();
            FixtureMod.write(Collections.singletonList("ERROR no player stayed long enough"), "dedicated");
            // Differs from the defaults the client has, so it only matches if it was sent.
            CapsuleController.getInstance().capsuleCooldowns.get(Capsule.HP).put(99, 12345);
        }
        if (joinedAt >= 0 && ticks == joinedAt + 60 && !players.isEmpty()) {
            for (FixtureSteps.Step step : new FixtureSteps((EntityPlayerMP) players.get(0), report).forMode("reload"))
                step.run(report);
            content = SyncedContent.describe();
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
        if (!stopping && (logins >= 2 && emptyTicks > 100 || ticks > GIVE_UP_AFTER)) {
            stopping = true;
            long grown = (usedMemory() - memory) >> 20;
            check("forged packets arrived", forged.allArrived());
            check("content unchanged by forged packets", SyncedContent.describe().equals(content));
            check("memory not reserved for a forged packet, grew " + grown + " MB", grown < ForgedPackets.CLAIMED_SIZE / 2 >> 20);
            check("client can't set other values", !forbiddenSet);
            check("client sets only its own rage, up to 100, was " + highestRage, highestRage == 100);
            check("player visited twice", logins >= 2);
            FixtureMod.finish(report, "dedicated");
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
