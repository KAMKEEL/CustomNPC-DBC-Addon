package kamkeel.npcdbc.migration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Reads the NBT-JSON of CustomNPC+ into maps, lists, strings and boxed numbers. It reads what 1.2.1 reads the same
 * way, and also what 1.2.1 refuses with the whole file: {@code NaN}, infinite numbers, keys with a colon and strings
 * that end in a backslash. CustomNPC+'s own reader can't be used here.
 */
final class NbtText {
    private static final int MAX_DEPTH = 200;

    /** {@code lenient}: the file only reads that way, so 1.2.1 could not read it. */
    record Parsed(Map<String, Object> root, boolean lenient) {
    }

    private final String text;
    private final boolean lenient;
    private int at;

    private NbtText(String text, boolean lenient) {
        this.text = text;
        this.lenient = lenient;
    }

    /** @throws IllegalArgumentException if it is not a compound */
    static Parsed parse(String text) {
        String trimmed = text.startsWith("\uFEFF") ? text.substring(1) : text;
        trimmed = trimmed.trim();
        try {
            return new Parsed(new NbtText(trimmed, false).root(), false);
        } catch (IllegalArgumentException e) {
            try {
                return new Parsed(new NbtText(trimmed, true).root(), true);
            } catch (IllegalArgumentException again) {
                throw e;
            }
        }
    }

    private Map<String, Object> root() {
        if (!text.startsWith("{") || !text.endsWith("}"))
            throw error("Not between { and }");
        Map<String, Object> root = compound(0);
        if (at < text.length())
            throw error("More after the last }");
        return root;
    }

    private Map<String, Object> compound(int depth) {
        take('{');
        Map<String, Object> map = new LinkedHashMap<>();
        while (!next('}')) {
            String key = key();
            take(':');
            Object value = value(depth + 1);
            map.put(key, value == null ? "" : value);
            if (!next(','))
                break;
            take(',');
        }
        take('}');
        return map;
    }

    private String key() {
        if (next('"')) {
            int end = text.indexOf('"', at + 1);
            if (end < 0)
                throw error("A key does not end");
            String key = text.substring(at + 1, end);
            at = end + 1;
            skip();
            return key;
        }
        int end = text.indexOf(':', at);
        if (end < 0)
            throw error("Expected a key");
        String key = text.substring(at, end).trim();
        at = end;
        return key;
    }

    /** Null for nothing, as before a closing bracket. */
    private Object value(int depth) {
        if (depth > MAX_DEPTH)
            throw error("Nested too deep");
        if (next('{'))
            return compound(depth);
        if (next('['))
            return list(depth);
        if (next('"'))
            return string();
        return number();
    }

    private List<Object> list(int depth) {
        take('[');
        List<Object> list = new ArrayList<>();
        while (!next(']')) {
            Object value = value(depth + 1);
            if (value == null)
                break;
            list.add(value);
            if (!next(','))
                break;
            take(',');
        }
        take(']');
        return list;
    }

    /** Only quotes are escaped. As 1.2.1, this drops whitespace at the start. */
    private String string() {
        at++;
        skip();
        int start = at;
        while (at < text.length()) {
            if (text.charAt(at) == '"' && (at == start || text.charAt(at - 1) != '\\' || lenient && endsString(at))) {
                String value = text.substring(start, at).replace("\\\"", "\"");
                at++;
                skip();
                return value;
            }
            at++;
        }
        throw error("A string does not end");
    }

    /** Whether the quote is the last thing of a line of this format, as a closing quote is. */
    private boolean endsString(int quote) {
        int i = quote + 1;
        if (i < text.length() && text.charAt(i) == ',')
            i++;
        return i >= text.length() || text.charAt(i) == '\n' || text.charAt(i) == '\r';
    }

    private Object number() {
        int start = at;
        while (at < text.length() && ",]}".indexOf(text.charAt(at)) < 0)
            at++;
        String token = text.substring(start, at).trim().toLowerCase(Locale.ROOT);
        if (token.isEmpty() || token.contains("bytes]"))
            return null;
        try {
            String digits = token.substring(0, token.length() - 1);
            return switch (token.charAt(token.length() - 1)) {
                case 'd' -> Double.valueOf(decimal(digits));
                case 'f' -> Float.valueOf((float) decimal(digits));
                case 'b' -> Byte.valueOf(digits);
                case 's' -> Short.valueOf(digits);
                case 'l' -> Long.valueOf(digits);
                default -> token.contains(".") || token.contains("nan") || token.contains("infinity")
                    ? (Object) decimal(token) : (Object) Integer.valueOf(token);
            };
        } catch (NumberFormatException e) {
            throw error("Not a number: " + token);
        }
    }

    private static double decimal(String digits) {
        return switch (digits) {
            case "nan" -> Double.NaN;
            case "infinity" -> Double.POSITIVE_INFINITY;
            case "-infinity" -> Double.NEGATIVE_INFINITY;
            default -> Double.parseDouble(digits);
        };
    }

    private boolean next(char c) {
        skip();
        return at < text.length() && text.charAt(at) == c;
    }

    private void take(char c) {
        if (!next(c))
            throw error("Expected " + c);
        at++;
        skip();
    }

    private void skip() {
        while (at < text.length() && text.charAt(at) <= ' ')
            at++;
    }

    private IllegalArgumentException error(String what) {
        int line = 1;
        for (int i = 0; i < Math.min(at, text.length()); i++) {
            if (text.charAt(i) == '\n')
                line++;
        }
        return new IllegalArgumentException(what + " in line " + line);
    }
}
