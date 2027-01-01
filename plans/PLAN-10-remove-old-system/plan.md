---
id: PLAN-10
title: Removing the old form system
status: planned
owner: somehussar
agent: PLAN-10-MAIN
created: 2027-01-01
started:
finished:
superseded-by:
parent:
depends-on: [PLAN-6]
touches: [core, dbc, main]
---
# PLAN-10: Removing the old form system

Lists what still uses the old forms, auras, outlines, overlays and custom skills, in the order to move it to records, so the old code can be deleted before release. Asked by the owner on 2027-01-01; races are left out (they are in no public release and can wait).

Read from `phase-6` at `4c9860d3` by searching names; nothing was run, and indirect uses may be missing. Each milestone gets its own plan before code. Nothing here is designed or approved yet.

Today the old system is still the live one with CustomNPC+ (`Content System` at `auto`), and nothing in the game runs the conversion. `main` can't be deleted whole: effects, abilities and bonuses in it stay.

## Milestones
1. ⬜ Design approved by the owner
2. ⬜ In-game editors that write records (phase 8)
3. ⬜ Players can choose everything for records on screen
4. ⬜ NPC looks from records, with NPC data converted
5. ⬜ Ability conditions, pickers and the fruit of might aura use records
6. ⬜ Script API on records (phase 9)
7. ⬜ Drawing of records no longer goes through old classes
8. ⬜ Switch: backup, conversion on first start, records by default
9. ⬜ Old code deleted

## What each step moves
Paths: `M` is `src/main/java/kamkeel/npcdbc`, `D` is `src/dbc/java/kamkeel/npcdbc`.

| Step | Still old | Records today |
| --- | --- | --- |
| 2 | The form, aura, outline and overlay editors (`M/client/gui/global`), `M/client/gui/component/Sub*`, the edit packets (`M/network/packets/request`) | None: records are JSON files edited by hand. New screens use CrystalGUI |
| 3 | `GuiDBC`, `GuiFormCustomizer`, their packets, the skill list (`MixinJRMCoreGuiScreen`) | Wheel, keys and stat sheet exist. No screen for aura, outline or overlay choice (commands only), own form colours (data kept, nothing sets it) or record skills |
| 4 | `M/data/npc`, the NPC screens and mixins, `ModelDBC`, `EntityAura` | None. NPCs hold old numbers; `NumberTable` keeps them but nothing reads it for this |
| 5 | `ConditionForm`, `ConditionSkill`, `DBCAbilityFieldProvider`, the aura in `FruitOfMight` | None. With records live, `ConditionForm` would fail for players |
| 6 | `M/scripted`, `M/api` and the form, aura, outline and skill types in `src/api` | Only record skill events. No script event for a record form change. `api` members are never removed or changed, only deprecated and delegated |
| 7 | `M/client/render`, `data/overlay`, `RecordBackedAura`, `AuraSound`, particles | Forms and outlines are drawn from records. Auras and overlays partly: with CustomNPC+ through old classes, without it 2D auras, rings, particles and URL overlay textures are missing |
| 8 | Nothing calls the conversion; NPCs, conditions, item data and scripts are not converted | The player and definition conversion exists (PLAN-6) |
| 9 | Old controllers and definitions, commands (`M/command`), sync packets, `usesRecords` branches in transforming, upkeep and combat, `ContentSystem` | Transforming, upkeep, combat, sync and commands exist; command by command parity is not compared |

## Script API (step 6)
As the owner described it on 2027-01-01; the details get their own plan.
- A new API over records, without CustomNPC+ types, in the `api` module.
- The legacy API stays, member for member, as thin adapters that call the new one and hold no logic or data of their own. Those with CustomNPC+ types in their signatures stay where CustomNPC+ is (`main`), so they exist only with it.
- Legacy calls name content by the old numbers, through `NumberTable`.

## Must stay or move before deleting
- The converter (`core/migration`, `core/legacy`, `NumberTable`, `CarriedState`) reads the old files itself and needs no old class.
- Effects (potara, fusion, fruit of might) run on CustomNPC+ and stay. Only the fruit of might aura uses an old class (searched 2027-01-01), which step 5 moves, so deleting doesn't wait for a new effect system.
- Old player files still hold bonuses, flight settings and DBC values, so the code reading those stays or moves (`PlayerDBCInfo`, `DBCData`).
- Fixtures that check against the old classes (`ConvertSteps`, `CombatSteps` and others) need recorded expected values first.
- Categories and tags of old content are kept in records, but nothing reads them yet.

## Open for the owner
- The order of steps 2 to 6. Editors are first so that records can be tried by hand.
- The screen redo (finishing phase) covers old screens that step 2 and 3 replace; they could be built in their final form at once.
