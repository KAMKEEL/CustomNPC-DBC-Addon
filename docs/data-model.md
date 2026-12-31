# Current data model and migration reference

Written on 2026-12-26, before the rewrite began. It describes the 1.2.1 data that 2.0 must migrate. For the choices made since, see [`DECISIONS.md`](../DECISIONS.md) and the plan library (branch `plans`).

## Summary

Full parity is achievable for everything still on disk, provided the migrator reads raw NBT and JSON instead of loading old data through the old classes. The old load and save code changes or drops some data by itself.

Three facts shape the migration:

- **Integer IDs are the only identity.** Players, NPCs, forms and ability conditions point at forms, auras, outlines and skills by a per-world number. Every one of those references must be remapped together.
- **The addon owns few files.** Most of its data sits inside CustomNPC+ files, the player’s Forge data and NPC entities in chunks.
- **There are already two save formats.** `main` writes integer IDs. The `ressurrection` branch writes string keys and drops the ID fields, so a world saved there needs its own reader.

This describes `main` at `2d92a3a5` (addon 1.2.1) with the CustomNPC+ commit it pins, `985e03c2`. It comes from reading the code; no `main` world was loaded to confirm it.

## Where data is stored

`<world>/customnpcs/` is the CustomNPC+ save folder. “Host” means another mod or Minecraft owns the file and the addon adds tags to it.

| Location | Format | Owner | Addon data in it |
| --- | --- | --- | --- |
| `customnpcs/customforms/**.json` | NBT-JSON | Addon | Form definitions; a subfolder is a category |
| `customnpcs/customauras/**.json` | NBT-JSON | Addon | Aura definitions; a subfolder is a category |
| `customnpcs/customoutlines/**.json` | NBT-JSON | Addon | Outline definitions; a subfolder is a category |
| `customnpcs/customskills/*.json` | NBT-JSON | Addon | Skill definitions, no categories |
| `customnpcs/custom{forms,auras,outlines,skills}.dat` | Gzip NBT | Addon | ID to name map and `lastID`; `.dat_old` is the backup |
| `customnpcs/playerdata/<uuid>.json` or `.dat` | NBT-JSON or gzip NBT | Host | `DBCInfo`, `Effects`, ability lists |
| `<world>/playerdata/<uuid>.dat` | Gzip NBT | Host | `ForgeData.PlayerPersisted`: DBC character plus addon tags |
| `customnpcs/profiles/<uuid>.dat` and `profiles/backup/` | Gzip NBT | Host | A copy of both player stores for every profile slot |
| Region files, clones, linked NPCs, soulstones, spawners | NBT or NBT-JSON | Host | NPC display, stats, Ki resistance and abilities |
| `customnpcs/abilities/**.json` | NBT-JSON | Host | `DBCAbilityStats` and DBC conditions |
| Item stacks anywhere | NBT | Host | Capsules, Fruit of Might, Potara, DBC gear attributes |
| `config/CustomNpcPlus/dbc/*.cfg` | Forge config | Addon | Five config files, not per world |

Player data is JSON by default. The CustomNPC+ option “Dat Format for PlayerData” switches it to `.dat`, so support both.

Capsule cooldowns, Senzu consumption and pending fusion requests live only in memory. They need no migration.

## How records refer to each other

*Diagram: Every saved reference ends in one of four ID registries (saved references · 4 kinds of holder, 4 registries)*

Holders: save an integer ID\
Player: DBCInfo · Forms: current, unlocked, mastery, timers · Forms: wheel, colors, stacking · Auras: current, selected, unlocked\
Player: PlayerPersisted · Outline: current · Skills: learned skill levels · Form and aura: mirrors of DBCInfo\
NPC: DBCDisplay · Forms: current, selected · Aura: current · Outline: current\
Ability conditions · Form condition: formID when isDBC is false · Skill condition: skillId when isCustom is true\
Registries: one ID counter each, per world\
Forms · Refer to other forms: · parent, child, stacks, · fusion, mastery links\
Auras · Refer to one other · secondary aura\
Outlines · No references\
Skills · No references

Profile slots repeat both player stores, so every inactive slot holds the same kinds of ID. Scripts and commands can also hold IDs or names, and no migrator can rewrite those reliably.

The safe order to remap is outlines, auras, skills, forms, then holders. Form-to-form links need a second pass, because forms refer to each other.

# Schemas: format rules

These rules apply to every schema in the sections below this one. A reader that gets them wrong will load old data without errors and with different values.

## Missing keys

A missing key reads as `0`, `false` or an empty string, not as the default of a newly created record. For example, a form file without `attributes.strMulti` has a strength multiplier of 0, while a new form starts at 1. The schema sections list the exceptions as “guarded” fields.

## Identity

- IDs start at 1. The counter is stored as `lastID` in the `.dat` map, so the ID of a deleted record is normally not reused.
- For forms, auras, outlines and skills, the file name without `.json` is the real name. It replaces the name stored inside the file at load.
- Names are matched without regard to case in lookups, but uniqueness is checked with case. `Goku` and `goku` can both exist.
- If a file’s ID is already taken, or the map gives that ID to another name, the loader moves up to the next free ID. Renaming a file by hand therefore changes its ID.

The `.dat` maps hold a list named `CustomForms`, `CustomAuras`, `CustomOutlines` or `CustomSkills`, with entries `{Name: string, ID: int}`, plus `lastID: int`.

## “None” values

`-1` is the intended “none”. `0` also appears wherever a missing key was read as an int and saved back. Treat `0` as none unless a record with ID 0 really exists. The one exception is DBC form IDs, where `0` means Base (or Minimal for Arcosians).

## Collection shapes

| Java type | Saved as |
| --- | --- |
| `Set<Integer>` | List of `{Integer: int}` |
| `Map<Integer, Integer>` | List of `{Slot: int, Integer: int}` |
| `Map<Integer, Float>` | List of `{Slot: int, Float: double}`; the tag is a double despite its name |
| `Map<Integer, Byte>` | List of `{Slot: int, Byte: byte}` |
| `Map<Integer, Object>` | List of `{Slot: int, Content: compound}` |
| Tag UUIDs | `TagUUIDs`: list of strings, left out when empty |

