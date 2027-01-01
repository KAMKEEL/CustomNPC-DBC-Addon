package kamkeel.npcdbc.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import java.io.IOException;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileVisitOption;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** JSON files as the trees the codecs use: whole numbers arrive as Long, others as Double. */
final class JsonFiles {
    /** Far more than a record needs, and far less than the stack holds. */
    private static final int MAX_DEPTH = 100;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private JsonFiles() {
    }

    /** Every {@code .json} file below the folder, in a fixed order. */
    static List<Path> list(Path folder, Consumer<String> report) {
        List<Path> files = new ArrayList<>();
        if (Files.notExists(folder))
            return files;
        try {
            Files.walkFileTree(folder, EnumSet.of(FileVisitOption.FOLLOW_LINKS), Integer.MAX_VALUE, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                    if (file.getFileName().toString().endsWith(".json"))
                        files.add(file);
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFileFailed(Path file, IOException e) {
                    report.accept("Can't read " + file + ": " + e);
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            report.accept("Can't read " + folder + ": " + e);
        }
        Collections.sort(files);
        return files;
    }

    /** @throws IOException if the file can't be read or is not one complete JSON value */
    static Object read(Path file) throws IOException {
        String text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(Files.readAllBytes(file))).toString();
        // Some Windows editors start a file with a byte order mark.
        if (text.startsWith("\uFEFF"))
            text = text.substring(1);
        try (JsonReader in = new JsonReader(new StringReader(text))) {
            Object tree = next(in, 0);
            if (in.peek() != JsonToken.END_DOCUMENT)
                throw new IOException("More than one value");
            return tree;
        } catch (IllegalStateException | NumberFormatException e) {
            throw new IOException(e.getMessage(), e);
        }
    }

    private static Object next(JsonReader in, int depth) throws IOException {
        if (depth > MAX_DEPTH)
            throw new IOException("Nested too deep");
        switch (in.peek()) {
            case BEGIN_OBJECT:
                Map<String, Object> map = new LinkedHashMap<>();
                in.beginObject();
                while (in.hasNext()) {
                    String name = in.nextName();
                    // Keeping one of two would lose the other at the next save.
                    if (map.put(name, next(in, depth + 1)) != null)
                        throw new IOException("Twice in one object: " + name);
                }
                in.endObject();
                return map;
            case BEGIN_ARRAY:
                List<Object> list = new ArrayList<>();
                in.beginArray();
                while (in.hasNext())
                    list.add(next(in, depth + 1));
                in.endArray();
                return list;
            case STRING:
                return in.nextString();
            case NUMBER:
                String number = in.nextString();
                if (number.indexOf('.') < 0 && number.indexOf('e') < 0 && number.indexOf('E') < 0)
                    return Long.valueOf(number);
                return Double.valueOf(number);
            case BOOLEAN:
                return in.nextBoolean();
            default:
                throw new IOException("Nothing is written as null");
        }
    }

    static Path backup(Path file) {
        return file.resolveSibling(file.getFileName() + ".bak");
    }

    /**
     * Leaves the old content or the new one, never a part, and keeps the old one in {@link #backup}.
     * The caller makes sure the old content is its to replace.
     */
    static void write(Path file, Object tree) throws IOException {
        // Strict, as read is: getBytes would write '?' for half of a surrogate pair.
        ByteBuffer bytes = StandardCharsets.UTF_8.newEncoder().encode(CharBuffer.wrap(GSON.toJson(tree)));
        Files.createDirectories(file.getParent());
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        // Not through a File: without a UTF-8 locale, a folder's non-ASCII name is lost on the way.
        try (FileChannel out = FileChannel.open(temporary, StandardOpenOption.CREATE, StandardOpenOption.WRITE,
            StandardOpenOption.TRUNCATE_EXISTING)) {
            while (bytes.hasRemaining())
                out.write(bytes);
            out.force(true);
        }
        try {
            Files.copy(file, backup(file), StandardCopyOption.REPLACE_EXISTING);
        } catch (NoSuchFileException e) {
            // Nothing to keep yet.
        }
        move(temporary, file);
    }

    static void move(Path from, Path to) throws IOException {
        try {
            Files.move(from, to, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(from, to, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
