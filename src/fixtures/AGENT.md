# fixtures: the game, unattended

> Root guide: [`AGENT.md`](../../AGENT.md)

A dev-only mod that opens worlds in the real client, runs steps on the server thread, writes a report and closes the game. It is on the classpath only with `-Pfixtures` and never reaches a jar.

```
bash tools/testing/run.sh <who> mode:world,mode:world
```

| Mode | Does |
| --- | --- |
| `create` | Makes the world from nothing |
| `reload` | Opens it and reports what is in memory |
| `datreload` | The same, with player files set to `.dat` |
| `resave` | Opens it, saves everything, reports |
| `stack` | Stacks a form in game, then deletes the linked form. Changes the world, so use a copy |
| `combat` | Records damage, script events, saved values and items, see below. Changes the world, so use a copy |
| `formnumbers` | Records what the old form code computes, see below. Changes the world, so use a copy |
| `looks` | Screenshots of the player in one form after another, to `run/screenshots/looks_*.png` (with old forms also our stat sheet): compare before and after a change to how forms are drawn, or old forms with form records (`Content System` at `new`). Changes the world, so use a copy |
| `guis` | Opens the old editors and the player's screens on `fx_full`, whose hair code is too short to draw, and checks the GL stacks. Use a copy of the base world |
| `descend` | Holds DBC's descend key in two DBC forms. Use a copy. The committed 1.2.1 base world's character still has the racial skill `SS5`, which DBC shows as ERROR and cannot descend with, until that world is made again |
| `formplay` | Plays with record forms and leaves the world once; with CustomNPC+ it also compares a record with the same old form. Changes the world, so use a copy. Takes `-PwithoutCNPC` |
| `convert` | Converts a copy of the 1.2.1 base world, opens it with records live and checks what arrived against what 1.2.1's classes read from the old files. The world can be played by hand afterwards, with `Content System` at `new`: the mode sets that only in memory |
| `convertplay` | The same with the player put into the timed form with heat first, then plays: screenshots, leaving and entering, both profile slots. Changes the world, so use a copy |
| `convertold` | The same player under the old system, not converted: compare its `STATE`, `MEASURE` lines and screenshots with `convertplay`'s. Changes the world, so use a copy |
| `screen` | Tries CrystalGUI, see [`crystal/AGENT.md`](java/kamkeel/npcdbc/fixtures/crystal/AGENT.md) |
| `editor` | Alone in the list. Opens the editor trial (PLAN-8) for a person, and again on `/editor`; sample data, and Save keeps nothing. Makes the player a Saiyan and empties the inventory, so use a copy. The run ends after 15 minutes, unless started with `run.sh --no-limit` |
| `editortest` | Alone in the list. Uses that screen by itself at GUI scales 2 and 3: checks, screenshots, frame rates |
| `start` | Alone in the list. Checks that the game starts, see below. Takes `-PwithoutCNPC` |
| `multi` | A dedicated server and two clients, see below |
| `join` | Joins a server on this computer, given its port instead of a world: `join:25577` |

## Stalls
- `Watchdog` prints every phase and step as `[FIXTURE] <run> <what> +<seconds since the game started>`. It ends a run that stops getting on, or has 3 `ERROR` lines, with `[FIXTURE] <run> STALL <reason>`, the reason in the report and a thread dump. It halts the game, so the world is not saved and the report has no `DONE` line.
- A single-player world that the player never joins is opened again, twice. Then the run ends.
- A runner that waits for something must call `Watchdog.progress` with the time that may take, or `Watchdog.alive` while it ticks. Without either, the run is ended.
- To try it: `-PfixturesStall=join`, `block` or `errors`.

## Combat
Run `combat` on a copy of the base world before and after a change to `DBCData`, `DBCUtils`, the damage hooks or the mixins in DBC's packet handlers, and compare the two reports. They must be equal, except for a change you meant to make. The report records today's behaviour, right or wrong.

