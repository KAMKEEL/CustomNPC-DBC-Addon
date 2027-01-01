# PLAN-6-C: conversion (milestones 7, 8, 9)

Branch `p6/conversion`, off `phase-6`, checked out in the worktree `p6-conversion-3eec4f`. How it works is in `migration/AGENT.md` (`src/core/java/kamkeel/npcdbc/migration`).

## Decided
- Form timers and heat (MAIN, 2026-12-31): the conversion writes no old player file, so they wait in each profile slot's player data (`carriedTimer`, `carriedHeat`) until the slot is played with records live; `form/CarriedState` then moves them into the player's tags, where a tag that holds something wins.
- 1.2.1's current aura is the `aura` selection. Its selected aura is kept in `own.selectedAura`, which nothing reads.
- A selected custom form wins over a selected DBC form, which then goes to `own.selectedDbcForm`: with a custom form selected, DBC's own ascend is off.
- A selected outline is also owned, as 2.0 expects and 1.2.1 had no unlocking.
- Which player file is read follows CustomNPC+'s `DatFormat`; `Conversion.run` takes it as a parameter.
- What has no old number gets an ID derived from its file, so a later run knows it again, also if deleted.

## For the rollout
- Nothing calls `Conversion.run`. The place is marked in `WorldStorage.start`, before `numbers.assign`; records and deletions must be loaded.
- The report is only returned. Saving or showing it is still to decide.
- A player file that exists is never converted over, so a player who played 2.0 before the conversion keeps 2.0's data.

## Not kept, each reported
- `requiredForm` of race 12: 1.2.1 never compared it.
- Skill costs above level 10.
- Kept in the file but limited when read: overlay alpha above 1.

## Not converted, because 2.0 still reads it from the old files
Bonuses, flight settings, DBC's own values.

## Gaps
- No 1.2.1 world has an overlay script, and 1.2.1 has no way to create one short of code, so no world was added. A hand-built case in `ReadingTest` covers the format.
- `core/legacy` and `storage`: the conversion added `FilePlayerStore.saved`.

## Traps
- After a partial recompile `build` can fail with "The mixin processor wrote no refmap"; `./gradlew compileDbcJava --rerun` fixes it.

## State
Milestones 7, 8 and 9 are done: `17cb2d9c`, `8274b78d` and `ebffa7ea` on `p6/conversion`, reviewed, not pushed or merged.

- On `ebffa7ea`: `test` and `build` pass, `suite.sh` passes (211 unit tests, the 1.2.1 worlds, screens, dedicated server and join, 0 errors), `formplay:s_combat` passes with and without CustomNPC+.
- Only unit tests move carried timers and heat into a player; no game run plays a converted world. Milestone 10 should convert one and play a timed form.
- In a new test checkout, start no game run while the preparation build is still going; the first single-player run then sat at the menu, as A saw.

## A converted world in the game (milestone 10, first half)
`fa7c5c1c` on `p6/conversion`, reviewed, not pushed or merged. Fixtures modes `convert`, `convertplay`, `convertold` (`src/fixtures/AGENT.md`).

- All three end with 0 errors. The data matches what 1.2.1's classes read from the old files, both profile slots, server and client.
- The timed form keeps its time and heat and both run as under the old system; attributes, might and kaioken drain are equal. "Old" is this branch's old system, not a 1.2.1 jar.
- **Differs:** a record form draws its own colours, not the player's (the 5F3 gap). In the base world the old form looks nearly black, the converted one blue. The colours convert correctly.
- Screenshots (`run/screenshots/convertold_*`, `convertplay_*`) only cover `fx_full`: the other fixture forms look like base.

### Playing it by hand
The world is in the checkout `npcdbc-p6c`, `run/saves/converted_1_2_1`, converted and not played further than the first steps. Its `run/config/CustomNpcPlus/dbc/general.cfg` has `Content System` at `new`; set it back to `auto` before running other game tests there. In that checkout, in PowerShell:

```powershell
$env:JAVA_HOME = "C:/Program Files/Java/jdk-25.0.4"
.\gradlew.bat runClient -PdevelopmentEnvironmentUserName=FixturePlayer
```

The player name matters: the converted data belongs to it. The world list shows it as `s_convert`, folder `converted_1_2_1`.

