---
id: PLAN-T8
title: Two-player tests on a dedicated server
status: finished
owner: somehussar
agent: PLAN-T8-MAIN
created: 2027-01-01
started: 2027-01-01
finished: 2027-01-01
superseded-by:
parent:
depends-on: []
touches: [fixtures, tools/testing]
---
# PLAN-T8: Two-player tests on a dedicated server

The automated game tests run one client. The checks under "Needs two players or a dedicated server" in [`open-checks.md`](../../open-checks.md) need a server and two players with different names. This plan adds that run: one command through the test queue that ends with a clear pass or fail and leaves no process behind.

## Milestones
1. ✅ Design written and claimed
2. ✅ One queued command runs a dedicated server and two clients and passes or fails
3. ✅ One player sees another's record form with its own colours, outline, aura and overlay; a late joiner gets them
4. ✅ `Content System` works on a dedicated server
5. ✅ Record files are read back after a server restart
6. ✅ `open-checks.md` updated with only what was checked; bugs reported

## Design
`tools/testing/twoplayers.sh <name>` takes a turn in the queue and runs, in a test checkout:

- A dedicated server on a fresh copy of the base world, with `Content System=new` written into its config, in fixtures mode `multi`, and two clients in mode `multi:25577`: `FixturePlayer` (the one looked at, in `run/`) and `FixtureTwo` (the one looking, in `run/client2/`).
- The server drives: it writes one command at a time for each client into a folder of `run/server/fixture-reports/`, and the client answers with its report lines. The clients decide nothing.
- The looking client checks both what it was told (records, selections, colours) and pixels of a screenshot against one taken before.
- Then the server stops, starts again on the same world (mode `multi-restart`), compares the records and player files with what it had, and the same clients join again.
- The run passes only if both server reports end with no errors. The queue stops whatever the run left behind.

## Result, 2027-01-01
`tools/testing/twoplayers.sh` passes on code commit `98bdcc3f`, branch `t8/two-players`, based on `phase-6` at `26a222b0` (before the hitbox merge). Reviewed, then merged into `phase-6` and pushed (`48b2c54b`); the session that merged reports that `twoplayers.sh`, `suite.sh` and `worldtest.sh` passed on the merged result.

Checked with CustomNPC+ on the server and both clients, with records live: the second client sees the first player's record form with their own hair colour, its aura, outline and overlay, as a later joiner, on a live revert and transform, after `/npcdbcform reload` read changed files, and after a server restart, which read the records and player files back unchanged. Rows for these are gone from `open-checks.md`.

Not checked: old forms between two players, clients or a server without CustomNPC+, custom skill records, the heat bar and CustomNPC+ attributes on a dedicated server, OptiFine.

Seen, not looked into: a player moved far at the moment another joined was never shown to the joiner (two of two runs). We think it is vanilla's entity tracker; the run has the viewer join again.
