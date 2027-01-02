package kamkeel.npcdbc.fixtures;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import kamkeel.npcdbc.fixtures.editor.EditorHands;
import kamkeel.npcdbc.fixtures.editor.EditorTest;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import kamkeel.npcdbc.data.dbcdata.DBCData;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The editor trial in a fixture world: {@code editor:<world>} opens it for a person and leaves the game running,
 * {@code editortest:<world>} uses it by itself and closes the game.
 */
public class EditorRunner {
    private static final int MENU_DELAY = 20, SETTLE = 60;

    private final GameClient client = new GameClient();
    private final String mode, world;
    private final List<String> report = Collections.synchronizedList(new ArrayList<String>());
    private EditorTest test;
    private int menuTicks, joinedTicks, written;
    private boolean opened, finished;
    private volatile boolean dressed;

    EditorRunner(String entry) {
        String[] parts = entry.split(":");
        mode = parts[0];
        world = parts[1];
        Watchdog.watching(report, world + "-" + mode, Watchdog.STEP);
    }

    @SubscribeEvent
    public void clientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END)
            return;
        Minecraft mc = Minecraft.getMinecraft();
        if (finished) {
            if (mode.equals("editor"))
                // A person is using it, for as long as the run is allowed to take.
                Watchdog.alive(Watchdog.STEP);
            else if (GameClient.isInMenu() && ++menuTicks >= MENU_DELAY)
                mc.shutdown();
            return;
        }
        if (!opened) {
            if (GameClient.isInMenu() && ++menuTicks >= MENU_DELAY) {
                opened = true;
                mc.gameSettings.pauseOnLostFocus = false;
                client.open(world);
            }
            return;
        }
        client.retryOpening(world, mc.thePlayer != null, report);
        // The test leaves the world itself at its end.
        if ((test == null || !test.isDone()) && (mc.thePlayer == null || !dressed || ++joinedTicks < SETTLE))
            return;
        if (mode.equals("editor")) {
            new EditorHands();
            finish();
            return;
        }
        if (test == null)
            test = new EditorTest(report);
        if (report.size() != written) {
            written = report.size();
            FixtureMod.write(report, world + "-" + mode);
        }
        if (test.isDone()) {
            finish();
            menuTicks = 0;
            if (mc.theWorld != null)
                GameClient.leave();
        }
    }

    /** A Saiyan, so that every color of a draft can be seen. Once, in the fixture world's copy. */
    @SubscribeEvent
    public void serverTick(TickEvent.ServerTickEvent event) {
        MinecraftServer server = MinecraftServer.getServer();
        if (event.phase != TickEvent.Phase.END || dressed || server == null
            || server.getConfigurationManager().playerEntityList.isEmpty())
            return;
        EntityPlayer player = (EntityPlayer) server.getConfigurationManager().playerEntityList.get(0);
        Characters.wearOwnSkin(player, 1);
        // Something held would hide the arm
        Arrays.fill(player.inventory.mainInventory, null);
        player.inventoryContainer.detectAndSendChanges();
        DBCData data = DBCData.get(player);
        // The highest face choices a Saiyan has, which most races don't: the preview must not ask for their textures.
        data.DNS = data.DNS.substring(0, 36) + "040505" + data.DNS.substring(42);
        data.setOutline(-1);
        data.loadNBTData(true);
        dressed = true;
    }

    private void finish() {
        FixtureMod.finish(report, world + "-" + mode);
        finished = true;
    }
}
