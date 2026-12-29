package kamkeel.npcdbc.util;

/** The part of CustomNPC+'s ValueUtil that code without CustomNPC+ needs, with the same results. */
public final class ValueUtil {
    private ValueUtil() {
    }

    public static int clamp(int given, int min, int max) {
        return given < min ? min : Math.min(given, max);
    }

    public static float clamp(float given, float min, float max) {
        return given < min ? min : Math.min(given, max);
    }

    public static double clamp(double given, double min, double max) {
        return given < min ? min : Math.min(given, max);
    }

    public static byte clamp(byte given, byte min, byte max) {
        return (byte) clamp((int) given, min, max);
    }
}