What to try:
- `/npcdbcform list`, then `/npcdbcform select fx_full` and hold DBC's ascend key; `/npcdbcform revert` or the descend key leaves it.
- The player starts in `fx_default`. `fx_full` has a timer of 380 ticks, and 600 carried over that only count if the player was in it.
- `/kamkeel profile change 1` and back: each slot has its own forms, colours and mastery.
- That checkout predates `f5c6840d`, so the colours difference above still shows there. There is no form wheel for record forms.

## Players' own form colours (milestone 11)
`f5c6840d` on `p6/conversion`, reviewed, not pushed or merged. It closes the colours difference above.

- One rule for old and record forms: `FormAppearance.customized`, only customizable forms, each part the player set.
- `canBeCustomized` did not move: only `GuiFormCustomizer` calls it. 1.2.1 draws every stored part whatever the race, and so do records. Whatever lets players choose record colours later needs that rule.
- Others are told the colours of the form a player is in, with the selections.
- Checked: `test`, `build`, `suite.sh` (214 unit tests, 0 errors); the player's own colour in `formplay:s_combat` with and without CustomNPC+; `looks:s_combat` figures unchanged; `convertold` and `convertplay` screenshots match in colour.
- **Not checked in the game:** how another player sees them. No mode has two clients; `PlayerSharingTest` covers what they are sent.
- One `convertplay` run, after `looks` in the same call, ended with the mastery of forms 1 and 4 at 16.27 instead of 10.54 and 13.5; the rerun matched. Cause not found.

## Record forms resize the hitbox (milestone 12)
`d8afd43a` on `p6/hitbox` (off `26a222b0`), reviewed, not pushed or merged. Both systems now size through `MixinFormSize` in `dbc` and `Hooks.FORM_SIZING`; no packet or permission change.

