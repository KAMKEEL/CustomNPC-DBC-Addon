# Keyed Rework: Forms, Auras and Outlines

Moves forms, auras and outlines from int IDs to fixed `namespace/name` keys, following the `FormKey` idea from the `race` branch, and unifies the three copy-pasted controllers.

## Decisions

- **Keys are fixed.** A key is assigned once, at creation, and renaming only changes the display name. Custom entries get `npcdbc:custom/<name at creation>` (lowercase), with a `_` suffix on collision. This is the same format the `race` branch uses.
- **Int IDs stay as session handles.** GUIs, categories, sync packets and the id map file keep using them. Anything that is *saved* as a reference uses the key.
- **Old saves migrate on load.** A legacy int ID is resolved to the key of the entry it points to. Controllers load in the order Outline → Aura → Form so references can resolve.
- **Branch:** work happens on `ressurrection`. Only the form-key ideas are taken from `race`, not its race code.

## Code rules

- Very few comments, only the ones crucial to understanding the code.
- Everything in English.
- No column alignment.
- No redundancy.
- **API (`kamkeel.npcdbc.api.*`) is never removed or changed.** Add the new method, mark the old one `@Deprecated` (with a javadoc `@deprecated` pointing to the replacement), and keep it returning the same thing. Non-API code with no callers can be deleted.

## Building blocks

| Class | Role |
|---|---|
| `data/registry/ResourceKey` | The key. `parse`, `custom`, `write(compound, tag, key)` (removes the tag when null), `writeSet`, `writeMap` |
| `data/registry/KeyedData` | Base of `Form`/`Aura`/`Outline`: id, key, name, menuName, tags, base NBT, shared getters/setters, `is(other)` |
| `data/registry/KeyedRef<T>` | A saved reference: `get()`, `getID()`, `isSet`, `exists`, `is`, `sameAs`, `set`, `setKey`, `setID`, `copy`, `clear`, `readFromNBT(compound, keyTag, legacyIdTag)`, `resolveLegacy()` (for refs into the controller that is still loading), `writeToNBT` |
| `controllers/KeyedController<T>` | Load/save/clone/delete, id map, categories, sync, key index, built-ins (`registerBuiltIn`), `onLoaded`, `readKey`/`keyOf`/`readKeySet`/`readKeyMap` for migration |

## Status

### Phase 0: shared base (done)
- `KeyedController` replaces the triplicated controller code. `DBCSyncController` delegates to it.
- `getKey()` was added to `IForm`/`IAura`/`IOutline`, and `getFromKey(String)` to the three handlers.
- Legacy `.json` files without a key get one on load and are rewritten.

### Phase 1: outline references (done)
- `FormDisplay`, `AuraDisplay`, `DBCDisplay` (NPC) and `DBCData` (player) hold `KeyedRef<Outline> outline`.
- NBT tags: `outlineKey`, or `DBCOutlineKey` on NPCs. Legacy tags are `outlineID`/`DBCOutlineID`.
- The rule for which outline to show lives in one place: `OutlineController.resolve(...)`.
- API: `setOutline(int)` is deprecated. `getOutlineKey()` and `setOutlineKey(String)` were added.
- `/outline info` shows the key.

### Phase 2: aura references (done)
- `Aura.secondaryAura`, `FormDisplay.aura`, `DBCDisplay.aura`, `DBCData.aura`, `PlayerDBCInfo.currentAura`/`selectedAura` are `KeyedRef<Aura>`. `PlayerDBCInfo.unlockedAuras` is a `HashSet<ResourceKey>`.
- NBT tags: `secondaryAuraKey`, `auraKey` (form rendering and player DBC data), `DBCAuraKey` (NPC), `CurrentAuraKey`/`SelectedAuraKey`. `UnlockedAuras` is now a string list. Legacy tags: `secondaryAuraID`, `auraID`, `DBCAuraID`, `CurrentAura`/`SelectedAura`, and the old compound list of `UnlockedAuras`.
- Shared helpers: `ResourceKey.writeSet` and `KeyedController.readKeySet` (migrates the legacy int set), `KeyedRef.is(entry)`.
- `KeyedController.onLoaded(T)` now runs per entry and returns whether it must be rewritten. `AuraController` uses it to resolve the legacy secondary aura (`KeyedRef.resolveLegacy()` since Phase 3).
- Fixed `Aura.getSecondaryAura()`, which returned itself. `getSecondaryAura()`/`FormDisplay.getAura()` now return `Aura`, replacing `getSecondaryAur()`/`FormDisplay.getAur()`. `DBCDisplay.getAur()` stays, because it also checks the form's aura.
- API: deprecated `getSecondaryAuraID`, `setSecondaryAura(int)`, `setAura(int)` (`IFormDisplay`, `IDBCDisplay`, `IDBCAddon`), `isInAura(int)` (`IDBCAddon`, `ISimpleDBCData`). Added `getSecondaryAuraKey`/`setSecondaryAuraKey`, `getAuraKey`/`setAuraKey` (displays), `setAuraKey` (`IDBCAddon`), `isInAuraKey`.
- The Fruit of Might aura (used to be an unregistered aura with ID -10 that never resolved) is now a built-in with key `npcdbc/fruit_of_might`.
- Packets and `GuiDBC`/`SubGuiSelectAura` still pass session IDs; the server converts them to keys.
- `/aura infoall` shows the key.