## NBT-JSON

Definition files are not standard JSON, so a normal JSON parser will reject them.

- Numbers carry a type suffix: `1b`, `1s`, `1L`, `1.0f`, `1.0d`. No suffix means int, or double if there is a decimal point.
- Booleans are `0b` or `1b`.
- A list of ints is read back as an int array, and a list of bytes as a byte array.
- Only quotes are escaped in strings. Newlines are written raw, which matters for overlay scripts.
- Files are UTF-8, and names often contain `§` color codes.
- `NaN` and infinite floats, keys containing `:`, and strings ending in a backslash are written but cannot be read back. The loader logs an error and skips the whole file.

# Player data

A player is split across two stores that must be migrated together: `DBCInfo` in the CustomNPC+ player file, and `PlayerPersisted` in the vanilla player file. Where they overlap, `DBCInfo` wins.

## DBCInfo

Path: the `DBCInfo` compound at the root of the CustomNPC+ player file. Code: `data/PlayerDBCInfo.java`.

| Key | Type | If missing | Meaning |
| --- | --- | --- | --- |
| `CurrentForm` | int | 0 | Active custom form ID |
| `SelectedForm` | int | -1 | Custom form chosen for the next transformation |
| `SelectedDBCForm` | int | -1 | DBC form constant, not a custom form ID |
| `LastFormBeforeStack` | int | -1 | Custom form to return to after a stacked form |
| `UnlockedForms` | int set | empty | Custom form IDs |
| `FormMastery` | int to float map | empty | Form ID to mastery level |
| `FormTimers` | int to int map | empty | Form ID to ticks left |
| `ConfigurableFormColors` | int to object map | unchanged | Form ID to player-chosen colors; empty entries are not saved |
| `FormWheel0` to `FormWheel5` | compound | 0, false | `slot: int`, `formID: int`, `isDBC: boolean` |
| `CurrentAura` | int | 0 | Active aura ID |
| `SelectedAura` | int | 0 | Chosen aura ID |
| `UnlockedAuras` | int set | empty | Aura IDs |
| `addonBonus` | list | none | Stat bonuses; left out when there are none |
| `OverlayManager` | compound | none | Always empty; nothing is read or written |

`FormWheelN.formID` is a DBC form constant when `isDBC` is true and a custom form ID otherwise. Only the second kind may be remapped.

Mastery can exist for a form that is not unlocked, because removing a form keeps its mastery when the config or a script says so. Keep those entries.

Color compounds hold seven ints: `eyeColor`, `hairColor`, `furColor`, `bodyCM`, `bodyC1`, `bodyC2`, `bodyC3`. `-1` means not set.

### Bonuses

Each `addonBonus` entry is `{ID: string, Type: byte, "0", "1", "2", "3", "5": float}`. The numeric keys are Strength, Dexterity, Constitution, Willpower and Spirit. Mind (`4`) has no bonus.

`Type` is 0 for percentage, 1 for flat and 2 for multiplicative. `ID` is the bonus name and is unique per player.

## PlayerPersisted

Path: `ForgeData.PlayerPersisted` in `<world>/playerdata/<uuid>.dat`. Code: `data/dbcdata/DBCData.java`.

### Addon tags that exist only here

| Key | Type | If missing | Meaning |
| --- | --- | --- | --- |
| `outlineID` | int | -1 | Active outline; not stored in `DBCInfo` |
| `customSkills` | int to object map | none | Skill ID to `{lvl: int, id: int}` |
| `addonCurrentHeat` | float | 0 | Heat built up in the current form |
| `DBCBaseFlightSpeed` | float | 1.0 | Flight speed setting |
| `DBCDynamicFlightSpeed` | float | 1.0 | Flight speed setting |
| `DBCSprintSpeed` | float | 1.0 | Sprint speed setting |
| `DBCFlightSpeedRelease` | int | 100 | Flight speed release |
| `DBCisFlying` | boolean | false | Currently flying |
| `DBCFlightEnabled` | boolean | true | Flight allowed |
| `DBCFlightGravity` | boolean | true | Gravity while flying |
| `DBCIsFnPressed` | boolean | false | Input state; safe to reset |

### Mirrors of DBCInfo

`addonFormID`, `auraID` and `addonFormLevel` are overwritten from `DBCInfo` on every load. Rebuild them and do not treat them as a source. `addonFormLevel` can include a fusion partner’s mastery, so it may be higher than the player’s own.

### DBC tags the addon reads and rewrites

The addon writes these back on every save, but DBC defines them. Copy the whole `PlayerPersisted` compound unchanged except for the addon tags above. It also holds DBC data the addon does not write, such as techniques.

| Key | Type | Meaning |
| --- | --- | --- |
| `jrmcStrI`, `jrmcDexI`, `jrmcCnsI`, `jrmcWilI`, `jrmcIntI`, `jrmcCncI` | int | STR, DEX, CON, WIL, MND, SPI |
| `jrmcBdy`, `jrmcEnrgy`, `jrmcStamina` | int | Body, Ki, Stamina |
| `jrmcTpint` | int | Training points |
| `jrmcHar4va` | int | Knockout seconds left |
| `jrmcSaiRg`, `jrmcEf8slc`, `jrmcGyJ7dp` | int | Rage, heat, pain |
| `jrmcAuraColor`, `jrmcArcRsrv`, `jrmcAfGFtStFT` | int | Aura color, Arcosian reserve, SSJ4 flag |
| `jrmcRace`, `jrmcClass`, `jrmcPwrtyp`, `jrmcAccept` | byte | Character identity |
| `jrmcState`, `jrmcState2`, `jrmcRelease`, `jrmcAlign`, `jrmcTlmd` | byte | Form states, release, alignment, tail |
| `jrmcSSlts`, `jrmcSSltX` | string | Skills, racial skills |
| `jrmcStatusEff`, `jrmcSettings` | string | Status effects, settings |
| `jrmcFormMasteryRacial_<race name>` | string | Racial mastery; one key per race the player has used |
| `jrmcFormMasteryNonRacial` | string | Kaioken, UI and similar mastery |
| `jrmcDNS`, `jrmcDNSH` | string | Appearance and hair |
| `jrmcMajinAbsorptionData`, `jrmcFuzion` | string | Absorption, fusion members |

