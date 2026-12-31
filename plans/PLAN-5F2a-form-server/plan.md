---
id: PLAN-5F2a
title: Transforming on the server
status: finished
owner: somehussar
agent: unrecorded
created: 2026-12-31
started: 2026-12-31
finished: 2026-12-31
superseded-by:
parent: PLAN-5
depends-on: [PLAN-5F1]
touches: [dbc/form]
---
# 5F2a Transforming on the server

**Notes:** Merged into `phase-5`; the owner reviews after 5F.
**Depends on:** 5F1
**Branch:** `p5/form-play`

## Milestones
1. ✅ Owning, selecting and transforming by command
2. ✅ Stats, drain, heat, pain, mastery
3. ✅ Checks with and without CustomNPC+

## Goal
Players have new forms and are transformed into them by command, with and without CustomNPC+. Their numbers work; their looks are 5F3.

## Where to look
- `src/main/java/kamkeel/npcdbc/controllers/TransformController.java`, `ServerEventHandler.handleFormProcesses`, the `JRMCoreH` mixin, `DBCData.getForm`.
- Read `AGENT.md` on `Hooks.PLAYER_DATA`: on a client without CustomNPC+ it is empty.

## Work
- Which forms a player has, has selected and has active (`core/form/FormBook`), and `/npcdbcform`. Everyone lists, selects, clears and reverts their own; operators transform, give, take, reload, delete and set mastery.
- Stats, drain, heat and pain, mastery gain.
- With CustomNPC+ and the new content system, the old forms stand down.
- Still in `main` since phase 4: `DBCUtils`, DBC's form, ki and damage maths, ki charging, and the aura, bar and screen mixins. So without CustomNPC+ the divine multiplier, ki revamp and charging dex options do nothing. Move what transforming needs to `dbc`, and list what stays.
- What needs CustomNPC+'s effect system stays off without it.
- No new packet from the client: that is 5F2b.

## Shared with 5F3
- The active form is the player's selection in the slot `activeForm`. Selections are already sent to everyone, so a client knows every player's active form. The slot `form` is the one chosen to transform into next.
- The record is `core/form/RecordForm`. 5F3 adds its look fields there; the names `FormBook` and these slots are 5F2a's.

## Left to do
Not done here. Record forms have none of it yet, old forms keep all of it:
- [5F4](../../plans/PLAN-5F4-form-effects/plan.md): dodge, damage negation, movement speed, tail cut chance, the destroyer's ki damage and god energy, the power points of an Arcosian form (their multiplier counts, but they can't be bought or lost), mastery links and the heat bar.
- With DBC's keys (5F2b): a DBC ascend leaving a form that doesn't stack, Kaioken strain, and DBC setting release to 0 on its descend key.
- Without CustomNPC+, the ki cost of a technique and DBC's ki regeneration see the form's attributes, as they see DBC's own forms'.
- A client goes by its own config for the most a Majin can absorb.
- A character reset that removes forms but is set to keep masteries removes the level with the form: a record entry can't be kept without being owned. 1.2.1 keeps it. Both settings are on by default.

## Test
- `combat.sh` with the old system: unchanged. New cases with the new system, with and without CustomNPC+.

## Done when
- A player without CustomNPC+, transformed by command, fights as the same old form does.
