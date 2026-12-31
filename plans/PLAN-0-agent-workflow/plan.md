---
id: PLAN-0
title: A workflow for AI sessions
status: finished
owner: somehussar
agent: PLAN-0-MAIN
created: 2026-12-31
started: 2026-12-31
finished: 2026-12-31
superseded-by:
parent:
depends-on: []
touches: [tools/testing, plans]
---
# PLAN-0: A workflow for AI sessions

The owner wants to work on several features at once, each led by a `PLAN-X-MAIN` session with helper sessions, with every medium or large feature planned in one library, others able to work alongside, and test runs that don't disturb each other. Approved by the owner on 2026-12-31.

## Milestones
1. ✅ One queue for every test game, with its self-test
2. ✅ The library: README, roles, `plans.py`
3. ✅ The old plans moved in
4. ✅ Links and rules updated on `p5/workflow`
5. ✅ Verified in two checkouts and reviewed
6. ✅ `plans` pushed and `p5/workflow` merged into `phase-5`
7. ✅ PLAN-6 created and its planning started

## Result
- The queue is described in `tools/testing/README.md` on the code branch.
- Left, both narrow: after a holder dies and nobody queues for long, its recorded child process id could be reused and that process stopped; a script whose holder and child both died can't be found, only its game.
