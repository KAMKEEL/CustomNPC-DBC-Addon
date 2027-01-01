# client/render: drawing without CustomNPC+

> Root guide: [`AGENT.md`](../../../../../../../AGENT.md)

The same drawing runs with and without CustomNPC+; only what calls it differs.

| | Steps around a player | DBC hooked by |
| --- | --- | --- |
| With CustomNPC+ | `RenderEventHandler` (`main`), with auras and particles | `main` mixins, which post `DBCPlayerEvent`s |
| Without | `OutlinePass` | the `...Outline` mixins, loaded only then, so nothing is drawn twice |

- A change to the stencil or bloom steps belongs in both. The draw itself is `PlayerOutlines.draw`.
- Overlay records are drawn by CustomNPC+'s overlay loop with it (`OverlayChain.of`) and by `PlayerOverlays` without it, which binds only textures of mods and resource packs; URL textures need CustomNPC+. Both use the geometry in `PlayerOverlayParts`. `MixinModelBipedDBCFaceParts` hides face parts in both.
- Without CustomNPC+ a client's `DBCData` is empty: a player's race, state and hair come from `ClientDBCLook`, which reads what DBC's renderer reads.
- A custom form is drawn from a `DrawnForm`, by the `...Form` mixins with and without CustomNPC+. `Hooks.DRAWN_FORM` gives it: a 1.2.1 form converted by `main`'s `DrawnForms`, or the active form record. Nothing that draws reads `Form` or `FormDisplay`. Both come with the player's own colours of the form (`FormAppearance.customized`).
- Those mixins run after `main`'s of the same methods, which keep what belongs to transforming (rage, ascending) and overlay chains. `RenderedPlayer` is who is being drawn; it is cleared afterwards, because NPC models call the same hair methods.
- After a change to form drawing, compare the screenshots of the fixtures mode `looks` before and after.
- The stencil holds the entity ID, and ID + `Stencil.TAIL_STENCIL_ID` for tail and ears, which are outlined separately.
- With an OptiFine shader pack an entity is queued and drawn later. No test covers OptiFine.

## Aura records

- With CustomNPC+ the old drawing gets the record as a `RecordBackedAura` (`main`), from `DBCData.getAura`.
- Without it `PlayerAuras` replaces the aura DBC spawns in `DBCKiTech.chargePart`, so DBC decides when an aura is on, and the sound stops when DBC stops spawning. An aura without a color takes the player's own or alignment color, which DBC passes to `chargePart`.
- Type presets and sound names are in `AuraPresets`, which the old drawing uses too.
- Not drawn without CustomNPC+: our own 2D auras (`jiren`, `godofdestructiontoppo`, `kettle`), which are particles from `main`, aura rings, the lightning spark sound, the release-based size and the first-person opacity setting. An aura of type `""` shows its lightning whatever DBC's lightning setting says.
- While records are live, a form record's aura replaces the selected one (`DrawnForm.aura`, on both sides). Its outline shows unless the aura's own is on, and its overlay is drawn over the selected one. An old form's aura, outline and overlay don't count then.
- A custom form's size, old or record, goes into DBC's size methods (`MixinFormSize`, `Hooks.FORM_SIZING`), which set the hitbox and the drawing alike, so nothing here scales the player for it. A record form's color for DBC's aura by `MixinDBCKiTechFormAura`, and its sounds by `FormSounds`, which watches every player's `activeForm` selection.
