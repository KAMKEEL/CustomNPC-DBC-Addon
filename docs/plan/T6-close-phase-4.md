# T6 Close phase 4

**Status:** Merged into `rewrite/2.0` on 2026-12-29; waiting for the owner's review. On the merged tree `suite.sh`, `combat.sh`, `worldtest.sh`, `servertest.sh` and `release.sh` pass. Still open: Java 17 (T1), the CI and IJ Native checks (T2), and the checks by hand below.
**Depends on:** T1 to T5
**Branch:** `phase-4`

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
