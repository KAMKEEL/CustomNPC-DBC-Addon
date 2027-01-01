---
id: PLAN-5
title: Prefab model: records that inherit
status: started
owner: somehussar
agent: unrecorded
created: 2026-12-29
started: 2026-12-29
finished:
superseded-by:
parent:
depends-on: []
touches: [core, storage, dbc]
---
# PLAN-5: Prefab model: records that inherit

The plan of phases 4 and 5 as it stood before the library. Current state: the index of the library. **How it ran is history:** claiming on `phase-5`, 2 agents per step and the owner's review after 5F no longer apply, also where the notes of 5F say so. See the library's `README.md` and `AGENT.md`; the owner reviews after phase 6.

## Milestones
1. ✅ 5.0 to 5E built and reviewed by the owner
2. ✅ 5F1 to 5F4 built and merged
3. ⬜ The owner's code review of 5F, now after phase 6

## Where the rewrite stands
NPCDBC 2.0 rewrites the addon on Minecraft 1.7.10, with full migration of 1.2.1 data.

| Phase | What | State |
| --- | --- | --- |
| 1 to 3 | Build update, 1.2.1 test worlds, Crystal trial, record keys | Done, on `rewrite/2.0` |
| 4 | Modules `api <- core <- dbc <- main`, start without CustomNPC+ | Done on `rewrite/2.0`, touchups merged and reviewed |
| 5 | Prefab model: records that inherit | 5A to 5E reviewed; 5F1 to 5F4 merged |
| 6 | Migration of 1.2.1 data | Later, see `docs/data-model.md` |
| 7 to 9 | Races, in-game editors, CustomNPC+/Scribe integration | Later. Races can wait (owner, 2027-01-01): in no public release, a feature for some day, so nothing waits for them |
| Finishing | [GUIs](#the-gui-finishing-phase): every screen of ours redone in CrystalGUI | Later on |
| Sweep | Port existing code to modern Java ([T7](../../plans/PLAN-T7-modern-java/plan.md#the-sweep-a-new-phase)) | `core` after T7; `main` after phase 9 |

## Read
- `AGENT.md`: modules, rules, build.
- `DECISIONS.md`: what the owner decided. Don't reopen these.
- `docs/record-rules.md`: the rules of the prefab model.
- [`open-checks.md`](../../open-checks.md): what merged work has not been tried.
- `docs/plan/crystal-assets.md`: what Crystal offers for it.
- `tools/testing/README.md`: testing in the real game.

## Items
Take one item: check out `phase-5`, set the item's status to "In progress" with your name, and push that one commit to `phase-5` before any other work, so nobody else takes it. If the push is refused, pull and look again. Keep the item's file up to date. An item can start when the items it depends on are merged.

| Item | What | Depends on |
| --- | --- | --- |
| [T1](../../plans/PLAN-T1-start-up/plan.md) | Black screen, Java 8 and 17 | nothing, do first |
| [T2](../../plans/PLAN-T2-team-setup/plan.md) | Handoffs, test scripts, IDE, CI, tester jars | nothing |
| [T3](../../plans/PLAN-T3-refuse-servers/plan.md) | Refuse DBC servers without our mod | nothing |
| [T4](../../plans/PLAN-T4-skills/plan.md) | Skill TP cost, learning twice | nothing |
| [T5](../../plans/PLAN-T5-permissions/plan.md) | Permission stub, outline permission | nothing |
| [T6](../../plans/PLAN-T6-close-phase-4/plan.md) | Delete the old jar, merge phase 4 | T1 to T5 |
| [5.0](../../plans/PLAN-5.0-foundations/plan.md) | Crystal trial, packet interface, contracts | T6 and the owner's review |
| [5A](../../plans/PLAN-5A-resolver/plan.md) | Inheritance | 5.0 |
| [5B](../../plans/PLAN-5B-storage/plan.md) | Record and player files | 5.0 |
| [5C](../../plans/PLAN-5C-sync/plan.md) | Sending records to clients | 5.0 |
| [5D](../../plans/PLAN-5D-skills/plan.md) | Custom skills as records | 5.0 |
| [T7](../../plans/PLAN-T7-modern-java/plan.md) | Write modern Java, ship Java 8 | 5.0; wanted before 5E1 |
| [5E0](../../plans/PLAN-5E0-player-sync/plan.md) | Sending player data to clients | 5A to 5D |
| [5E1](../../plans/PLAN-5E1-outlines/plan.md) | Outlines | 5A, 5B, 5C, 5E0 |
| [5E2](../../plans/PLAN-5E2-auras/plan.md) | Auras | 5E1 |
| [5E3](../../plans/PLAN-5E3-overlays/plan.md) | Overlays | 5E1 |
| [5F1](../../plans/PLAN-5F1-form-rules/plan.md) | Form rules and maths | 5E2, 5E3 |
| [5F2a](../../plans/PLAN-5F2a-form-server/plan.md) | Transforming on the server | 5F1 |
| [5F2b](../../plans/PLAN-5F2b-form-keys/plan.md) | Transforming by keys | 5F2a |
| [5F3](../../plans/PLAN-5F3-form-look/plan.md) | How forms look and sound | 5F1 |
| [5F4](../../plans/PLAN-5F4-form-effects/plan.md) | The rest of what forms do: dodge, negation, speed, power points and more | 5F2a |

The owner reviews after T6, after 5.0, after 5A to 5D, after 5E and after 5F. Don't start past a review without their go.

## Branches and review
- The touchups were made on `phase-4` and merged into `rewrite/2.0`. Later fixes to them go on `rewrite/2.0`.
- Phase 5 has the branch `phase-5`, off `rewrite/2.0`. Each item works on `p5/<item>` and merges into `phase-5`.
- Nothing is committed without review by a second agent or person. No attribution lines.
- At most 2 agents work on a step (one builds, one reviews), unless the owner allows more.
- Some security findings are deliberately not in this public repository. Ask the owner before working on permissions, or on packets a client sends.

## 5A to 5D side by side
They need only the 5.0 contracts (`core/AGENT.md`), not each other.
- 5B starts `core/Content`. Until it is merged, 5C and 5D have no live store in the game: build against the in-memory versions and say in the item what is left to check in the game.
- Files several items touch: `CustomNpcPlusDBC`, `hook/Hooks`, `DECISIONS.md` and this page. Keep those changes small.
- Packet IDs are enum ordinals: add at the end, and after merging check that yours still follow everyone else's.
- Before merging into `phase-5`, merge `phase-5` into your branch and run the build again.

## Later, in no item yet
- **No phase reconnects the legacy script methods to records.** `docs/data-model.md` says old number arguments resolve through the ID table; neither migration (6) nor scripting (9) has that as an item yet. The numbers follow `docs/record-rules.md`.
- **Rendering still has to move to CrystalGraphics.** 5E1 changes the data model and moves the existing drawing code as it is. At the least, our frame buffers need depth and stencil as a **texture**, not a renderbuffer (today: `client/shader/FrameBuffer.java` and `PostProcessing.java` in `dbc`).
- **Possible bug: a form's destroyer ki damage setting does nothing to the ki attacks a player fires with DBC's keys.** 1.2.1 multiplies those by the mastery multiplier alone (`destroyerKiDamage` mastery scaling, 1.0 without mastery), while ki attacks fired by script, for NPCs and players, use the setting itself (default 0.8). Record forms do what old forms do with the keys (`PlayerForms.destroyer`).
- **Phase 6 has to decide about old forms' `formMagicData`** (damage and split per magic). 1.2.1 only loads and saves it, and records don't carry it.
- **Mastery links may need a rework:** "one way / two way" (the owner's words, to remember). For now the aim is parity with 1.2.1, see [5F4](../../plans/PLAN-5F4-form-effects/plan.md#result).

## The GUI finishing phase
The screens are below what we want until each is finished or reworked in CrystalGUI. That is one phase near the end, not work for the items before it: until then a new screen only has to work.
- Covers the screens of `client/gui/` in `main` and `dbc`, the wheels and the in-game editors included. The CrystalGUI pattern and its traps: `src/fixtures/java/kamkeel/npcdbc/fixtures/crystal/AGENT.md`.
- **Form Wheel:** 5F2b gave record forms a small one that shows names (`client/gui/hud/RecordFormWheel` in `dbc`). The old wheel (`client/gui/hud/formWheel/` in `main`) is kept for old forms and as reference: icons, looks, DBC forms in the wheel, scrolling through a form's line.

## What phase 5 ends with
- Forms, auras, outlines, overlays and custom skills exist as record files that can inherit from each other.
- A server without CustomNPC+ loads them, sends them to clients, and players use them through commands.
- The old system keeps running beside it with CustomNPC+, unchanged. A server setting picks which is live: old by default with CustomNPC+, new without it.
- Not included: moving old data (6), races (7), editors (8), scripting and NPC features (9). Until editors exist, records are made by editing files.
