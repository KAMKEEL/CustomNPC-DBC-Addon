package kamkeel.npcdbc.core.key;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Permanent identity of a form, aura, outline or skill, written "namespace:path".
 */
public final class ResourceKey implements Comparable<ResourceKey> {
    public static final String NAMESPACE = "npcdbc";
    public static final String CUSTOM_PREFIX = "custom/";

    public static final int MAX_LENGTH = 200;

    // Keys become file paths, so this also refuses what Windows does: device names and a dot at the end.
    private static final Pattern SEGMENT = Pattern.compile("(?!(con|prn|aux|nul|com[0-9]|lpt[0-9])(\\.|$))[a-z0-9_.-]*[a-z0-9_-]");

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
     * @return the key, or null if the text is not a valid "namespace:path" of at most {@link #MAX_LENGTH} characters
     */
    public static ResourceKey parse(String text) {
        int split = text == null ? -1 : text.indexOf(':');
        return split < 0 ? null : create(text.substring(0, split), text.substring(split + 1));
    }

    private static ResourceKey create(String namespace, String path) {
        if (namespace == null || path == null || namespace.length() + path.length() >= MAX_LENGTH)
            return null;
        String lowerNamespace = namespace.toLowerCase(Locale.ROOT);
        String lowerPath = path.toLowerCase(Locale.ROOT);
        if (!isSegment(lowerNamespace))
            return null;
        for (String segment : lowerPath.split("/", -1))
            if (!isSegment(segment))
                return null;
        return new ResourceKey(lowerNamespace, lowerPath);
    }

    static boolean isSegment(String text) {
        return SEGMENT.matcher(text).matches();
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
