---
id: PLAN-T7
title: Write modern Java, ship Java 8
status: started
owner: somehussar
agent: PLAN-T7-SWEEP
created: 2026-12-30
started: 2026-12-30
finished:
superseded-by:
parent: PLAN-5
depends-on: [PLAN-5.0]
touches: [build, core]
---
# T7: write modern Java, ship Java 8

**Notes:** Merged into `phase-5` (somehussar); the Java 17 start is not checked. Approved by the user on 2026-12-30. It changes a rule in `AGENT.md` ("The mod is Java 8, both syntax and library").

**Depends on:** 5.0. **Branch:** `p5/t7`.

**Goal:** records, `var` and `switch` expressions in `core`, `dbc` and `main`, and in `api` what JDK 11's Javadoc can read, until it is upgraded; the released jar stays Java 8 class files. Wanted before 5E1, so the new record types start as records.

**How:** `enableModernJavaSyntax = jvmDowngrader` with `jvmDowngraderStubsProvider = shade`, as CrystalGraphics' 1.7.10 build does. The build compiles with JDK 25 and rewrites the jar down to Java 8 before reobfuscating it.

## Milestones
1. ✅ Modern syntax compiled down to Java 8
2. ✅ Tests run on the downgraded classes
3. ✅ Writing rules in AGENT.md
4. ✅ release.sh on a real Java 8 game
5. ⬜ Release jar starts on Java 17 with lwjgl3ify
6. ⬜ Javadoc workflow checked
7. ⬜ Sweep: port core, later main (`core` merged into `phase-6`; `main` and the other modules remain)

## Picks
| Question | Pick | Why |
| --- | --- | --- |
| `api` | Downgraded like the other modules (decided by the user, 2026-12-30) | It is mostly interfaces and small self-contained classes, and a record there is not meant to be extended. Only new types become records: existing methods are never changed |
| CustomNPC+ source set | Keep on JDK 8 | It uses Nashorn, which newer JDKs don't have |
| Unit tests and `standaloneTest` | Run on Java 8 against the downgraded classes | Tests what ships. `standaloneTest` must: LaunchWrapper needs Java 8 |
| Library | Java 8 methods only | javac no longer checks this. A newer method compiles, and works only if the downgrader has a stand-in |

## Steps
Steps 1 to 7 are one commit, since a half-switched build doesn't work. Steps 8 and 9 are docs and get their own.

1. `gradle.properties`: the two properties above.
2. `jvmdg { multiReleaseOriginal = false; multiReleaseVersions = [] as Set }`. Without it the jar gets `META-INF/versions/21`, which FML 1.7.10 can't read. The `gradle.properties` setting for it is not enough.
3. `compileCnpcJava` on the JDK 8 toolchain. Javadoc stays on JDK 11, whose footer script the docs theme needs, and reads the downgraded copies. The first record, `switch` expression, pattern match or text block in `api` needs 16 or newer: in `build.gradle`, with its API link and theme, and in `.github/workflows/javadoc.yml`. Running that workflow can publish the site, so test it without the publish job, and only with a yes (see T2).
4. `checkJar`: allow `npcdbc/xyz/wagyourtail/**`, and also fail on a class above version 52, on `META-INF/versions`, and on a stand-in outside a short list. The list makes a newer library method visible.
5. `standaloneTest` and `test`: downgrade `api`, `core`, `dbc` and the test classes with `DowngradeFiles` (the plugin already downgrades `main`), add the stub jar, launch on Java 8.
6. Fixtures: downgrade them for `runClient` and `runServer`, and add the stub jar with its own `classpath(...)` call. They must still compile with JDK 25.
7. `AGENT.md`: the Java rule, `standaloneTest`, and that IntelliJ's native run configurations no longer work. In `DECISIONS.md`, record the change of the Java rule under "Picked, until the owner says otherwise".
8. Writing guides: tell whoever writes code to use the newer syntax. In the root `AGENT.md`, a rule such as "New code in `api`, `core`, `dbc` and `main` uses records, `var`, `switch` expressions and pattern matching where they make it clearer; in `api` only new types become records, and nothing JDK 11's Javadoc can't read until it is upgraded; library calls stay Java 8". Check every package `AGENT.md` for lines and examples that say otherwise.
9. `docs/plan/README.md`: add the sweep below as a phase of its own.