- `CombatSteps` holds the cases. Each one resets the player, does one thing and lists the events in order, then every value that changed. A whole case runs in one tick, so nothing else changes the player meanwhile.
- `TickCases` calls our own listeners for a player's tick, login, profile change and death and for an NPC's tick. It lists the listeners it found, so one that is missing or registered twice shows. `SentPackets` records what the player is sent, in order. `with X = 1, in the end 2` means that the value changed after that packet was built.
- `CombatRecorder` writes the events down. `script` is the call to the player's scripts, `bus` the post to `NpcAPI.EVENT_BUS`, `forge` the last listener on the Forge bus. It also changes or cancels an event, as a script would.
- Values starting with `memory` are the simple fields (numbers, booleans, strings) of the player's `DBCData` object, read without loading them again. A case also fails if a player has more than one such object. Add every new way to get one to `oneObject`.
- In single-player the client shares the controllers and handles packets on its own thread. After a change that is sent to it, call `waitForClient` before relying on the controllers.
- In `CombatSteps`, `every value sent` is the `PingPacket` that reached the client.
- The rival is a `FakePlayer`, which can't be hurt. It attacks and fuses, but damage to a second player is not covered.
- Not covered: ultra instinct and god of destruction (they roll dice), a ki blast's flight and explosion, where a dodge lands, losing the tail, sounds, chat messages, what effects do over time (regeneration, running out, a fusion ending), attacks by abilities other than the damage call, the packets of a hit or an item, the content of most packets, what the client does with them, and auras removed when someone enters a world.
- DBC gives training points at random, so the characters have the maximum, which also hides a change in how points are given. Times show as `<time>`.

## Form numbers
`formnumbers` writes tables of inputs and results to `run/fixture-reports/formnumbers/`, from seeded random forms and players. The copies in `src/test/resources/formnumbers/` were recorded before the form maths moved to `core`, and its unit tests must give the same results. After a change to that maths or to what calls it, run the mode again: the tables must be equal byte for byte, except for a change you meant to make.

- Not varied: the number of UI levels.
- Not recorded: player bonuses, which stay in the old code, and the maths of a fusion.

## Start
`start:<world>` plays in a world and `start:<port>` on a server, where `runServer -Pfixtures=start` checks the player who joins. It opens DBC's stat screen, where ours must take its place, and the report lists our items (`ITEM`) and the player's DBC values (`DATA`).

- With `-PwithoutCNPC` it also uses every item, which must refuse without being consumed or starting a cooldown. The report names every CustomNPC+ class something looked for, even if the error was caught, and every class of `main` that loaded.
- **Only on a copy of a world:** `-PwithoutCNPC` answers Forge's question about missing blocks and items, which deletes CustomNPC+'s for good.
- To test that a world survives, run it on the same copy with, without and again with CustomNPC+, keep the three reports and compare their `ITEM` and `DATA` lines.
- `StartRunner`, `StartServerRunner` and `StartChecks` may not use `main` or CustomNPC+. The one exception is `AbstractDBCAPI`, asked for after the class check: it must be null.

## Dedicated server
`runServer -Pfixtures=dedicated` and `runClient -Pfixtures=join:<port>` run side by side, as `suite.sh` does, both inside one turn of the queue (`tools/testing/withlock.sh`). The client, also with `start:<port>`, starts once the server runs its `runServer` task and waits until the server has written `run/server/fixture-reports/ready.txt`, so only a fixtures server can be joined. The client uses the CrystalGUI screen, changes dimension, gets kicked with the panel open and joins again. The server reports to `run/server/fixture-reports/dedicated.txt` and stops by itself after the second visit. It also stops after 5 minutes without a login, 1 minute without the second visit, or 6 minutes in all.

