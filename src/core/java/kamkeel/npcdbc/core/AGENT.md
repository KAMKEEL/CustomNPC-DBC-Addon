# core: code that knows nothing of Minecraft

> Root guide: [`AGENT.md`](../../../../../../AGENT.md)

Stricter than the `core` module it is in, which may use Minecraft types. The build can't check this: import only `java.*` and `kamkeel.npcdbc.core`. No Minecraft, Forge, DBC, CustomNPC+ or old addon types, and no NBT. That is what lets it be unit tested without the game and reused for other versions.

## key
`ResourceKey` replaces 1.2.1's int IDs. 2.0 saves will point to a permanent ID of each record, not to its key (`docs/record-rules.md`).

- Format `namespace:path`, lowercase. User-made content is `npcdbc:custom/<name>`, built-ins are `npcdbc:<name>`, other mods use their own namespace.
- A key never changes after creation. Renaming changes the display name.
- Keys are unique per `ContentKind`: a form and an aura may share one. Code that mixes kinds must carry the kind beside the key.
- `parse` returns null for bad text (saves, commands, scripts, packets). `of` and `custom` throw, because there a bad key is our bug.
- Keys will become file paths. `ResourceKey` refuses anything unsafe there, wherever the key came from: `..`, a dot at the end of a segment, Windows device names (`con`, `aux.json`), more than 200 characters.
- The key does not hold the category a record is in. Keep that in its own field.
- The older `ResourceKey` on `ressurrection` used `namespace/name`. That format was never released and is not read.

`KeyNames` turns a typed name into the `<name>` part: color codes and accents go, each run of other characters outside `a-z 0-9 _ - .` becomes one `_`, dots and underscores at the ends are trimmed, and it is cut at 100 characters. Windows device names get a `_` in front. Different names can give the same result, so always finish with `unique`. Names with nothing usable, such as Japanese ones, need a fallback from the caller.

## record and player
The contracts phase 5 is built on. The rules they serve are in [`docs/record-rules.md`](../../../../../../docs/record-rules.md).

| Contract | Test version | Real one |
| --- | --- | --- |
| `RecordStore` | itself, in memory | `storage/FileRecordStore` |
| `PlayerStore` | `MemoryPlayerStore` | `storage/FilePlayerStore` |
| `Resolver` | `OwnFieldsResolver`, no inheritance | `InheritingResolver` |
| `RecordReceiver` (sync) | `RecordMirror` | 5C: a sender that writes packets; the client keeps a `RecordMirror` |

- Feature code reads a record as a typed object, never by name from `Resolved`. Its class declares a `Field` per value and one `RecordType`, and `resolved.as(TYPE)` builds it once. A value that doesn't fit gives the default, or the closest limit, and joins `problems()`. `skill/Skill` is the example. An embedded record is read with `Field.embed`, a list with `Field.list`.
- `RecordCodec`'s tree is both the file and the packet content. A change to it needs a new `FORMAT` and code that reads the old one.
- A `ContentRecord` holds only its own changes. Editing means building a new one and `put`ting it; keeping the old one is enough to undo.
- A list is a list of operations applied in order to the inherited one, so `Fields.then` can join two records' changes by appending. A resolver applies each operation as `EntryChange` documents it, and skips and reports one whose entry is gone instead of failing the record.
- Precedence for an embedded record: its own resolved values, then each `Embed`'s overrides from the root parent down. An `Embed` with a target or `none` starts over.
- `RecordStore` refuses whatever closes a loop through parents and embeds, in any load order. `RecordMirror` checks nothing, so the resolver checks too.
- `InheritingResolver` keeps results until anything changes, and hands the same object to every caller: don't write into it. Make it before other listeners of its source.
- A disabled or missing record is not embedded. A form's race is the value `InheritingResolver.RACE`.
- Storage reads with `load`, not `put`, which would write each file again. A reload is `unload` for all, then `load`; `delete` is only for a user's deletion.
- A `Deletion` carries what a child takes over, so a child that turns up later is repaired in any load order.
- Running code finds the server's stores and resolver in `Content`, which `storage/WorldStorage` starts and stops with the server.
- A link such as the next form is a `Value.reference`; whoever follows it gets null from the store if it is gone.

