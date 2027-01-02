# Testing in the real game

What each fixtures mode checks: [`src/fixtures/AGENT.md`](../../src/fixtures/AGENT.md). These scripts run the modes together and compare the results. Bash (on Windows, Git Bash) and Python 3.

## Set up once
1. Make a separate worktree with submodules. The tests delete worlds under `run/`, so they refuse to run without the file `.test-checkout` in the root.
2. `export JAVA_HOME=<JDK 25>`, then `./gradlew buildCrystal`.
3. For the dedicated server tests, accept Minecraft's EULA yourself: `run/server/eula.txt` with `eula=true`.
4. For `release.sh`, run `combat.sh` once first (it unpacks `run/natives`), and set `JAVA8` to the `java` of a JDK 8 and `CNPC_JAR` to the published CustomNPC+ jar (not `lib/`).

`worktree.sh` does steps 1 and 3 for a new checkout, `../npcdbc-<name>`. It copies the `eula.txt` you accepted in another checkout, and builds the fixtures classes, without which the first run hangs (needs `JAVA_HOME`).

```
bash tools/testing/worktree.sh <name> <branch> [<base>]
```

## The queue
Everything that starts the game waits its turn, one at a time on a computer: the scripts below, and `run.sh` for single fixtures. `runClient` and `runServer` with `-Pfixtures` refuse to start outside it.

```
bash tools/testing/run.sh <who> formplay:s_combat [-PwithoutCNPC]
bash tools/testing/queue.sh status
```

- Agents start these as background tasks. The task waits, runs, and its end wakes the session: don't poll. Set `NPCDBC_WHO` to your session's name, so `status` shows who has the queue.
- Waiters whose process is gone are dropped. A run may take 45 minutes (`NPCDBC_MAXRUN`) and a wait 3 hours (`NPCDBC_MAXWAIT`). For a game you play yourself, `run.sh --no-limit owner editor:<world>` sets no limit on the run; it holds the queue until you close the game.
- A game that a dead or timed-out run left behind is stopped by the next one. Only test games of that checkout are stopped.
- Builds and unit tests don't queue. Run one build per checkout at a time.

| Script | Checks | Time on a 16 GB laptop |
| --- | --- | --- |
| `combat.sh <name>` | Damage, events, saved values, ticks and login | 3 min |
| `suite.sh <name>` | Unit tests, 1.2.1 worlds, Crystal screen, dedicated server | 16 min |
| `worldtest.sh <name>` | A world with, without and again with CustomNPC+ | 4 min |
| `servertest.sh <name>` | Dedicated server and client without CustomNPC+ | 3 min |
| `twoplayers.sh <name>` | Dedicated server and two clients: one player's record form as the other sees it, and a restart | 7 min |
| `release.sh <name>` | The release jar in the obfuscated game, every client and server mix, and a server without our mod | 10 min |

Reports go to `build/test-reports/<name>/`, which `./gradlew clean` deletes.

## Watching a run
Follow the script's log to hear of a stall while the run goes on, not after its time limit:

```
tail -F build/test-reports/<name>/*.log | grep --line-buffered '\[FIXTURE'
```

`STALL` is a run that ended itself. No `[FIXTURE]` line two minutes after the game task started is a game that hangs before our mod loaded; only the script's `timeout` ends that.

## Before and after
Baselines are not stored. Record them on the commit you start from, then run again with your change:

```
bash tools/testing/combat.sh before-combat     # on the base commit
bash tools/testing/combat.sh after-combat      # with your change
python tools/testing/compare.py before-combat after-combat
```

`compare.py` is for `suite.sh` and `combat.sh` folders only; `worldtest.sh` prints its own differences. It must print `identical`, or only differences you meant. It may list `s_screen` values that depend on how long the screen test ran: compare them with the same list of the run before. An `ERROR` line in any report is a failure, and a report without a final `DONE` line means the game stopped early. The exit status of `release.sh` does not tell pass from fail: read its output.

`worldtest.sh` must show no `ITEM` differences, no changed `npcdbc` file and one reported damaged file. The game saves `level.dat` and the player files each run, so those differ. `addonFormLevel`, `jrmcAlCntr` and form mastery rise from run to run, since the player is transformed, and CustomNPC+'s player file changes with them.

A dedicated server run can crash in vanilla chunk code while a player rejoins; run it again, and look further only if the trace differs.
