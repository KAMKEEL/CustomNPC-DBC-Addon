package kamkeel.npcdbc.core.record;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Where 1.2.1 filed a form, aura or outline: its category, "" for none, and CustomNPC+'s tags. Kept for editors;
 * nothing reads them yet.
 */
public record Filing(String category, Set<UUID> tags) {
    private static final Field<String> CATEGORY = Field.text("category", "");
    /** One entry per tag, with the tag's UUID as its ID, so that a child can add or remove one. */
    private static final Field<List<String>> TAGS = Field.list("tags", Field.Entry::id);
    public static final List<Field<?>> FIELDS = Collections.unmodifiableList(Arrays.asList(CATEGORY, TAGS));

    /** No editor shows them while tags wait for a design. */
    public static final List<FieldDef> DEFS = Collections.unmodifiableList(Arrays.asList(FieldDef.hidden(CATEGORY),
        FieldDef.list("Tags", TAGS).hide()));

    public static Filing read(RecordValues values) {
        Set<UUID> tags = new LinkedHashSet<>();
        for (String tag : values.get(TAGS)) {
            try {
                tags.add(UUID.fromString(tag));
            } catch (IllegalArgumentException e) {
                // 1.2.1 skips one it can't read.
            }
        }
        return new Filing(values.get(CATEGORY), Collections.unmodifiableSet(tags));
    }

    /** A type's own fields and these. */
    public static Field<?>[] and(Field<?>... own) {
        List<Field<?>> fields = new ArrayList<>(Arrays.asList(own));
        fields.addAll(FIELDS);
        return fields.toArray(new Field<?>[0]);
    }
}
