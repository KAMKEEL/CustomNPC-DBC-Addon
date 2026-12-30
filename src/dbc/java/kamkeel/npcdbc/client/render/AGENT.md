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
- What only a custom form changes comes through `Hooks.FORM_LOOK`, which is null without CustomNPC+.
- The stencil holds the entity ID, and ID + `Stencil.TAIL_STENCIL_ID` for tail and ears, which are outlined separately.
- With an OptiFine shader pack an entity is queued and drawn later. No test covers OptiFine.
