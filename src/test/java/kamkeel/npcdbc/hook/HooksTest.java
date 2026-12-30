package kamkeel.npcdbc.hook;

import kamkeel.npcdbc.core.key.ContentKind;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class HooksTest {
    @Test
    public void missingHooksAreNamed() {
        IllegalStateException error = assertThrows(IllegalStateException.class, () -> Hooks.requireAll(true));
        assertTrue(error.getMessage(), error.getMessage().matches(".*SERVER_VALUES, .*MAY_REQUEST.*"));
    }

    @Test
    public void nobodyMayRequestWithoutHook() {
        assertFalse(Hooks.MAY_REQUEST.get().test(null));
    }

    @Test
    public void nobodyMayEditWithoutHook() {
        assertFalse(Hooks.MAY_EDIT.get().test(null, ContentKind.FORM));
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
