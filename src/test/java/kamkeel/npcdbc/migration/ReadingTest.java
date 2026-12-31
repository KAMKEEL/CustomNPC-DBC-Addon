package kamkeel.npcdbc.migration;

import kamkeel.npcdbc.core.record.EntryChange;
import kamkeel.npcdbc.core.record.Fields;
import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ReadingTest {
    private static Tag tag(String json, Report report) {
        return new Tag(NbtText.parse(json).root(), "file", report);
    }

    /** No 1.2.1 world has one: only code that reaches into an overlay can give it a script. */
    @Test
    public void overlayScriptsAreKept() {
        Report report = new Report();
        Tag rendering = tag("{\"hasOverlays\": 1b, \"overlayData\": {\"overlay0\": {\"type\": 1, \"colorType\": 0, \"color\": 5, "
            + "\"enabled\": 1b, \"texture\": \"t\", \"Script\": {\"ScriptUnitType\": \"janino\", "
            + "\"console\": [{\"Long\": 7L, \"String\": \"line\"}], \"externalScripts\": [{\"Line\": \"a.java\"}], "
            + "\"script\": \"return null;\"}}}}", report);
        Fields layer = OverlayConversion.convert(rendering, report).build().lists().get("layers").get(0).fields();
        rendering.reportUnread();

        assertEquals("return null;", layer.values().get("script").data());
        EntryChange external = layer.lists().get("externalScripts").get(0);
        assertEquals("a.java", external.fields().values().get("name").data());
        EntryChange console = layer.lists().get("console").get(0);
        assertEquals(7L, console.fields().values().get("time").data());
        assertEquals("line", console.fields().values().get("text").data());
        assertEquals("[]", report.lines().toString());
    }

    @Test
    public void aFieldNothingReadsIsReported() {
        Report report = new Report();
        Tag tag = tag("{\"menuName\": \"a\", \"key\": \"b\", \"inner\": {\"x\": 1}}", report);
        tag.text("menuName");
        tag.compound("inner");
        tag.reportUnread();
        assertEquals(2, report.of(Report.Kind.PASSED_OVER).size());
    }

    @Test
    public void readsWhat121Could() {
        Map<String, Object> read = NbtText.parse("\uFEFF{\"a\": 1b, \"b\": 2.5f, \"c\": [1,2], \"d:e\": \"say \\\"hi\\\"\","
            + " \"f\": NaNf}").root();
        assertEquals((byte) 1, read.get("a"));
        assertEquals(2.5f, read.get("b"));
        assertEquals("[1, 2]", read.get("c").toString());
        assertEquals("say \"hi\"", read.get("d:e"));
        assertTrue(Float.isNaN((Float) read.get("f")));
        assertFalse(NbtText.parse("{\"a\": \"b\"}").lenient());
        // As 1.2.1 writes it: every value ends its line.
        assertTrue(NbtText.parse("{\"a\": \"b\\\"\n}").lenient());
    }
}
