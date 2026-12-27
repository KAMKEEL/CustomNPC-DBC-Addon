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

## legacy
`LegacyKeys` gives the 1.2.1 entries of one kind their keys and says which entry each old int ID meant. It works on names and IDs only; reading the files is the caller's job.

What an old ID means, first match wins:
1. The file whose name and ID both match the `.dat` map. If two match (a file and its copy in a category), the category one, because 1.2.1 loads it last.
2. The file with the map's name but another ID inside. A copy in a category keeps its outdated ID.
3. A file renamed by hand: the map has the old name for that ID, and so does the `name` (skills: `s_id`) inside the file. 1.2.1 itself loses the ID here.
4. An ID the map doesn't have: the file that carries it, originals before copies. This also covers an unreadable map.

- A file that only happens to carry the ID of a missing entry does not get it. It is probably a download, and old references would silently point to the wrong form.
- Every file gets a key, even one that owns no old ID.
- Pass an empty map if both `.dat` and `.dat_old` are unreadable. Never treat a partly read map as complete.
- Results depend on the whole set of files, so run it once and store the result. Running it again after files change can number clashing names differently.
