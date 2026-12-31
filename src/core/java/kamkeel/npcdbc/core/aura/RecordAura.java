package kamkeel.npcdbc.core.aura;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.outline.RecordOutline;
import kamkeel.npcdbc.core.record.Field;
import kamkeel.npcdbc.core.record.Filing;
import kamkeel.npcdbc.core.record.Identified;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordType;
import kamkeel.npcdbc.core.record.RecordValues;
import kamkeel.npcdbc.core.record.SelectableBook;

import java.util.Objects;

/**
 * An aura record's settings, named as in 1.2.1's files, with the values of a new aura there. A color, alpha, speed
 * or lightning intensity of -1 is unset.
 */
public record RecordAura(RecordId id, ResourceKey key, String name, String menuName, Filing filing, Shape shape, Lightning lightning, Kaioken kaioken,
                         Sound sound, RecordOutline outline, boolean outlineAlwaysOn, RecordId secondaryAura) implements Identified {
    /** {@code type} and {@code type2D} are the names of DBC's aura types; an unknown one counts as the default. */
    public record Shape(String type, String type2D, String texture1, String texture2, String texture3, int color1,
                        int color2, int color3, int alpha, int speed, float size, boolean copyDBCSuperformColors,
                        boolean overrideDBCAura, boolean kettleModeCharging, boolean kettleMode) {
    }

    public record Lightning(boolean enabled, int color, int alpha, int speed, int intensity) {
    }

    public record Kaioken(boolean enabled, boolean overrides, int color, int alpha, float size) {
    }

    public record Sound(String aura, String kaioken) {
    }

    static final Field<String> NAME = Field.text("name");
    static final Field<String> MENU_NAME = Field.text("menuName", "§aNEW");
    static final Field<String> TYPE_3D = Field.text("type", "default");
    static final Field<String> TYPE_2D = Field.text("type2D", "default");
    static final Field<String> TEXTURE_1 = Field.text("texture1", "");
    static final Field<String> TEXTURE_2 = Field.text("texture2", "");
    static final Field<String> TEXTURE_3 = Field.text("texture3", "");
    static final Field<Integer> COLOR_1 = Field.color("color1", -1);
    static final Field<Integer> COLOR_2 = Field.color("color2", -1);
    static final Field<Integer> COLOR_3 = Field.color("color3", -1);
    static final Field<Integer> ALPHA = Field.integer("alpha", -1, -1, 255);
    static final Field<Integer> SPEED = Field.integer("speed", -1, -1, Integer.MAX_VALUE);
    static final Field<Float> SIZE = Field.decimal("size", 1, 0.05f, 10);
    static final Field<Boolean> COPY_SUPERFORM_COLORS = Field.flag("copyDBCSuperformColors", false);
    static final Field<Boolean> OVERRIDE_DBC_AURA = Field.flag("overrideDBCAura", false);
    static final Field<Boolean> KETTLE_MODE_CHARGING = Field.flag("kettleModeCharging", false);
    static final Field<Boolean> KETTLE_MODE = Field.flag("kettleMode", false);
    static final Field<Boolean> HAS_LIGHTNING = Field.flag("hasLightning", false);
    static final Field<Integer> LIGHTNING_COLOR = Field.color("lightningColor", -1);
    static final Field<Integer> LIGHTNING_ALPHA = Field.integer("lightningAlpha", -1, -1, 255);
    static final Field<Integer> LIGHTNING_SPEED = Field.integer("lightningSpeed", -1, -1, Integer.MAX_VALUE);
    static final Field<Integer> LIGHTNING_INTENSITY = Field.integer("lightningIntensity", -1, -1, 8);
    static final Field<Boolean> HAS_KAIOKEN = Field.flag("kaiokenOn", true);
    static final Field<Boolean> KAIOKEN_OVERRIDES = Field.flag("kaiokenOverrides", true);
    static final Field<Integer> KAIOKEN_COLOR = Field.color("kaiokenColor", -1);
    static final Field<Integer> KAIOKEN_ALPHA = Field.integer("kaiokenAlpha", -1, -1, 255);
    static final Field<Float> KAIOKEN_SIZE = Field.decimal("kaiokenSize", 1, 0, 10);
    static final Field<String> AURA_SOUND = Field.text("auraSound", "jinryuudragonbc:DBC.aura");
    static final Field<String> KAIOKEN_SOUND = Field.text("kaiokenSound", "");
    static final Field<RecordOutline> OUTLINE = Field.embed("outline", ContentKind.OUTLINE, RecordOutline.TYPE);
    static final Field<Boolean> OUTLINE_ALWAYS_ON = Field.flag("outlineAlwaysOn", false);
    static final Field<RecordId> SECONDARY_AURA = Field.reference("secondaryAura");

    public static final RecordType<RecordAura> TYPE = RecordType.of(RecordAura::new, Filing.and(NAME, MENU_NAME, TYPE_3D, TYPE_2D, TEXTURE_1,
        TEXTURE_2, TEXTURE_3, COLOR_1, COLOR_2, COLOR_3, ALPHA, SPEED, SIZE, COPY_SUPERFORM_COLORS, OVERRIDE_DBC_AURA,
        KETTLE_MODE_CHARGING, KETTLE_MODE, HAS_LIGHTNING, LIGHTNING_COLOR, LIGHTNING_ALPHA, LIGHTNING_SPEED,
        LIGHTNING_INTENSITY, HAS_KAIOKEN, KAIOKEN_OVERRIDES, KAIOKEN_COLOR, KAIOKEN_ALPHA, KAIOKEN_SIZE, AURA_SOUND,
        KAIOKEN_SOUND, OUTLINE, OUTLINE_ALWAYS_ON, SECONDARY_AURA));

    public static final SelectableBook.Shelf<RecordAura> SHELF = new SelectableBook.Shelf<>(ContentKind.AURA, "aura", TYPE);

    private RecordAura(RecordValues values) {
        this(values.id(), values.key(), Objects.toString(values.get(NAME), values.key().toString()),
            values.get(MENU_NAME), Filing.read(values),
            new Shape(values.get(TYPE_3D), values.get(TYPE_2D), values.get(TEXTURE_1), values.get(TEXTURE_2),
                values.get(TEXTURE_3), values.get(COLOR_1), values.get(COLOR_2), values.get(COLOR_3), values.get(ALPHA),
                values.get(SPEED), values.get(SIZE), values.get(COPY_SUPERFORM_COLORS), values.get(OVERRIDE_DBC_AURA),
                values.get(KETTLE_MODE_CHARGING), values.get(KETTLE_MODE)),
            new Lightning(values.get(HAS_LIGHTNING), values.get(LIGHTNING_COLOR), values.get(LIGHTNING_ALPHA),
                values.get(LIGHTNING_SPEED), values.get(LIGHTNING_INTENSITY)),
            new Kaioken(values.get(HAS_KAIOKEN), values.get(KAIOKEN_OVERRIDES), values.get(KAIOKEN_COLOR),
                values.get(KAIOKEN_ALPHA), values.get(KAIOKEN_SIZE)),
            new Sound(values.get(AURA_SOUND), values.get(KAIOKEN_SOUND)), values.get(OUTLINE),
            values.get(OUTLINE_ALWAYS_ON), values.get(SECONDARY_AURA));
    }
}
