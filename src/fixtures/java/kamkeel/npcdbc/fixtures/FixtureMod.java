package kamkeel.npcdbc.fixtures;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import kamkeel.npcdbc.fixtures.crystal.FormKeysPanel;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;

/**
 * Also loads on a dedicated server, so nothing here may touch a client class.
 */
@Mod(modid = "npcdbcfixtures", name = "NPCDBC Fixtures", version = "1", dependencies = "required-after:npcdbc")
public class FixtureMod {

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        FormKeysPanel.register();
        // mode:world,mode:world
        String entries = System.getProperty("npcdbc.fixtures", "");
        if (entries.isEmpty())
            return;
        if (event.getSide().isClient())
            FMLCommonHandler.instance().bus().register(new ClientRunner(Arrays.asList(entries.split(","))));
        else
            FMLCommonHandler.instance().bus().register(new DedicatedRunner());
    }

    /**
     * Without the last line, the game stopped before the report was complete.
     */
    static void finish(List<String> report, String name) {
        report.add("DONE  " + report.stream().filter(line -> line.startsWith("ERROR")).count() + " errors");
        write(report, name);
    }

    static void write(List<String> report, String name) {
        try {
            File file = new File("fixture-reports", name + ".txt");
            file.getParentFile().mkdirs();
            Files.write(file.toPath(), report, StandardCharsets.UTF_8);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