A player's records are kept per profile slot (`PlayerSlots`). `load` and `save` are about the active slot, so feature code knows nothing of profiles. DBC only keeps the data; who is active, and listing, creating, switching, copying, deleting and who may, belong to `Hooks.PROFILES`, which tells DBC what happens through `profile/PlayerProfiles`. Without it the other slots stay and can't be chosen. Data saved before any slot was named goes to the first one named.

A `PlayerStore` tells its listeners after each write and reload. `PlayerSharing` listens and decides what clients are told (`PlayerMessages`); a client keeps it in a `PlayerMirror`.

## What an editor uses
- `record/FieldDef`: one row of an editor (label, the old editor's category and group, control, limits, options), over the `Field`s it changes. Each kind lists its rows in `<Kind>Defs`, reached by `RecordCheck.defs(kind)`. A new `Field` needs a row, hidden if no editor shows it; `RecordCheckTest` fails without one.
- A row's limits are 1.2.1's editors', within what reading keeps. Reading stays wider, because old worlds hold other values.
- `RecordCheck.problems(record)` checks only what that record says, against the rows. A converted record can have problems already, so whoever refuses a save refuses only the new ones.
- An editor changes a record through `Fields.toBuilder()`: `reset`, `resetEmbed`, `editEmbed`, `editEntry`, `removeEntry`, `resetEntry` and `orderEntries`. Don't append `EntryChange`s to one that may already change the entry (adding a new one is fine).
- What a value is while unset comes from the resolved parent; `Field.fallback()` where nothing sets it. A form's races are the exception: read `RecordForm.races()`.

## Numbers
`record/NumberTable` (`Content.numbers()`) holds the numbers scripts name content by (`docs/record-rules.md`), per kind; overlays have none. No script method reads it yet.

- Which new records get one is the server's `Content Numbers` option. A world counts as migrated once `migrate` was called.
- A converter calls `migrate` with every old number and the old `lastID` before it puts a record, and before `assign`: otherwise a new record can take an old number. With `always`, records made before the conversion already have, and `migrate` refuses then.
- With CustomNPC+ the old editors go on counting from their own `lastID` after a conversion, as the table does for new record files: one number can then mean two things, and `migrate` refuses the old one. To solve before scripts read the table.
- 1.2.1's map can give one file two numbers, so two numbers can mean one record.

## Kept, read by nothing
Every value of a 1.2.1 definition has a place, so that converting loses none. Until something uses them: `Filing` (category and CustomNPC+ tag UUIDs of forms, auras and outlines), `menuName` of auras and outlines, the alphas of outlines, `RecordForm.magicData` (1.2.1's `formMagicData`), `OverlayLayer.script` and `Skill.stringId`. A new value of 1.2.1 data gets a `Field` and a case in `LegacyPlacesTest`.

## skill
Skill records (kind `SKILL`, no parent) and each player's level in them.

- Values: `name`, `stringId` (1.2.1's `s_id`, the name scripts used), `description`, `maxLevel` (1 to 10, default 1), `tpCost.<level>` and `mindCost.<level>`: what reaching that level costs. A level without a cost takes the closest lower one, as 1.2.1 repeats the last. None means free.
- `SkillBook` keeps one `level` per permanent ID in the player's records. A level above `maxLevel` counts as `maxLevel` and stays saved.
- Teaching is free and does not look at mind, as scripts and commands did in 1.2.1. Upgrading checks mind, asks the script event for the cost and takes TP.
- Until editors exist, a skill is a file in `<world>/npcdbc/records/skill/`, with a new random UUID:

```json
{"format": 1, "id": "3f0c6a1e-9b1d-4c53-9d0e-0f4f6a3b2c11", "kind": "skill", "key": "npcdbc:custom/fly",
 "fields": {"values": {"name": {"constant": "Fly"}, "maxLevel": {"constant": 3},
  "tpCost.1": {"constant": 100}, "mindCost.1": {"constant": 10}}}}
```

## outline
Outline records (kind `OUTLINE`), selected in the player's slot `outline`. `OutlineLook` is what drawing needs; the old `data/outline/Outline` in `main` satisfies it too. Settings, defaults and limits are those of `RecordOutline`, as in 1.2.1. The alphas are not part of the look: the shader ignores them.

## aura
Aura records (kind `AURA`), selected in the player's slot `aura`. `RecordAura` holds every setting of a 1.2.1 aura under its old name, except `outlineID` and `secondaryAuraID`: the outline is embedded (`outline`), the second aura a reference (`secondaryAura`). An unset value is that of a new aura. A 1.2.1 file without `copyDBCSuperformColors` means true and one without `type` means "" (no 3D aura, unlike an unknown name), so the migrator must write both.

## overlay
Overlay records (kind `OVERLAY`), selected in the player's slot `overlay`: a 1.2.1 overlay chain. Values `name`, `enabled` and `hideEyebrows`, `hideEyeWhite`, `hideLeftEye`, `hideRightEye`, `hideNose`, `hideMouth`; the list `layers`, drawn in order, each with `part`, `colorType`, `color`, `alpha`, `texture`, `glow` and `enabled`. `part` and `colorType` are the names in `IOverlay`. A texture takes `%b %f %e %n %m` for the body, fur, eye, nose and mouth types.

A layer keeps its 1.2.1 script (`script`, the lists `externalScripts` and `console`), but none runs: scripts are compiled by CustomNPC+'s Janino.

```json
{"format": 1, "id": "5b2c8a11-7d3e-4f0a-9c44-1e9a6b2d8f30", "kind": "overlay", "key": "npcdbc:custom/paint",
 "fields": {"values": {"hideNose": {"constant": true}}, "lists": {"layers": [
  {"add": "body", "fields": {"values": {"part": {"constant": "Chest"}, "color": {"color": 65280},
   "texture": {"constant": "minecraft:textures/blocks/wool_colored_white.png"}}}}]}}}
```

## A new visible record type
Follow outlines and auras:
- In `core`: a record that is `Identified`, with a `Field` per value, a `RecordType` and, if players select one, a `SelectableBook.Shelf`. `SelectableBook` then keeps who has what.
- In `dbc`: register `SelectableRecordCommand` with the shelf (who may do what, reload, and delete with confirmation are there), and write the drawing. An interface that the old class satisfies too lets drawing exist once.
- Records are live only if `ContentSystem.usesRecords()`. What is drawn then comes from `Content.CLIENT_PLAYERS` and `Content.CLIENT_RESOLVER`, never from the old controllers.

## form
Form records (kind `FORM`): `RecordForm` holds a 1.2.1 form, with the values of a new one there; its looks, sounds and embedded aura, outline and overlay are its `appearance()`. A 1.2.1 file without `formSize` or `keepOriginalSize` means 0 and false, not a new form's values, so the migrator must write both. Its `attributes` and `magic` are what `customAttributes` holds; CustomNPC+ reads them, so without it they do nothing. `magicData` is `formMagicData`.

- `previous` and `next` are 1.2.1's `parentID` and `childID`: a record's parent is inheritance and nothing else.
- Values are not limited to what editors allow: old worlds hold others. A `kiDrainTimer` of 0 crashes 1.2.1, so whoever drains must skip it.
- 1.2.1 takes the need for a tail, and whether it can be cut, from the hair type `ssj4` or `oozaru`. That is a look, so the rule is `FormAppearance.needsTail()`.
- The selection slot `form` and each slot of the Form Wheel hold a record or one of DBC's forms (`PlayerRecords.dbcForms`, 1.2.1's `DBCForm` numbers), never both. Only their owner is told the DBC ones. No screen or request of ours sets them yet, and a client's wheel request leaves one where it sends nothing.
- What a player owns (`PlayerRecords.owned`, such as a skill's level) goes when the record is taken. Their `progress` with it stays: the mastery level of a form (`mastery`) and their own colours (`FormColor`, only the parts they set), kept whether or not they have the form. What clears it says so: the config for taking a form and for a character reset, and the deletion of the record.
- `FormBook` decides who is in which form, with what 1.2.1 checked on the client as well as on the server: nothing else checks it here. The selection slots `form` and `activeForm` reach every client, and with them the player's colours of the form in `activeForm`, which `FormAppearance.customized` puts on it. `PlayerRecords.set` also grants the record, so what only remembers a form, like the one a custom stack came from, is a selection slot instead.
- `FormMasteryRules`, `FormStats`, `FormUpkeep` and `FormTransitions` are the maths, taking plain values. They keep 1.2.1's casts and order of operations: `FormRulesTest` compares them with numbers recorded from 1.2.1 in the game (`src/test/resources/formnumbers`). Don't tidy the arithmetic.
- 1.2.1 loses some changes of DBC's own state: after an ascend, and after a descend that keeps a custom form, the update to the client reads the saved state again. The functions return what the code computes, and the tables hold what is kept.

### Races
- `RecordForm.races()` is who may take the form: `anyRace` and `races` (names such as `dbc:saiyan`, by commas). While a record sets neither, 1.2.1's `race` counts. The converter writes only `race`; editors write the other two, both together.
- `raceLooks` is a list whose entries name their `races` and hold any fields of the Display rows. `RecordForm.appearance(race)` lays the entries of a race over the resolved general look, later over earlier, so a child's entry beats its parent's. Within one record a race belongs in one entry.
- A value is taken away for a race by writing what an unset one reads as (`Field.fallback()`, -1 for a colour), an embedded aura, outline or overlay by `Embed.none()`. An embed in an entry names its record: it can't override the general one.
- Only `FormBook` asks for a race's look so far (the tail). Drawing, sizing and the upkeep's tail rule still take `appearance()`.

## legacy
`LegacyKeys` gives the 1.2.1 entries of one kind their keys and says which entry each old int ID meant. It works on names and IDs only; reading the files is the caller's job.

What an old ID means, first match wins:
1. The file whose name and ID both match the `.dat` map. If two match (a file and its copy in a category), the category one, because 1.2.1 loads it last.
2. The file with the map's name but another ID inside. A copy in a category keeps its outdated ID.
3. A file renamed by hand: the map has the old name for that ID, and so does the `name` (skills: `s_id`) inside the file. 1.2.1 itself loses the ID here.
4. An ID the map doesn't have: the file that carries it, originals before copies. This also covers an unreadable map.
5. Only when the map came from `.dat_old`: a file whose own name is also inside it, and is not in that map, keeps its ID. That is what a rename in the game after that map was written looks like. A download can look the same, so the migrator should log these.

- Otherwise, a file that only happens to carry the ID of a missing entry does not get it. It is probably a download, and old references would silently point to the wrong form.
- Every file gets a key, even one that owns no old ID.
- `missing()` lists the IDs whose file is gone, with the name from the map. The migrator must not drop references to them silently: the file may come back.
- If someone replaced a file (`ssj` renamed to `ssj_v1`, a new `ssj` put in), the ID goes to the new `ssj`. That is a choice; 1.2.1 loses the ID.
- When several categories hold the same file, 1.2.1 keeps whichever the system lists last. We follow the Windows order. The order on Linux can't be known, so the migrator should warn.
- It does not know keys that already exist. Importing an old file after the migration needs its own code.

What the caller must pass, to match what 1.2.1 loads:
- Files in the main folder and one level of categories, no deeper. Skills have no categories: main folder only.
- No `ID` in a form, aura or outline means `NO_ID`. No `id` in a skill means 0, as in 1.2.1.
- The `.dat` map. If it is damaged or absent, the `.dat_old` one with `currentMap` false, because it can predate a rename.
- Pass an empty map if both `.dat` and `.dat_old` are unreadable. Never treat a partly read map as complete.
- Results depend on the whole set of files, so run it once and store the result. Running it again after files change can number clashing names differently.
