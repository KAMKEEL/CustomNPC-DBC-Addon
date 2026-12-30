# 5E3 Overlays

**Status:** Built on `p5/overlays` (Claude Code, the client that built 5C). Not in `phase-5` yet: it is built on 5E2's shared book and command, so it follows 5E2.
**Depends on:** 5E1, and 5E2's first commit
**Branch:** `p5/overlays`

## Goal
Overlay records whose chains are lists a child can edit entry by entry.

## Why
Forms embed overlays.

## Where to look
- `src/main/java/kamkeel/npcdbc/data/overlay/`.

## Work
- Records and drawing, following 5E1.
- Overlay scripts are compiled with Janino from CustomNPC+. Find out if they can run without it; if not, they stay off and you say so.

## Test
- As 5E1.

## Done when
- As 5E1.

## Result
The record and its file format are in [`core/AGENT.md`](../../src/core/java/kamkeel/npcdbc/core/AGENT.md), drawing in [`client/render/AGENT.md`](../../src/dbc/java/kamkeel/npcdbc/client/render/AGENT.md).

- `/npcdbcoverlay`, with the same actions as `/npcdbcoutline`.
- A player wears one overlay record at a time, as with outlines. Wearing several would need the player's records to hold more than one selection per kind.
- Records have no scripts: overlay scripts are `noppes.npcs.janino.JaninoScript`, so they can't run without CustomNPC+.
- Without CustomNPC+, URL textures aren't drawn.
- NPC overlays and the overlays of forms stay old until 5F.

Not checked: hidden face parts in the game (the test player wears a Minecraft skin, so DBC draws no face), female and young models, other races, the first-person arm (1.2.1 draws no overlays there either), OptiFine.
