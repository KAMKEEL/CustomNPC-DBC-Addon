package kamkeel.npcdbc;

/** What startup does only with CustomNPC+, in the order it is called. {@code main} implements it. */
interface CustomNpcsEntry {
    default void setHooks() {
    }

    default void registerEvents() {
    }

    default void registerItems() {
    }

    default void registerScriptApi() {
    }

    default void init() {
    }

    default void registerPackets() {
    }

    default void loadContent() {
    }

    default void registerProfile() {
    }
}
