package kamkeel.npcdbc.core.record;

import java.util.Objects;

/**
 * Another record held inside this one, such as a form's aura. Naming a target drops the inherited overrides;
 * without one, the overrides go on top of the inherited embed.
 */
public final class Embed {
    private final RecordId target;
    private final boolean none;
    private final Fields overrides;

    private Embed(RecordId target, boolean none, Fields overrides) {
        this.target = target;
        this.none = none;
        this.overrides = Objects.requireNonNull(overrides);
    }

    public static Embed of(RecordId target, Fields overrides) {
        return new Embed(Objects.requireNonNull(target), false, overrides);
    }

    public static Embed override(Fields overrides) {
        return new Embed(null, false, overrides);
    }

    /** Takes the inherited embed away. */
    public static Embed none() {
        return new Embed(null, true, Fields.EMPTY);
    }

    /** Null if it only overrides, or takes away. */
    public RecordId target() {
        return target;
    }

    public boolean isNone() {
        return none;
    }

    public Fields overrides() {
        return overrides;
    }

    Embed then(Embed later) {
        if (later.none || later.target != null)
            return later;
        return none ? this : new Embed(target, false, overrides.then(later.overrides));
    }
}
