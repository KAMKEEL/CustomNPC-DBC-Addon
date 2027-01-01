# storage: records and player data on disk

> Root guide: [`AGENT.md`](../../../../../../AGENT.md)

The real `RecordStore` and `PlayerStore` of the [core contracts](../core/AGENT.md). Outside `kamkeel.npcdbc.core` because it uses Gson; it stays free of Minecraft, so the unit tests need no game. `WorldStorage` puts them in `core/Content` while a server runs.

```
<world>/npcdbc/records/<kind>/<namespace>/<path>.json   one record
<world>/npcdbc/deletions/<id>.json                      what a deleted record left
<world>/npcdbc/players/<uuid>.json                      one player, every profile slot
<world>/npcdbc/numbers.json                             the number table
```

Nothing is created until something is saved. 1.2.1's files are never read or written here.

## Rules
- **A file we can't read completely is reported, never written over.** That covers damage, unknown fields and a newer format. Whatever writes a file reads it first.
- Writing goes to `.tmp`, then the old content to `.bak`, then a move over the file. Only `.json` files are loaded. A `.bak` is never loaded by itself: restoring one is the admin's choice.
- Without a number table that can be read, nothing gets or has a number. A missing `numbers.json` beside its `.bak` counts as damaged, so numbers aren't given twice. The `.bak` is one change behind.
- A record file may have any name and folder below `records/`, and stays there. The path above is only for new records.
- On Linux without a UTF-8 locale Java can't build another path from a non-ASCII file name, so such a record loads but can't be saved. Put the name into messages as a string: an `InvalidPathException` thrown while reporting stops the server's stores from starting.
- Of two files with one ID or key, the one at that path wins, else the first by path.
- Parents load before children, so a child that breaks a rule is refused, not its parent.
- `FilePlayerStore.reload` tells its listeners about every player it had been asked for.
- A damaged player file reads as a player without records, and `save` throws until a later `load` succeeds, once the file is fixed or removed. Callers that save must expect `UncheckedIOException`, also for a full disk.
- Player files are cached and written on each save. A hand edit needs `WorldStorage.reload`, or the next save replaces it (the edit stays in `.bak`). Records are the same.
