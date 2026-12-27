package kamkeel.npcdbc.core.key;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Permanent identity of a form, aura, outline or skill, written "namespace:path".
 */
public final class ResourceKey implements Comparable<ResourceKey> {
    public static final String NAMESPACE = "npcdbc";
    public static final String CUSTOM_PREFIX = "custom/";

    private static final Pattern NAMESPACE_FORMAT = Pattern.compile("[a-z0-9_.-]+");
    // A segment made only of dots would escape the content folder once keys become file paths.
    private static final Pattern PATH_FORMAT = Pattern.compile("(?!\\.+(/|$))[a-z0-9_.-]+(/(?!\\.+(/|$))[a-z0-9_.-]+)*");

    private final String namespace;
    private final String path;

    private ResourceKey(String namespace, String path) {
        this.namespace = namespace;
        this.path = path;
    }

    /**
     * @throws IllegalArgumentException if either part is empty or has characters a key cannot hold
     */
    public static ResourceKey of(String namespace, String path) {
        ResourceKey key = create(namespace, path);
        if (key == null)
            throw new IllegalArgumentException("Invalid key: " + namespace + ":" + path);
        return key;
    }

    public static ResourceKey custom(String name) {
        return of(NAMESPACE, CUSTOM_PREFIX + name);
    }

    /**
     * @return the key, or null if the text is not a valid "namespace:path"
     */
    public static ResourceKey parse(String text) {
        int split = text == null ? -1 : text.indexOf(':');
        return split < 0 ? null : create(text.substring(0, split), text.substring(split + 1));
    }

    private static ResourceKey create(String namespace, String path) {
        if (namespace == null || path == null)
            return null;
        String lowerNamespace = namespace.toLowerCase(Locale.ROOT);
        String lowerPath = path.toLowerCase(Locale.ROOT);
        boolean valid = NAMESPACE_FORMAT.matcher(lowerNamespace).matches() && PATH_FORMAT.matcher(lowerPath).matches();
        return valid ? new ResourceKey(lowerNamespace, lowerPath) : null;
    }

    public String getNamespace() {
        return namespace;
    }

    public String getPath() {
        return path;
    }

    public boolean isCustom() {
        return namespace.equals(NAMESPACE) && path.startsWith(CUSTOM_PREFIX);
    }

    @Override
    public int compareTo(ResourceKey other) {
        int order = namespace.compareTo(other.namespace);
        return order != 0 ? order : path.compareTo(other.path);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ResourceKey && compareTo((ResourceKey) other) == 0;
    }

    @Override
    public int hashCode() {
        return 31 * namespace.hashCode() + path.hashCode();
    }

    @Override
    public String toString() {
        return namespace + ":" + path;
    }
}
