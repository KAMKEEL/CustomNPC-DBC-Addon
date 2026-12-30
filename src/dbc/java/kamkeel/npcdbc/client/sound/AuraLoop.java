package kamkeel.npcdbc.client.sound;

import kamkeel.npcdbc.data.SoundSource;
import net.minecraft.entity.Entity;

/** An aura's looping sound. It fades once the aura that plays it hasn't been spawned for a second. */
public final class AuraLoop extends ClientSound {
    private long played;

    private AuraLoop(SoundSource source) {
        super(source);
        setUp(this);
        played = entity.worldObj.getTotalWorldTime();
    }

    /** How every aura sound starts and fades. */
    public static void setUp(ClientSound sound) {
        SoundSource source = sound.soundSource;
        sound.setVolume(0.01f);
        source.maxVolume = 0.5f;
        source.fadeIn = true;
        source.range = 32;
        source.onlyOneCanExist = true;
        source.fadeFactor = 0.02f;
        source.key += ":AURA";
    }

    /** Call for every aura spawned; it starts the sound or keeps it going. */
    public static void play(Entity entity, String sound, boolean transforming) {
        if (sound == null || sound.isEmpty())
            return;
        for (ClientSound playing : SoundHandler.playingSounds.values()) {
            if (playing instanceof AuraLoop loop && loop.entity == entity && loop.soundSource.soundDir.equals(sound)
                && !loop.soundSource.fadeOut && loop.isPlaying()) {
                loop.played = entity.worldObj.getTotalWorldTime();
                return;
            }
        }
        AuraLoop loop = new AuraLoop(new SoundSource(sound, entity));
        if (transforming)
            loop.setVolume(0.2f);
        loop.setRepeat(true).play(false);
    }

    @Override
    public void update() {
        super.update();
        if (entity != null && entity.worldObj.getTotalWorldTime() - played > 20)
            soundSource.fadeOut = true;
    }
}