## Effects

Path: the `Effects` list at the root of the CustomNPC+ player file. Entries are `{id: int, index: int, duration: int, level: byte}`.

Addon effects have `index` 1. Other values belong to CustomNPC+ or other addons and must pass through unchanged. The ID table is under Frozen constants.

## Abilities

The same file holds `PlayerAbilities` (list of ability key strings) and `ActiveToggles` (list of `{Key: string, State: int}`). Addon toggles use keys such as `npcdbc:kaioken`. CustomNPC+ deletes keys it cannot resolve, so the new mod must register the same ones.

## Profiles

`profiles/<uuid>.dat` holds `CurrentSlotId`, `Slots` and `SharedQuestTimestamps`. Each entry in `Slots` has a `Components` compound with two parts:

- `CNPC+`: a full CustomNPC+ player compound, including `DBCInfo` and `Effects`
- `DBC`: a full copy of `PlayerPersisted`

For the active slot, the live player files are newer than the profile copy. Inactive slots exist only in the profile file. Rollback backups in `profiles/backup/<uuid>/` have the same structure.

# Forms

One file per form: `customnpcs/customforms/[category/]<name>.json`. Code: `data/form/`.

“New” is the value a freshly created form gets. Unless a row says “guarded”, a missing key reads as `0`, `false` or empty instead.

## Root

| Key | Type | New | Notes |
| --- | --- | --- | --- |
| `ID` | int | next ID | Guarded: missing means a new ID |
| `name` | string | file name | Ignored on load; the file name wins |
| `menuName` | string | `§aNEW` | Display name with color codes |
| `race` | int | -1 | -1 all, 0 to 5 a single race, 12 all Saiyans |
| `timer` | int | -1 | Form duration; -1 means unlimited |
| `childID`, `parentID` | int | -1 | Form IDs; reset to -1 in memory if the target is missing |
| `fromParentOnly` | boolean | true |  |
| `requiredForm` | int to byte map | empty | Race to DBC form state; not custom form IDs |
| `mindRequirement` | int | 0 |  |
| `attributes` | compound | 1.0 each | `strMulti`, `dexMulti`, `willMulti`: float |
| `sounds` | compound | see code | `ascendSound`, `descendSound`: string |
| `TagUUIDs` | string list | none | CustomNPC+ tags; unknown tags are dropped on save |
| `overlayTypes` | byte array | none | Disabled overlay types, by ordinal; stored at the root, not in `rendering` |

## formMastery

| Key | Type | New |
| --- | --- | --- |
| `maxLevel` | float | 100 |
| `instantTransformationUnlockLevel` | float | -1 |
| `kiDrain`, `kiDrainTimer` | float, int | 1, 100 |
| `healthRequirement` | float | 100 |
| `dodgeChance`, `damageNegation` | float | 0, 0 |
| `maxHeat`, `painTime` | int | 0, 0 |
| `painThreshold` | int | 25, guarded |
| `movementSpeed`, `tailCutChance` | float | 1, 100 |

The scaling blocks are compounds of three floats:

| Block | `flat` | `perLevel` | `minOrMax` |
| --- | --- | --- | --- |
| `attributeMulti` | 1.0 | 0.01 | 1.5, stored as `max` |
| `kiDrainMulti` | 1.0 | -0.01 | 0.1 |
| `heatMulti` | 1.0 | -0.01 | 0 |
| `painMulti` | 1.0 | -0.01 | 0 |
| `healthRequirementMulti` | 1.0 | 0.01 | 5 |
| `dodgeMulti` | 1.0 | 0.01 | 2 |
| `damageNegationMulti` | 1.0 | 0.01 | 2 |
| `movementSpeedMulti` | 1.0 | 0.01 | 1.5 |
| `tailCutMulti` | 1.0 | -0.01 | 0 |

The gain blocks are `update`, `attack`, `damaged` and `fireKi`. Each holds floats `gain`, `multiDivPlus`, `flat`, `perMind` and `max`. New values are 0.03, 100, 1.0, 0.001 and 5, except that `update.gain` is 0.01.

Three more blocks sit inside `formMastery`. All are guarded: if the block is missing, the new-form values stay.

| Block | Contents and new values |
| --- | --- |
| `racialBonuses` | `absorptionEnabled` false, `absorptionMulti` 1, `powerPointEnabled` false, `powerPointCost` 100, `powerPointGrowth` 0, `powerPointMultiNormal` 1, `powerPointMultiBasedOnPoints` -1, `powerPointMastery` {`flat` 1.0, `perLevel` -0.01, `minOrMax` 0} |
| `destroyerConfigs` | `enabled` false, `damage` 0.8, `flat` 1.0, `perLevel` 0.01, `minOrMax` 1.5 |
| `masteryLinkData` | Race number (as a string key) to {`formID`: int, `isCustom`: boolean} |

`masteryLinkData.formID` is a custom form ID when `isCustom` is true and a DBC form constant otherwise.

## rendering