## The sweep: a new phase
Port existing code to the newer syntax where possible.

- **When:** records in `core` right after T7. The old code in `main` after it has been replaced or moved (after phase 9), so nothing is ported that is about to be deleted. New and touched code uses the newer syntax from the start.
- **Not:** existing types in `api`, the CustomNPC+ submodule, and anything a record would change for others: public fields or method names that scripts, addons or mixins use, and classes that must stay mutable or have a parent class.
- **How:** one package a commit, no behaviour changes, `compareApi` explained and the game tests unchanged. Saved files and packets stay byte for byte the same.

## Done when
- `./gradlew build` passes.
- `tools/testing/`: combat, suite and world tests match a run from before the change.
- `release.sh` passes on a real Java 8 game with a record in the jar that runs: a temporary probe, not committed.
- The release jar starts on Java 17 too, in a launcher with lwjgl3ify (T1's goal; see its file for what blocks that).
- `compareApi` against the jar from before shows nothing removed or changed in `api`.
- The Javadoc workflow still works.

Then start the sweep with `core`: most accessors there are already named like record accessors.

## The `core` sweep (PLAN-T7-SWEEP, 2027-01-01)
10 commits from `p5/t7-sweep`, merged into `phase-6` and pushed with the owner's yes (48b2c54b). The suite, world test and two-player run passed on the merged result.

- Records: `ContentRecord`, `Deletion`, `Resolved.Property`, `Resolved.Embedded`. Besides them `instanceof` patterns, switch expressions and `var`.
- `var` only where the initializer names the type (`new X(...)`) and in `Map.Entry` loops.
- Left as classes: those with identity used as a map key (`LegacyEntry`), a private constructor a record would open (`RecordId`, `ResourceKey`, `Value`, `Embed`, `EntryChange`), or mutable state. The 1.2.1 data classes in `data` keep their public fields.
- `build` passes. `compareApi`: only the four records, which extend the stand-in and gain `equals`, `hashCode` and `toString`.

Checked on the branch before the merge:

- With `phase-6` at a874dcdb, combat was identical to a run from before; rebased onto 42000450 it differed only in the mixins the hitbox work added. The suite differs in random record IDs, one memory figure and clock values of the screen test. The world test matches a second run from before; the first one also had a CustomNPC+ profile backup, which comes and goes.
- Not checked: `release.sh`, and Linux.

Left over: `tools/testing/compare.py` stops with `UnicodeEncodeError` on a cp1252 console when a differing line has other characters. Set `PYTHONIOENCODING=utf-8`.

## What it costs
- IntelliJ "Run Client/Server (IJ Native)" and hotswap would put Java 25 classes into a Java 8 game. Use the Gradle run tasks.
- A JDK 8 is needed to build (the Javadoc workflow already installs one).
- The jar carries a few stand-in classes, and reflection sees a record differently.
- javac no longer checks the library calls of any downgraded module. The tests on Java 8 and `release.sh` have to.
- A record in `api` shows a stand-in superclass to addons.

## Checked on 2026-12-30
| What | Result |
| --- | --- |
| `build`, with the old outputs removed | Passes; `test` (119) and `standaloneTest` ran on Java 8 |
| `javadoc` on JDK 11 | Passes locally |
| `compareApi` against the jar from before | No differences |
| Combat, world test, suite | 0 errors; only random record IDs and clock values differ from before |
| `release.sh` on Java 8 with CustomNPC+ 1.11.1 and a temporary record | Passes in all five setups; the record ran in every game process. The server-only setup logs `NullPointerException`s in CustomNPC+'s own logout code (not compared with a run without T7) |

A record needs the stand-in `J_L_Record`.

## Not checked
- The release jar on Java 17 with lwjgl3ify.
- `runClient17`, `21` and `25`.
- The Javadoc workflow itself.
- Whether the TypeScript generator reads records.
- An addon or a script using a downgraded record from `api`.
