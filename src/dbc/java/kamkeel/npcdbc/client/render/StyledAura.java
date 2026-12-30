package kamkeel.npcdbc.client.render;

import kamkeel.npcdbc.core.aura.RecordAura;

/** What DBC's aura entity can't hold on its own. A mixin adds it without CustomNPC+. */
public interface StyledAura {
    void npcdbc$style(float size, RecordAura.Lightning lightning);

    float npcdbc$size();

    /** Null if the aura has none. */
    RecordAura.Lightning npcdbc$lightning();

    int npcdbc$renderPass();
}
