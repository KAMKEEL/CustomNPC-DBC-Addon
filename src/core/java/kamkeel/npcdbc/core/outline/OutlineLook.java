package kamkeel.npcdbc.core.outline;

/** What drawing an outline needs. Colors are RGB. */
public interface OutlineLook {
    int innerColor();

    int outerColor();

    float size();

    float speed();

    float noiseSize();

    float colorSmoothness();

    float colorInterpolation();

    float pulsingSpeed();
}