| Key | Type | New | Notes |
| --- | --- | --- | --- |
| `auraID`, `outlineID` | int | -1 | Guarded; references |
| `auraColor`, `kiBarColor` | int | -1 |  |
| `eyeColor`, `hairColor`, `furColor`, `bodyCM`, `bodyC1`, `bodyC2`, `bodyC3` | int | -1 | -1 means not overridden; a missing key reads as 0, which is black |
| `hairCode` | string | empty | DBC hair code |
| `hairType` | string | `base` | Guarded; `base`, `ssj`, `ssj2`, `ssj3`, `ssj4`, `oozaru`, `raditz` |
| `bodyType` | string | empty | `firstform`, `secondform`, `thirdform`, `finalform`, `ultimatecooler`, `golden` |
| `formSize` | float | 1.0 |  |
| `formWidth` | float | 1.0 | Guarded; ignored unless the tag is a float |
| `keepOriginalSize` | boolean | true |  |
| `hasArcoMask`, `effectMajinHair`, `hasBodyFur`, `hasPupils`, `isBerserk`, `isCustomizable` | boolean | false |  |
| `hasEyebrows` | boolean | true | Guarded |
| `furType` | int | 0 |  |
| `hasOverlays` | boolean | false | Turns the overlay chain on |
| `overlayData` | compound | empty | `overlay0`, `overlay1` and so on; reading stops at the first gap |
| `disabledParts` | byte array | none | Face part ordinals |
| `enabled` | boolean | false | Belongs to the face data, not to rendering as a whole |
| `faceData` | compound | empty | `face0` to `face5` and `faceAll`, each with one boolean per face part; true means hidden |

Each overlay is a compound:

| Key | Type | Notes |
| --- | --- | --- |
| `enabled` | boolean |  |
| `type`, `colorType` | int | Enum ordinals |
| `texture` | string |  |
| `color` | int | Guarded, white; ignored unless `colorType` is 0 (custom) |
| `alpha` | float | Guarded, 1 |
| `glow` | boolean |  |
| `Script` | compound | Janino script: `script` (source), `externalScripts`, `console`, and a type marker |

An out-of-range `type` or `colorType` throws, and the loader then skips the whole form.

## stackableForms

| Key | Type | New | Guarded |
| --- | --- | --- | --- |
| `vanillaStackable` | boolean | false | No |
| `kaiokenStackable`, `uiStackable`, `godStackable`, `mysticStackable` | boolean | true | No |
| `uiStrength`, `uiState2Factor`, `godStrength`, `mysticStrength` | float | 1 | No |
| `legendaryStrength`, `divineStrength`, `majinStrength` | float | 1 | Yes, 1 |
| `useLegendaryConfig`, `useDivineConfig`, `useMajinConfig` | boolean | false | Yes, but missing reads as true |
| `legendaryID`, `divineID`, `majinID`, `fusionID` | int | -1 | Yes, -1 |

`kaiokenDrainData` holds `multi`, `multipliesCurrentFormDrain`, `balanceNormal` and `balanceStrained`. `kaiokenMultiData` holds `isUsingGlobal`, `attributeScalar` and `multis`. The balance and `multis` compounds each have float keys `0` to `5`.

If `kaiokenDrainData` is missing, `multipliesCurrentFormDrain` becomes true. If `kaiokenMultiData` is missing, `isUsingGlobal` becomes true. New forms have both as false.

## Other blocks

| Block | Contents |
| --- | --- |
| `stackableCustomForms` | `customStackable`: boolean, and `stack0` to `stack3`, each {`fromFormID`, `toFormID`: int} |
| `formAdvanced` | Stat name to {`enabled`: boolean, `bonus`: int, `multiplier`: float}; only enabled stats are saved |
| `formAttributes` | Attribute key to float, such as `dbc.Strength` |
| `formMagicAttributes` | Attribute key to {magic ID as string: float} |
| `formMagicData` | `Override`: boolean (true if the block is missing) and `Data`: magic ID as string to {`Dmg`, `Split`: float} |

Magic IDs belong to CustomNPC+ and must not be remapped with form IDs.

# Auras, outlines and skills

These three registries use the same file and ID scheme as forms, with much smaller records.

## Auras

File: `customnpcs/customauras/[category/]<name>.json`. Code: `data/aura/`.

The root holds `ID`, `name`, `menuName`, `TagUUIDs` and `secondaryAuraID` (int, guarded as -1, another aura). Everything else is in `rendering`, where almost every key is guarded:

| Key | Type | If missing |
| --- | --- | --- |
| `type` | string | Empty type, meaning no 3D aura; an unknown name becomes `default` |
| `type2D` | string | 2D type `default` |
| `texture1`, `texture2`, `texture3` | string | empty |
| `color1`, `color2`, `color3`, `alpha`, `speed` | int | -1 |
| `size` | float | 1.0 |
| `copyDBCSuperformColors` | boolean | true, although a new aura has false |
| `hasLightning` | boolean | false |
| `lightningColor`, `lightningAlpha`, `lightningSpeed`, `lightningIntensity` | int | -1 |
| `kaiokenOn`, `kaiokenOverrides` | boolean | true |
| `kaiokenColor`, `kaiokenAlpha` | int | -1 |
| `kaiokenSize` | float | 1.0 |
| `overrideDBCAura` | boolean | false |
| `kettleModeCharging`, `kettleMode` | boolean | false |
| `auraSound` | string | `jinryuudragonbc:DBC.aura` |
| `kaiokenSound` | string | empty |
| `outlineID` | int | -1; reference |
| `outlineAlwaysOn` | boolean | false |

## Outlines

File: `customnpcs/customoutlines/[category/]<name>.json`. Code: `data/outline/Outline.java`.

All keys are at the root and only `ID` is guarded.

| Key | Type | New |
| --- | --- | --- |
| `ID`, `name`, `TagUUIDs` | as above |  |
| `menuName` | string | Always overwritten with `name` on save |
| `innerColor`, `innerAlpha` | int, float | `00ffff`, 1 |
| `outerColor`, `outerAlpha` | int, float | `ffffff`, 1 |
| `size`, `speed`, `noiseSize` | float | 1, 1, 1 |
| `colorSmoothness`, `colorInterpolation` | float | 0.2, 0.55 |
| `pulsingSpeed` | float | 0 |

## Skills

File: `customnpcs/customskills/<string ID>.json`. Code: `data/skill/CustomSkill.java`.

