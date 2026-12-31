---
id: PLAN-T1
title: Start-up
status: started
owner: somehussar
agent: unrecorded
created: 2026-12-29
started: 2026-12-29
finished:
superseded-by:
parent: PLAN-4
depends-on: []
touches: []
---
# T1 Start-up

**Notes:** Java 8 works, Java 17 not tried. Seen on the owner's computer on 2026-12-29 with `1. Run Client`: black window, then the Mojang logo without bars, then CrystalGraphics' loading screen, then the menu, about 2 minutes in all. Nothing was broken: Forge's splash screen is off (`run/config/splash.properties`), and the first start compiles shaders, which `run/crystalgraphics/cache` keeps.
**Java 17 is blocked:** `./gradlew runClient17` fails on 2026-12-29 because Windows Defender quarantines its download `com.github.GTNewHorizons:GTNHExtLib:1.0.4` as `Trojan:Win32/Egairtigado!rfn`. It may well be a false positive, but nobody has checked. Don't add a Defender exclusion or fetch the file another way without the owner's yes. To test without it, use the release jar in a normal launcher instance set up for Java 17 (lwjgl3ify).
**Noticed:** `aura.vert` and `aura.frag` declare `clippingPos` with different types, so that shader fails to link on AMD. It is so in 1.2.1, and nothing that runs uses it.
**Depends on:** nothing
**Branch:** `rewrite/2.0`

## Milestones
1. ✅ Java 8 reaches the menu and a world
2. ⬜ Java 17 start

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
