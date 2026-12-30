package kamkeel.npcdbc.core.record;

import java.util.Objects;

/** A value and how to read it. Numbers are held as Long or Double. */
public final class Value {
    public enum Kind {
        CONSTANT, COLOR, REFERENCE,
        /** Reserved: kept as written, nothing evaluates it yet. */
        FORMULA,
        /** Reserved, as {@link #FORMULA}. */
        EASING
    }

    private final Kind kind;
    private final Object data;

    private Value(Kind kind, Object data) {
        this.kind = kind;
        this.data = data;
    }

    public static Value constant(Object data) {
        if (data instanceof Boolean || data instanceof String || data instanceof Long)
            return new Value(Kind.CONSTANT, data);
        if (data instanceof Integer || data instanceof Short || data instanceof Byte)
            return new Value(Kind.CONSTANT, ((Number) data).longValue());
        if (data instanceof Double || data instanceof Float) {
            double number = ((Number) data).doubleValue();
            if (Double.isNaN(number) || Double.isInfinite(number))
                throw new IllegalArgumentException("Not a finite number: " + number);
            return new Value(Kind.CONSTANT, number);
        }
        throw new IllegalArgumentException("Not a constant: " + data);
    }

    public static Value color(int rgb) {
        return new Value(Kind.COLOR, (long) rgb);
    }

    /** A link such as the next form. It is looked up on each use and is not inherited through. */
    public static Value reference(RecordId target) {
        return new Value(Kind.REFERENCE, Objects.requireNonNull(target));
    }

    public static Value reserved(Kind kind, String source) {
        if (kind != Kind.FORMULA && kind != Kind.EASING)
            throw new IllegalArgumentException(kind + " is not reserved");
        return new Value(kind, Objects.requireNonNull(source));
    }

    public Kind kind() {
        return kind;
    }

    public Object data() {
        return data;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Value && kind == ((Value) other).kind && data.equals(((Value) other).data);
    }

    @Override
    public int hashCode() {
        return 31 * kind.hashCode() + data.hashCode();
    }

    @Override
    public String toString() {
        return kind.name().toLowerCase(java.util.Locale.ROOT) + " " + data;
    }
}
