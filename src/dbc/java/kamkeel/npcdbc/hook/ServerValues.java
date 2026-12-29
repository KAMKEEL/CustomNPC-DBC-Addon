package kamkeel.npcdbc.hook;

import kamkeel.npcdbc.network.packets.player.LoginInfo;

import java.util.HashMap;

/** Config values that a client takes from the server it plays on. */
public interface ServerValues {
    void received(LoginInfo values);

    default void disconnected() {
    }

    float divineMulti();

    HashMap<Integer, HashMap<String, Boolean>> divineApplicableForms();

    /** Null or empty if the server sent none. */
    String discordURL();

    final class Stored implements ServerValues {
        private float divineMulti = 1;
        private HashMap<Integer, HashMap<String, Boolean>> divineApplicableForms = new HashMap<>();
        private String discordURL;

        @Override
        public void received(LoginInfo values) {
            divineMulti = values.divineMulti;
            divineApplicableForms = values.divineApplicableForms;
            discordURL = values.discordURL;
        }

        @Override
        public void disconnected() {
            divineMulti = 1;
            divineApplicableForms = new HashMap<>();
            discordURL = null;
        }

        @Override
        public float divineMulti() {
            return divineMulti;
        }

        @Override
        public HashMap<Integer, HashMap<String, Boolean>> divineApplicableForms() {
            return divineApplicableForms;
        }

        @Override
        public String discordURL() {
            return discordURL;
        }
    }
}
