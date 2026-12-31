package kamkeel.npcdbc.core.outline;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.record.Field;
import kamkeel.npcdbc.core.record.Filing;
import kamkeel.npcdbc.core.record.Identified;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordType;
import kamkeel.npcdbc.core.record.RecordValues;
import kamkeel.npcdbc.core.record.SelectableBook;

import java.util.Objects;

/** An outline record's settings. Defaults and limits are those of 1.2.1. */
public record RecordOutline(RecordId id, ResourceKey key, String name, String menuName, Filing filing,
                            int innerColor, float innerAlpha, int outerColor, float outerAlpha, float size,
                            float speed, float noiseSize, float colorSmoothness, float colorInterpolation,
                            float pulsingSpeed) implements OutlineLook, Identified {
    static final Field<String> NAME = Field.text("name");
    static final Field<String> MENU_NAME = Field.text("menuName", "§aNEW");
    static final Field<Integer> INNER_COLOR = Field.color("innerColor", 0x00ffff);
    static final Field<Integer> OUTER_COLOR = Field.color("outerColor", 0xffffff);
    static final Field<Float> INNER_ALPHA = Field.decimal("innerAlpha", 1, -Float.MAX_VALUE, Float.MAX_VALUE);
    static final Field<Float> OUTER_ALPHA = Field.decimal("outerAlpha", 1, -Float.MAX_VALUE, Float.MAX_VALUE);
    static final Field<Float> SIZE = Field.decimal("size", 1, 0, 5);
    static final Field<Float> SPEED = Field.decimal("speed", 1, 0, 50);
    static final Field<Float> NOISE_SIZE = Field.decimal("noiseSize", 1, 0, 50);
    static final Field<Float> COLOR_SMOOTHNESS = Field.decimal("colorSmoothness", 0.2f, 0, 1);
    static final Field<Float> COLOR_INTERPOLATION = Field.decimal("colorInterpolation", 0.55f, 0, 1);
    static final Field<Float> PULSING_SPEED = Field.decimal("pulsingSpeed", 0, 0, 50);

    public static final RecordType<RecordOutline> TYPE = RecordType.of(RecordOutline::new, Filing.and(NAME, MENU_NAME,
        INNER_COLOR, INNER_ALPHA, OUTER_COLOR, OUTER_ALPHA, SIZE, SPEED, NOISE_SIZE, COLOR_SMOOTHNESS,
        COLOR_INTERPOLATION, PULSING_SPEED));

    public static final SelectableBook.Shelf<RecordOutline> SHELF = new SelectableBook.Shelf<>(ContentKind.OUTLINE, "outline", TYPE);

    private RecordOutline(RecordValues values) {
        this(values.id(), values.key(), Objects.toString(values.get(NAME), values.key().toString()),
            values.get(MENU_NAME), Filing.read(values), values.get(INNER_COLOR), values.get(INNER_ALPHA),
            values.get(OUTER_COLOR), values.get(OUTER_ALPHA), values.get(SIZE), values.get(SPEED),
            values.get(NOISE_SIZE), values.get(COLOR_SMOOTHNESS), values.get(COLOR_INTERPOLATION),
            values.get(PULSING_SPEED));
    }
}
