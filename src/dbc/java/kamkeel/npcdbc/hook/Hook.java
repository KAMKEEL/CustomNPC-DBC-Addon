package kamkeel.npcdbc.hook;

/** Lets a lower module call a higher one. {@code main} sets it during preInit; without CustomNPC+ the fallback is used. */
public final class Hook<T> {
    final String name;
    final boolean clientOnly;
    private final T fallback;
    private T target;

    Hook(String name, boolean clientOnly, T fallback) {
        this.name = name;
        this.clientOnly = clientOnly;
        this.fallback = fallback;
    }

    public void set(T target) {
        if (isSet())
            throw new IllegalStateException("Hook " + name + " is set twice");
        this.target = target;
    }

    public T get() {
        return isSet() ? target : fallback;
    }

    boolean isSet() {
        return target != null;
    }
}
