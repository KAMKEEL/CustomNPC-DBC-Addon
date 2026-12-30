# Crystal's assets and our records

Read and tried on 2026-12-29 at the pinned commit (`crystalCommit` in `gradle.properties`). **We resolve records ourselves** (`DECISIONS.md`). `./gradlew buildCrystal` puts the source under `<Gradle user home>/crystal/<version>/source`.

There is no class `CgAsset`. It is the package `com.crystalgraphics.asset` in CrystalGraphics' `core`; read its `CLAUDE.md` and `docs/vfx/assets.md`. The class that works like a prefab is `asset.tree.CgAssetData`. Crystal's asset kind "prefab" is something else: a 3D model of parts.

## Matches our rules
- One `parent` of the same kind, resolved first; a file holds only what it changes.
- Maps merge by key; lists of elements merge by permanent `id`, with `after`, `before` and `remove`.
- Every resolved value knows its origin (`CgOrigin`): default, inherited, overridden, added, removed.
- Edits change the child's file and return their inverse; reset returns a value to the parent's.
- It takes plain maps and any `CgType` we declare at init, so data can come from a world folder.

## Missing
- Its registry and loader only scan its own built-in kinds (`CgAssetKinds.all()`): we would load our files ourselves.
- A record's ID is its path, so it has no permanent ID of the kind we need.
- Inline `children` are variants of one record, not one record held inside another. Nothing like embedding was seen.
- No handling of deleting a parent.
- Crystal is unreleased, and this API can change.

## The trial
Plain Java 8 against the 1.7.10 `crystalgraphics` jar, with a record type of ours declared in a registry of our own (`CgTypes.create()`). Not run inside the game: the answer doesn't depend on it.

Works: merge over one and two parents, the delta equals the file, origins, set and reset with undo, unknown keys are kept, YAML written and read back.

Does not:
- Moving an inherited entry throws "keeps its parent's place".
- The parent deletes an entry the child `remove`s: the child fails to load.
- The parent deletes an entry the child edits: the child gains it as a new entry holding only the edited fields, without a message.
- `CgAssetYaml`: in text of several lines, a line starting with `#` also lands in an `editor` note. The value is kept.
