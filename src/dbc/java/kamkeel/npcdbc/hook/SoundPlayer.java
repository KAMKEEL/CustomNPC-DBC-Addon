package kamkeel.npcdbc.hook;

import net.minecraft.entity.Entity;

public interface SoundPlayer {
    void play(String directory, Entity entity, boolean forOthers);
}
