---
id: PLAN-11
title: Take up the CrystalGraphics and CrystalGUI changes
status: planned
owner: somehussar
agent: PLAN-11-MAIN
created: 2027-01-02
started:
finished:
superseded-by:
parent:
depends-on: []
touches: [core, dbc, main]
---
# PLAN-11: Take up the CrystalGraphics and CrystalGUI changes

**Waiting** for the CrystalGraphics developer to update their side (they offered, 2027-01-02, to implement what we need). Start on the owner's word. This file and [`agents/MAIN.md`](agents/MAIN.md) are the handover: **read `agents/MAIN.md` first**, it has the first tasks, where our own half-done work stands and what not to build meanwhile.

## Milestones
1. ⬜ Owner says their side is updated; their reply is read against the numbers below
2. ⬜ Each delivered item checked in their new commits
3. ⬜ Design approved by the owner (letters, and what moves to their systems)
4. ⬜ A: pins moved, our code builds and runs on them
5. ⬜ B: editor workarounds replaced
6. ⬜ C: merge and edit requests
7. ⬜ D: records and inheritance
8. ⬜ E: sync, saving and other transport
9. ⬜ F: drawing
10. ⬜ Tried in the game, with two players

## The request list
- The current list has **82 numbered items**; numbers are permanent. It is private: `C:\Users\somehussar\Desktop\Java\Minecraft\npcdbc-private\` (`CrystalGraphics-feedback-2027-01-02.md`), outside every repository. A private part with further items is in the same folder; **read it first**. Ask the owner for the folder on another computer.
- The owner forwards it. **Whether the developer has the 82-item version is not known: ask.** They saw an earlier form and asked for it to be rewritten with their consumer-collaboration skill. A merged version of that skill for both sides was given to the owner (a copy is in the private folder; it is not in the repository).
- Numbers missing below (1-9, 14) are in the private part.

## What the claims were checked against
| | Commit |
| --- | --- |
| CrystalGUI, newest (`worktree-rhi`) | `2f8aca0f9` |
| CrystalGraphics, newest (`rhi`) | `466aee13d` |
| Built by `phase-8` (editor) | CrystalGUI `799d1169a`, CrystalGraphics `28a08aff9`, `crystalVersion` `0.0.2-dev.799d1169a.3` |
| Built by `phase-5`, `phase-6` | CrystalGUI `3ee6c33aa` (on no branch), CrystalGraphics `d6c04b8a3`, `0.0.2-dev.3ee6c33aa.2` |
| Our code the list cites | `phase-8` at `c9fabda8` |
| Newest on 2027-01-02, later that day (`git ls-remote`) | CrystalGUI `d1d7e09b2`, CrystalGraphics `5c3c538c1` |

**All our work is on `phase-8`, and this plan starts there** (not `phase-5` or `phase-6`, whatever an agent file says). Both libraries have moved past the checked commits; nobody has matched the new commits to the request list in detail.

Our claims about their code were **read in their code or guides, never run**. "Seen" items happened in the editor trial on an older commit and were not retried on the newest. We have never built against `2f8aca0f9` / `466aee13d`. Line numbers of ours are at `c9fabda8`.

## Claims removed as wrong: do not raise them again
| Removed claim | Truth |
| --- | --- |
| Nothing connects a `CgType` to a Java class | A `CgAssetCompiler` per kind, reached by `CgAssetRef`, gives typed objects. Only building the type from a class is missing (item 56) |
| Opening an unregistered application does nothing | It throws and the reply fails; we ignored the reply |
| A one-field prompt needs two Escapes | `Confirmation` in the newest CrystalGUI closes on the first |
| Opening a record restyles too slowly | It was our rebuilding of every tab; fixed by reusing rows |
| There is no lazy content | `PageStack` builds on first visit; only `TabView` does not (item 34) |
| A damaged file is never overwritten | Reading throws, but a later write replaces it (item 68) |
| `hidesHud` is ignored on 1.7.10 | It is documented for hosts that draw the HUD over screens (item 25) |
| There is no store for mod data, or no way to sync definitions | `CgConfigStorage` and global networked objects exist (items 61, 67) |
| A key set of enums cannot be declared | `CgValueType.listOf(enumOf(..))` exists (item 30) |
| A `docs/LOWERED_COMPUTE.md` was removed | It exists; the form it describes is gone (item 77) |
| A test can hold Shift through `answerFromEvents()` | It cannot (item 27) |
| Building all Minecraft versions fails | Only the 1.20.1 rename step, on long Windows paths (item 19) |
| A click after a pop-up is swallowed by a fault of theirs | Our mistake against a CrystalGUI rule |

## Open in the request list
- Its run instructions (section 4) were never run.
- Possible further items, found in B's and C's notes and **not** in the list; the owner decides: constraints (type, limits, options) that the library checks; a typed refusal on `CgRequest` instead of text; libraries that resolve to Java 8 classes for `standaloneTest`. Labels per entry in array fields were left out on purpose (we can write it).

## Before any work: where PLAN-8 stands
PLAN-8 is **paused until the owner says to resume**. Only the trial screen is merged (`phase-8`). Uncommitted work:
- B (`p8/fields`): `C:\Users\somehussar\Desktop\Java\Minecraft\CustomNPC-DBC-Addon\.claude\worktrees\p8-fields-009cb7`. REVIEW asked for fixes, see `../PLAN-8-editors/agents/B.md`.
- C (`p8/requests`): `...\.claude\worktrees\p8-requests-65c194`, see `agents/C.md`: last change never built.
- The owner's answer to recording this upgrade in `DECISIONS.md` was "Not yet". Add nothing there without asking.

The owner has said: records' **contents** stay ours; we will move to their inheritance system once it supports all our needs; their developer may rewrite our code **on a branch** that we review; and we want no own handling for what CrystalGraphics should own.

## Splitting the work
| Letter | Items | Files | Needs first |
| --- | --- | --- | --- |
| MAIN | 79, 82: which commits, what breaks | none | their reply |
| A | 16-19, 22 and the port. Starts from `phase-8` and merges back into it | `gradle.properties`, `gradle.crystal.gradle`, `@Mod` in `CustomNpcPlusDBC`, `reference/`, `crystal-patches/`, code that no longer compiles | PLAN-8 B and C committed, or expect conflicts (C changes `gradle.crystal.gradle` and `CustomNpcPlusDBC.java`). **Alone, first** |
| B | 10-13, 15, 21, 23-40, 80, 81 | `src/fixtures/.../editor/` (or where PLAN-8 D moved it) | A; item 30 also PLAN-8 B committed. One letter: the items share files |
| C | 20, 41-43 | `core/edit`, `dbc/network/RecordRequests`, `CrystalRequests`, `hook/` | A; PLAN-8 C committed |
| D | 44-60 | `core/record`, `core/<kind>`, `storage` | C; PLAN-8 B committed; owner's design approval |
| E | 61-71, 76 | `dbc/network`, `core/player`, `storage` | C (shares `dbc/network`), D (shares `storage`) |
| F | 72-75, 77, 78 | `dbc/client/render`, `main/client/render` | A, and B (`DraftPreview` uses the classes F replaces) |

Order: A, then B beside C, then F and D, then E. PLAN-8's D and E (the editor itself) touch B's files: agree with PLAN-8-MAIN which goes first. Ask the owner before any work on permissions (20). Read the private folder before C or E.

## Rules for every letter
- `reference/` is read-only; move each folder only with its pin (`crystalCommit`, `crystalGraphicsCommit`). Read its `AGENTS.md` and the `CLAUDE.md` of each package judged, and say so in briefs.
- Check deliveries in **their newer commits**: a separate clone of the two libraries outside this repository, or `phase-8`'s `reference/` once letter A has moved it. The `reference/` folders of the main checkout `CustomNPC-DBC-Addon` hold old pins (`3ee6c33aa`, `d6c04b8a3`) and would show everything as missing.
- An item is delivered only if the check below holds there **and** it works in our game. If it was delivered differently, take their way; if not delivered, keep our handling and tell the owner.
- Done always means also: `./gradlew build` passes, and for screens `editortest` through the queue. Reviewed before commit.

Paths: `CG` = `core/src/main/java/com/crystalgraphics` of CrystalGraphics, `UI` = `core/src/main/java/com/crystalgui` of CrystalGUI (both in the newer commits), `Ed` = `src/fixtures/java/kamkeel/npcdbc/fixtures/editor`.

### A. Pins and build
| # | Today | Check | Then, done when |
| --- | --- | --- | --- |
| - | Pins as in the table above; `phase-5`/`6` and `phase-8` differ | new commits and their submodule | both pins, versions, `@Mod`, `reference/` move together; `buildCrystal`, build, tests and `screen`, `editortest` runs pass |
| 16 | We build from commits and ship our jars | a release tag newer than `v0.0.1` | depend on the release; drop the source build if the owner agrees |
| 17 | Breaks found by building | a changelog | port by it |
| 18 | `crystal-patches/3-no-desktop-key.patch` | `UI/screen/CgUiScreen` declares no default key | patch deleted |
| 19 | `crystal-patches/1-only-1.7.10.patch` | a one-target build option | patch deleted |
| 22 | Old selectors match nothing silently | a warning exists | our stylesheets load without it |

### B. Editor (all in `Ed`)
| # | Today | Check | Then, done when |
| --- | --- | --- | --- |
| 10 | No container queries (`Inspector.java:473`) | `UI/style/StyleEngine.onElementDetached` clears `containers`, `scrollContainers` | opening many records leaves memory flat |
| 11 | `whole()` rounds (`Inspector.java:620`) | `UI/widget/config/control/NumberControl` rounds typed text | wrapper deleted |
| 12 | Split limits ignored at first layout | `UI/widget/layout/SplitView.setWeights` clamps | limits set plainly |
| 13 | Dark text and faint close button in Ore | `styles/ore/` | both readable in a screenshot |
| 15 | none (we use no their YAML) | `CG/asset/codec/CgAssetComments` | nothing, unless D adopts assets |
| 21 | Stylesheet hides "Show in a window" (`EditorTrial.java:27`) | `UI/screen/ApplicationScreen` opt-out | sheet deleted |
| 23, 24 | Own buffers and copy (`DraftPreview.java:65`, `:271`) | `Pictures1710` stencil; own target option | `DraftPreview` draws into their picture; outlines, aura, bloom right |
| 25 | Hotbar shows under the screen | a hide-HUD option | set on the editor |
| 26 | Sheet added to the document by hand | `ApplicationKind.sheet` applies to `content` screens | use `sheet` |
| 27 | Tests cannot hold Shift | `UI/ui/service/Input`, `CgInput.HOST` | `EditorTest` tries shift-click delete |
| 28 | Own marks and reset buttons (`Inspector.java:669`, `:702`) | a row state on `Configurator` | theirs shown, ours deleted |
| 29 | CSS class for unsaved (`RecordTree.java:129`) | badge on `Tab` and rows | theirs used |
| 30 | Sets kept as text or converted | a set value type bound by `MaskControl` | conversion deleted (also `FieldDef.Control.NAMES` of PLAN-8 B's uncommitted `core`, with D) |
| 31-33 | `Popups.java` hides alpha, closes pickers, maps 0 to none | `ColorControl` options: no alpha, none, close outside | `Popups` colour code deleted; black pickable from none |
| 34 | Tabs filled in `onTabSelected` (`Inspector.java:123`, `:208`) | a lazy tab | used; record opening stays fast |
| 35 | Own button text (`Inspector.java:552`) | `everythingText` | workaround deleted |
| 36 | Script hides narrow sliders (`Inspector.java:473`) | stock style drops the track | script deleted (after 10) |
| 37 | Sheet in `shadowRoot()` (`Popups.java:73`) | `::part(option)`, `--dropdown-option-size` | page stylesheet only |
| 38-40 | Wheel in the old UI; no key field | radial and key widgets; `CgKeyBindings.Binding` read and write | offer to the screens that need them (PLAN-10 step 3) |
| 80 | Inspector built from the trial's `SampleData.FieldDef` (`CostTable`, `Inspector`); the real editor uses PLAN-8 B's `core` `FieldDef` | an inspector from `CgType` | compare with ours; switch only if it covers limits, categories, inheritance |
| 81 | 68-78 to 57-64 fps with the trial open | their answer | measure again with `editortest` and report |

### C. Merge and requests (uncommitted in `p8/requests` today)
| # | Today | Check | Then, done when |
| --- | --- | --- | --- |
| 20 | Own check through `Hooks.MAY_EDIT` | `CG` `CgPermission` providers can be several | use it if a server's permissions can answer; else keep ours |
| 41-43 | `core/edit/Draft`, `RecordMerge` (about 850 lines) | `UI/application/state/Draft` remembers its base, sends only changes, reports conflicts, merges id lists | adopt if our merge tests' cases pass on it; delete ours; `twoplayers.sh` passes |

### D. Records and inheritance (today `core/record`, our own; `docs/record-rules.md`)
| # | Need | Check in `CG/asset` | Done when |
| --- | --- | --- | --- |
| 44 | Mods add asset kinds loaded from a folder | `registry/CgAssetRegistry` | our five kinds load |
| 45 | An id that outlives renames and moves | redirects or ids | references survive a rename |
| 46 | List insert or remove loads though the parent's entry is gone | `tree/CgAssetData` | loads and reports |
| 47 | A child's edit of a deleted entry is skipped and reported | same | no new entry appears |
| 48 | A child moves an inherited list entry | `tree/CgAssetEdits` | our reorder tests pass |
| 49 | One asset inside another, overridden (a form's aura) | embed support | `Embed` cases pass |
| 50 | A missing parent disables the child only | registry | child recovers when the parent returns |
| 51 | Delete a parent, children keep their look | delete options | our delete rule holds (`DECISIONS.md`) |
| 52 | Definitions added and removed per server connection | registry | nothing left after changing server |
| 53 | Run-time variants that set or remove values (race looks) | `children`, `remove` | PLAN-8 B's race tests (`RaceLookTest`, uncommitted) pass |
| 54 | Remove any inherited value | `tree/` | same |
| 55 | A name and guide for plain data | their docs | nothing of ours |
| 56 | Type built from a codec or class, typed object back | `object/CgType`, `CgTypes` | each kind declared once |
| 57 | A store that finds parents for runtime data | `tree/` or registry | records added in any order |
| 58 | Children follow parent edits, with a signal | same | listeners replace our `changed` |
| 59, 60 | Asset-only keys optional; a struct can declare a parent | `CgType` | our records validate |

**D is adopted whole or not at all:** 1.2.1 worlds must load with the same values, and `DECISIONS.md` says records resolve by our code today. Changing that is the owner's decision. The conversion (`core/migration`) writes records: it changes with the format.

### E. Sync, saving, transport (`RecordSync`, `PlayerSync`, `LargeAbstractPacket`, `MessageAssembler`, `storage/`)
| # | Need | Check | Done when |
| --- | --- | --- | --- |
| 61 | One global object per definition is fine for thousands | their answer and `CG/net/object` | measured with many records |
| 62, 63 | "First set arrived"; declared ordering (records before player data) | `CG/net/object`, `CgAnchor` | `RecordSync`, `PlayerSync` replaced; join works with two players |
| 64, 65 | Revision per entry; client cache | same | used if delivered |
| 66 | A namespace can be required | `CG/net/CgHello` | our refusal of players without the mod uses it |
| 67-71 | World and player store: public, no write over a damaged file, forced to disk, unknown fields kept, permanent ids | `CG/storage`, `net/object/SaveFiles`, `PlayerFiles`, `platform/` `CgAtomicFile` | `storage/` replaced only if all hold and existing files load |
| 76 | Commands, messages, sessions, containers cover the rest | their networking guide | about 50 packet types and 40 screens move per PLAN-10 |

### F. Drawing
| # | Need | Check | Done when |
| --- | --- | --- | --- |
| 72-74 | Outline, bloom and materials on models the game or another mod drew | `CG/render/post`, their VFX docs | our outline, bloom or overlay code replaced, screenshots equal (`looks`) |
| 75 | `onEntities` works for CustomNPC+ characters | `CG/net` | tried on 1.7.10 |
| 77 | Particles below OpenGL 4.3, macOS 4.1 | `docs/SHADERS.md` | particles draw on 4.1 |
| 78 | Shader packs on 1.7.10, Angelica and OptiFine | their integration docs | tried with both |

## Open for the owner
- Has the developer got the 82-item list, and what did they answer?
- Which goes first when work resumes: PLAN-8's editor or this upgrade?
- Move records onto their system (D) once checked?
- Add the possible further items to the list?
- The owner asked that the project follow CrystalGraphics' consumer feedback skill and approved the steps, then stopped the work; nothing was done. Ask again before doing it. Steps: `consumer-skill-steps.md` in the private folder.
