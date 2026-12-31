# 5F2b Transforming by keys

**Status:** Not started. Nobody has taken it.
**Depends on:** 5F2a
**Branch:** `p5/form-keys`

## Goal
Players select, transform into and revert from new forms as they do old ones: keys, rage charge and Form Wheel.

## Where to look
- `src/main/java/kamkeel/npcdbc/controllers/TransformController.java` (client side), `client/gui/hud/formWheel/`, the `KiTech` and `ComTickH` mixins, `src/core/java/kamkeel/npcdbc/data/FormWheelData.java`.

## Work
- The client may ask the server to transform into a form, to revert and to select a form (allowed by the owner, see `DECISIONS.md`). The server checks that the player has the form and meets its requirements, and takes nothing else from the client.
- What DBC's own keys do to a record form, which 5F2a left: an ascend leaves a form that doesn't stack with DBC's, Kaioken strains, and the descend key must not set release to 0 in a form that doesn't stack.

## Test
- By hand, and in the fixtures with and without CustomNPC+.

## Done when
- A player without CustomNPC+ can use a form as the old one plays with it.
