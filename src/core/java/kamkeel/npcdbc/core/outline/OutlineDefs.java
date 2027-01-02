package kamkeel.npcdbc.core.outline;

import kamkeel.npcdbc.core.record.FieldDef;
import kamkeel.npcdbc.core.record.Filing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static kamkeel.npcdbc.core.outline.RecordOutline.*;
import static kamkeel.npcdbc.core.record.FieldDef.*;

/** The rows of an outline's editor, named as in 1.2.1's. */
public final class OutlineDefs {
    public static final List<FieldDef> ALL;

    static {
        List<FieldDef> all = new ArrayList<>();
        add(all, "Outline", "",
            text("Name", NAME, 40),
            text("Menu Name", MENU_NAME, 40),
            color("Color 1", INNER_COLOR),
            color("Color 2", OUTER_COLOR),
            number("Size", SIZE, 0, 5),
            number("Speed", SPEED, 0, 50),
            number("Noise Size", NOISE_SIZE, 0, 50),
            number("Color Smoothness", COLOR_SMOOTHNESS, 0, 1),
            number("Color Interpolation", COLOR_INTERPOLATION, 0, 1),
            number("Pulsing Speed", PULSING_SPEED, 0, 50),
            // 1.2.1's editor hides the alphas, which the shader ignores.
            hidden(INNER_ALPHA), hidden(OUTER_ALPHA));
        all.addAll(Filing.DEFS);
        ALL = Collections.unmodifiableList(all);
    }

    private OutlineDefs() {
    }
}
