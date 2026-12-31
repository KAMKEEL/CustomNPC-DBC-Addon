package kamkeel.npcdbc.core;

import kamkeel.npcdbc.core.player.PlayerMirror;
import kamkeel.npcdbc.core.player.PlayerStore;
import kamkeel.npcdbc.core.record.InheritingResolver;
import kamkeel.npcdbc.core.record.NumberTable;
import kamkeel.npcdbc.core.record.RecordMirror;
import kamkeel.npcdbc.core.record.RecordStore;
import kamkeel.npcdbc.core.record.Resolver;

/** Where running code finds the records. Server thread and client thread each use their own side. */
public final class Content {
    /** The client's copy. It lives as long as the game. */
    public static final RecordMirror CLIENT = new RecordMirror();
    public static final Resolver CLIENT_RESOLVER = new InheritingResolver(CLIENT);
    public static final PlayerMirror CLIENT_PLAYERS = new PlayerMirror();

    private static RecordStore records;
    private static PlayerStore players;
    private static Resolver resolver;
    private static NumberTable numbers;

    private Content() {
    }

    public static void start(RecordStore records, PlayerStore players, Resolver resolver) {
        Content.records = records;
        Content.players = players;
        Content.resolver = resolver;
    }

    public static void numbers(NumberTable numbers) {
        Content.numbers = numbers;
    }

    public static void stop() {
        start(null, null, null);
        numbers(null);
    }

    /** Null while no server runs here, as are the others. */
    public static RecordStore records() {
        return records;
    }

    public static PlayerStore players() {
        return players;
    }

    public static Resolver resolver() {
        return resolver;
    }

    public static NumberTable numbers() {
        return numbers;
    }
}
