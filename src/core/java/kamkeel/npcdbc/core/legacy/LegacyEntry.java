package kamkeel.npcdbc.core.legacy;

/**
 * One 1.2.1 form, aura, outline or skill file, reduced to what identifies it.
 */
public final class LegacyEntry {
    public static final int NO_ID = -1;

    final String category;
    final String fileName;
    final String savedName;
    final int savedId;

    /**
     * @param category  folder the file is in, or an empty string for the main one
     * @param fileName  without ".json"; this is the name 1.2.1 uses
     * @param savedName name stored inside the file, which 1.2.1 ignores
     * @param savedId   ID stored inside the file, or {@link #NO_ID}
     */
    public LegacyEntry(String category, String fileName, String savedName, int savedId) {
        this.category = category;
        this.fileName = fileName;
        this.savedName = savedName;
        this.savedId = savedId;
    }

    @Override
    public String toString() {
        return (category.isEmpty() ? "" : category + "/") + fileName + " (" + savedId + ")";
    }
}