- For `fx_full` converted and old: 0.84 x 1.69 on server and client, and the screenshots match.
- Two changes besides the gap: record forms get the old 1.35 cap on screens (DBC's own sizes keep none without CustomNPC+), and on the server the Oozaru condition asks the form in effect, not the base form under fusion (`DBCData.getForm`).
- Checked: `test`, `build`, `suite.sh` (215 unit tests, 0 errors); `formplay:s_combat` with and without CustomNPC+ (own size, multiplied, revert, Nether and back, death); `convertplay` also after profile changes; joining into a form covers a relog; `looks` `large` draws as before.
- **Not checked in the game:** Oozaru states, and another player's client.
- The dedicated fixtures server loads the step classes: a client class in one of them crashes it (`suite.sh` caught it).
- `convertplay` after `looks` in one `run.sh` call failed the mastery of forms 1 and 4; explained below.

## The two high mastery values (16.27)
A test artefact, fixed on `p6/mastery` (off `f2a1a42d`), reviewed, not pushed or merged. Conversion and storage are sound.

- DBC's `JRMCoreComTickH` has a `private static int tick` that survives world changes and times the passive mastery gain. After `looks` it fell 8 ticks after joining: `fx_full` 13.5 + 2.77, and the link raised `fx_default` from 10.54. 1.2.1 links the same way on that gain.
- `ConvertSteps.prepare` now resets it. That only buys DBC's 100-tick window: a later comparison could still meet a gain.
- The difference on login noted here at first was wrong in part; see milestone 13.

## Mastery links on load (milestone 13)
`c6bdc480` on `p6/linklogin` (rebased onto `48b2c54b`), reviewed, not pushed or merged. Server side only.

- **What 1.2.1 did:** `handleLinkedFormMastery` runs inside `PlayerDBCInfo.updateClient`, for the form the player is in and no other. Login itself calls none: it came with the next 20-tick sync of a timed form, or the next gain. A profile load calls it at once (`DBCProfileData.save`). A player in no form got nothing until entering one.
- So `PlayerForms.linkLoadedMastery` links the active form at login (`DBCServerEvents`) and in `PlayerProfiles.activate`, and saves at once so the client is told. Nothing happens in no form.
- Checked: `test`, `build`, `suite.sh` (215 unit tests, 0 errors); `convertplay` (at join `fx_default` reads 13.5, without the fix 10.54; after a profile change the levels are equal, without that part 1.0 and 18.97); `convertold` shows 13.5 and 13.5; `formplay:s_combat` with and without CustomNPC+ (before the rebase).

## The owner's own world (milestone 14)
Converted on copies at `4c9860d3`. **No difference from 1.2.1 found that needs a fix; no code changed.** The world, its names and its player data are not in the repository; the checks were temporary code, not committed.

**What converted:** 6 forms, 5 auras, 3 outlines, 1 overlay, 1 player, 1 profile slot. Nothing skipped, repaired or unresolved, and no field reported unread.

**Checked**
- Every definition: converting the old files as they are, and as 1.2.1's own classes write them after loading, gives 15 identical records. This shows the raw reading matches 1.2.1's; what the converter does with a value is covered by its tests and the play below.
- The player, against what 1.2.1's classes read: owned forms, mastery, active and selected form, wheel, aura, outline, heat, the client's copy.
- Five forms played old against converted: attributes, size, aura, outline, hair and tail colours, overlay; screenshots looked at. Attributes differ by at most 1 in some readings, both ways, most likely passive mastery gained at different ticks (not logged).
- A second conversion, after the game had loaded and rewritten the old files: 15 records and 1 player "already converted", no file in `npcdbc/` differs.
- For the play checks the player got a DBC character, the fifth form and uneven mastery, the same for both systems (their own has no power type yet).

**What is different or not carried over**
- One form file claimed another's number (a leftover copy). The conversion keeps it as a form of its own without a number and says so; on load it gets the next free one, here the same number 1.2.1 gives it. Its key ends in `_3`; its name is unchanged.
- The world's NPCs wear these forms by old number. NPC data is not converted (planned with NPCs); they still look as before because the old system is still loaded.
- CustomNPC+'s own data (magic, dialogs, recipes) is not ours to convert and was left alone. Scripts are empty.

**Not checked:** transforming with DBC's keys or the wheel, another player's view, NPCs without the old system.

### Opening the converted copy
In the checkout `npcdbc-p6c2` (now on `p6/guidraw`), world folder `run/saves/owner_converted`, converted and never opened. Its `run/config/CustomNpcPlus/dbc/general.cfg` is at `auto` again; set `Content System` to `new` to play it with records, and back before game tests. The player files were renamed to the development client's player, so keep the name below. In PowerShell:
```powershell
cd C:\Users\somehussar\Desktop\Java\Minecraft\npcdbc-p6c2
```
```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-25.0.4"
```
```powershell
.\gradlew.bat runClient -PdevelopmentEnvironmentUserName=FixturePlayer
```

## Three bugs the owner hit in the editor trial (world `s_base`, old system live)
None comes from phase 6. Fixed on `p6/guidraw` off `4c9860d3`: `29bf9cb4` (hair code), `20f75c33` (test character). REVIEW approved.

1. **GL stack overflow looking at `fx_full` in the old editor.** `fx_full`'s hair code is the fixtures' filler text. `DBCHair.dnsHair2` read past its end, and CustomNPC+'s `RenderNPCInterface` catches and drops what drawing throws, so 4 matrices and 1 attribute set stayed pushed each frame. 1.2.1 has the same `dnsHair2`: any cut-off hair code does this. Same numbers on phase-5 without the fix. Auras and outlines are clean on their own.
2. **Player not drawn in a form's editor.** The same throw: drawing stops after the head, as the editor preview shows. The colour customiser and our stat sheet drew fine in my run, also after the leak; whether the leak alone breaks them on the owner's screen is not shown.
3. **No descending, racial skill ERROR.** The fixtures characters had `jrmcSSltX` = `SS5`. DBC knows only `TR<level>`: its screen shows "error" for anything else, and holding descend left the state unchanged with `SS5` and dropped it to base with `TR5`, on phase-5 and on phase-6; with the fix also with records live. The committed 1.2.1 base world still has `SS5`. `editor:s_base` in the trial writes the fixtures character over the player, so it needs this commit.

New fixtures modes: `guis`, `descend`. Passed: test, build, `suite.sh`, `combat.sh`, `formplay:s_combat`.

**Traps for game checks:** DBC reads its keys only in game with focus, and may open a screen of its own; and in a custom form the descend key leaves that first. Each made a descend check give a wrong answer here.
