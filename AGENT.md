# NPCDBC 2.0: internal guide

Internal notes for whoever changes this code, agents included. User documentation lives elsewhere.

**What this is:** the CustomNPC+ DBC Addon for Minecraft 1.7.10, being rewritten as NPCDBC 2.0 on `rewrite/2.0`, branched from `main` (1.2.1). Old and new code live side by side until each part is replaced. The `ressurrection` and `race` branches are sources of ideas and are never merged.

## Where notes go
- This file: rules and routing for the whole repository.
- An `AGENT.md` in a package: what that package is for, its rules and its traps. Change it in the same commit as the code it describes.
- Don't list every class or repeat the code. Write down what the code can't say.

| Guide | Covers |
| --- | --- |
| [`src/main/java/kamkeel/npcdbc/core/AGENT.md`](src/main/java/kamkeel/npcdbc/core/AGENT.md) | New 2.0 code that knows nothing of Minecraft |
| [`src/main/java/kamkeel/npcdbc/network/AGENT.md`](src/main/java/kamkeel/npcdbc/network/AGENT.md) | Packets: what the server may trust, and size limits |
| [`src/fixtures/AGENT.md`](src/fixtures/AGENT.md) | Running the game unattended, and the 1.2.1 fixture worlds |

## Rules
- Few comments, only for what the code can't show. English only. No column alignment. No duplicated logic.
- `kamkeel.npcdbc.api` is used by other people's scripts. Never remove or change a method: add the new one, mark the old one `@Deprecated` and have it delegate.
- Every world saved by 1.2.1 must load in 2.0 with the same values. Older versions go through 1.2.1 first.
- One topic per commit, reviewed by a second agent, without attribution lines.
- Never run `git reset --hard`, `git clean`, `git stash` or a forced push here without the user's explicit yes.
- `run/` holds the developer's own worlds. Test in a separate worktree.

## Build
- Gradle runs on JDK 25. The mod is Java 8, both syntax and library.
- The CustomNPC+ source in the `CustomNPC-Plus` submodule is a source set of its own and never enters our jar. Development runs load it as a separate jar, and `-PwithoutCNPC` leaves it out (the mod can't start without it yet).
- `runObfClient` and `runObfServer` have no CustomNPC+. Test the release jar in a separate instance with the published CustomNPC+ jar; `lib/CustomNPC-Plus.jar` has development names.
- `./gradlew build` checks the release jar (`gradle.checks.gradle`): only files listed there, and no development names of Minecraft members. In development such a name works, so only this check or a real game finds it.
- `./gradlew test` runs the unit tests; `./gradlew runClient -Pfixtures=...` checks in the real game.
- CrystalGraphics and CrystalGUI are pinned to 0.0.1, because their API changes between releases. `-PcrystalLanguage` adds the optional scripting module.
