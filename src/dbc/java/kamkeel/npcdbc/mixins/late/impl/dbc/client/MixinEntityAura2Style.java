package kamkeel.npcdbc.mixins.late.impl.dbc.client;

import JinRyuu.DragonBC.common.Npcs.EntityAura2;
import kamkeel.npcdbc.client.render.StyledAura;
import kamkeel.npcdbc.core.aura.RecordAura;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** Without CustomNPC+ only. */
@Mixin(value = EntityAura2.class, remap = false)
public class MixinEntityAura2Style implements StyledAura {
    @Shadow
    private int rendpass;
    @Unique
    private float npcdbc$size = 1;
    @Unique
    private RecordAura.Lightning npcdbc$lightning;

    @Override
    public void npcdbc$style(float size, RecordAura.Lightning lightning) {
        npcdbc$size = size;
        npcdbc$lightning = lightning;
    }

    @Override
    public float npcdbc$size() {
        return npcdbc$size;
    }

    @Override
    public RecordAura.Lightning npcdbc$lightning() {
        return npcdbc$lightning;
    }

    @Override
    public int npcdbc$renderPass() {
        return rendpass;
    }
}
