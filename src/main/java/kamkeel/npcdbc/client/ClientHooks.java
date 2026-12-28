package kamkeel.npcdbc.client;

import kamkeel.npcdbc.client.sound.ClientSound;
import kamkeel.npcdbc.data.SoundSource;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.hook.ServerValues;

import java.util.HashMap;

final class ClientHooks {
    private ClientHooks() {
    }

    static void set() {
        Hooks.SOUND_PLAYER.set((directory, entity, forOthers) -> new ClientSound(new SoundSource(directory, entity)).play(forOthers));
        Hooks.SERVER_VALUES.set(new ServerValues() {
            @Override
            public float divineMulti() {
                return ClientCache.divineMulti;
            }

            @Override
            public HashMap<Integer, HashMap<String, Boolean>> divineApplicableForms() {
                return ClientCache.divineApplicableForms;
            }

            @Override
            public String discordURL() {
                return ClientCache.discordURL;
            }
        });
    }
}
