---
id: PLAN-5D
title: Skills
status: finished
owner: somehussar
agent: unrecorded
created: 2026-12-29
started: 2026-12-30
finished: 2026-12-30
superseded-by:
parent: PLAN-5
depends-on: [PLAN-5.0]
touches: [core/skill]
---
# 5D Skills

**Notes:** Built by somehussar with Claude Code on 2026-12-30, merged into `phase-5`, reviewed (approved 2026-12-30).
**Depends on:** 5.0
**Branch:** `p5/skills`

## Milestones
1. ✅ Skill rules and levels by ID
2. ✅ Commands and script events
3. ✅ Unit and game checks

## Goal
Custom skills as records.

## Why
A replacement skill must not inherit the old one's levels.

## Where to look
- `src/main/java/kamkeel/npcdbc/controllers/SkillController.java`, `src/main/java/kamkeel/npcdbc/data/skill/`.
- Skills have no inheritance in 1.2.1; give them records and IDs like the rest.

## Work
- Levels stored by permanent ID; learn, upgrade, unlearn, TP and mind costs; commands.
- No skill learned twice.
- Script events when CustomNPC+ is there, through a hook (`hook/Hooks`).
- Test against the in-memory player store; 5B provides the real one.

## Test
- Unit tests, and combat cases for learning in the game.

## Done when
- Deleting a skill and making one with its name leaves players at level 0.

## Design note (from 5.0)
- A skill is a `ContentRecord` of kind `SKILL` without a parent. Its settings are values in `Fields`.
- A player's level is `PlayerRecords.set(skillId, "level", Value.constant(n))`; unlearning is `remove(skillId)`. Keeping one entry per ID is what rules out learning twice.
- Read and write through `PlayerStore.load` and `save`, from `core/Content.players()`; test with `MemoryPlayerStore` and `RecordStore`.
- Resolve through the `Resolver` interface, so 5A's inheritance applies without changes here.

## Result
- `core/skill`: the rules, described in the core `src/core/java/kamkeel/npcdbc/core/AGENT.md`, with 8 unit tests in `SkillBookTest`.
- `/npcdbcskill list | upgrade | unlearn` for your own skills, `give` and `take` for operators (`dbcskill` is DBC's command).
- Script events: `SkillEvent` with skill type 2, ID -1 and `getSkillKey()`.
- Crystal at the pinned commit has nothing for progression; its command package serves its own `/cg`.

## Checked after the merge, 2026-12-30
- `suite.sh` before (`b3da6234`) and after 5D (`23ff728b`): 106 and 114 unit tests, none failed, every report without errors. The reports differ only in random record IDs and in screen test values that follow the clock.
- Two single-player starts without CustomNPC+, with the example file of the core `AGENT.md` as the skill: it loaded, was given and upgraded to level 2 by command, and was still level 2 on the second start. This used a temporary start check that is not committed. Not tried on a dedicated server.

## Left for later
- DBC's own skill learning and mind display don't count the mind of skill records, so it can be spent twice. The owner chose to leave it: it takes the mixin on DBC's skill packet, and the client needs the player's records.
- No menu on the client: players use the commands.
- With CustomNPC+ these skills exist beside the old ones; 5E1 adds the setting that picks one.
- Skill files are read when the server starts; there is no reload command yet (5E1).
