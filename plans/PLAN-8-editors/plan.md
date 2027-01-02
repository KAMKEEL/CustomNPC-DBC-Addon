---
id: PLAN-8
title: In-game editors for records
status: started
owner: somehussar
agent: PLAN-8-MAIN
created: 2027-01-01
started: 2027-01-01
finished:
superseded-by:
parent:
depends-on: [PLAN-6]
touches: [core, dbc, main]
---
# PLAN-8: In-game editors for records

One in-game editor that makes and edits forms, auras, outlines, overlays and custom skills as records, so nobody edits files by hand. Step 2 of PLAN-10. The owner said to build the trial on 2027-01-01, and on 2027-01-02 to build the editor itself ("trial feels mostly complete").

## Milestones
1. ✅ Design approved by the owner, as it stands: "build it" for the trial
2. ✅ Trial in the game: Ore theme, split panels, drag and drop, a 3D player preview showing an unsaved form. Go or rethink
3. ⬜ What an editor needs from records: a description of each field (type, limits, default, label), reset to inherited, list changes, limits checked on the server
4. ⬜ Edit requests and their permission check
5. ⬜ The editor itself: content library, inspector, preview, save
6. ⬜ Forms
7. ⬜ Auras and outlines
8. ⬜ Overlays and custom skills
9. ⬜ Tried in the game, with two players

## Decided by the owner, 2027-01-01
- All five kinds, forms first.
- Edits are a draft with a preview; Save applies them to everyone, Cancel drops them.
- A new design, somewhat like Crystal's editor (the owner wrote `CgEditor`) but made for DBC content only: a library of what was made, a tab per kind, things can be dragged. "Unity editor style".
- OreUI theme or close to it, to keep the Minecraft look.
- Editing may use new requests from the client. Who may edit: CustomNPC+'s permission when installed, server operators without it.
- The layout is liked so far (2027-01-01). Expect many rounds of touching up: that is how it gets polished.

## Design (proposed)
```
+------------------+---------------------------+---------------------+
| Library          | Preview                   | Inspector           |
| [Forms][Auras]   |                           | name, parent        |
| [Outlines]...    |   3D player, drag to      | [Looks][Stats]...   |
| search, new,     |   turn, scroll to zoom    | value    (reset)    |
| copy, delete     |   play transform          | aura: [drop here]   |
| tree by parent   |                           |        Save  Cancel |
+------------------+---------------------------+---------------------+
```
- **A full screen,** like other Minecraft screens, never a window on Crystal's desktop (owner, 2027-01-01). Built from Crystal's widgets, not Crystal's workbench, which is built around files. Panels can be resized.
- **Theme:** `crystalgui:ore`, which Crystal already ships (a port of LDLib2's Ore theme, with the Minecraft font).
- **Library:** one tab per kind, a tree by parent with search. Open records get tabs above the preview, each with its own draft.
- **Dragging:** a record from the library onto a slot (aura, outline, overlay, next or previous form, fusion and the like); onto another record to change its parent, after a warning that the look changes; entries within lists to reorder.
- **Inheritance:** inherited values are greyed and name their parent; changed ones are marked and have reset.
- **Save:** see the saving rules below.
- **Delete:** shows children and users first, and asks what happens to the children.
- **Requests** may use Crystal's networking if it helps (see below), else our own packets. The server checks the permission and the limits on every request.
- **Open:** a command, and a button where the old editors are when CustomNPC+ is installed.

## Owner's verdict on the trial, 2027-01-01
A good starting point; the layout is fairly okay. To change:
- The preview follows the kind being worked on. A form shows the character in the full form, with a toggle for its aura. An aura shows by itself, with a toggle for the character. Outlines and so on likewise show what they are.
- Categories use the old editors' names (for forms: General, Display, Mastery, Stackable, Advanced, Attributes), not the trial's made-up ones.
- Stats are split into subcategories, such as a tree that unfolds inside the tab, or something like it.

## Owner's feedback on round two, 2027-01-01
1. Clicking away closes the colour picker, above all when another one is clicked.
2. Dropdown lists are far too small.
3. The menu name must never be left empty.
4. The preview can switch race and the character's "default" values.
5. A switch between the aura renderers, revamp and DBC.
6. Outlines in the preview lack their bloom.

## Owner's feedback on round three, 2027-01-01
1. Costs have a value of their own for each level, not one number. Crystal has an array or matrix field.
2. The aura under the DBC renderer doesn't animate; the old editor's preview did.
3. Slider knobs about half their size.
4. Design work on these screens uses Crystal's `cgui-design` skill (`.claude/skills/cgui-design` in the owner's CrystalGUI checkout).

