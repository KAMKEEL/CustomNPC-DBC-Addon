# PLAN-8-A: the trial screen (milestone 2)

Branch `claude/editor-trial-afbd03` off `phase-6`, up to `b1d55069`. Not pushed or merged. The owner's checkout `../npcdbc-p8-trial` is at `b1d55069`. The screen is in `src/fixtures`, so none of it reaches the release jar; `7c849d3a` moves the Crystal version for the whole mod. The screen sends no request or packet and saves nothing; only the fixture runner changes the test player, on the server, and syncs them.

## Open it
`bash tools/testing/run.sh <who> editor:s_base` in a test checkout: a fixture world, the screen opens by itself, `/editor` opens it again, and the run ends after 15 minutes (run.sh's limit). `editortest:s_base` uses it by itself with real input events. The player's inventory is emptied and they are made a Saiyan with DBC's own skin, or body and eye colors don't show.

## Verdict for the design
A full screen of this layout works on 1.7.10 with Crystal's widgets, and DBC draws an unsaved form in `EntityView`. Nothing found that calls for a rethink; whether it feels right is the owner's to say.

## Second round, after the owner's verdict
- The preview follows the kind. Form: the character in the form, with "Show aura" (its aura, and that aura's outline). Aura: alone, with "Show character" (which also shows its outline). Outline and overlay: on the character. Skill: a card of text, since it has no look.
- Categories and field names are the old editors'. Only forms had categories there; auras and outlines were one list and stay so. Skills had no editor, so their names are what a skill holds. Overlays had no record editor, only a list inside a form.
- Stats unfold: the old Mastery editor's own groups, one group per stat under Advanced, and two under Attributes. Strength, Dexterity and Willpower stay in General, where the old editor had them.
- Left out: the sub-screens (DBC parents, linked mastery, tags, face parts, Kaioken and stack configs) and the old editors' hiding of rows by race or switch. Every row always shows. The attribute names are samples.

## Third round (d3ec5ef4)
- Dropdown lists are as wide as their field, with text the size of the rest. A color picker closes on a press outside it.
- A menu name can't be emptied: an empty entry is ignored, as in the old editor. A record without one starts as its own name; RecordForm's default is "§aNEW".
- "Your character (preview only)" under the preview: race, hair, eye and body colors. The record is untouched. A color left empty on a race that isn't the player's is made up (`RACE_COLORS`). Hair shape and gender stay the player's. The race isn't faked in a world open to LAN, or while the player is in a DBC form, because the fake goes into `JRMCoreH.data1`, which a single player's server reads too.
- "Renderer: DBC / Revamp" for a shown aura, starting at the player's "Revamp Aura" setting. Revamp is CustomNPC+ code.
- Outlines and auras bloom in the preview.

## Fourth round (47d2c6d4)
- Skill costs are a table, a row for each level up to the max level, TP and mind. Each cell says "from parent", "as lv N", "not set" or has Reset. It reads as `Field.perLevel` does over the parent merge. Forms have nothing per level: their mastery is curves.
- `ArrayControl` has no per-entry labels or origins and `MatrixControl` is square, so the rows are `NumberControl`s (`CostTable`).
- The DBC aura animates. One lives `speed` ticks (20) and the mod spawns one every five, so the preview draws one never-spawned entity at ages `ticks % 5 + 5k`, setting its private `Age`. Both renderers changed between screenshots some ticks apart.
- Slider knobs are half size (the color picker's own were already small).
- Design skill (`cgui-design`, the owner's checkout; not in the pinned source), followed as a tool after Unreal's Details panel: one line per property with Reset inline, "From X" only under inherited values, one label column, no game showing through. Its studio (`tools/studio`) wasn't used: the skill's checkout is another version, so the looks were judged from editortest screenshots. Icons, a command search and undo, which it asks of a tool, are not in the trial.

## Colors (59850a73)
- "x" beside a form or aura color sets it to none, so DBC's or the player's own shows, also in a child whose parent has one; Reset takes the parent's. Outlines and overlays always have a color, so they have no "x".
- The pickers have no alpha row or strip, and picked colors are opaque. No color's alpha is read, in 1.2.1 or the records: opacity is always a field of its own.
- Black can't be picked straight over none (the picker already holds black with no alpha): pick another color first.

## Rows and whole numbers (f8879452)
- Every row keeps room for "x" and Reset, so controls start and end at the same place. Slot rows are built like Crystal's `Configurator` rows (same classes), so its sheet lines them up.
- Integer fields of the records (aura alpha, speed, lightning and kaioken alphas; the mastery timers, times, threshold, power point cost and growth; stat bonuses; skill max level and costs) take and show whole numbers. Form max level and instant transform level are decimals in the records and stay so.
- `ConfigDescriptor.integral` rounds what is shown and dragged but hands on a typed fraction, so the editor rounds it itself.

## Seen in the game (editortest, 1600x900, GUI scales 2 and 3, 0 errors)
Asserted: drag and drop, reset, delete, Cancel, turning, zoom, opening, and that an aura and an outline were drawn. Judged from screenshots: the auras (alone, with the character, on a form), both outlines, both overlays, the skill card, the unfolded groups.

- The auras and outlines are the mod's own drawing (`AuraRenderer`, `PlayerOutlines`), not a look-alike.
- Lightning draws, but only as a small flicker (1 of 60 shots caught it). Not compared with the world.
- The aura's 2D particles, Kettle Mode, Kaioken and Secondary Aura are not previewed.

## Not checked by any test
Renaming, copy and paste, right-drag, typing into a field, dragging a slider, choosing a color in the picker, Save (it only prints a line), fields other than hair, colors, size and the sample ones. Berserk, Pupils, fur and eyebrows are passed to the draw but no screenshot was made to judge them.

## Frame rate
Fixture world, 1600x900, vsync off, one computer, one run each: world without a screen 68 to 78 fps, the editor 57 to 64, GUI scale 3 64 to 69.

## Crystal: what the real editor has to deal with
- `ApplicationKind.sheet(...)` does nothing for a `content(...)` screen. The page adds `StyleSheetRegistry.of("crystalgui:ore")` to its document itself.
- A kind must be listed by a `CrystalGuiPlugin` or `install`ed, or `open()` only logs an error on the UI thread and nothing shows.
- Every application screen gets a "Show in a window" button on the shell's layer. The trial hides it with a sheet on the desktop's document. Ask Crystal for an option.
- A dropdown's menu and items are in its shadow tree, which a sheet without a scope never reaches, and the UA sheet sets item labels to 14px. A sheet scoped to `dropdown.shadowRoot()` fixes it (`Popups`). The picker's close button still barely shows under Ore.
- `ColorControl`'s picker is a modeless `Dialog` with no light dismiss. `Popups` closes it.
- A picture is drawn into a page that can be larger than the screen. The mod's bloom composites screen-sized at the origin, so the preview draws at the corner of its own screen-sized buffer and points `PostProcessing` there.
- An entity picture is drawn into a framebuffer without a stencil buffer. Anything cut out by stencil needs its own (`DraftPreview` blits into one and back).
- The screen ignores Minecraft's GUI scale (no `gameScale()`): 2 and 3 look the same. The owner tried it following the scale and refused it; small windows are handled by `@media` instead.
- The game's hotbar shows through the dimmed background under the status line.
- Wheel: positive is down, one per notch.

## For the editor itself
- Seen by the lead, not raised by the owner and not fixed: the "Name" and "Key" labels in the new-record pop-up are centred instead of left-aligned.
- The trial's ranges and defaults are the old editors' and differ from core's in places: lightning alpha (trial 255, 0 to 255; core -1, -1 to 255), kaioken size (max 5; core 10), outline size (max 10; core 5). Take limits from the record fields.
- Worth asking Crystal for: `integral` refusing a typed fraction, as its docs say it does.
- Records store colors as RGB with -1 for none and 0 as black (the trial: ARGB with 0 for none). "x" must write an own -1, and a picked color must lose its alpha byte before saving: an opaque one is negative, which reads as unset.
- Worth asking Crystal for: a color picker without alpha, and one that can hold no color.
- A per-level array control with a label and an origin for each entry would be worth asking Crystal for.
- DBC's aura renderer needs the old editor's `SubGuiAuraDisplay.useGUIAura`, a release of 100 and third person for the length of the draw, or it draws next to nothing.
- Previewing another race needs a way that doesn't write DBC's shared arrays.
- A draft needs a hook of its own. The trial replaces the target of `Hooks.DRAWN_FORM` and `FORM_SIZING` by reflection and answers with the draft only for the object the preview is drawing (`DraftPreview`). Auras and outlines it draws itself from Forge's render events, before CustomNPC+'s side would draw the real ones.
- `AuraRenderer` asks the player's data for the current aura entity, so the draft's has to be set there for the length of the draw.
- With records live the overlay loop reads records past the hooks (`PlayerOverlays.shown`), so a draft overlay isn't drawn. The trial only covers games without them; the editor needs a way in there.
- A form the player is really in still lends the preview its overlays and aura color.
- `EntityView`'s own fit is the bare player's; DBC's hair is cut off, and an aura is far bigger. The trial sets the scale itself from the view's height.

## Aura, unsaved marks, search (44345e9d, a24a9962)
- DBC's preview aura is drawn from the player's feet. Checked in the preview and in DBC's code, not beside an aura in the world.
- An unsaved record has a star and yellow, also on its kind tab and the inspector's heading, until Save, undo or Reset. Selected and unsaved is the green fill with the yellow bar.
- Search matches name, tag and ID; parents of matches stay, dimmed, and a line counts matches in other kinds.
- A record's ID line is the number 1.2.1's scripts use (overlays have none) and the key `custom/<name>`. Tags are CustomNPC+ tag UUIDs, whose names need CustomNPC+; the trial inherits them.
- Filtering the library by race looks worth offering later. Not built.

## Crystal update and small windows (7c849d3a, 1c9e0374)
- CrystalGUI `799d1169a` with CrystalGraphics `28a08aff9`, the pair in the owner's own checkout. The tip `1f6b2ad49` didn't compile (`CgUiViewport.java`) and needed unrecorded newer CrystalGraphics and natives.
- Every checkout on a computer shares the build; another computer runs `./gradlew buildCrystal` once.
- Crystal renamed `__name__` classes to tags, plain classes and states. A selector with an old name matches nothing and says nothing.
- `@media` is against the window's size in pixels: up to 1300 wide labels get their own line, up to 900 also the buttons, and panes and text tighten. 640x480 works but is cramped.
- `SplitView.setPaneSizeLimits` did not reliably hold the first layout: a CSS `min-width` on the pane did.
- Still needed after the update: own skill cost rows (`ArrayControl` has no per-entry labels), hiding "Show in a window", `Popups` for list item size and closing the picker, adding the Ore sheet by hand.

## Fifth round (86378d53), sample data only
- Forms have race overrides: under the Display tab, blocks that each list races and repeat the Display fields. A value is from general, set, or removed (the race keeps its normal look), and Reset goes back to inheriting. A race is in one block; ones taken elsewhere are greyed out. A child inherits its parent's blocks and overrides them with its own. Core records are unchanged, so the editor still needs a design for this there, keyed by race name.
- A form's races are a multiselect with an "Any race" tick (MAIN's choice; an empty list is no race). Races are a list (`Races`), not six slots, for custom races.
- Tags are one line that opens a list. Where real tags are stored is on hold by the owner.
- Right-click creates and deletes records (delete asks). Menu names show in the tree.
- Preview: another race shows DBC's default colors, and colors can be cleared.
- The owner has not tried this round. 112 checks in `editortest:s_base`, 0 errors. Not asserted: linking across parent and child blocks, and the race list's label after a Reset that ticks every race.
- A block's row shows what its first race gets, where the block has no value of its own.
- `MaskControl` says "Everything" when all are ticked; setting the toggle's text only holds after `property().refresh()`.
- A popup's list needs its own background and text color, or names are dark on dark.
- Rebuilding rows as a list closes swallows the click that closed it; change them in place.

## Sixth round (0eac9ea0 to b1d55069)
- One "Fur" list (None, GT, Daima, Saviour From Heaven) replaces "Has fur" and "Type". Records keep `hasBodyFur` and `furType`.
- Shift-click on a delete deletes without asking. The keyboard's Shift+Delete is not bound.
- A slider whose control is under 228px is hidden by a `@container` query (it works on 1.7.10); the number box takes the room and the row label drags it within the limits. At 1600x900 with labels beside controls, no slider has room.
- The screen now scales down in small windows, by window size alone (the owner asked; replaces "ignores GUI scale" above). Design size 1600x900, steps 1, 0.75, 2/3, 0.5, never above the usual scale: 854x480 draws at 0.5, 1280x720 at 0.75. `EditorTrial.fit` gives `Screen.designedFor` the size that yields the step. Popups, dropdowns, the picker and the 3D preview scale with it. The 900px and 700px media rules could no longer apply and are gone.
- 854x480 at 0.5 is the full desktop layout; 2/3 has larger text but wraps tabs and shows about 5 fields. The owner has not tried either.
- `editortest:s_base`: 0 errors, with scaling and label dragging checked at 1280x720, 1024x700, 854x480 and 640x480.
- Crystal reads modifier keys from the keyboard again every host frame, so a test can't hold Shift across steps.

## Hang and close crash (51ac5498)
- Cause: the sixth round's `@container` rule. CrystalGUI 799d1169a (and 2f8aca0f9) never forgets a container-query element that left the tree without being laid out (a slider on an unopened tab), so each closed record stayed in memory, about 100 MB. Full collections then stalled the whole game and the editor stopped responding. Don't use `@container` or `scroll-state()` on anything that is removed undrawn. Narrow sliders now get a class from an after-layout hook.
- The close crash needs an editor already ended as not responding; every ordinary way of closing works with a field focused. It is not covered from our side: by then the editor has no thread, and removing it disconnects signals bound to that thread (a record list's, not only focus). Upstream 3cdea2136 fixes it; the owner does not want a Crystal patch for now.
- A record open still costs about 220 ms in one style pass over 2700 elements (every tab is built at once). Building tabs when first shown is the obvious next step. The stylesheet Popups adds per dropdown is about a fifth of it.
- The `fx_auraSound` warnings come from an NPC of the `s_base` world, whose aura has a placeholder sound name (`NbtFiller`), not from the editor.

## Reused rows and a kept editor (44f985d7)
- The inspector keeps one page per record kind, builds a tab's panel when first shown, and binds the same rows to the next record (`ValueControl.bind`, as `ConfiguratorPanel.refill` does inside). Row closures must read the open record when they run, never capture it; only override blocks and cost rows are built per record. Leave focused fields before changing the record, or typed text lands on the next one.
- Record open, same kind and tab: 353 ms and 332 ms before (2328 elements), 2 ms and 1 ms after. The first showing of a tab still builds it; not timed.
- Closing hides the editor (Crystal retention, `neverTimesOut`); it is ended when the connection changes. Tested with a box focused: no crash, since the application is alive and its document runs the removal. A reopened editor keeps record, tab and drafts.
- A Forge event handler must be a public class.

## Missing race textures in the preview (89da427e)
- Faking a race kept the character's DNS, so a Saiyan's eye type 3 asked for Namekian and Arcosian textures that don't exist. The preview now sets body type, nose, mouth and eyes the race lacks to the first one (`JRMCoreH.customSknLimits[race][0, 2, 3, 4]`, DNS offsets 14, 36, 38, 40). A preset skin stores none of them (offset 14 is a color there) and is left alone.
- Anything else that fakes a race, the real editor included, needs the same. Checked all six races, male custom skin and a female preset-flag variant, by grepping the log for "Failed to load texture".
- The ranges match 1.2.1's `GuiModelDBC`. The Namekian brow fix (body colour) still shows in the preview.

## Creation pop-up (6f272a9b)
- Every "New ..." opens `NewRecordDialog`: name, and key shown as custom/<key>, following the name until typed in. Refusals are in `SampleData.refusal`; key rules are core's `ResourceKey`. A pasted copy now gets a free key (it could repeat one before).
- Crystal's `TextField` takes the first Escape to undo uncommitted text, so fields in a dialog need `UpdateMode.IMMEDIATE`.
- Codes are stripped from names only for forms and auras (those with a menu name).
