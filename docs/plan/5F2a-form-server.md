# 5F2a Transforming on the server

**Status:** In progress (somehussar).
**Depends on:** 5F1
**Branch:** `p5/form-play`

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

## Test
- `combat.sh` with the old system: unchanged. New cases with the new system, with and without CustomNPC+.

## Done when
- A player without CustomNPC+, transformed by command, fights as the same old form does.
