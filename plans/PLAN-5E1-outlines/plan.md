---
id: PLAN-5E1
title: Outlines
status: finished
owner: somehussar
agent: unrecorded
created: 2026-12-29
started: 2026-12-30
finished: 2026-12-31
superseded-by:
parent: PLAN-5
depends-on: [PLAN-5A, PLAN-5B, PLAN-5C, PLAN-5E0]
touches: [dbc/client/render]
---
# 5E1 Outlines

**Notes:** Merged into `phase-5` and reviewed by the owner on 2026-12-31.
**Depends on:** 5A, 5B, 5C, 5E0
**Branch:** `p5/outlines`

## Milestones
1. ✅ Outline records and commands
2. ✅ Content System setting
3. ✅ Drawing without CustomNPC+
4. ✅ Pattern written down

## Goal
Outline records can be given to a player and are drawn without CustomNPC+.

## Why
The smallest record type: it sets the pattern for auras, overlays and forms.

## Where to look
- `src/main/java/kamkeel/npcdbc/data/outline/Outline.java`, `src/main/java/kamkeel/npcdbc/client/render/OutlineRenderer.java`, `RenderEventHandler.java`, `src/main/java/kamkeel/npcdbc/command/OutlineCommand.java`.
- Known 1.2.1 faults are listed in `data-model.md` under Known data hazards.

## Work
- One interface that old and new outlines satisfy, so drawing code is not copied.
- Record, commands to reload, list, give, take, select and delete. Deleting a parent asks for confirmation first (`record-rules.md`), and also says what embeds the record, because that loses it; 5E2, 5E3 and 5F follow the same pattern.
- The server setting that picks the old or new system (the first item to need it).
- Move the renderer to `dbc` as far as it needs no CustomNPC+.

## Test
- `combat.sh` and `suite.sh` unchanged with the old system.
- By hand or in a fixture: a new outline shows on a server without CustomNPC+.

## Done when
- It works end to end, and its pattern is written down for 5E2 and 5E3.

## Result
The pattern for 5E2 and 5E3 is in `src/core/java/kamkeel/npcdbc/core/AGENT.md`; drawing is in `src/dbc/java/kamkeel/npcdbc/client/render/AGENT.md`.

- `/npcdbcoutline`: everyone lists, selects and clears their own; operators give, take, reload and delete.
- `general.cfg`, `Content System`: `auto` (default), `old` or `new`. With `new`, a player's outline is only the selected record. NPC outlines stay old until 5F.
- Until editors exist, an outline is a file in `<world>/npcdbc/records/outline/`, with a new random UUID, then `/npcdbcoutline reload`:

```json
{"format": 1, "id": "7a1d0c52-5f0e-4a57-9a55-2a4d7f5a9c10", "kind": "outline", "key": "npcdbc:custom/red",
 "fields": {"values": {"innerColor": {"color": 16711680}, "outerColor": {"color": 16711680}, "size": {"constant": 1.2}}}}
```

Not checked: how it looks for other races, in transformations, on the first-person arm and in GUIs; OptiFine.
