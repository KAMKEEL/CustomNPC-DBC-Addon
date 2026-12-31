---
id: PLAN-5E2
title: Auras
status: finished
owner: somehussar
agent: unrecorded
created: 2026-12-29
started: 2026-12-30
finished: 2026-12-31
superseded-by:
parent: PLAN-5
depends-on: [PLAN-5E1]
touches: [dbc/client/render]
---
# 5E2 Auras

**Notes:** Merged into `phase-5` and reviewed by the owner on 2026-12-31.
**Depends on:** 5E1
**Branch:** `p5/auras`

## Milestones
1. ✅ Aura records with an embedded outline
2. ✅ Sounds and assignment
3. ✅ Game checks

## Goal
Aura records with an embedded outline, drawn without CustomNPC+.

## Why
Forms embed auras.

## Where to look
- `src/main/java/kamkeel/npcdbc/data/aura/`, `src/main/java/kamkeel/npcdbc/data/IAuraData.java`, `src/main/java/kamkeel/npcdbc/controllers/AuraController.java`, `src/main/java/kamkeel/npcdbc/client/render/AuraRenderer.java`, `src/main/java/kamkeel/npcdbc/entity/EntityAura.java`, the aura mixins in `src/main/java/kamkeel/npcdbc/mixins/late/impl/dbc/`.

## Work
- Both aura types, sounds, assignment, following the pattern of 5E1.

## Test
- As 5E1.

## Done when
- As 5E1.

## Result
Drawing is described in `src/dbc/java/kamkeel/npcdbc/client/render/AGENT.md`, with what is left out without CustomNPC+. Whether the Revamp Aura renderer should work there too is open in `DECISIONS.md`.

- `/npcdbcaura`: the same as `/npcdbcoutline`. DBC's own aura key switches the selected aura on.
- Until editors exist, an aura is a file in `<world>/npcdbc/records/aura/`, then `/npcdbcaura reload`:

```json
{"format": 1, "id": "3f6b2c1e-8a44-4d8f-9b0e-5c2d7e91a4b3", "kind": "aura", "key": "npcdbc:custom/green",
 "fields": {"values": {"color1": {"color": 65280}, "size": {"constant": 1.5}, "hasLightning": {"constant": true}},
            "embeds": {"outline": {"target": "7a1d0c52-5f0e-4a57-9a55-2a4d7f5a9c10"}}}}
```

Checked: one colored, enlarged aura on a Saiyan in base, with and without CustomNPC+ in singleplayer, and the release jar in its five setups.

Not checked: sounds by ear, lightning by eye, Kaioken, transformations, other races, type presets, secondary auras, another player's aura, records live on a dedicated server, OptiFine.
