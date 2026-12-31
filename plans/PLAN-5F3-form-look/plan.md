---
id: PLAN-5F3
title: How forms look
status: finished
owner: somehussar
agent: unrecorded
created: 2026-12-29
started: 2026-12-30
finished: 2026-12-31
superseded-by:
parent: PLAN-5
depends-on: [PLAN-5F1]
touches: [dbc/client/render]
---
# 5F3 How forms look

**Notes:** Merged into `phase-5`. The owner compared old and new forms and accepted it on 2026-12-31, with the hitbox gap under Result left as it is; the owner reviews after 5F.
**Depends on:** 5F1
**Branch:** `p5/form-look`

## Milestones
1. ✅ Appearance fields and drawing
2. ✅ Sounds
3. ✅ Owner compared old and new forms

## Goal
Hair, colors, body and sounds of new forms, with embedded aura and overlays.

## Why
Can run beside 5F2.

## Where to look
- `src/main/java/kamkeel/npcdbc/data/form/FormDisplay.java`, `FacePartData.java`, the render mixins in `src/main/java/kamkeel/npcdbc/mixins/late/impl/dbc/`.

## Work
- Drawing for new forms through the same interface as old ones.

## Test
- By hand, side by side with an old form, on a client with and without CustomNPC+.

## Done when
- The owner compared them.

## Result
The fields are `core/form/FormAppearance`, drawing is described in `src/dbc/java/kamkeel/npcdbc/client/render/AGENT.md`.

To compare: run the fixtures mode `looks` on a copy of a world with `Content System` at `auto`, then at `new`, and put the screenshots side by side. With `new` it also shows a form with an embedded aura, outline and overlay.

Compared that way with CustomNPC+ (male Saiyan, Half-Saiyan hair, Human, Arcosian, Namekian and Majin): colors, hair, fur, faces, size and the first-person arm match.

Sounds play on each client when the player's `activeForm` selection changes, so transforming must not play them too.

Not done:
- Without CustomNPC+ the built-in overlays of a form aren't drawn: body fur, oozaru fur, pupils, the SSJ3 and SSJ4 faces and the savior marks. They are `DBCOverlays` and CustomNPC+'s overlay loop.
- Without CustomNPC+ the ki bar keeps DBC's color.
- The server doesn't scale the hitbox for a record form's size, so the camera and reach stay those of the base form.
- The heat bar (5F4).
- A player's own colors for a form that allows customizing are not applied to record forms: other clients don't have them.
- DBC's GUI preview doesn't cap the size of a record form.

Not checked: female and young models, the form wheel's preview, OptiFine, and drawing a form with the release jar (it starts and joins with no mixin errors).
