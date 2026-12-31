package kamkeel.npcdbc.core.overlay;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.record.Field;
import kamkeel.npcdbc.core.record.Identified;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordType;
import kamkeel.npcdbc.core.record.RecordValues;
import kamkeel.npcdbc.core.record.SelectableBook;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** An overlay record: a 1.2.1 overlay chain. Its layers are drawn in order. */
public record RecordOverlay(RecordId id, ResourceKey key, String name, boolean enabled, List<OverlayLayer> layers,
                            Set<FacePart> hidden) implements Identified {
    /** DBC's face parts that an overlay can keep from being drawn, named as {@code FacePartData.Part}. */
    public enum FacePart {
        Eyebrows("EYEBROW"), EyeWhite("EYEBASE"), LeftEye("EYELEFT"), RightEye("EYERIGHT"), Nose("FACENOSE"),
        Mouth("FACEMOUTH");

        private final String dbcName;

        FacePart(String dbcName) {
            this.dbcName = dbcName;
        }

        /** What DBC calls the part when it draws it. */
        public String dbcName() {
            return dbcName;
        }
    }

    static final Field<String> NAME = Field.text("name");
    static final Field<Boolean> ENABLED = Field.flag("enabled", true);
    /** {@code hideEyebrows}, {@code hideNose} and so on, one each so that a child can change one. */
    static final List<Field<Boolean>> HIDES = Arrays.stream(FacePart.values())
        .map(part -> Field.flag("hide" + part.name(), false)).collect(Collectors.toList());
    static final Field<OverlayLayer.Part> PART = Field.choice("part", OverlayLayer.Part.ALL);
    static final Field<OverlayLayer.Coloring> COLOR_TYPE = Field.choice("colorType", OverlayLayer.Coloring.Custom);
    static final Field<Integer> COLOR = Field.color("color", 0xffffff);
    static final Field<Float> ALPHA = Field.decimal("alpha", 1, 0, 1);
    static final Field<String> TEXTURE = Field.text("texture", "");
    static final Field<Boolean> GLOW = Field.flag("glow", false);
    static final Field<String> SCRIPT = Field.text("script", "");
    private static final Field<String> FILE = Field.text("name", "");
    /** Names of script files, in order. */
    static final Field<List<String>> EXTERNAL_SCRIPTS = Field.list("externalScripts", entry -> entry.get(FILE));
    private static final Field<Long> TIME = Field.whole("time", 0);
    private static final Field<String> MESSAGE = Field.text("text", "");
    static final Field<List<LayerScript.Line>> CONSOLE = Field.list("console",
        entry -> new LayerScript.Line(entry.get(TIME), entry.get(MESSAGE)));
    static final Field<List<OverlayLayer>> LAYERS = Field.list("layers", layer -> new OverlayLayer(layer.id(),
        layer.get(PART), layer.get(COLOR_TYPE), layer.get(COLOR), layer.get(ALPHA), layer.get(TEXTURE),
        layer.get(GLOW), layer.get(ENABLED),
        new LayerScript(layer.get(SCRIPT), layer.get(EXTERNAL_SCRIPTS), layer.get(CONSOLE))));

    public static final RecordType<RecordOverlay> TYPE = RecordType.of(RecordOverlay::new, fields());

    public static final SelectableBook.Shelf<RecordOverlay> SHELF = new SelectableBook.Shelf<>(ContentKind.OVERLAY, "overlay", TYPE);

    private RecordOverlay(RecordValues values) {
        this(values.id(), values.key(), Objects.toString(values.get(NAME), values.key().toString()),
            values.get(ENABLED), values.get(LAYERS), hidden(values));
    }

    private static Field<?>[] fields() {
        List<Field<?>> fields = new ArrayList<>(Arrays.asList(NAME, ENABLED, LAYERS));
        fields.addAll(HIDES);
        return fields.toArray(new Field<?>[0]);
    }

    private static Set<FacePart> hidden(RecordValues values) {
        Set<FacePart> hidden = EnumSet.noneOf(FacePart.class);
        for (FacePart part : FacePart.values()) {
            if (values.get(HIDES.get(part.ordinal())))
                hidden.add(part);
        }
        return Collections.unmodifiableSet(hidden);
    }

    /** A texture path with {@code %b %f %e %n %m} replaced by the body, fur, eye, nose and mouth types. */
    public static String fillTexture(String texture, int body, int fur, int eyes, int nose, int mouth) {
        return texture.replace("%b", Integer.toString(body))
            .replace("%f", Integer.toString(fur))
            .replace("%e", Integer.toString(eyes))
            .replace("%n", Integer.toString(nose))
            .replace("%m", Integer.toString(mouth));
    }
}
