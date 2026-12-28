package kamkeel.npcdbc.standalone;

import com.llamalad7.mixinextras.MixinExtrasBootstrap;
import kamkeel.npcdbc.mixins.early.NPCDBCEarlyMixins;
import kamkeel.npcdbc.mixins.late.NPCDBCLateMixins;
import net.minecraft.launchwrapper.ITweaker;
import net.minecraft.launchwrapper.Launch;
import net.minecraft.launchwrapper.LaunchClassLoader;
import org.junit.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.launch.MixinBootstrap;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.net.MalformedURLException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

/**
 * Applies every mixin of the dbc module to the real classes, without starting the game.
 * OptiFine's classes are not here, so its mixins are only tested in the game.
 * LaunchWrapper keeps this package out of the class loader that applies mixins, so no class under test may be in it.
 */
public class MixinTest {
    private static final Path CONFIGS = new File("mixin-configs").toPath();
    private static final List<String> CONFIG_NAMES = new ArrayList<>();
    private static final Set<String> TARGETS = new TreeSet<>();
    private static final Set<String> NAMES = new TreeSet<>();
    private static final List<String> ERRORS = new ArrayList<>();
    private static int checked;

    @Test
    public void mixinsApplyWithoutCustomNpcs() throws IOException {
        Files.createDirectories(CONFIGS);
        for (String kind : new String[]{"early", "late"}) {
            String root = "kamkeel.npcdbc.mixins." + kind + ".impl";
            List<String> mixins = ModuleClasses.all().stream().filter(name -> name.startsWith(root + ".") && !name.contains("$") && !name.contains(".optifine.")).collect(Collectors.toList());
            assertFalse("No mixins in " + root, mixins.isEmpty());
            for (String mixin : mixins) {
                TARGETS.addAll(targetsOf(mixin));
                NAMES.add(mixin.substring(root.length() + 1));
            }
            String list = mixins.stream().map(name -> '"' + name.substring(root.length() + 1) + '"').collect(Collectors.joining(","));
            String config = "test." + kind + ".json";
            Files.write(CONFIGS.resolve(config), ("{\"required\":true,\"package\":\"" + root + "\",\"target\":\"@env(DEFAULT)\",\"compatibilityLevel\":\"JAVA_8\",\"mixins\":[" + list + "],\"injectors\":{\"defaultRequire\":1}}").getBytes(StandardCharsets.UTF_8));
            CONFIG_NAMES.add(config);
        }

        Launch.main(new String[]{"--tweakClass", Tweaker.class.getName()});
        assertEquals("", String.join("\n", ERRORS));
        assertEquals(TARGETS.size(), checked);
    }

    private static List<String> targetsOf(String mixin) throws IOException {
        ClassNode node = new ClassNode();
        try (InputStream bytes = MixinTest.class.getResourceAsStream("/" + mixin.replace('.', '/') + ".class")) {
            new ClassReader(bytes).accept(node, ClassReader.SKIP_CODE);
        }
        List<String> targets = new ArrayList<>();
        for (AnnotationNode annotation : node.invisibleAnnotations) {
            if (!annotation.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;"))
                continue;
            for (int i = 0; i < annotation.values.size(); i += 2) {
                if (annotation.values.get(i).equals("value") || annotation.values.get(i).equals("targets"))
                    for (Object target : (List<?>) annotation.values.get(i + 1))
                        targets.add(target instanceof Type ? ((Type) target).getClassName() : target.toString().replace('/', '.'));
            }
        }
        return targets;
    }

    public static class Tweaker implements ITweaker {
        @Override
        public void acceptOptions(List<String> args, File gameDir, File assetsDir, String profile) {
        }

        @Override
        public void injectIntoClassLoader(LaunchClassLoader loader) {
            try {
                loader.addURL(CONFIGS.toUri().toURL());
            } catch (MalformedURLException e) {
                throw new IllegalStateException(e);
            }
            MixinBootstrap.init();
            MixinEnvironment.getDefaultEnvironment().setSide(MixinEnvironment.Side.CLIENT);
            MixinExtrasBootstrap.init();
            CONFIG_NAMES.forEach(Mixins::addConfiguration);
        }

        @Override
        public String getLaunchTarget() {
            return Target.class.getName();
        }

        @Override
        public String[] getLaunchArguments() {
            return new String[0];
        }
    }

    public static class Target {
        public static void main(String[] args) throws ClassNotFoundException {
            for (String target : TARGETS) {
                checked++;
                String error = ModuleClasses.linkError(target, Launch.classLoader);
                if (error != null)
                    ERRORS.add(error);
                else if (!isMixed(Class.forName(target, false, Launch.classLoader)))
                    ERRORS.add(target + ": no mixin was applied");
            }
            NAMES.removeAll(new NPCDBCEarlyMixins().getMixins());
            List<String> late = new NPCDBCLateMixins().getMixins(Collections.emptySet());
            for (String mixin : late)
                if (!NAMES.remove(mixin))
                    ERRORS.add(mixin + " is selected without CNPC+, but isn't in dbc");
            NAMES.forEach(mixin -> ERRORS.add(mixin + " is in dbc, but isn't selected without CNPC+"));
        }

        private static boolean isMixed(Class<?> type) {
            for (Method method : type.getDeclaredMethods())
                for (Annotation annotation : method.getAnnotations())
                    if (annotation.annotationType().getName().endsWith(".MixinMerged"))
                        return true;
            return false;
        }
    }
}
