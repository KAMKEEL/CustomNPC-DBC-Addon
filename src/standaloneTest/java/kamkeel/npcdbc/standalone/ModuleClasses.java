package kamkeel.npcdbc.standalone;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

final class ModuleClasses {
    private ModuleClasses() {
    }

    /** Names of all classes in api, core and dbc. */
    static List<String> all() throws IOException {
        Stream<String> names = Stream.empty();
        for (String directory : System.getProperty("npcdbc.modules").split(File.pathSeparator)) {
            Path root = new File(directory).toPath();
            if (!Files.isDirectory(root))
                continue;
            try (Stream<Path> files = Files.walk(root)) {
                List<String> found = files.map(file -> root.relativize(file).toString().replace(File.separatorChar, '.'))
                    .filter(name -> name.endsWith(".class"))
                    .map(name -> name.substring(0, name.length() - ".class".length()))
                    .collect(Collectors.toList());
                names = Stream.concat(names, found.stream());
            }
        }
        return names.sorted().collect(Collectors.toList());
    }

    /** Runs the verifier and resolves every type in signatures, as the event bus and scripts do. Returns null if all is well. */
    static String linkError(String name, ClassLoader loader) {
        try {
            Class<?> type = Class.forName(name, false, loader);
            type.getDeclaredConstructors();
            type.getDeclaredFields();
            type.getDeclaredMethods();
            type.getMethods();
            return null;
        } catch (Throwable error) {
            Throwable cause = error;
            while (cause.getCause() != null)
                cause = cause.getCause();
            return name + ": " + error + (cause == error ? "" : ", caused by " + cause);
        }
    }
}
