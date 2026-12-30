# 5D Skills

**Status:** In progress: somehussar, since 2026-12-30.
**Depends on:** 5.0
**Branch:** `p5/skills`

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
