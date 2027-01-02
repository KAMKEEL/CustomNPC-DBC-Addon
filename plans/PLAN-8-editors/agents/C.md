# PLAN-8-C: milestone 4, editing requests

## Where it stands (2027-01-02, paused by the owner: CrystalGraphics may add what we need)
**Building is stopped. Nothing is committed and no run is going.** Everything is uncommitted in the worktree `.claude/worktrees/p8-requests-65c194`, branch `p8/requests`, base `6f272a9b`. New files are marked intent-to-add. Milestone 4 is not done and not marked.

To finish, in order:
1. `./gradlew build`. The last change (`RecordMerge.assemble` and `weave` take linear time, the saver's newest changes apply last, two test expectations and two new tests, a comment in `EditResult`) was **never compiled or tested**. The build before it passed, `standaloneTest` included.
2. Send REVIEW the fix. It asked only for the quadratic merge; with that, it passes the three commits if the game tests pass. Review diffs: `C-1-core.diff`, `C-2-requests.diff`, `C-3-scene.diff` in the group's shared notes folder, from before the fix.
3. `tools/testing/twoplayers.sh`. The last run passed the first server's phase with 0 errors, every editing step included, and was stopped during the restart phase. Delete `run/server/ops.json` if a stopped run left it.
4. `tools/testing/servertest.sh` (server without CustomNPC+): not run.
5. Connect B's `kamkeel.npcdbc.core.record.RecordCheck.problems(ContentRecord)` in `RecordRequests.run`, once B has committed it (`p8/fields`). `RecordEdits` already refuses only problems the record didn't have.
6. Commit: core/edit; requests, permissions, gradle, guides and decisions; the two-player scene.

## What is built
- `core/edit` (new package, outside the plan's files): `Draft`, `RecordMerge`, `RecordEdits`, `EditMessages`, `EditResult`, `RequestLimit`.
- `dbc/network`: `RecordRequests` (both ends) and `CrystalRequests`, the only class naming Crystal.
- `Hooks`: without CustomNPC+ operators may edit. `DBCAddonPermissions`: new nodes `customnpcs.global.dbc.overlay` and `.skill`.
- `gradle.crystal.gradle`: `dbc` compiles against Crystal; `standaloneTest` gets the `-java8` library jars (the mod jars would bring their mixins).

## Decided
- Crystal's `CgRequest`, not our packets: `DECISIONS.md` has why. `CgNetCall` and an application's calls by name need an object or session the server opened.
- The records a save changed reach the client before the answer. Checked in the game (first phase).
- A list's changes are never regrouped in a merge: their sequence matters to the result.

## For D (the editor)
- Edit a `Draft`; send with `RecordRequests.send(Edit, Consumer<EditResult>)` from the client thread. It answers on that thread.
- `FAILED` can mean the save happened (no answer in time): the client's records say.
- Nothing tells a client beforehand whether it may edit.

## Left open
- A newly named embed or link of the wrong kind is accepted. No limit on the number or size of records.
- A refusal with CustomNPC+ and no permission can't be tried by the fixtures.

## Our own handling that CrystalGraphics or CrystalGUI could own
All uncommitted, in the worktree above. Check these before building more.

| Ours | What it does | Could be theirs |
| --- | --- | --- |
| `core/edit/Draft` | A record with what editing began on; follows others' saves, keeps or takes a conflicting value | `application.state.Draft`, if it merged against its base |
| `core/edit/RecordMerge`, `RecordTrees` | Three-way merge per value, list entry, embedded record and parent, with conflict paths; tree comparison | A merge of codec trees beside `CgCodec` |
| `core/edit/EditMessages` | Encodes `Edit` and `EditResult` to bytes, carried with `CgCodecs.BYTES` | `CgCodec`s for the two; skipped so `core` needs no Crystal |
| `core/edit/EditResult`, `RecordRequests.failed` | Refusals, conflicts and failures as one answer | A typed refusal on `CgRequest`, which carries a text |
| `core/edit/RequestLimit` | How often a player may ask | A rate on `CgRequest`, as commands have |
| `RecordRequests.run` | The size limit, and catching what the handler throws | Options of `CgRequest` |
| `RecordRequests.Carrier`, `CrystalRequests` | The seam `DECISIONS.md` asks of packet code | Stays ours |
| `Hooks.MAY_REQUEST`, `MAY_EDIT`, `Operators` | Who may edit | `CgPermission`, if another mod's permissions could answer it (none can on 1.7.10) |
| `gradle.crystal.gradle` | Names the `-java8` jars for `standaloneTest` | Libraries that resolve to Java 8 classes for a Java 8 consumer |

Saving what others changed also needs the records on the client: that is our `RecordSync` (not new here), not a networked object.
