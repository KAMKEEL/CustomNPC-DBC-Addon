package kamkeel.npcdbc.core.key;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;

public class KeyNamesTest {
    private static void assertName(String expected, String name) {
        assertEquals(expected, KeyNames.from(name, "form_12"));
        ResourceKey.custom(expected);
    }

    @Test
    public void readableNamesStayReadable() {
        assertName("super_saiyan_4", "Super Saiyan 4");
        assertName("evolucao_maxima", "Evolução Máxima");
        assertName("golden", "§6§lGolden");
        assertName("r_d", "R&D");
        assertName("v1.5-beta", "v1.5-beta");
    }

    @Test
    public void edgesAreTrimmed() {
        assertName("form", " __form__ ");
        assertName("form", "../form.");
    }

    @Test
    public void namesWithNothingUsableUseTheFallback() {
        for (String name : new String[]{"", "   ", "超サイヤ人", "§a", "...", "!?"})
            assertName("form_12", name);
    }

    @Test
    public void windowsDeviceNamesAreAvoided() {
        assertName("_con", "CON");
        assertName("_nul.old", "nul.old");
        assertName("com1_aura", "COM1 aura");
        assertName("console", "console");
    }

    @Test
    public void takenNamesAreNumbered() {
        Set<ResourceKey> taken = new HashSet<>(Arrays.asList(ResourceKey.custom("a"), ResourceKey.custom("a_2")));
        assertEquals(ResourceKey.custom("a_3"), KeyNames.unique("a", taken::contains));
        assertEquals(ResourceKey.custom("b"), KeyNames.unique("b", taken::contains));
    }
}