| Key | Type | Notes |
| --- | --- | --- |
| `id` | int | Lowercase, unlike `ID` elsewhere; missing reads as 0 |
| `s_id` | string | String ID; the file name wins |
| `name` | string | Display name, optional; not the identity |
| `description` | string | Optional |
| `maxLevel` | int | 1 to 10 when created |
| `tpCosts`, `mindCosts` | int array | One entry per level |

Skills have no tags and no categories. A player’s level is stored under `customSkills` in `PlayerPersisted`, not in the skill file.

# NPCs, abilities and items

This data has no files of its own. It travels inside NPC, ability and item NBT, so copies can sit in unloaded chunks and chests for years.

## Where NPC data turns up

- NPC entities in region files
- `customnpcs/clones/` in the world, and the `customnpcs/clones/` folder in the game directory
- `customnpcs/linkednpcs/`
- Filled soulstones, mob spawners and natural spawn entries
- `PlayerCompanion` in a player file
- `TransformDisplay` and `TransformStats` on NPCs that change at night, which can be partial compounds

## DBCDisplay

Code: `data/npc/DBCDisplay.java`. `DBCDisplayEnabled` (boolean) sits next to the `DBCDisplay` compound at the root of the NPC. When it is false the compound is not written.

| Key | Type | Notes |
| --- | --- | --- |
| `DBCFormID`, `DBCSelectedForm` | int | Form references; the second has no `ID` suffix |
| `DBCAuraID` | int | Aura reference |
| `DBCOutlineID` | int | Outline reference; new NPCs save 0, not -1 |
| `DBCFormLevel` | float | Written but never read |
| `DBCRace` | int | Read as a byte |
| `DBCAuraOn`, `DBCIsTransforming`, `DBCIsKaioken` | boolean |  |
| `DBCRage` | int |  |
| `DBCHair`, `DBCHairType` | string |  |
| `DBCHairColor`, `DBCEyeColor`, `DBCFurColor`, `DBCBodyCM`, `DBCBodyC1`, `DBCBodyC2`, `DBCBodyC3` | int |  |
| `DBCEyeType`, `DBCMouthType`, `DBCNoseType`, `DBCBodyType`, `DBCFurType`, `DBCArcoState` | int |  |
| `DBCTailState` | byte |  |
| `DBCFemale`, `DBCUseSkin`, `DBCArcoMask`, `DBCFur`, `DBCHasPupils` | boolean |  |
| `DBCHasEyebrows` | boolean | Guarded, true |
| `DBCFemaleBreastSize` | int | Guarded, 1 |
| `kiWeaponLeft`, `kiWeaponRight` | compound | `weaponType`: byte, `colorColor`: int, `colorAlpha`, `offsetX/Y/Z`, `scaleX/Y/Z`: float |
| `enabled` | boolean | Face data switch, not the display switch |
| `DBCFaceData` | compound | `Face_0` to `Face_5` and `Face_All`; same content as form `faceData` with different key names |

A `DBCOverlayManager` compound is also written at the root. It is always empty.

## DBCStats

Code: `data/npc/DBCStats.java`. `DBCStatsEnabled` and `DBCCanBeLockedOn` (guarded, true) are at the NPC root. The `DBCStats` compound is written only when enabled.

| Key | Type | New |
| --- | --- | --- |
| `DBCFriendlyFist`, `DBCIgnoreDex`, `DBCIgnoreBlock`, `DBCIgnoreEndurance`, `DBCIgnoreKiProtection`, `DBCIgnoreFormReduction`, `DBCIsDefensePen` | boolean | false |
| `DBCFriendlyFistTime` | int | 6; values of 0 or less become 6 |
| `DBCDefensePen` | int | 10 |
| `DBCRelease` | byte | 100 |
| `DBCDodgeChance` | float | 0 |

The addon also adds `KiRes` (float, guarded, 1.0) to the CustomNPC+ `Resistances` compound.

## Abilities

Ability presets are in `customnpcs/abilities/`. NPCs and chained abilities can hold inline copies.

### DBCAbilityStats

Path: `customData.DBCAbilityStats` in an ability. Code: `data/ability/DBCAbilityStats.java`.

| Key | Type | New |
| --- | --- | --- |
| `Enabled`, `FriendlyFist`, `IgnoreDex`, `IgnoreBlock`, `IgnoreEndurance`, `IgnoreKiProtection`, `IgnoreFormReduction`, `HasDefensePen` | boolean | false |
| `FriendlyFistTime`, `DefensePen` | int | 6, 10 |
| `KiCost`, `KiDrain`, `StaminaCost`, `StaminaDrain` | int | 0 |
| `KiCostPercent`, `KiDrainPercent`, `StaminaCostPercent`, `StaminaDrainPercent` | boolean | false |
| `PlayerDamageType` | int | 0; 0 default, 1 flat, 2 melee, 3 Ki, 4 CNPC |
| `ScalingAttribute`, `ScalingMultiplier` | int, float | 0, 1.0 |
| `FlatDamage` | int | 100 |
| `UsePlayerSettings` | boolean | true, guarded |
| `ScalingSetCount` | int | 1; limited to 1 to 3 |
| `ScalingSets` | list | `Attribute`, `StatType`: int; `StatEnabled`, `KiFist`, `KiWeapon`, `KiInfuse`: boolean; `Multiplier`: float |
| `BarrierScalingEnabled`, `HealScalingEnabled` | boolean | false |
| `HealingMode` | int | 0; 0 flat, 1 percent |

### DBC conditions

Conditions are entries in an ability’s `conditions` list. CustomNPC+ writes `typeId`, `name`, `userType` and `filter`; the addon adds the rest.

