# PLAN-11 handover: getting back to work

Written 2027-01-02 by the session that wrote the request list, from the repository, the worktrees and the transcripts of PLAN-8-MAIN, B, C, REVIEW and A. Nothing was built or run for it. "Their report" marks what only a session said.

## First tasks, in order
1. Read `AGENT.md` on **`phase-8`**. All the work is there and PLAN-11 starts there. (`AGENT.md` on `phase-5` still says to check out `phase-5`; that is out of date.) The editor, its pins and every cited line are on `phase-8`, checkout `C:\Users\somehussar\Desktop\Java\Minecraft\npcdbc-p8`. Then read this plan, `../../PLAN-8-editors/plan.md` and its `agents/`, and `DECISIONS.md`. Read the private folder (`plan.md`, "The request list"), **its security file first**.
2. Ask the owner: has the CrystalGraphics developer replied, and with what; and may PLAN-8 resume.
3. Check that B's and C's work still exists (below). Do not archive their sessions or remove their worktrees before it is committed.
4. With a yes to resume: finish B, then C (below). This does not wait for the developer.
5. With their changes delivered: PLAN-11 letter A.

Check deliveries in the newer library commits (a separate clone outside the repository), never in the main checkout's `reference/`, which holds old pins. On 2027-01-02 `git ls-remote` showed CrystalGUI `worktree-rhi` at `d1d7e09b2` and CrystalGraphics `rhi` at `5c3c538c1`, both newer than the commits the list was checked against. Nobody has matched them to the requests in detail.

## Where our work stands
### PLAN-10 (remove the old form system)
Design and order approved (milestone 1). Milestones 2-9 not started and none designed. Step 2 is PLAN-8.

### PLAN-8 (in-game editors), paused by the owner
| Milestone | State |
| --- | --- |
| 1 design, 2 trial | done. Trial by A, in `src/fixtures`, part of `phase-8` (`c9fabda8`, pushed). The owner plays it in `..\npcdbc-p8-trial` (branch `p8/trial`, `6f272a9b`): never touch its worlds or stop their game. The owner had not tried round five or later changes when A wrote its notes (their report) |
| 3 what an editor needs from records (B) | written, **not committed** |
| 4 edit requests and permission (C) | written, **not committed** |
| 5 the editor, 6 forms (D, branch `p8/editor`) | not started; was to start after B and C are merged |
| 7 auras and outlines, 8 overlays and skills (E, `p8/kinds`) | not started; after D |
| 9 two players | not started |

Where `PLAN-8-editors/agents/` differs from this page, this page is newer. In `B.md`, "REVIEW has not answered" is replaced by the verdict added below it. The patch folders `B.md` and `C.md` name are side-session folders that may be gone: use the backup below.

### B: `p8/fields`
- **Pushed** to `origin/p8/fields` as one unfinished commit (2027-01-02): on another computer check that branch out instead of restoring the backup. C is **not** pushed and travels with the private folder (set it up by its `SETUP-C.md`).
- Worktree `C:\Users\somehussar\Desktop\Java\Minecraft\CustomNPC-DBC-Addon\.claude\worktrees\p8-fields-009cb7`, base `6f272a9b`. 13 changed files and 11 new ones under `core` and its tests.
- Three commits planned: reset/edit/remove/reorder of a record's own changes; race list and race looks; field descriptions and `RecordCheck`.
- `./gradlew build` passed with all three together (their report). Commits 1 and 2 were **never built alone**. Nothing tried in the game.
- REVIEW's verdict arrived during the pause and **nothing of it is fixed** (details in `PLAN-8-editors/agents/B.md`, whose addition is itself uncommitted in the plans checkout): before commit 1, `Fields.Builder.collapse` loses a removal when the same ID is re-added; before commit 2, the tail checks in `dbc` (`FormUpkeepHandler`, `PlayerForms`) ignore a race's look; two minor ones.
- B.md also mentions that about 1% of merges without a conflict in C's `RecordMerge` end with "no longer has the entry X to place Y behind" (only the placement differs). **Whether C's later change fixed it is unverified.**
- Then: send C the `RecordCheck` commit.