### Phase 3: form references (done)
- `Form.childForm`/`parentForm`, `FormStackable` (`legendaryForm`, `divineForm`, `majinForm`, `fusionForm`), `FormStack.fromForm`/`toForm`, `FormMasteryLinkData.LinkData.customForm`, `FormWheelData.customForm`, `ConditionForm.customForm`, `PlayerDBCInfo.currentForm`/`selectedForm`/`lastFormBeforeStack`, `DBCData.addonForm`, `DBCDisplay.currentForm`/`selectedForm` are `KeyedRef<Form>`.
- `PlayerDBCInfo.unlockedForms` is a `HashSet<ResourceKey>`. `formLevels`, `formTimers` and `configuredFormColors` are keyed by `ResourceKey`.
- NBT tags: `childKey`/`parentKey`, `legendaryKey`/`divineKey`/`majinKey`/`fusionKey`, `fromFormKey`/`toFormKey`, `formKey` (mastery link, wheel, ability condition, only for custom forms; DBC forms keep `formID`), `CurrentFormKey`/`SelectedFormKey`/`LastFormBeforeStackKey`, `addonFormKey`, `DBCFormKey`/`DBCSelectedFormKey`. `UnlockedForms` is a string list. `FormMastery`, `FormTimers` and `ConfigurableFormColors` are lists of compounds with `key` (written by `ResourceKey.writeMap`). Legacy tags: the same names with `ID` instead of `Key`, `DBCSelectedForm`, and the old int lists/maps.
- Form→form references resolve after the form controller loads, via `Form.resolveLegacyRefs()` from `FormController.onLoaded`.
- `requiredForm` maps race → DBC state; it is not a form reference and stays as is.
- Player and NPC methods take `Form` instead of an id (`hasForm`, `getFormLevel`, `addTimer`, `npcDescend`, ...).
- API: deprecated `IForm.getChildID/getParentID/linkChild(int)/linkParent(int)`, `IFormStackable.get*FormID`, `IFormMasteryLinkData.setCustomFormLink(int, int)/setMasteryLink`, `IDBCDisplay.transform(int)/descend(int)/setForm(int)`, `IDBCAddon.setCustomForm(int[, boolean])/setSelectedForm(int)/isInCustomForm(int)`, `ISimpleDBCData.isInCustomForm(int)`. Added `getChildKey`/`getParentKey`, `get*FormKey`, `IFormMasteryLinkData.getFormKey(race)`, `IDBCDisplay.getFormKey/setFormKey`, `isInCustomFormKey`.
- Packets and GUIs still pass session IDs.
- `/form infoall` shows the key.

### Phase 4: built-in auras and outlines (done)
- `data/registry/KeyedRegister<T>` extends CNPC+'s `Register`: `register(name, setup)` creates the entry with key `namespace/name`, runs `setup` and calls `registerBuiltIn`. It replaces the builders planned from `race`, since every display setting already has a setter.
- `AddonRegistries.AURAS`/`OUTLINES` are the addon's own registries. Other mods get theirs from `AddonRegistries.auras(namespace, displayName)`/`outlines(...)`.
- Built-ins are registered during mod init on both sides and get negative session IDs (-2, -3, ...) in registration order. So `get(int)`, packets, GUIs and `EntityAura`'s id comparisons work for them unchanged. Directory GUIs already treat negative IDs as not editable. `get(String name)` falls back to built-ins, so commands can give them.
- `DBCAuras.FRUIT_OF_MIGHT` (key `npcdbc/fruit_of_might`) moved out of the `FruitOfMight` effect and is registered from `CustomNpcPlusDBC.init`.
- `SubGuiSelectAura`/`SubGuiSelectOutline` list built-ins under their key. The management GUIs stay custom only.

### Phase 5: custom skills (done)
- `CustomSkill` extends `KeyedData`: `name` is the string ID and `menuName` the display name. `SkillController` extends `KeyedController` (same `customskills` folder and map file). Legacy skill files (`s_id`, `id`, display name in `name`) are read and rewritten with a key. Sync goes through `KeyedController`.
- `DBCData.customSkills` is keyed by `ResourceKey` and saved with `ResourceKey.writeMap` (entries `key` + `lvl`). The legacy `{Slot, Content}` list is migrated. A learned skill whose definition is missing keeps its key and is hidden from the DBC skill GUI (`getKnownCustomSkills`).
- `CustomSkillContainer` holds a `KeyedRef<CustomSkill>`.
- `ConditionSkill`: custom skills are saved as `skillKey` (legacy `skillId`), DBC skills keep `skillId`.
- API: added `ICustomSkill.getKey()` and `ISkillHandler.getSkillFromKey(String)`.
- Fixed: `CustomSkill.tryToProgressLevel` unlearned the skill. The skill field in ability GUIs set the id before the mode.
- `KeyedRef`: a legacy ID read while its controller has not loaded yet (CNPC+ loads abilities before this addon's controllers) stays pending, resolves on first use, and is saved back unchanged until then. `KeyedController.isLoaded()` tells whether it can resolve. This also fixes legacy `ConditionForm` data.

### Later / out of scope
- Show the key in the form, aura and outline GUIs.
- Pre-existing bug: `Outline.setSpeed` clamps `size` instead of `speed`.
- Merging `race` later: its `FormKey` (key derived from the name) has to be reconciled with `ResourceKey` (fixed key).

## Testing each phase
1. Back up a world from before the change, with the relevant references set on forms, auras, NPCs and players.
2. Load it with the new build. Every reference must still resolve, and saved files and NBT must contain the new `...Key` tags.
3. Create, rename, clone and delete through the GUIs. Renaming must keep the key.
4. Check sync on a dedicated server with a second client.
