package kamkeel.npcdbc;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import kamkeel.npcdbc.config.ConfigDBCGeneral;

/** Whether the records are live instead of the old content made with CustomNPC+. */
public final class ContentSystem {
    private static volatile boolean serverUsesRecords;

    private ContentSystem() {
    }

    public static boolean usesRecords() {
        return FMLCommonHandler.instance().getEffectiveSide().isClient() ? serverUsesRecords : configured();
    }

    /** What the config of this game says, for a server. */
    public static boolean configured() {
        String setting = ConfigDBCGeneral.CONTENT_SYSTEM.trim();
        return setting.equalsIgnoreCase("new") || !setting.equalsIgnoreCase("old") && !Loader.isModLoaded("customnpcs");
    }

    /** On a client, what the server it joined uses. */
    public static void received(boolean usesRecords) {
        serverUsesRecords = usesRecords;
    }
}
