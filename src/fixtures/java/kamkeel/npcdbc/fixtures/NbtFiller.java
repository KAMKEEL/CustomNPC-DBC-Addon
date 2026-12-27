package kamkeel.npcdbc.fixtures;

import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagByte;
import net.minecraft.nbt.NBTTagByteArray;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagDouble;
import net.minecraft.nbt.NBTTagFloat;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagLong;
import net.minecraft.nbt.NBTTagShort;
import net.minecraft.nbt.NBTTagString;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Gives every value of a record a distinct value, except the ones that must stay valid.
 */
public class NbtFiller {
    private final Map<String, Object> fixed = new HashMap<>();
    private int counter;

    public NbtFiller set(String path, Object value) {
        fixed.put(path, value);
        return this;
    }

    public NbtFiller keep(String... paths) {
        for (String path : paths)
            fixed.put(path, null);
        return this;
    }

    public NBTTagCompound fill(NBTTagCompound source) {
        return (NBTTagCompound) fill(source, "");
    }

    private NBTBase fill(NBTBase tag, String path) {
        String lookup = path.replaceAll("\\[\\d+]", "[]");
        if (fixed.containsKey(path))
            return of(tag, fixed.get(path));
        if (fixed.containsKey(lookup))
            return of(tag, fixed.get(lookup));

        counter++;
        if (tag instanceof NBTTagCompound) {
            NBTTagCompound result = new NBTTagCompound();
            for (Object key : new TreeSet<Object>(((NBTTagCompound) tag).func_150296_c()))
                result.setTag((String) key, fill(((NBTTagCompound) tag).getTag((String) key), join(path, (String) key)));
            return result;
        }
        if (tag instanceof NBTTagByte)
            return new NBTTagByte((byte) (((NBTTagByte) tag).func_150290_f() == 0 ? 1 : 0));
        if (tag instanceof NBTTagInt)
            return new NBTTagInt(((NBTTagInt) tag).func_150287_d() + 100 + counter);
        if (tag instanceof NBTTagFloat)
            return new NBTTagFloat(((NBTTagFloat) tag).func_150288_h() + counter / 256f);
        if (tag instanceof NBTTagString)
            return new NBTTagString("fx_" + path.substring(path.lastIndexOf('.') + 1));
        return tag.copy();
    }

    private static NBTBase of(NBTBase old, Object value) {
        if (value == null)
            return old.copy();
        if (old instanceof NBTTagByte)
            return new NBTTagByte(((Number) value).byteValue());
        if (old instanceof NBTTagInt)
            return new NBTTagInt(((Number) value).intValue());
        if (old instanceof NBTTagFloat)
            return new NBTTagFloat(((Number) value).floatValue());
        if (old instanceof NBTTagString)
            return new NBTTagString((String) value);
        throw new IllegalArgumentException("Cannot set " + old.getClass());
    }

    private static String join(String path, String key) {
        return path.isEmpty() ? key : path + "." + key;
    }

    public static Map<String, String> flatten(NBTBase tag) {
        Map<String, String> result = new TreeMap<>();
        flatten(tag, "", result);
        return result;
    }

    private static void flatten(NBTBase tag, String path, Map<String, String> out) {
        if (tag instanceof NBTTagCompound) {
            NBTTagCompound compound = (NBTTagCompound) tag;
            if (compound.hasNoTags())
                out.put(path, "{}");
            for (Object key : compound.func_150296_c())
                flatten(compound.getTag((String) key), join(path, (String) key), out);
        } else if (tag instanceof NBTTagList) {
            NBTTagList list = (NBTTagList) ((NBTTagList) tag).copy();
            if (list.tagCount() == 0)
                out.put(path, "[]");
            for (int i = 0; list.tagCount() > 0; i++)
                flatten(list.removeTag(0), path + "[" + i + "]", out);
        } else if (tag instanceof NBTTagByteArray) {
            out.put(path, "bytes" + java.util.Arrays.toString(((NBTTagByteArray) tag).func_150292_c()));
        } else if (tag instanceof NBTTagIntArray) {
            out.put(path, "ints" + java.util.Arrays.toString(((NBTTagIntArray) tag).func_150302_c()));
        } else {
            out.put(path, tag.toString());
        }
    }

    public static List<String> diff(NBTBase expected, NBTBase actual) {
        Map<String, String> before = flatten(expected);
        Map<String, String> after = flatten(actual);
        TreeSet<String> paths = new TreeSet<>(before.keySet());
        paths.addAll(after.keySet());
        List<String> result = new ArrayList<>();
        for (String path : paths) {
            String a = before.get(path), b = after.get(path);
            if (a == null ? b != null : !a.equals(b))
                result.add(path + ": " + a + " -> " + b);
        }
        return result;
    }
}
