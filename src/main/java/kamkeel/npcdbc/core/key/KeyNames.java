package kamkeel.npcdbc.core.key;

import java.text.Normalizer;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * Turns names typed by people into the name part of a custom key.
 */
public final class KeyNames {
    private static final String WINDOWS_DEVICE = "(con|prn|aux|nul|com[0-9]|lpt[0-9])(\\..*)?";

    private KeyNames() {
    }

    /**
     * @param fallback used when nothing in the name can appear in a key, such as a name in Japanese
     */
    public static String from(String name, String fallback) {
        String plain = Normalizer.normalize(name.replaceAll("§.", ""), Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        String result = plain.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]+", "_").replaceAll("^[_.]+|[_.]+$", "");
        if (result.isEmpty())
            return fallback;
        // Windows cannot create files with these names, whatever their extension.
        return result.matches(WINDOWS_DEVICE) ? "_" + result : result;
    }

    /**
     * @return the custom key for the name, numbered from _2 up while it is taken
     */
    public static ResourceKey unique(String name, Predicate<ResourceKey> taken) {
        ResourceKey key = ResourceKey.custom(name);
        for (int i = 2; taken.test(key); i++)
            key = ResourceKey.custom(name + "_" + i);
        return key;
    }
}
