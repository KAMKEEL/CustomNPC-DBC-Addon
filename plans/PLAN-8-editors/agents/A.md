# PLAN-8-A: the trial screen (milestone 2)

Branch `claude/editor-trial-afbd03` off `phase-6`, commit `be5ed2ae`. Not pushed or merged. All of it is in `src/fixtures`, so none reaches the release jar. The screen sends no request or packet and saves nothing; only the fixture runner changes the test player, on the server, and syncs them.

## Open it
`bash tools/testing/run.sh <who> editor:s_base` in a test checkout: a fixture world, the screen opens by itself, `/editor` opens it again, and the run ends after 15 minutes (run.sh's limit). `editortest:s_base` uses it by itself with real input events. The player's inventory is emptied and they are made a Saiyan with DBC's own skin, or body and eye colors don't show.

## Verdict for the design
A full screen of this layout works on 1.7.10 with Crystal's widgets, and DBC draws an unsaved form in `EntityView`. Nothing found that calls for a rethink; whether it feels right is the owner's to say.

## Seen in the game (editortest, 1600x900, GUI scales 2 and 3, 0 errors)

Drag and drop, reset, delete, Cancel, turning, zoom and opening are asserted; looks, the preview's contents and the popups were judged from screenshots.

- Ore theme and Minecraft font; three panels with draggable dividers (the test drags the left one).
- A tab per kind, a tree by parent; drag to reorder, drag onto a record to change its parent.
- Drag from a tree onto a slot (aura, next form); a click, not a press, opens a record, or the inspector would change under a drag.
- Inherited values greyed with "From <parent>", own ones tinted with Reset. Reset, delete and Cancel behave.
- Preview: turn, zoom with the wheel, Front, Back, Head. Hair type, hair and body color, size and width of the draft show. The player in the world keeps their own look.
- The hair list and the color picker open.

## Not checked by any test
Renaming, copy and paste, right-drag to move the preview, typing into a field, dragging a slider, choosing in the list or the picker, outline and overlay slots, the Stats tab's fields, Save (it only prints a line). Size: `MixinFormSize` caps at 1.35 while a GUI renders; not measured whether the preview is capped.

## Frame rate
Fixture world with a DBC aura in view, 1600x900, vsync off, a few runs on one computer:

| | fps |
| --- | --- |
| World, no screen | 59 to 78 |
| The editor | 54 to 61 |
| The editor, GUI scale 3 | 51 to 64 |

Crystal's own overlay (FPS button): frame p50 12 to 15 ms, p95 about 26 ms, one 118 ms frame as the color picker opened.

## Crystal: what the real editor has to deal with
- `ApplicationKind.sheet(...)` does nothing for a `content(...)` screen. The page adds `StyleSheetRegistry.of("crystalgui:ore")` to its document itself.
- A kind must be listed by a `CrystalGuiPlugin` or `install`ed, or `open()` only logs an error on the UI thread and nothing shows.
- Every application screen gets a "Show in a window" button on the shell's layer. The trial hides it with a sheet on the desktop's document. Ask Crystal for an option.
- The popups (list, color picker) and the drag ghost are in the shell, so Ore doesn't reach them: the list's text is tiny, the picker's close button barely shows, the ghost has another font.
- The screen ignores Minecraft's GUI scale (no `gameScale()`): 2 and 3 look the same. With `gameScale()` Ore's 20px text would be far too big, not tried.
- The game's hotbar shows through the dimmed background under the status line.
- Wheel: positive is down, one per notch.

## For the editor itself
- A draft needs a hook of its own. The trial replaces the target of `Hooks.DRAWN_FORM` and `FORM_SIZING` by reflection and answers with the draft only for the object the preview is drawing (`DraftPreview`).
- Auras are world particles, so the preview shows none. Outlines and overlays of a draft were not tried.
- `EntityView`'s own fit is the bare player's; DBC's hair is cut off. The trial sets the scale itself from the view's height.
