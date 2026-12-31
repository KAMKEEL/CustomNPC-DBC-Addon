package kamkeel.npcdbc.migration;

import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import noppes.npcs.util.NBTJsonUtil;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Unpacked fixture worlds, and their files as 1.2.1's own reader sees them. */
final class OldFiles {
    private OldFiles() {
    }

    /** Unpacks a fixture over what is in the folder, so that a damaged copy can follow the whole world. */
    static void unpack(String fixture, File world) throws IOException {
        try (ZipInputStream zip = new ZipInputStream(OldFiles.class.getResourceAsStream("/fixtures/1.2.1/" + fixture + ".zip"))) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                if (entry.isDirectory())
                    continue;
                File file = new File(world, entry.getName().substring(fixture.length() + 1));
                file.getParentFile().mkdirs();
                Files.write(file.toPath(), bytes(zip));
            }
        }
    }

    static byte[] bytes(InputStream stream) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        for (int read = stream.read(buffer); read != -1; read = stream.read(buffer))
            out.write(buffer, 0, read);
        return out.toByteArray();
    }

    /**
     * A definition file read by 1.2.1's JSON reader, as plain maps and lists. The converter reads the text itself, so
     * the two readers check each other.
     */
    static Map<String, Object> read(File file) throws Exception {
        String text = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        NBTTagCompound nbt = NBTJsonUtil.Convert(text);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        CompressedStreamTools.writeCompressed(nbt, out);
        return NbtBinary.read(out.toByteArray());
    }
}
