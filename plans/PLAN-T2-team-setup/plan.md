---
id: PLAN-T2
title: Team setup
status: started
owner: somehussar
agent: unrecorded
created: 2026-12-29
started: 2026-12-29
finished:
superseded-by:
parent: PLAN-4
depends-on: []
touches: [tools/testing]
---
# T2 Team setup

**Notes:** Done except two checks that need the owner: a CI run of the CrystalGUI step (never run), and `Run Client (IJ Native)` in IntelliJ (untried). IntelliJ: the Gradle JVM must be a JDK 25; with its own Java 21 every task fails. With JDK 25 the owner's sync and `1. Run Client` work. The tester page is `docs/testers.md`, not yet seen by the owner.
**Depends on:** nothing
**Branch:** `rewrite/2.0`

## Milestones
1. ✅ Handoff files and pointers in AGENT.md
2. ✅ Test scripts
3. ✅ Tester page written
4. ⬜ A CI run of the CrystalGUI step
5. ⬜ Run Client (IJ Native) tried

## Goal
Another person or AI client can take any item with nothing but the repository.

## Why
Several people and clients will work on the project, and none of them share a chat history.

## Where to look
- `docs/plan/`, `AGENT.md`, `tools/testing/`.
- `.github/workflows/javadoc.yml`: its CrystalGUI build step has never run in CI. **The workflow publishes the docs site when run by hand, on some branches, and on `main` with `[deploy-docs]` in the commit message** (read its first job), so test the step some other way, such as a temporary workflow without the publish job, with the owner's yes. `.gitignore` lists `.github/`, so a new workflow needs `git add -f`.
- Testers need three jars from `<Gradle user home>/crystal/<crystalVersion>/maven`: crystalgraphics, crystalgraphics-joml and crystalgui. They are LGPL, so give the source too. The CrystalGUI authors have allowed building and sharing them with testers.

## Work
- Done: handoff files, pointers in `AGENT.md`, test scripts in `tools/testing/`.
- Open: import and sync in IntelliJ and check its run configurations; the CI step; a short page for testers about the jars.

## Test
- A session with no context reads the repository and says how it would take one item; fill what it could not find.

## Done when
- The open work above is done and the owner has seen the tester page.
