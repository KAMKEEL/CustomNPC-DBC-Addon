package kamkeel.npcdbc.core.record;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/** The fields of a kind of record, and the typed object made of them. One constant per type. */
public final class RecordType<T> {
    private final Function<RecordValues, T> factory;
    private final List<Field<?>> fields;

    private RecordType(Function<RecordValues, T> factory, List<Field<?>> fields) {
        this.factory = factory;
        this.fields = fields;
    }

    public static <T> RecordType<T> of(Function<RecordValues, T> factory, Field<?>... fields) {
        return new RecordType<>(factory, Collections.unmodifiableList(Arrays.asList(fields.clone())));
    }

    public List<Field<?>> fields() {
        return fields;
    }

    T create(RecordValues values) {
        return factory.apply(values);
    }
}
