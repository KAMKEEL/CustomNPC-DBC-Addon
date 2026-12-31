package kamkeel.npcdbc.core.overlay;

import java.util.List;

/**
 * A 1.2.1 overlay's Janino script, kept as saved: nothing runs it yet. {@code console} is what 1.2.1 logged for it,
 * by time.
 */
public record LayerScript(String source, List<String> externalScripts, List<Line> console) {
    public record Line(long time, String text) {
    }
}