### C: `p8/requests`
- Worktree `...\.claude\worktrees\p8-requests-65c194`, base `6f272a9b`. New files are only marked intent-to-add. Files: `agents/C.md`; also `AGENT.md`, `DECISIONS.md`, `gradle.crystal.gradle`, `CustomNpcPlusDBC.java`.
- REVIEW passes the three commits once its one fix (a quadratic merge) is in and the game tests pass (their report).
- The build passed **before** that fix. The fix (with the saver's order and new tests) was **never compiled, tested or reviewed**.
- `twoplayers.sh`: the first server phase passed with 0 errors, the restart phase was stopped partway. `servertest.sh`: not run. `RecordCheck` not connected. Delete `run/server/ops.json` if a stopped run left it.
- Order: build, REVIEW, `twoplayers.sh`, `servertest.sh`, connect `RecordCheck`, commit in three (core/edit; requests, permissions, gradle, guides, decisions; the two-player scene).
- An open question about this work is in the private folder: **read it before committing C**.

### Applying them onto `phase-8` (tried on a scratch index, 2027-01-02)
C's changes apply to `c9fabda8`; B's apply to it. Both together conflict in one file, `src/core/java/kamkeel/npcdbc/core/AGENT.md`.

### Backup
The uncommitted work lives only in those two worktrees, which the app can remove. A copy is in `npcdbc-private\backup-plan8\`: for each, `*-tracked.patch` (all changes against `*-base.txt`), and for B `B-fields-untracked.tgz`; also the per-commit diffs B and C handed to REVIEW (C's are from before the last fix). It is a snapshot of 2027-01-02: prefer the worktree while it exists.

### Other checkouts with uncommitted changes
`..\npcdbc-p6a` (`p6/definitions-test`) and `..\npcdbc-test` (detached at `7f05c8c4`) show modified and untracked files. Checked 2027-01-02: the content of every file `git status` lists is identical to a version committed in `phase-8`'s history, so nothing was backed up. Ignored files were not looked at.

## What the CrystalGraphics changes would replace
Judgement of this session, **not decided by the owner**.

| Work | If they deliver | So |
| --- | --- | --- |
| B: field descriptions, `RecordCheck`, race lists and looks | their types and inspector may replace the descriptions later (items 56, 80) | **finish**: the editor needs them now, and the contents stay ours |
| B: list edits in `Fields.Builder` | replaced only if records move to their assets (D), a large later step | **finish** |
| C: `RecordMerge`, `Draft` | replaced by items 41-43 | **finish and commit what is written** (little is left); build no new merge features |
| C: permissions, request checks | stay ours | finish |
| C: `CrystalRequests` | follows their API in A | finish; expect a port |
| D, E: the editor screen | built on their UI API, which changes with the pins | **best started after A**, or it is ported twice. Ask the owner if they cannot wait |
| Polishing the trial's workarounds (B letter's items) | replaced | **don't** |
| Changing our own packets, saving, resolver or drawing | letters D, E, F | **don't extend** what is about to be replaced |

## Decided, and still open
Decided by the owner: everything under the "Owner" headings of `PLAN-8-editors/plan.md` (full screen, Ore theme, drafts and saving with several people, deleting, permissions `customnpcs.global.dbc.overlay` and `.skill`, race looks and races multiselect, creating records); Crystal's networking may be used for the editor; the request list covers moving all networking and screens to theirs, not only the editor ("Also include everything we need for moving to CGUI networking entirely, guis and other stuff"); rather no CrystalGUI patch; merging and pushing code needs a yes each time; `docs/plan/crystal-assets.md` stays uncommitted; agents never change CrystalGUI/CG code and read its guides first; contents of records stay ours and we move to their inheritance once it does all we need; their developer may rewrite our code on a branch.

Open: tags (on hold by the owner); race looks and "Any race" are marked "Proposed" in parts of PLAN-8's plan; drawing race looks in game has no work item; the question in the private folder; recording the upgrade in `DECISIONS.md` ("Not yet"); the list under "Open for the owner" in `plan.md`.

## Elsewhere, unrelated to CrystalGraphics
`INDEX.md` also shows PLAN-5, T1, T2 and T7 as started, and `open-checks.md` lists merged work nobody has tried (including the owner's code review of 5F after phase 6). `main` has no agent files, so a clone must check out a phase branch. The pinned CrystalGUI `3ee6c33aa` is on no branch.

`docs/plan/crystal-assets.md` (on `phase-5`, with uncommitted additions in the main checkout `CustomNPC-DBC-Addon`) is the earlier study of their asset system against our records: letter D starts from it.