## Owner's feedback on round five, 2027-01-02
1. Edited records also get a small yellow notch on their left.
2. Changing the menu name updates the tree at once.
3. The search bar's hint text is a lighter gray.
4. Right-click creates and deletes records.
5. Tags need a place to be added.
6. Setting the preview to your own race still shows the default colours, not your player's.
7. The preview's colours can be cleared.
8. The inspector's text is cramped: bigger gaps between rows, or more room for labels.
9. Tags take one line unless being edited, with a drop-down for editing them.

## Race-specific display (asked by the owner 2027-01-02)
One form used by several races needs its own look per race. It lives inside the form and is no content kind of its own. A race's look is a child of the general display (agreed 2027-01-02; an earlier "replace completely" choice was dropped). Custom races are planned, so it must stay modular.

Proposed, not yet agreed:
- The form holds a list of race overrides, each naming its races (such as `dbc:saiyan`), never DBC's number or six fixed slots.
- Agreed: the entry holds only what differs, laid over the general display. A value is taken from general, set by the race, or removed by the race, so that race keeps its normal look there (no skin tint for Saiyans, say).
- A child form first inherits from its parent as usual, then the race's entry is laid on the general display. So a parent's race hair still wins over a child's change to the general hair.
- Agreed (owner, 2027-01-02): a form's races are picked from a multiselect list, not one race, both Saiyan races or any. 1.2.1's values convert without loss. Proposed with it: a separate "Any race" that also covers races added later, so an empty list means no race.
- Record part: session B (milestone 3). Editor part: a race choice in the Display tab that the preview follows, session D. Drawing it in game needs a work item too.

In the editor (owner, 2027-01-02): no "Look of ..." switch. The Display tab shows the general look, with a "Race overrides" section of collapsible blocks at its bottom. Agreed: each block picks its races from a multiselect, so races share a look by being in one block; a race is in at most one.

## Tags (open, on hold: the owner wants to wait, 2027-01-02)
Records keep 1.2.1's CustomNPC+ tag UUIDs (`Filing`), whose names only CustomNPC+ knows. To add tags without it, the editor needs names. Proposed: 2.0's own text tags, with the old ones converted by name.

## Owner's feedback on round six, 2027-01-02
1. Number boxes beside sliders are too short for their values, and the sliders longer than needed.
2. Fur is one dropdown: None, GT, Daima, Saviour From Heaven. The old editor's "Legend" is a wrong name for the last. Records keep `hasBodyFur` and `furType`.
3. Shift-click on a delete option deletes without asking.
4. In a narrow inspector a slider is only its knob. It is hidden there and the number box stays; dragging the row's label changes the value. Keyed to the inspector's width, not the window's.
5. The screen is unusable in Minecraft's default window. A window that is too small gets a smaller UI scale, as Minecraft does. This replaces round four's "no scaling" in that one respect: the scale follows the window's size, still not Minecraft's GUI Scale setting, and is never above 1.

## Crash on closing (owner, 2027-01-02)
Closing the editor crashed the game: Crystal removes a disposed screen's elements on the client thread, and the focused element's blur reaches a signal that belongs to the app's sequence. Sent to A to reproduce and fix; whether the fault is ours or Crystal's is not yet settled.

The owner also saw random lag in that run. The log shows the server falling about 3 s behind eight times in two minutes; the cause is not known. A measures it after the crash.

Checked in the code, 2027-01-02. CrystalGUI's newest work is on `worktree-rhi` (`2f8aca0f9`), not `master`.
- The crash is fixed there by `3cdea2136`, made just after our pin. The owner would rather not patch CrystalGUI for now (2027-01-02): both faults are to be avoided in our editor, and the patch is kept only if they later want it.
- The leak is not: `StyleEngine.containers` keeps an element a container query asked about if it is removed before being laid out. The editor works around it; a Crystal fix only if the owner asks.

## Keeping what is built (owner, 2027-01-02)
- The inspector keeps its rows and gives them the next record's values, and attaches a tab when it is first shown, as Crystal's inspector does.
- Closing the editor tucks it away instead of destroying it: reopening is instant and unsaved changes are still there, until the world is left.

## Creating a record (owner, 2027-01-02)
A pop-up asks for the key, which can never be changed, and the name, which can.

## Crystal's networking (owner, 2027-01-02)
"We can even use CGUI's networking if it helps out as networking is fully finished (if we pulled to the worktree-rhi branch)". This allows it for the editor, ahead of DECISIONS.md's wait for a Crystal release. It needs no new pin: `com.crystalgraphics.net` and `application/state` (`Replica`, `Draft`) are the same at our pin as on `worktree-rhi` (compared 2027-01-02). Not yet tried in the game by us. C judges whether it helps before writing requests.

