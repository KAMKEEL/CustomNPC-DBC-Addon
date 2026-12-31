---
id: PLAN-5F4
title: The rest of what forms do
status: finished
owner: somehussar
agent: unrecorded
created: 2026-12-31
started: 2026-12-31
finished: 2026-12-31
superseded-by:
parent: PLAN-5
depends-on: [PLAN-5F2a]
touches: [dbc/form]
---
# 5F4 The rest of what forms do

**Notes:** Merged into `phase-5`; the owner reviews after 5F.
**Depends on:** 5F2a
**Branch:** `p5/form-effects`

## Milestones
1. ✅ Rules: tail, mind, mastery links, power points
2. ✅ Combat: negation, tail cut, destroyer, dodge
3. ✅ Seen: speed, heat bar, status screen, attributes and magic
4. ✅ All checks, merged into phase-5

## Goal
A new form does everything to a player that the same old form does, with and without CustomNPC+. 5F2a left these out; their settings are already fields of `core/form/RecordForm`, except magic.

## Where to look
In `src/main/java/kamkeel/npcdbc/`:

| Effect | 1.2.1's code |
| --- | --- |
| Dodge | `ServerEventHandler.attackEvent`, `combat/Dodge` |
| Damage negation | `mixins/late/impl/dbc/MixinJRMCoreEH`, the damage calculations in `util/DBCUtils` |
| Movement speed | `data/dbcdata/DBCData` (form speed, and the `Speed` and `FlySpeed` statistics of a form), `client/DBCMoveHelper` |
| Tail cut chance | `tailCutMastery` in `mixins/late/impl/dbc/MixinJRMCoreH` |
| Destroyer ki damage and god energy | `addDestroyerConfigsToAttack` in `MixinDBCPacketHandler`, `MixinJRMCExtendedPlayer` |
| Arcosian power points | `mixins/late/impl/dbc/MixinJRMCoreComTickH`: cost, growth, and suppressing DBC's own |
| Mastery links | `handleLinkedFormMastery` in `data/PlayerDBCInfo`, to another form or to one of DBC's |
| Tail requirement: a form with `ssj4` or `oozaru` hair needs a Saiyan's tail, and is left without it | `ServerEventHandler.handleFormProcesses`, `ClientEventHandler`; `FormAppearance.needsTail()` is there, unused |
| Mind requirement of each owned form | `calculateMindBonuses` in `data/dbcdata/DBCData`, which in the new content system still counts the old forms |
| The form's CustomNPC+ attributes and magic | `DBCItemAttributes.preListener`, `Form.customAttributes` and `magicData` |
| Form name and level on the stat sheet and DBC's screen | `StatSheetGui`, `MixinJRMCoreGuiScreen` |
| Heat bar | `renderCustomHeat` in `MixinJRMCoreCliTickH`, `customHeat` in `MixinJRMCoreH` |

The package guide of `dbc/form` says how record forms stand apart from old ones.

## Work
- Each effect works without CustomNPC+, except CustomNPC+'s attributes and magic, so what it needs goes to `core` or `dbc`, shared with the old form where the maths is the same. What can't move gets listed here.
- `combat/Dodge` also serves NPCs, and CustomNPC+'s abilities take part in damage. NPCs stay as they are.
- The client has to learn a record form's heat for the bar. No new packet from the client.

## Test
- The unit tests for what lands in `core`, and `formplay` in the game with and without CustomNPC+.
- Each effect side by side with the same old form.
- `combat.sh` with the old system: unchanged.

## Done when
- A player in a new form takes, deals and sees what they would in the same old form.

## Result

**Step 1, rules: built.** Tail requirement, mind requirement, mastery links and Arcosian power points work with and without CustomNPC+. The mind and power point mixins moved to `dbc`, and old forms go through them too.

**Step 2, combat: built.** Damage negation, tail cut, destroyer and dodge work with and without CustomNPC+. Not tried: what is listed for 5F4 in [`open-checks.md`](../../open-checks.md). An old form's negation applies once now (`DECISIONS.md`). Without CustomNPC+, negation comes off the damage before DBC's defence.

**Step 3, what the player sees: built.** Movement speed, the heat bar, form name, mastery level and colours on DBC's status screen, and CustomNPC+'s attributes and magic. The heat bar takes a new packet from the server (`FormHeatPacket`). Not tried: what is listed for 5F4 in [`open-checks.md`](../../open-checks.md). Old forms also have `formMagicData` (damage and split per magic), which the addon only loads and saves; records don't carry it, so the phase 6 migration has to decide about it.

**Checks of the whole item** (2026-12-31): unit tests, `formplay` with and without CustomNPC+, `combat.sh`, `suite.sh`, `worldtest.sh` and `release.sh` pass. With the old system the only differences are those of the negation fix and one more login listener (the heat bar's). `compareApi` shows nothing changed in `api`. What went: the constructors of the records `FormBook.Body` and `RecordForm` (new components), mixin methods that moved to `dbc`, and `ServerEventHandler.attackEvent`, now `DBCServerEvents.dodgeEvent` so that dodging works without CustomNPC+.

Where a record form differs from an old one:
- A link does not keep a level for a form the player does not have yet, because that would give them the form. The form takes the linked level when it is given.
- Forms that link to one the player lacks still share their level, as in 1.2.1, but it is worked out from the forms the player has, not saved for the lacking one. So it also differs when a form is taken away, which takes its level out of the sharing, when a level set by command has never been played, and when a level is lowered by command, which the saved level would have raised again.
- A link to one of DBC's forms that isn't racial (Mystic, God of Destruction) works. 1.2.1 converts the form ID twice and does nothing for these.