| `typeId` | Addon keys |
| --- | --- |
| `condition.npcdbc.form` | `formID`: int, `isDBC`, `transformed`, `formUnlocked`: boolean, `race`: int |
| `condition.npcdbc.skill` | `skillId`, `skillLevel`: int, `isCustom`: boolean |
| `condition.npcdbc.race` | `race`: int |
| `condition.npcdbc.class` | `dbcClass`: int |
| `condition.npcdbc.level` | `level`, `compareType`: int |
| `condition.npcdbc.stat` | `statType`: int, plus the threshold keys |
| `condition.npcdbc.dbc_effect` | `effectId`: int, the ordinal of `DBCStatusEffects`; `effectType`: int |
| `condition.npcdbc.ki_threshold`, `condition.npcdbc.stamina_threshold` | Threshold keys only |
| `condition.npcdbc.fused`, `condition.npcdbc.locked_on` | None |

The threshold keys come from CustomNPC+: `thresholdFlat`, `thresholdPercent`, `percent` and `thresholdType`.

## Items

Item type is stored as damage, so the order of each list is part of the save format.

| Registry name | Damage values |
| --- | --- |
| `npcdbc:kicapsule`, `npcdbc:healthcapsule`, `npcdbc:staminacapsule` | 0 Base, 1 Super, 2 Mega, 3 Giga, 4 Superior, 5 Master |
| `npcdbc:misccapsule` | 0 KO, 1 Revive, 2 Heat, 3 PowerPoint, 4 Absorption, 5 Strain, 6 NoFuse, 7 Exhausted |
| `npcdbc:regencapsule` | 0 to 2 HP, 3 to 5 Ki, 6 to 8 Stamina; Base, Super, Mega in each group |
| `npcdbc:potara` | 0 to 2 for tiers One to Three |
| `npcdbc:item.fruitofmight` | None; the `item.` prefix is part of the name |

A split Potara has `Side` (`LEFT` or `RIGHT`) and, if unique earrings are on, `Hash` (six characters). Matching hashes identify a pair, so both must be kept exactly.

Any item can carry DBC gear data in the CustomNPC+ `RPGCore` compound:

- `Attributes`: `dbc.Strength`, `dbc.Dexterity`, `dbc.Constitution`, `dbc.WillPower`, `dbc.Spirit`, and each with a `.Multi` suffix
- `Requirements`: `dbc_level`, `dbc_race`, `dbc_class`, each an int

# Frozen constants

These numbers and strings are written to saves. The new mod can use any names in code, but the old values must keep their meaning in the migrator.

## Characters

| Kind | Values |
| --- | --- |
| Race | 0 Human, 1 Saiyan, 2 Half-Saiyan, 3 Namekian, 4 Arcosian, 5 Majin; in form files also -1 all and 12 all Saiyans |
| Class | 0 Martial Artist, 1 Spiritualist, 2 Warrior |
| Attribute | 0 STR, 1 DEX, 2 CON, 3 WIL, 4 MND, 5 SPI |
| Player setting | 0 Kaioken, 1 form selection, 2 dodge, 4 fusion, 6 Potential Unleashed, 9 Ki Fist, 10 Ki Protection, 11 Ultra Instinct, 12 Friendly Fist, 13 Ki Weapon, 14 and 15 Instant Transmission, 16 God of Destruction |
| DBC skill | 0 Fusion, 1 Jump, 2 Dash, 3 Fly, 4 Endurance, 5 Potential Unlock, 6 Ki Sense, 7 Meditation, 8 Kaioken, 9 God Form, 10 Old Kai Unlock, 11 Ki Protection, 12 Ki Fist, 13 Ki Boost, 14 Defense Penetration, 15 Ki Infuse, 16 Ultra Instinct, 17 Instant Transmission, 18 God of Destruction |

## DBC form constants

The low numbers mean different forms for different races, so a value is only complete together with a race.

| Race | Values |
| --- | --- |
| Human | 0 Base, 1 Full Release, 2 Buffed, 3 God |
| Saiyan, Half-Saiyan | 0 Base, 1 SSJ, 2 Grade 2, 3 Grade 3, 4 Mastered SSJ, 5 SSJ2, 6 SSJ3, 7 Great Ape, 8 Super Great Ape, 9 God, 10 Blue, 14 SSJ4, 15 Blue Evolved |
| Namekian | 0 Base, 1 Full Release, 2 Giant, 3 God |
| Arcosian | 0 Minimal, 1 First, 2 Second, 3 Third, 4 Final, 5 Super, 6 Ultimate, 7 God |
| Majin | 0 Base, 1 Evil, 2 Full Power, 3 Pure, 4 God |
| Any | 21 Mystic, 24 God of Destruction, 25 Legendary, 26 Divine, 27 Majin, 31 to 36 Kaioken levels, 40 Mastered Ultra Instinct, 41 and up Ultra Instinct levels |

Ultra Instinct levels run from 41 for as many levels as the DBC config defines.

## Effects

All use effect index 1.

| ID | Effect | ID | Effect |
| --- | --- | --- | --- |
| 1 | Health regen | 9 | Chocolated |
| 2 | Ki regen | 10 | Darkness |
| 3 | Stamina regen | 11 | Zenkai |
| 4 | Namek regen | 12 | Potara |
| 5 | Fruit of Might | 13 | Exhausted |
| 6 | Bloated | 14 | Human Spirit |
| 7 | Meditation | 15 | Cold Blooded, not registered |
| 8 | Overpower | 16 | Ki Defense, not registered |

## Rendering enums

| Enum | Values |
| --- | --- |
| Overlay `type` | 0 ALL, 1 Face, 2 Eyebrows, 3 EyeWhite, 4 LeftEye, 5 RightEye, 6 Nose, 7 Mouth, 8 Chest, 9 Arms, 10 RightArm, 11 LeftArm, 12 Legs, 13 RightLeg, 14 LeftLeg |
| Overlay `colorType` | 0 Custom, 1 Eye, 2 Hair, 3 Fur, 4 BodyCM, 5 BodyC1, 6 BodyC2, 7 BodyC3 |
| Face part | 0 Eyebrows, 1 EyeWhite, 2 LeftEye, 3 RightEye, 4 Nose, 5 Mouth |
| 3D aura `type` | empty, `default`, `ssgod`, `ssb`, `shinka`, `ssrose`, `ssroseevo`, `ultimate`, `ui`, `godofdestruction` |
| 2D aura `type2D` | `none`, `default`, `base`, `ssgod`, `ssb`, `shinka`, `ssrose`, `ssroseevo`, `ultimate`, `ui`, `mui`, `godofdestruction`, `godofdestructiontoppo`, `jiren`, `kettle` |

