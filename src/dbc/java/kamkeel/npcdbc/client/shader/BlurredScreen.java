package kamkeel.npcdbc.client.shader;

/** A screen that blurs the world behind it. */
public interface BlurredScreen {
    boolean isBlurEnabled();

    float getBlurIntensity();
}
