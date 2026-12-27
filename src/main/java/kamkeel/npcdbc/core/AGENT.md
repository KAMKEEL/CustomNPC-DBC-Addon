# core: code that knows nothing of Minecraft

> Root guide: [`AGENT.md`](../../../../../../AGENT.md)

Becomes its own module in phase 4. Until then the rule is kept by hand: import only `java.*` and `kamkeel.npcdbc.core`. No Minecraft, Forge, DBC, CustomNPC+ or old addon types, and no NBT. That is what lets it be unit tested without the game and reused for other versions.

## key
`ResourceKey` replaces 1.2.1's int IDs. Saves hold keys only.

- Format `namespace:path`, lowercase. User-made content is `npcdbc:custom/<name>`, built-ins are `npcdbc:<name>`, other mods use their own namespace.
- A key never changes after creation. Renaming changes the display name.
- Keys are unique per kind: a form and an aura may share one. Code that mixes kinds must carry the kind beside the key.
- `parse` returns null for bad text (saves, commands, scripts, packets). `of` and `custom` throw, because there a bad key is our bug.
- Keys will become file paths, so a segment of only dots is rejected.
- The older `ResourceKey` on `ressurrection` used `namespace/name`. That format was never released and is not read.

`KeyNames` turns a typed name into the `<name>` part: color codes and accents go, everything else outside `a-z 0-9 _ - .` becomes `_`. Different names can give the same result, so always finish with `unique`. Names with nothing usable, such as Japanese ones, need a fallback from the caller.
