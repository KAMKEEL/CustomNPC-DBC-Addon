# 5E1 Outlines

**Status:** Not started. Nobody has taken it.
**Depends on:** 5A, 5B, 5C
**Branch:** `p5/outlines`

## Goal
Outline records can be given to a player and are drawn without CustomNPC+.

## Why
The smallest record type: it sets the pattern for auras, overlays and forms.

## Where to look
- `src/main/java/kamkeel/npcdbc/data/outline/Outline.java`, `src/main/java/kamkeel/npcdbc/client/render/OutlineRenderer.java`, `RenderEventHandler.java`, `src/main/java/kamkeel/npcdbc/command/OutlineCommand.java`.
- Known 1.2.1 faults are listed in `data-model.md` under Known data hazards.

## Work
- One interface that old and new outlines satisfy, so drawing code is not copied.
- Record, commands to reload, list, give, select and delete. Deleting a parent asks for confirmation first (`record-rules.md`), and also says what embeds the record, because that loses it; 5E2, 5E3 and 5F follow the same pattern.
- The server setting that picks the old or new system (the first item to need it).
- Move the renderer to `dbc` as far as it needs no CustomNPC+.

## Open before this item: player data on clients
Found after 5D. 5C sends records only; nothing sends what a player owns or has selected (`PlayerRecords`), and no item covers it.
- This item needs it: others have to see a player's chosen outline.
- 5D needs it too, for a skill menu and for DBC's mind display on the client.
- Plan it here or as an item of its own before this one. It adds packets: see `src/dbc/java/kamkeel/npcdbc/network/AGENT.md`, and ask the owner before taking anything a client sends.

## Test
- `combat.sh` and `suite.sh` unchanged with the old system.
- By hand or in a fixture: a new outline shows on a server without CustomNPC+.

## Done when
- It works end to end, and its pattern is written down for 5E2 and 5E3.
