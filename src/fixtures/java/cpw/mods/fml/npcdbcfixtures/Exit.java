package cpw.mods.fml.npcdbcfixtures;

import cpw.mods.fml.common.FMLCommonHandler;

/**
 * FML's security manager lets the game be ended only if the caller of {@code exitJava} is in a package of FML, so this
 * class is in one.
 */
public final class Exit {
    private Exit() {
    }

    /** Halts, so nothing is saved. */
    public static void halt() {
        FMLCommonHandler.instance().exitJava(1, true);
    }
}
