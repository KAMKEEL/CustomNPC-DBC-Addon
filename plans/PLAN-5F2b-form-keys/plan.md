---
id: PLAN-5F2b
title: Transforming by keys
status: finished
owner: somehussar
agent: unrecorded
created: 2026-12-31
started: 2026-12-31
finished: 2026-12-31
superseded-by:
parent: PLAN-5
depends-on: [PLAN-5F2a]
touches: [dbc/form, dbc/network]
---
# 5F2b Transforming by keys

**Notes:** Merged into `phase-5`; the owner reviews after 5F.
**Depends on:** 5F2a
**Branch:** `p5/form-keys`

## Milestones
1. ✅ Client requests the server checks
2. ✅ DBC's keys on record forms
3. ✅ Small Form Wheel
4. ✅ Game checks

## Goal
Players select, transform into and revert from new forms as they do old ones: keys, rage charge and Form Wheel.

## Where to look
- `src/main/java/kamkeel/npcdbc/controllers/TransformController.java` (client side), `client/gui/hud/formWheel/`, the `KiTech` and `ComTickH` mixins, `src/core/java/kamkeel/npcdbc/data/FormWheelData.java`.

## Work
- The client may ask the server to transform into a form, to revert and to select a form (allowed by the owner, see `DECISIONS.md`). The server checks that the player has the form and meets its requirements, and takes nothing else from the client.
- The fourth request, saving the Form Wheel, the owner allowed later. The wheel is a small new one that shows names; redoing the full one is part of the plan's [GUI finishing phase](../../plans/PLAN-5-prefab-model/plan.md#the-gui-finishing-phase).
- What DBC's own keys do to a record form, which 5F2a left: an ascend leaves a form that doesn't stack with DBC's, Kaioken strains, and the descend key must not set release to 0 in a form that doesn't stack.

## Left to do
- The tail requirement and the other effects (5F4), looks and sounds (5F3).
- The rage charge is timed by the client only, as in 1.2.1: a changed client can skip it.
- The client no longer tells the server the rage meter's value (`jrmcSaiRg`), as 1.2.1's does: that packet needs CustomNPC+, and sending it here would be a fifth request.

## Test
- By hand, and in the fixtures with and without CustomNPC+.

## Done when
- A player without CustomNPC+ can use a form as the old one plays with it.
