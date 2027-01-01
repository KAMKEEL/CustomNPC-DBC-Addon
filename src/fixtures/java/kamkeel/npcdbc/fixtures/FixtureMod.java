package kamkeel.npcdbc.fixtures;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.common.MinecraftForge;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Also loads on a dedicated server, so nothing here may touch a client class.
 */
@Mod(modid = "npcdbcfixtures", name = "NPCDBC Fixtures", version = "1", dependencies = "required-after:npcdbc")
public class FixtureMod {

    public FixtureMod() {
        if (!System.getProperty("npcdbc.fixtures", "").isEmpty())
            Watchdog.start();
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        // mode:world,mode:world
        String entries = System.getProperty("npcdbc.fixtures", "");
        if (!entries.isEmpty() && event.getSide().isClient())
            GameClient.prepare();
        if (event.getSide().isServer())
            serverReady(false);
        if (entries.startsWith("formplay")) {
            // Runs without CustomNPC+ too, so the other runners may not load here either.
            if (event.getSide().isClient())
                FMLCommonHandler.instance().bus().register(new FormPlayRunner(entries.substring("formplay:".length())));
            return;
        }
        if (entries.startsWith("start")) {
            // The other runners need CustomNPC+, so none of their classes may load here.
            if (event.getSide().isClient())
                registerStartRunner(entries.substring("start:".length()));
            else
                FMLCommonHandler.instance().bus().register(new StartServerRunner());
            return;
        }
        if (entries.startsWith("editor")) {
            if (event.getSide().isClient())
                FMLCommonHandler.instance().bus().register(new EditorRunner(entries));
            return;
        }
        if (entries.startsWith("multi")) {
            if (event.getSide().isClient())
                FMLCommonHandler.instance().bus().register(new MultiClientRunner(entries.substring("multi:".length())));
            else
                FMLCommonHandler.instance().bus().register(new MultiServerRunner(entries.equals("multi-restart")));
            return;
        }
        if (entries.isEmpty())
            return;
        if (event.getSide().isClient())
            FMLCommonHandler.instance().bus().register(new ClientRunner(Arrays.asList(entries.split(","))));
        else
            FMLCommonHandler.instance().bus().register(new DedicatedRunner());
    }

    private static void registerStartRunner(String target) {
        StartRunner runner = new StartRunner(target);
        FMLCommonHandler.instance().bus().register(runner);
        MinecraftForge.EVENT_BUS.register(runner);
    }

    /** A file a client waits for, so that it can be started together with its server. */
    static void serverReady(boolean ready) {
        if (ready) {
            write(Collections.<String>emptyList(), "ready");
        } else {
            new File("fixture-reports", "ready.txt").delete();
            // Left by the test scripts after an earlier server
            new File("fixture-reports", "ended").delete();
        }
    }

    /** Replaces the report of an earlier run, which would hide a crash. */
    static void started(String name) {
        write(Collections.singletonList("ERROR the game stopped early"), name);
    }

    /**
     * Without the last line, the game stopped before the report was complete.
     */
    static void finish(List<String> report, String name) {
        Watchdog.finished();
        report.add("DONE  " + report.stream().filter(line -> line.startsWith("ERROR")).count() + " errors");
        write(report, name);
    }

    static void write(List<String> report, String name) {
        try {
            File file = new File("fixture-reports", name + ".txt");
            file.getParentFile().mkdirs();
            Files.write(file.toPath(), new ArrayList<>(report), StandardCharsets.UTF_8);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
