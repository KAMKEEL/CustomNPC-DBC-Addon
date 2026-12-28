package kamkeel.npcdbc.hook;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class HooksTest {
    @Test
    public void missingHooksAreNamed() {
        IllegalStateException error = assertThrows(IllegalStateException.class, () -> Hooks.requireAll(true));
        assertTrue(error.getMessage(), error.getMessage().contains("SERVER_VALUES, SOUND_PLAYER"));
    }

    @Test
    public void targetReplacesFallbackOnce() {
        Hook<String> hook = new Hook<>("TEST", false, "fallback");
        assertEquals("fallback", hook.get());
        hook.set("first");
        assertThrows(IllegalStateException.class, () -> hook.set("second"));
        assertEquals("first", hook.get());
    }
}
