package kamkeel.npcdbc.fixtures;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Reads a saved 1.2.1 world without unpacking it. Paths are relative to its customnpcs folder.
 */
final class FixtureZip {
    final Map<String, byte[]> files = new TreeMap<>();

    FixtureZip(String world) throws IOException {
        String root = world + "/customnpcs/";
        try (ZipInputStream zip = new ZipInputStream(FixtureZip.class.getResourceAsStream("/fixtures/1.2.1/" + world + ".zip"))) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry())
                if (!entry.isDirectory() && entry.getName().startsWith(root))
                    files.put(entry.getName().substring(root.length()), readAll(zip));
        }
    }

    static byte[] readAll(InputStream stream) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        for (int read = stream.read(buffer); read != -1; read = stream.read(buffer))
            out.write(buffer, 0, read);
        return out.toByteArray();
    }
}
