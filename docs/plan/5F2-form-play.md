# 5F2 Transforming

**Status:** Not started. Nobody has taken it.
**Depends on:** 5F1
**Branch:** `p5/form-play`

## Goal
Players unlock, select, transform into and revert from new forms without CustomNPC+.

## Why
The goal of the phase. The largest and least certain item; split it if 5F1 shows it must be.

## Where to look
- `src/main/java/kamkeel/npcdbc/controllers/TransformController.java`, `FusionHandler.java`, the `JRMCoreH`, `ComTickH` and `KiTech` mixins, `src/core/java/kamkeel/npcdbc/data/FormWheelData.java`.
- Read `AGENT.md` on `Hooks.PLAYER_DATA`: on a client without CustomNPC+ it is empty.

## Work
- Transform and revert, drain, mastery gain, heat and pain, the Form Wheel.
- Still in `main` since phase 4: `DBCUtils`, DBC's form, ki and damage maths, ki charging, and the aura, bar and screen mixins. So without CustomNPC+ the divine multiplier, ki revamp and charging dex options do nothing. Move what transforming needs to `dbc`, and list what stays.
- What needs CustomNPC+'s effect system stays off without it.

## Test
- `combat.sh` with the old system: unchanged. New cases with the new system, with and without CustomNPC+.

## Done when
- A player without CustomNPC+ can use a form as the old one plays with it.
