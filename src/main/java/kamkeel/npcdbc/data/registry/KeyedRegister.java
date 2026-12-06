package kamkeel.npcdbc.data.registry;

import kamkeel.npcdbc.controllers.KeyedController;
import kamkeel.npcs.util.Register;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Registers built-in entries under one namespace. Register the same entries in the same order on both sides,
 * during mod init, so their session IDs match.
 */
public class KeyedRegister<T extends KeyedData> extends Register<T> {
    private final KeyedController<T> controller;
    private final Supplier<T> factory;

    public KeyedRegister(String registryKey, String namespace, String displayName, KeyedController<T> controller, Supplier<T> factory) {
        super(registryKey, namespace);
        registerNamespace(registryKey, namespace, displayName);
        this.controller = controller;
        this.factory = factory;
    }

    /**
     * @param name  name part of the key, so the entry is reachable as "namespace/name". Also its default name
     * @param setup sets up the new entry
     */
    public T register(String name, Consumer<T> setup) {
        T entry = factory.get();
        entry.key = ResourceKey.of(namespace, name);
        entry.name = name;
        setup.accept(entry);
        controller.registerBuiltIn(entry);
        return super.register(name, () -> entry);
    }
}
