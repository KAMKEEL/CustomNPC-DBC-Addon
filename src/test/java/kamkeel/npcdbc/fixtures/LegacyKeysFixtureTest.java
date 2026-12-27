package kamkeel.npcdbc.fixtures;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.legacy.LegacyEntry;
import kamkeel.npcdbc.core.legacy.LegacyKeys;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import noppes.npcs.util.NBTJsonUtil;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.GZIPInputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class LegacyKeysFixtureTest {
    private static final String FORMS = "{1=fx_default, 2=fx_parent, 3=fx_child, 4=fx_full, 5=fx_a_target, 6=fx_z_target, 7=fx_stacker}";
    private static final String AURAS = "{1=fx_default, 2=fx_secondary, 3=fx_full}";
    private static final String OUTLINES = "{1=fx_default, 2=fx_full}";
    private static final String SKILLS = "{1=fx_default, 2=fx_full}";

    private static void assertIds(String world, boolean useMap, String forms, String auras, String outlines, String skills) throws Exception {
        FixtureZip zip = new FixtureZip(world);
        assertEquals(forms, ids(zip, ContentKind.FORM, "CustomForms", useMap));
        assertEquals(auras, ids(zip, ContentKind.AURA, "CustomAuras", useMap));
        assertEquals(outlines, ids(zip, ContentKind.OUTLINE, "CustomOutlines", useMap));
        assertEquals(skills, ids(zip, ContentKind.SKILL, "CustomSkills", useMap));
    }

    private static String ids(FixtureZip zip, ContentKind kind, String listTag, boolean useMap) throws Exception {
        String folder = "custom" + kind.getName() + "s";
        Map<Integer, String> idMap = useMap ? readMap(zip, folder, listTag) : Collections.<Integer, String>emptyMap();
        LegacyKeys keys = new LegacyKeys(kind, readEntries(zip, folder + "/", kind == ContentKind.SKILL), idMap, isIntact(zip.files.get(folder + ".dat")));
        Map<Integer, String> names = new TreeMap<>();
        for (int id : keys.knownIds())
            names.put(id, keys.keyOf(id).getPath().replace("custom/", ""));
        return names.toString();
    }

    private static List<LegacyEntry> readEntries(FixtureZip zip, String folder, boolean skills) throws Exception {
        List<LegacyEntry> entries = new ArrayList<>();
        for (Map.Entry<String, byte[]> file : zip.files.entrySet()) {
            if (!file.getKey().startsWith(folder) || !file.getKey().endsWith(".json"))
                continue;
            String path = file.getKey().substring(folder.length(), file.getKey().length() - ".json".length());
            int split = path.lastIndexOf('/');
            if (split != path.indexOf('/') || skills && split >= 0)
                continue;
            String idTag = skills ? "id" : "ID";
            NBTTagCompound nbt = NBTJsonUtil.Convert(new String(file.getValue(), StandardCharsets.UTF_8));
            entries.add(new LegacyEntry(split < 0 ? "" : path.substring(0, split), path.substring(split + 1),
                nbt.getString(skills ? "s_id" : "name"), skills || nbt.hasKey(idTag) ? nbt.getInteger(idTag) : LegacyEntry.NO_ID));
        }
        return entries;
    }

    private static Map<Integer, String> readMap(FixtureZip zip, String file, String listTag) throws IOException {
        byte[] current = zip.files.get(file + ".dat");
        NBTTagCompound nbt = readNbt(isIntact(current) ? current : zip.files.get(file + ".dat_old"));
        Map<Integer, String> names = new HashMap<>();
        NBTTagList list = nbt.getTagList(listTag, 10);
        for (int i = 0; i < list.tagCount(); i++)
            names.put(list.getCompoundTagAt(i).getInteger("ID"), list.getCompoundTagAt(i).getString("Name"));
        return names;
    }

    private static boolean isIntact(byte[] file) {
        if (file == null)
            return false;
        try {
            readNbt(file);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private static NBTTagCompound readNbt(byte[] file) throws IOException {
        // Unzip it all first: on a truncated file the NBT parser throws a crash report instead of an IOException.
        byte[] unzipped = FixtureZip.readAll(new GZIPInputStream(new ByteArrayInputStream(file)));
        return CompressedStreamTools.read(new DataInputStream(new ByteArrayInputStream(unzipped)));
    }

    @Test
    public void healthyWorld() throws Exception {
        assertIds("base", true, FORMS, AURAS, OUTLINES, SKILLS);
    }

    @Test
    public void copiesKeepTheOriginalsId() throws Exception {
        assertIds("duplicate_ids", true, FORMS, AURAS, OUTLINES, SKILLS);
        assertIds("duplicate_ids", false, FORMS, AURAS, OUTLINES, SKILLS);
    }

    @Test
    public void renamedFormKeepsItsId() throws Exception {
        assertIds("renamed_form", true, FORMS.replace("fx_a_target", "fx_b_target"), AURAS, OUTLINES, SKILLS);
    }

    @Test
    public void missingFilesAreReported() throws Exception {
        FixtureZip zip = new FixtureZip("missing_files");
        LegacyKeys keys = new LegacyKeys(ContentKind.FORM, readEntries(zip, "customforms/", false), readMap(zip, "customforms", "CustomForms"), true);
        assertEquals(Collections.singletonMap(2, "fx_parent"), keys.missing());
        assertNull(keys.keyOf(2));
    }

    @Test
    public void brokenMapsLoseNothing() throws Exception {
        assertIds("broken_maps", true, FORMS, AURAS, OUTLINES, SKILLS);
        assertIds("broken_maps", false, FORMS, AURAS, OUTLINES, SKILLS);
    }
}
