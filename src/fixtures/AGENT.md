# fixtures: the game, unattended

> Root guide: [`AGENT.md`](../../AGENT.md)

A dev-only mod that opens worlds in the real client, runs steps on the server thread, writes a report and closes the game. It is on the classpath only with `-Pfixtures` and never reaches a jar.

```
./gradlew runClient -Pfixtures=mode:world,mode:world -PdevelopmentEnvironmentUserName=FixturePlayer
```

| Mode | Does |
| --- | --- |
| `create` | Makes the world from nothing |
| `reload` | Opens it and reports what is in memory |
| `datreload` | The same, with player files set to `.dat` |
| `resave` | Opens it, saves everything, reports |
| `screen` | Tries CrystalGUI, see [`crystal/AGENT.md`](java/kamkeel/npcdbc/fixtures/crystal/AGENT.md) |

- Reports land in `run/fixture-reports/<world>-<mode>.txt`. Read the report: Gradle can say `BUILD SUCCESSFUL` even when a step failed.
- Single-player needs no EULA. A dedicated server does, and only the user can accept it.
- `FixtureSteps` uses 1.2.1 classes, so it breaks as those are replaced. The worlds are already saved; change the steps to read what is new and never run `create` again to refresh them.
- The worlds and what each one is for: [`src/test/resources/fixtures/1.2.1/README.md`](../test/resources/fixtures/1.2.1/README.md).

## Traps
- CustomNPC+ saves player files on another thread. Restore a config you changed one step later, or the save sees the restored value.
- The runner waits 60 ticks after the player joins before the first step.
- Damaged NBT throws a `ReportedException`, not an `IOException`, and in unit tests building it fails outright. Unzip the whole file before parsing to detect truncation.
