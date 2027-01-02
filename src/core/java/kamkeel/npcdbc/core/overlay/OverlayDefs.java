package kamkeel.npcdbc.core.overlay;

import kamkeel.npcdbc.core.record.FieldDef;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static kamkeel.npcdbc.core.overlay.RecordOverlay.*;
import static kamkeel.npcdbc.core.record.FieldDef.*;

/** The rows of an overlay's editor, named as in 1.2.1's list of overlays inside a form. */
public final class OverlayDefs {
    public static final List<FieldDef> ALL;

    static {
        List<FieldDef> all = new ArrayList<>();
        add(all, "Overlay", "",
            text("Name", NAME, 40),
            flag("Enabled", ENABLED));
        for (RecordOverlay.FacePart part : RecordOverlay.FacePart.values())
            add(all, "Overlay", "Hidden face parts", flag(part.name(), HIDES.get(part.ordinal())));
        add(all, "Overlay", "", list("Layers", LAYERS,
            text("Texture", TEXTURE),
            select("Type", PART, names(OverlayLayer.Part.values())),
            flag("Glow", GLOW),
            select("Color", COLOR_TYPE, names(OverlayLayer.Coloring.values())),
            color("Custom color", COLOR),
            number("Alpha", ALPHA, 0, 1),
            flag("Enabled", ENABLED),
            // Kept from 1.2.1, which no editor of 2.0 shows while nothing runs scripts.
            hidden(SCRIPT),
            list("External scripts", EXTERNAL_SCRIPTS, text("File", FILE)).hide(),
            list("Console", CONSOLE, text("Text", MESSAGE), hidden(TIME)).hide()));
        ALL = Collections.unmodifiableList(all);
    }

    private OverlayDefs() {
    }

    /** Each as its own label and value. */
    private static String[] names(Enum<?>[] values) {
        String[] names = new String[values.length * 2];
        for (int i = 0; i < values.length; i++)
            names[i * 2] = names[i * 2 + 1] = values[i].name();
        return names;
    }
}
