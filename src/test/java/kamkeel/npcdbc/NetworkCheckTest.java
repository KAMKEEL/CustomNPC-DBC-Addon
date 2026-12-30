package kamkeel.npcdbc;

import cpw.mods.fml.relauncher.Side;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class NetworkCheckTest {

    private static Map<String, String> mods(String... idsAndVersions) {
        Map<String, String> mods = new HashMap<>();
        for (int i = 0; i < idsAndVersions.length; i += 2)
            mods.put(idsAndVersions[i], idsAndVersions[i + 1]);
        return mods;
    }

    @Test
    public void sameVersionOnly() {
        for (Side side : Side.values()) {
            assertTrue(CustomNpcPlusDBC.accepts(mods(CustomNpcPlusDBC.ID, CustomNpcPlusDBC.version), side));
            assertFalse(CustomNpcPlusDBC.accepts(mods(CustomNpcPlusDBC.ID, "0"), side));
        }
    }

    @Test
    public void withoutOurMod() {
        assertFalse(CustomNpcPlusDBC.accepts(mods(), Side.CLIENT));
        assertTrue(CustomNpcPlusDBC.accepts(mods(), Side.SERVER));
        assertFalse(CustomNpcPlusDBC.accepts(mods("jinryuudragonblockc", "1.4.85"), Side.SERVER));
    }
}
