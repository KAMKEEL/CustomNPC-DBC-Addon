package kamkeel.npcdbc.core.key;

import org.junit.Test;

import java.util.Locale;

import static org.junit.Assert.*;

public class ResourceKeyTest {
    @Test
    public void textRoundTrips() {
        for (String text : new String[]{"npcdbc:custom/super_form", "npcdbc:fruit_of_might", "other-mod:a/b.c/d"})
            assertEquals(text, ResourceKey.parse(text).toString());
    }

    @Test
    public void sameTextIsSameKey() {
        ResourceKey key = ResourceKey.custom("super_form");
        assertEquals(key, ResourceKey.parse("NPCDBC:Custom/Super_Form"));
        assertEquals(key.hashCode(), ResourceKey.parse("NPCDBC:Custom/Super_Form").hashCode());
        assertNotEquals(key, ResourceKey.of("other", "custom/super_form"));
    }

    @Test
    public void rejectsInvalidText() {
        String[] invalid = {null, "", ":", "npcdbc", "npcdbc:", ":form", "npcdbc/form", "a:b:c", "a:b c", "a:/b", "a:b/", "a:b//c", "a:é",
            "a:..", "a:../b", "a:b/../c", "a:b/.", "a:b./c", "..:x", ".:x", "a:form\n", "a:con", "a:b/aux.json", "nul:a"};
        for (String text : invalid)
            assertNull(text, ResourceKey.parse(text));
    }

    @Test
    public void dotsInsideASegmentAreAllowed() {
        assertNotNull(ResourceKey.parse("a:..b/c.d"));
        assertNotNull(ResourceKey.parse("a:console/com1_aura"));
    }

    @Test
    public void lengthIsLimited() {
        StringBuilder path = new StringBuilder("a");
        while (path.length() < ResourceKey.MAX_LENGTH - 3)
            path.append("/a");
        assertNotNull(ResourceKey.parse("b:" + path));
        while (path.length() < 100000)
            path.append("/a");
        assertNull(ResourceKey.parse("b:" + path));
    }

    @Test(expected = IllegalArgumentException.class)
    public void ofThrowsOnInvalidPath() {
        ResourceKey.of("npcdbc", "not valid");
    }

    @Test
    public void onlyOurCustomFolderIsCustom() {
        assertTrue(ResourceKey.custom("a").isCustom());
        assertFalse(ResourceKey.of("npcdbc", "fruit_of_might").isCustom());
        assertFalse(ResourceKey.of("other", "custom/a").isCustom());
    }

    @Test
    public void lowercaseIgnoresSystemLanguage() {
        Locale before = Locale.getDefault();
        try {
            Locale.setDefault(new Locale("tr"));
            assertEquals("npcdbc:custom/kid", ResourceKey.custom("KID").toString());
        } finally {
            Locale.setDefault(before);
        }
    }
}
