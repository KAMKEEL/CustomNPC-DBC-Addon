package kamkeel.npcdbc.hook;

import java.util.HashMap;

/** Config values that a client takes from the server it plays on. */
public interface ServerValues {
    ServerValues NONE = new ServerValues() {
        @Override
        public float divineMulti() {
            return 1;
        }

        @Override
        public HashMap<Integer, HashMap<String, Boolean>> divineApplicableForms() {
            return new HashMap<>();
        }

        @Override
        public String discordURL() {
            return null;
        }
    };

    float divineMulti();

    HashMap<Integer, HashMap<String, Boolean>> divineApplicableForms();

    /** Null or empty if the server sent none. */
    String discordURL();
}
