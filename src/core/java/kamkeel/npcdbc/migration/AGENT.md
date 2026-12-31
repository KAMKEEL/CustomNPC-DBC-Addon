# migration: 1.2.1 worlds into 2.0

`Conversion.run(world, records, numbers)` reads a 1.2.1 world and writes records. Nothing in the game calls it yet: when it runs, with what backup, is the rollout's to decide.

## Rules
- 1.2.1's files are only read. A record that is there already, or was deleted since, is left alone, so a run can be repeated.
- Read the raw files (`NbtText`, `NbtBinary`), never through 1.2.1's classes: those drop and clamp values as they load.
- Each converter writes every field it knows, also where the value is a new record's, so that changing a default later changes no converted world.
- A missing key means what 1.2.1's loading code made of it, which is not always zero and not always a new object's value.
- Old numbers go into the `NumberTable` (`Ids`) before any record is saved. -1 is none; 0 is none unless a file has that number.
- Read old data through `Tag`: it remembers what was asked for, and `reportUnread` lists the rest. A field that is dropped on purpose needs `ignore`, with the reason beside it.
- `DefinitionConversionTest` names every old field apart from the converter. A new mapping goes there too.

## Traps
- The text files aren't JSON: see `NbtText`. A string ending in a backslash made 1.2.1 lose the file; it is read and reported.
- Overlay scripts have no fixture: 1.2.1 has no way to create one short of code.
- What has no old number gets an ID derived from where it was (a form's overlay, from the form's ID), so that a later run knows it again. Never take the ID of a record with the same key: it may be another record.

## Players
- `PlayerConversion` writes 2.0 player data only; the player's 1.2.1 files stay, and 2.0 still reads them for what isn't a record (bonuses, flight settings, DBC's own values).
- `run` takes CustomNPC+'s `DatFormat` setting. A player file in the other format is stale and only reported.
- The active profile slot comes from the two player files, the others from the profile. A player with something damaged and nothing to replace it is left out whole, so a later run can convert them.
- 1.2.1's "current" aura is the one it shows; the "selected" aura and, beside a selected custom form, the selected DBC form are kept in private slots that nothing reads yet.
- Form timers and heat are per profile slot, but 2.0 keeps them in the player's tags, which the conversion does not write. They wait in the records (`carriedTimer`, `carriedHeat`) until `form/CarriedState` moves them when the slot is played.
