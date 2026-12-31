# form: record forms in the game

> Root guide: [`AGENT.md`](../../../../../../AGENT.md). The rules themselves are in `core/form`.

What being in a record form does to a player, with and without CustomNPC+. `MixinFormRecords` asks here; the old forms stay in `main`'s `MixinJRMCoreH`.

- Everything goes through `PlayerForms.active`, which is null while the old content is live, so nothing here needs its own check of the content system.
- The old system stands down by `PlayerDBCInfo.getCurrentForm` and `DBCData.getForm` returning null. What 1.2.1 saved about a player's form and heat stays as it is; record forms have their own tags, `npcdbcFormHeat` and `npcdbcFormTimers`.
- `active` is the form the player is in, `counting` the one whose numbers apply (fusion and statuses can swap it). As in 1.2.1, attributes take the multipliers of the active form and the mastery multiplier of the counting one.
- Mastery gains are kept in memory and saved every 10 s, on logout, at server stop, and with anything else that saves the player. So read records through `PlayerForms.records`, never straight from the store, or a level looks old and a save undoes gains. A crash loses up to 10 s of gain, and a client learns its level as late.
- A client without CustomNPC+ has no player data, so its attributes go by what DBC asks with.
- What else raises an attribute (`Hooks.FORM_BONUSES`) and which of DBC's calculations leave forms out (`Hooks.CALCULATION`) come from `main`. Without it there are neither.
