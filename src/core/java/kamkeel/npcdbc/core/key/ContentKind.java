package kamkeel.npcdbc.core.key;

import java.util.Locale;

/**
 * Keys are unique only within one kind.
 */
public enum ContentKind {
    FORM, AURA, OUTLINE, SKILL, OVERLAY;

    public String getName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
