package kamkeel.npcdbc.client;

import java.time.Duration;
import java.time.Instant;

public class ClientConstants {
    public static final int MiddleRenderPass = 1684;
    public static boolean renderingOutline;
    public static boolean renderingGUI;
    public static boolean renderingArm;
    public static boolean renderingMajinSE;
    public static boolean renderingOozaru;
    public static Instant startTime;
    public static boolean renderingWorld;

    public static float getTimeSinceStart() {
        return Duration.between(startTime, Instant.now()).toMillis() / 1000f;
    }
}