In `faceData`, face parts are saved by name (`Eyebrows`, `EyeWhite` and so on). In `disabledParts` they are saved by number.

`formAdvanced` stat names are `Melee`, `Defense`, `Body`, `Stamina`, `EnergyPower`, `EnergyPool`, `Speed`, `RegenRateBody`, `RegenRateStamina`, `RegenRateEnergy` and `FlySpeed`.

## Ability keys

Toggles: `npcdbc:friendly_fist`, `swoop`, `kaioken`, `fusion`, `ki_fist`, `ki_protection`, `ki_weapon`, `potential_unleashed`, `ultra_instinct` and `god_of_destruction`, all with the `npcdbc:` prefix.

## Config files

The files in `config/CustomNpcPlus/dbc/` are `general.cfg`, `gameplay.cfg`, `effects.cfg`, `capsules.cfg` and `client.cfg`. Options are matched by category and full title text, for example `Should Custom Forms be removed on character reset?`. Rewording a title resets that option to its default.

# Migration

The recommended design converts definitions and player files once, at first server start, and converts NPCs and items as they load. A permanent table of old IDs connects the two.

## Requirements

1. **Read raw tags.** Parse NBT and NBT-JSON directly. Do not run old data through the old classes, for the reasons under Known data hazards.
2. **Keep a permanent ID table per world.** Store old ID to new identity for forms, auras, outlines and skills. NPCs in unloaded chunks and old clones will need it long after the first start.
3. **Never reuse an old ID.** The table must also remember IDs whose record is gone, so an old reference cannot land on something new.
4. **Keep unresolved references.** Save the old number and log it instead of clearing it. An admin may restore the missing file later.
5. **Apply the old missing-key rules.** Fill gaps with the values in the schema sections, not with the new mod’s defaults.
6. **Pass through what is not ours.** Copy unknown keys and all DBC tags unchanged.
7. **Write a version number.** Old saves have none, so every new record should start with one.
8. **Back up first, and make it repeatable.** Copy `customnpcs/` and the world’s `playerdata/` before writing. A second run must change nothing.

## Telling the formats apart

The check has to be per record, because a world opened on `ressurrection` can hold both formats at once.

| Record | `main` format | `ressurrection` format |
| --- | --- | --- |
| Form, aura, outline file | No `key` | Has `key`, such as `npcdbc:custom/super saiyan` |
| Skill file | `s_id` and `id` | `key` and `ID` |
| Player forms and auras | `CurrentForm`, int lists | `CurrentFormKey`, string lists |
| Player custom skills | `{Slot, Content}` | `{key, lvl}` |
| Player outline | `outlineID` | `outlineKey` |
| NPC | `DBCFormID`, `DBCSelectedForm`, `DBCAuraID`, `DBCOutlineID` | `DBCFormKey`, `DBCSelectedFormKey`, `DBCAuraKey`, `DBCOutlineKey` |
| Ability conditions | `formID`, `skillId` | `formKey`, `skillKey` for custom entries |

In the `ressurrection` format, an empty reference has no tag at all. `KEYED_REWORK_PLAN.md` on the `ressurrection` branch lists every renamed tag.

## Order of work

1. Back up the world data.
2. Read the four `.dat` maps and all definition files, and build the ID table. If a map is unreadable, use its `.dat_old`.
3. Convert outlines, then auras, then skills, then forms.
4. Resolve links between forms, and between auras, in a second pass.
5. Convert ability presets and their conditions.
6. Convert player files, `PlayerPersisted` and every profile slot, including offline players.
7. Convert clones and linked NPCs.
8. Write a report: counts per type, unresolved references and skipped files.
9. From then on, convert NPCs and spawners when their chunk loads, and soulstones when they are used.

Item registry names, damage values and gear attribute keys can stay the same, which avoids converting items at all.

## Scripts and commands

User scripts call `kamkeel.npcdbc.api` with names and integer IDs, for example `setCustomForm(int)` and `setAura(String)`. A migrator cannot rewrite these reliably.

Keep the API package, its method signatures and its script event names, and let integer arguments resolve through the ID table. Name lookups must stay case-insensitive.

## Decisions

The choices this review left open are answered in [`DECISIONS.md`](../DECISIONS.md) and the plan library (branch `plans`). Older releases load into 1.2.1 first, and CustomNPC+ or its successor stays a dependency.

# Known data hazards

The current code can lose or change saved data in the cases below. All were found by reading `main`; those under “Tested in game” were also reproduced in a 1.2.1 world. Paths are relative to `src/main/java/kamkeel/npcdbc/`.

## Data the old code loses

| Problem | Where | What the migrator should do |
| --- | --- | --- |
| Custom form stacks are resolved while forms are still loading. A stack pointing to a form that loads later becomes -1, and the next save of that form writes -1 | `data/form/FormStack.java:28` | Read `fromFormID` and `toFormID` from the raw file. Stacks already saved as -1 are gone |
| Outline `menuName` is overwritten with `name` on every save | `data/outline/Outline.java:34` | Copy what is on disk; the lost text cannot be recovered |
| A learned skill whose definition is missing causes a null pointer error while the player’s data loads | `data/skill/CustomSkillContainer.java:33` and `:63` | Keep the ID and level as an unresolved reference |
| A learned skill is dropped on save if its definition is no longer registered | `data/dbcdata/DBCData.java:239` | Same as above |
| Skill levels above the current maximum are lowered on load, then saved | `data/skill/CustomSkillContainer.java:63` | Keep the stored level and limit it only when used |
| Player form colors are dropped on load if the form is missing | `data/PlayerDBCInfo.java:483` | Keep them as unresolved |
| Turning off an NPC’s DBC display or stats deletes its settings on the next save | `data/npc/DBCDisplay.java:187`, `data/npc/DBCStats.java:49` | Nothing to recover; use new-NPC defaults if it is turned on again |
| A file with `NaN`, an infinite float or a bad overlay ordinal is skipped as a whole | CustomNPC+ `NBTJsonUtil`, `data/overlay/Overlay.java` | Use a tolerant parser, repair the one value, and report it |

