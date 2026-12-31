---
id: PLAN-T6
title: Close phase 4
status: finished
owner: somehussar
agent: unrecorded
created: 2026-12-29
started: 2026-12-29
finished: 2026-12-29
superseded-by:
parent: PLAN-4
depends-on: [PLAN-T1, PLAN-T2, PLAN-T3, PLAN-T4, PLAN-T5]
touches: []
---
# T6 Close phase 4

**Notes:** Done: merged into `rewrite/2.0` on 2026-12-29, and the owner said to go on. Java 17 (T1), the CI and IJ Native checks (T2) and the checks by hand below stay open.
**Depends on:** T1 to T5
**Branch:** `phase-4`

## Milestones
1. ✅ Old jar deleted
2. ✅ Changelog and decisions checked
3. ✅ Merged into rewrite/2.0

## Goal
Phase 4 is merged into `rewrite/2.0`.

## Why
The owner reviews here before phase 5 starts.

## Where to look
- `lib/CustomNPC-Plus.jar`: the owner allowed deleting it; nothing builds against it. `AGENT.md` mentions it under Build.

## Work
- Delete the jar and fix that line.
- Check `CHANGELOG.md` and `DECISIONS.md` against what was done.
- Merge `phase-4` into `rewrite/2.0`.

## Test
- `suite.sh`, `combat.sh`, `worldtest.sh`, `servertest.sh` and `release.sh` on the merge result.
- By hand, and only as far as the owner wants before testers: OptiFine, two players at once, fights without CustomNPC+, a normal game install.

## Done when
- Merged, and the owner said to go on.