## Edit permissions and requests (2027-01-02)
- CustomNPC+ had edit permissions for forms, auras and outlines only. The owner approved two new ones ("Yes, add both"): `customnpcs.global.dbc.overlay` and `customnpcs.global.dbc.skill`.
- Edit requests use Crystal's plain `CgRequest` with our own merge and `RecordSync`, not `Draft`, `Replica` or net-object calls (C's second judgement, after the bank and machine examples and `docs/NETWORKING.md`; agreed by MAIN). `dbc` may now compile against Crystal.

## Paused (owner, 2027-01-02)
B, C and REVIEW stopped before anything was merged. A CrystalGraphics developer offered to implement what we need, so a separate session lists it first. `agents/B.md` and `C.md` say where each stopped. Resume on the owner's word.

## Building the editor (2027-01-01)
- The owner, on what to model the editor on: "DO LOOK at CG's ScreenExample, as it is a screen app., but it obviously works in screen mode, not CG desktop". This holds for the real editor too.
After round four the owner said to build on the trial; rough edges are fixed along the way. What the trial taught is in `agents/A.md`, "For the editor itself".

The code branch is `phase-8`, off `phase-6` with the trial merged in. Each letter works on its own branch; merges are MAIN's. A was the trial.

| Letter | Milestones | Branch | Does | Files |
| --- | --- | --- | --- | --- |
| B | 3 | `p8/fields` | Describes every field of the five kinds once (type, limits, default, label, the old editors' category and group), reset to inherited, list changes, and a check of a record against the limits | `core/record`, `core/form`, `aura`, `outline`, `overlay`, `skill` and their tests |
| C | 4 | `p8/requests` | Create, save, delete and reparent requests; permission on each (CustomNPC+'s, operators without it); save applies only the changed values and asks about a value both changed (saving rules below); two-player test | `dbc` network and hooks, `main` only to fill the permission, fixtures |
| D | 5, 6 | `p8/editor` | The screen moved out of the fixtures, real records, hooks for drawing a draft, forms | `dbc` client; starts after B and C are merged |
| E | 7, 8 | `p8/kinds` | Auras, outlines, overlays, skills | `dbc` client; after D |
| REVIEW | every commit | none | reads only |

B and C run side by side. C calls B's record check through one method, agreed first: a record in, a list of problems out.

Rough edges carried over: drawing a draft needs its own hook (with records live too, for overlays), previewing another race must not write DBC's shared arrays, the screen ignores the GUI scale, and Crystal lacks per-entry labels in its array field and a way to hide "Show in a window".

## Owner's feedback while trying round four, 2027-01-01
1. A colour can be wiped (set to none, which is not the same as taking the parent's).
2. No alpha in colour pickers, except where it is really used.
3. Controls in the inspector share their left and right edges, whatever buttons a row has.
4. Fields that hold whole numbers step, drag and show whole numbers only.
5. Not Minecraft's GUI scale (asked, then rejected on trying it): the screen adapts with CSS `@media` queries. The pinned CrystalGUI predates them, so the pin moves to the latest.
6. Slider knobs 2px taller.
7. Records with unsaved changes are marked: a star and a yellow row. The selected one still shows as selected.
8. Search is very important: by name, tag, ID and kind.
9. The preview's DBC aura sits at head height; it belongs at the player's.

## Saving with several items and several people (agreed by the owner 2027-01-01)
- Every open item has its own draft, marked on its tab while unsaved. Save saves that item; Save all saves every draft.
- Closing an item with changes asks: save or discard. Closing the screen keeps the drafts until the world is left.
- A draft holds only the values that were changed. Saving puts them on the record as it is now, so two people changing different values of one record both keep their work.
- Only a value that both changed is a conflict: the editor shows theirs beside yours and asks which to keep. No locks.
- Others' saves show at once in open items where you haven't changed that value.
- If a record you are editing is deleted, the draft stays and can be saved as a new one.
- A saved record never points at one that was never saved. Saving such an item lists the new records it needs (an aura, a parent, and what those need) and saves them together, or cancels. A record that already exists and has unsaved changes is not saved along: its draft stays, and others see its saved version.

## Risks, why milestone 2 is first
- Only four Crystal widgets have been tried on 1.7.10. Lists, trees, tabs, dragging and the 3D view have not.
- Whether DBC's player drawing works inside Crystal's 3D view is unknown, and drawing an unsaved draft needs a new hook.
- A form has about 220 values: they are described once and the inspector is built from that, not written by hand.
- Crystal screens drop the frame rate noticeably with our build.
