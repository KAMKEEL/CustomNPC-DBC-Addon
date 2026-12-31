# 5F3 How forms look

**Status:** In progress (Claude Code, the client that built 5C and 5E3).
**Depends on:** 5F1
**Branch:** `p5/form-look`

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
