package kamkeel.npcdbc.core.aura;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.record.FieldDef;
import kamkeel.npcdbc.core.record.Filing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static kamkeel.npcdbc.core.aura.RecordAura.*;
import static kamkeel.npcdbc.core.record.FieldDef.*;

/** The rows of an aura's editor, named and limited as in 1.2.1's. */
public final class AuraDefs {
    public static final List<FieldDef> ALL;

    static {
        List<FieldDef> all = new ArrayList<>();
        add(all, "Aura", "",
            text("Name", NAME, 40),
            text("Menu Name", MENU_NAME, 40),
            flag("Overrides DBC forms", OVERRIDE_DBC_AURA),
            flag("Copy DBC Aura colors", COPY_SUPERFORM_COLORS),
            slot("Secondary Aura", ContentKind.AURA, SECONDARY_AURA),
            slot("Outline", ContentKind.OUTLINE, OUTLINE),
            flag("Outline always on", OUTLINE_ALWAYS_ON),
            select("3D Type", TYPE_3D, "None", "", "Base", "default", "SS God", "ssgod", "SS Blue", "ssb",
                "SS Blue Evo", "shinka", "SS Rose", "ssrose", "SS Rose Evo", "ssroseevo", "Golden Arco", "ultimate",
                "UI", "ui", "GoD", "godofdestruction"),
            select("2D Type", TYPE_2D, "None", "none", "Default", "default", "Base", "base", "SS God", "ssgod",
                "SS Blue", "ssb", "SS Blue Evo", "shinka", "SS Rose", "ssrose", "SS Rose Evo", "ssroseevo",
                "Golden Arco", "ultimate", "UI", "ui", "MUI", "mui", "GoD", "godofdestruction", "GoD Toppo",
                "godofdestructiontoppo", "Jiren", "jiren", "Kettle", "kettle"),
            color("Color 1", COLOR_1),
            color("Color 2", COLOR_2),
            color("Color 3", COLOR_3),
            integer("Alpha", ALPHA, -1, 255),
            number("Size", SIZE, 0.05, 10),
            integer("Speed", SPEED, -1, 10000),
            flag("Has Lightning", HAS_LIGHTNING),
            color("Lightning Color", LIGHTNING_COLOR),
            integer("Lightning Alpha", LIGHTNING_ALPHA, -1, 255),
            integer("Lightning Speed", LIGHTNING_SPEED, -1, 8),
            integer("Lightning Intensity", LIGHTNING_INTENSITY, -1, 8),
            flag("Has Kaioken", HAS_KAIOKEN),
            flag("Kaioken Override", KAIOKEN_OVERRIDES),
            color("Kaioken Color", KAIOKEN_COLOR),
            integer("Kaioken Alpha", KAIOKEN_ALPHA, -1, 255),
            number("Kaioken Size", KAIOKEN_SIZE, 0, 5),
            flag("Kettle Mode Enabled", KETTLE_MODE),
            flag("Only when charging", KETTLE_MODE_CHARGING),
            text("Sound", AURA_SOUND),
            text("Kaioken Sound", KAIOKEN_SOUND),
            // Nothing shows or sets the textures.
            hidden(TEXTURE_1), hidden(TEXTURE_2), hidden(TEXTURE_3));
        all.addAll(Filing.DEFS);
        ALL = Collections.unmodifiableList(all);
    }

    private AuraDefs() {
    }
}
