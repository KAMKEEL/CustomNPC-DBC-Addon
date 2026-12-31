---
id: PLAN-T5
title: Permission stub
status: finished
owner: somehussar
agent: unrecorded
created: 2026-12-29
started: 2026-12-29
finished: 2026-12-29
superseded-by:
parent: PLAN-4
depends-on: []
touches: [main, dbc]
---
# T5 Permission stub

**Notes:** Done, tested 2026-12-29. The hook `Hooks.MAY_EDIT` answers; `DBCAddonPermissions.mayEdit` asks CustomNPC+. Scribe replaces that one method. No test tells the outline permission from the aura one: read in the code only.
**Depends on:** nothing
**Branch:** `phase-4`

## Milestones
1. ✅ One class answers who may edit
2. ✅ Outlines ask the outline permission

## Goal
One place decides who may edit our content, ready for Scribe to replace.

## Why
CustomNPC+ or Scribe will handle permissions at release, so no system of our own. Today the editing packets ask CustomNPC+ directly.

## Where to look
- `src/main/java/kamkeel/npcdbc/network/DBCAddonPermissions.java` and the editing packets under `src/main/java/kamkeel/npcdbc/network/packets/request/`.
- Saving, cloning and removing **outlines** asks for `GLOBAL_DBCAURA`; it should ask for `GLOBAL_DBCOUTLINE`.
- Ask the owner for the private security notes before you start.

## Work
- One class answers "may this player edit this": it asks CustomNPC+, and refuses without it.
- Outlines ask the outline permission.

## Test
- `suite.sh`: the dedicated server sends every editing packet without and with op (`AdminPackets`), and the report must be as before. It cannot tell one permission from another, so check the outline one in the code or add a case.

## Done when
- No packet calls `CustomNpcsPermissions` itself for our content.
