package kamkeel.npcdbc.migration;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** The files of a 1.2.1 world. They are only ever read. */
final class OldWorld {
    final Path folder;
    final Path customNpcs;
    private final Report report;

    OldWorld(Path folder, Report report) {
        this.folder = folder;
        this.customNpcs = folder.resolve("customnpcs");
        this.report = report;
    }

    /** As the report names a file. */
    String name(Path file) {
        return folder.relativize(file).toString().replace('\\', '/');
    }

    /** The files and folders in a folder, in a fixed order. */
    List<Path> list(Path directory) {
        List<Path> files = new ArrayList<>();
        if (Files.isDirectory(directory)) {
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(directory)) {
                stream.forEach(files::add);
            } catch (IOException e) {
                report.skipped(name(directory), "can't be listed: " + e);
            }
        }
        Collections.sort(files);
        return files;
    }

    /** An NBT-JSON file, or null and reported. */
    Tag json(Path file) {
        String name = name(file);
        try {
            NbtText.Parsed parsed = NbtText.parse(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
            if (parsed.lenient())
                report.repaired(name, "1.2.1 could not read it: a string in it ends in a backslash");
            return new Tag(parsed.root(), name, report);
        } catch (IOException | IllegalArgumentException e) {
            report.skipped(name, "damaged: " + e.getMessage());
            return null;
        }
    }

    /** A gzipped NBT file, or null if it is missing or damaged, which is reported. */
    Tag binary(Path file) {
        if (!Files.exists(file))
            return null;
        String name = name(file);
        try {
            Map<String, Object> root = NbtBinary.read(Files.readAllBytes(file));
            return new Tag(root, name, report);
        } catch (IOException | RuntimeException e) {
            report.skipped(name, "damaged: " + e.getMessage());
            return null;
        }
    }
}
