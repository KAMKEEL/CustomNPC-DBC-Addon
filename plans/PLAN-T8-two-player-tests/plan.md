---
id: PLAN-T8
title: Two-player tests on a dedicated server
status: started
owner: somehussar
agent: PLAN-T8-MAIN
created: 2027-01-01
started: 2027-01-01
finished:
superseded-by:
parent:
depends-on: []
touches: [fixtures, tools/testing]
---
# PLAN-T8: Two-player tests on a dedicated server

The automated game tests run one client. The checks under "Needs two players or a dedicated server" in [`open-checks.md`](../../open-checks.md) need a server and two players with different names. This plan adds that run: one command through the test queue that ends with a clear pass or fail and leaves no process behind.

## Milestones
1. ⬜ Design written and claimed
2. ⬜ One queued command runs a dedicated server and two clients and passes or fails
3. ⬜ One player sees another's record form with its own colours, outline, aura and overlay; a late joiner gets them
4. ⬜ `Content System` works on a dedicated server
5. ⬜ Record files are read back after a server restart
6. ⬜ `open-checks.md` updated with only what was checked; bugs reported