- `run/server` needs `eula.txt`, accepted by the user, and `online-mode=false`.
- To use a fixture world, unzip it as `run/server/world` and replace the player's UUID in file names and in `customnpcs/playerdata` with the offline one: an offline server derives it from the name, single-player doesn't.
- `SYNC` lines list every form, aura, outline, skill and capsule value, and the client compares them with its own. Equal lines prove the sync, not that the server's values are right.
- After the first join the client sends `ForgedPackets`. The server's report says whether they arrived, whether its content and memory stayed the same, and which player values the client could set.
- `AdminPackets` holds every packet that edits forms, auras, outlines or their categories. The client sends them after the first join without op, where none may have an effect, and after the second one as an op, where all must. A new editing packet belongs in it; the server's report names any that is missing.
- Three runs hung on "Connecting to the server": the connection was open, but the server saw no login. The cause is unknown. After 15 seconds the client now closes the connection, notes it in the report and tries again.
- **A 1.2.1 bug, fixed here and in 1.2.2:** stacked forms held `Form` objects, so a link to a form that loaded later was lost, and saved as -1. In 2.0, store the key and look it up on each use. Mode `stack` tests this.

## Two players
`bash tools/testing/twoplayers.sh <name>` runs a dedicated server with `Content System` at `new` and two clients: `FixturePlayer`, who takes a record form with an aura, an outline and an overlay, and `FixtureTwo`, who looks. It ends with `PASS` or `FAIL`.

- `MultiServerRunner` drives; the clients (`MultiClientRunner`) only do what it asks and report back, through files in `run/server/fixture-reports/multi/` (`MultiFiles`).
- A look checks what the client was told and counts the pixels of each of the scene's colours in a screenshot, against one from before the form. The pictures are in the report folder: look at them when a count fails.
- The aura tints what is behind it, so each look is taken twice, without and with it. The scene's colours (`MultiScene`) need different hues from each other and from the sky.
- After the first server stops, a second one on the same world compares records and player files and the same clients join again.
- The second client starts in `run/client2/`.
- The viewer joins again once both stand in place: one moved far as they joined twice never saw the other player (vanilla's entity tracker, we think; not looked into).

## Notes
- A client with fixtures starts at 5% master volume, set in `GameClient`.
- Reports land in `run/fixture-reports/<world>-<mode>.txt` and end with `DONE` and the number of errors. Without that line the game stopped early. Read the report: Gradle can say `BUILD SUCCESSFUL` even when a step failed.
- Single-player needs no EULA. A dedicated server does, and only the user can accept it.
- `FixtureSteps` uses 1.2.1 classes, so it breaks as those are replaced. The worlds are already saved; change the steps to read what is new and never run `create` again to refresh them.
- The worlds and what each one is for: [`src/test/resources/fixtures/1.2.1/README.md`](../test/resources/fixtures/1.2.1/README.md).

## Traps
- In single-player the client's HUD works out attributes on its own thread, and DBC's multiplier arrays and `FM_Enabled` are changed for a moment each time. A step that calls them many times gets results that differ between runs; run it inside `GameClient.whileClientWaits`.
- The first `runServer -Pfixtures=...` after a clean build can start without the fixtures mod on its classpath: no report, and the script waits for its timeout. Run it again.
- Only `ClientRunner`, `MultiClientRunner`, `StartRunner`, `GameClient`, `ScreenTrial`, `EditorRunner` and the `editor` package may use client classes. `FormKeysPage` uses only Crystal, and the server never runs it. Everything else here also loads on a dedicated server.
- In single-player the client and server share the controllers. When the login data arrives, seconds after joining, the client replaces every form, aura and outline object, and a record made in between is lost. Look records up again instead of keeping them.
- Minecraft closes every screen while the player stands in a portal.
- CustomNPC+ saves player files on another thread. Restore a config you changed one step later, or the save sees the restored value.
- The runner waits 60 ticks after the player joins before the first step.
- Damaged NBT throws a `ReportedException`, not an `IOException`, and in unit tests building it fails outright. Unzip the whole file before parsing to detect truncation.