## Data that is easy to misread

| Problem | Where | What the migrator should do |
| --- | --- | --- |
| When a form, aura or outline in a category gets a new ID at load, it is saved to the root folder before its category is known. Two files with the same name remain | `controllers/FormController.java:134`, before `:138` | Prefer the copy in the category folder and report the duplicate |
| A duplicate ID is settled by file listing order, which depends on the file system | `controllers/FormController.java:108` | Trust the `.dat` map first, then the ID in the file; report conflicts |
| `CurrentForm`, `CurrentAura` and `SelectedAura` read as 0 when missing, not -1 | `data/PlayerDBCInfo.java:457`, `:469`, `:470` | Treat 0 as none unless record 0 exists |
| NPC outline is 0 by default | `data/npc/DBCDisplay.java:102` | Same |
| `formID` means a DBC form or a custom form depending on a flag beside it | Form wheel, mastery links, form condition | Check `isDBC` or `isCustom` before remapping |
| An aura file without an `ID` takes its number from the form counter | `data/aura/Aura.java:54` | Give it a new identity; nothing can refer to it yet |
| `enabled` inside `rendering` and `DBCDisplay` belongs to the face data | `data/form/FacePartData.java:153` | Map it to the face settings only |
| `addonFormLevel` can include a fusion partner’s mastery | `data/dbcdata/DBCData.java:404` | Ignore it and use `FormMastery` |

## Behavior that affects stored values

- `Outline.setSpeed` stores the outline’s size instead of the speed passed to it (`data/outline/Outline.java:93`). Values set by scripts may look wrong but are what players see today, so migrate them as stored.
- Capsule items are registered only if their config option is on. Disabling one removes the item from the game, so check the config before testing a world.
- Death, or Ki or release reaching 0, clears the current form. A cleared `CurrentForm` is normal and not a sign of lost data.

## Tested in game

These were reproduced on Windows by opening worlds saved by 1.2.1, some of them damaged on purpose.

| Case | What 1.2.1 did |
| --- | --- |
| Form stack pointing to a form in a category folder | The link became -1 on the next load, and saving the form wrote -1 to its file |
| Learned skill with its file deleted | The player’s data failed to load and the single-player game crashed on join |
| Overlay `colorType` of 99, or `NaN` in `formSize` | The whole form was skipped, and the player’s saved colors for it were dropped in memory |
| Copy of a form file with the same ID, in a category folder | It got a new ID and a second file in the root folder; the category copy kept the old ID |
| NPC `DBCFormLevel` | Written as 33, read back as 0 |
| Missing parent form, aura or outline file | The parent became -1 in memory only; the form’s file did not change |

## Found while testing

| Problem | Where | What the migrator should do |
| --- | --- | --- |
| A form file renamed by hand gets a new ID, because the `.dat` map still reserves the old ID for the old name. Everything that used the old ID stops working | `controllers/FormController.java:122` | If the map’s name has no file and another file carries that ID, treat it as a rename and keep the ID |
| Player files are read only in the format set in the CustomNPC+ config, `.json` or `.dat`. After a switch, files in the other format stay behind unused | CustomNPC+ `PlayerDataController.loadPlayerData` | Read the config to pick the format; report leftovers and do not merge them |
| After loading a truncated `.dat` map, the map stayed broken and its good `.dat_old` copy was deleted. IDs survived because each file also stores its own | `controllers/AuraController.java:328`, and the same code for forms, outlines and skills | Fall back to the ID in each file |
| `PlayerDBCInfo.addFormWheel` always stores form 0. Nothing in the mod calls it | `data/PlayerDBCInfo.java:80` | Nothing; saved wheels come from the form wheel screen, which works |

# Parity tests

Parity is proven when a set of real `main` worlds converts with no unexplained difference between the raw old data and the new data. The first step is to create those worlds while the 1.2.1 build still runs.

## Test worlds

- [ ] A world made on 1.2.1 that sets every field in the schema sections to a value other than its default
- [ ] A copy of a real server world, with permission and with personal data removed
- [ ] A world opened on `ressurrection`, if that format is supported
- [ ] A damaged world: missing definitions, duplicate IDs, a file renamed by hand, an unreadable `.dat` map, a bad overlay ordinal
- [ ] Player files in both `.json` and `.dat` format

## Automated checks

1. **Field check.** Flatten each old record to path and value pairs, and compare with the new record through an explicit mapping list. A path that is not in the list fails the test, so nothing is skipped silently.
2. **Reference check.** Every old reference resolves to a record with the same old ID, or appears in the report as unresolved.
3. **Missing-key check.** Remove each key in turn from a complete file, and compare the result with what 1.2.1 loads.
4. **Repeat check.** Running the migration twice gives identical files.
5. **Count check.** Totals for forms, auras, outlines, skills, unlocked entries, mastery entries and profile slots match before and after.

## In-game checks

- [ ] Ascend and descend through a parent and child chain, a stacked form and a fusion form
- [ ] Compare attributes, Ki drain, heat, pain and dodge at mastery 0, 50 and maximum
- [ ] Open the form wheel with DBC and custom entries in it
- [ ] Switch to each profile slot and back
- [ ] Load an NPC from an old chunk, a clone, a linked NPC and a soulstone
- [ ] Use abilities with form and skill conditions, for DBC and custom entries
- [ ] Use old capsules of every type, and fuse with an old split Potara pair
- [ ] Run existing user scripts that use both names and IDs
- [ ] Join a dedicated server with a second client and compare what each one sees
