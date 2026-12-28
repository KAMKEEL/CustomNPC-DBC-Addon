package kamkeel.npcdbc.standalone;

import org.junit.Test;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;

public class LinkTest {
    @Test
    public void classesLinkWithoutCustomNpcs() throws IOException {
        ClassLoader loader = getClass().getClassLoader();
        assertNull("CNPC+ must not be on this classpath", loader.getResource("noppes/npcs/CustomNpcs.class"));
        assertNull("main must not be on this classpath", loader.getResource("kamkeel/npcdbc/scripted/DBCEventHooks.class"));
        assertNull("Janino must not be on this classpath", loader.getResource("org/codehaus/janino/SimpleCompiler.class"));

        List<String> classes = ModuleClasses.all();
        assertFalse(classes.isEmpty());
        List<String> errors = classes.stream().map(name -> ModuleClasses.linkError(name, loader)).filter(Objects::nonNull).collect(Collectors.toList());
        assertEquals("", String.join("\n", errors));
    }
}
