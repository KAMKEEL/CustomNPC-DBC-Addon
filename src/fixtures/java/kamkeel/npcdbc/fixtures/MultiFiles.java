package kamkeel.npcdbc.fixtures;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.List;

/**
 * The files the server and the clients of the two-player run talk by: {@code <player>-<number>.do} holds a command and
 * its arguments, {@code <player>-<number>.done} the report lines of the answer. A file appears complete.
 */
final class MultiFiles {
    private final File folder;

    MultiFiles(File folder) {
        this.folder = folder;
        folder.mkdirs();
    }

    /** The number of the command. Higher than any before, also of an earlier server. */
    long command(String player, List<String> lines) {
        long number = System.currentTimeMillis();
        write(player + "-" + number + ".do", lines);
        return number;
    }

    void answer(String player, long number, List<String> lines) {
        write(player + "-" + number + ".done", lines);
    }

    /** The next command after that one, or 0. */
    long next(String player, long after) {
        String[] names = folder.list();
        long next = 0;
        if (names != null) {
            for (String name : names) {
                if (!name.startsWith(player + "-") || !name.endsWith(".do"))
                    continue;
                long number = Long.parseLong(name.substring(player.length() + 1, name.length() - 3));
                if (number > after && (next == 0 || number < next))
                    next = number;
            }
        }
        return next;
    }

    List<String> command(String player, long number) {
        return read(player + "-" + number + ".do");
    }

    /** Null while there is none. */
    List<String> answer(String player, long number) {
        return new File(folder, player + "-" + number + ".done").exists() ? read(player + "-" + number + ".done") : null;
    }

    void write(String name, List<String> lines) {
        try {
            File part = new File(folder, name + ".part");
            Files.write(part.toPath(), lines, StandardCharsets.UTF_8);
            Files.move(part.toPath(), new File(folder, name).toPath(), StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    List<String> read(String name) {
        try {
            return Files.readAllLines(new File(folder, name).toPath(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
