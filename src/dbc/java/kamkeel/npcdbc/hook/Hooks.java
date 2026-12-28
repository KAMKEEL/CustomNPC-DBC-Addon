package kamkeel.npcdbc.hook;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** Every hook, with what happens without CustomNPC+. A permission hook must refuse then. */
public final class Hooks {
    private static final List<Hook<?>> ALL = new ArrayList<>();

    public static final Hook<ServerValues> SERVER_VALUES = add("SERVER_VALUES", true, ServerValues.NONE);
    public static final Hook<SoundPlayer> SOUND_PLAYER = add("SOUND_PLAYER", true, (directory, entity, forOthers) -> {
    });

    private Hooks() {
    }

    private static <T> Hook<T> add(String name, boolean clientOnly, T fallback) {
        Hook<T> hook = new Hook<>(name, clientOnly, fallback);
        ALL.add(hook);
        return hook;
    }

    /** With CustomNPC+ a missing hook is a bug that would only show as something quietly not working. */
    public static void requireAll(boolean client) {
        String missing = ALL.stream().filter(hook -> !hook.isSet() && (client || !hook.clientOnly)).map(hook -> hook.name).collect(Collectors.joining(", "));
        if (!missing.isEmpty())
            throw new IllegalStateException("Hooks not set: " + missing);
    }
}
