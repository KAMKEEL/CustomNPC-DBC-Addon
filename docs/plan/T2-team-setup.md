# T2 Team setup

**Status:** In progress. IntelliJ: the Gradle JVM must be a JDK 25; with its own Java 21 every task fails. With JDK 25 the owner's sync and `1. Run Client` work. `Run Client (IJ Native)` is untried.
**Depends on:** nothing
**Branch:** `phase-4`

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
