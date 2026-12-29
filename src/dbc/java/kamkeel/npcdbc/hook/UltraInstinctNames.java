package kamkeel.npcdbc.hook;

/** The configured name of each Ultra Instinct level. DBC reads its config before {@code main} sets the hook, so {@code main} takes over what is stored here. */
public interface UltraInstinctNames {
    /** This side's own config. The server sends it to clients. */
    String[] own();

    void setOwn(String[] names);

    /** What this side uses: on a client the names of the server it plays on. */
    String[] used();

    void setUsed(String[] names);

    final class Stored implements UltraInstinctNames {
        private String[] own;
        private String[] used;

        @Override
        public String[] own() {
            return own;
        }

        @Override
        public void setOwn(String[] names) {
            own = names;
        }

        @Override
        public String[] used() {
            return used;
        }

        @Override
        public void setUsed(String[] names) {
            used = names;
        }
    }
}
