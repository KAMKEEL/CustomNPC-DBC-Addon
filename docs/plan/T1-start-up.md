# T1 Start-up

**Status:** Not started. Nobody has taken it.
**Depends on:** nothing
**Branch:** `phase-4`

## Goal
The game starts to the menu and into a world on Java 8 and Java 17.

## Why
The owner ran `runClient` and got a black screen after Forge finished loading. Nothing else matters if the game does not start.

## Where to look
- Their log showed only a warning: `[crystalgraphics-load-watchdog] the render thread was held 260 ms ... GL20.nglLinkProgram`, from a CrystalGraphics shader built while drawing. That alone does not explain a black screen.
- Ask the owner for the whole console output, the Java version, and whether waiting longer helped.
- `src/dbc/java/kamkeel/npcdbc/CustomNpcPlusDBC.java` (which Crystal versions are required), `gradle.crystal.gradle`.
- The test runs of phase 4 went through the menu and worlds on the same computer, on Java 8.

## Work
- Reproduce, find the cause, fix it or report it to Crystal with the log.
- Start on Java 17 too. The GTNH convention has run tasks for newer Java; list them with `./gradlew tasks`.

## Test
- `bash tools/testing/worldtest.sh start`, then start by hand and look at the screen: the scripts do not see a black screen.

## Done when
- Menu and world show on Java 8 and 17, confirmed by the owner on their computer.
