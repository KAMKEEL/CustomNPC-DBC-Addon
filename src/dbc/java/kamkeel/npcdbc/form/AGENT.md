# form: record forms in the game

> Root guide: [`AGENT.md`](../../../../../../AGENT.md). The rules themselves are in `core/form`.

What being in a record form does to a player, with and without CustomNPC+. `MixinFormRecords` asks here; the old forms stay in `main`'s `MixinJRMCoreH`.

- Everything goes through `PlayerForms.active`, which is null while the old content is live, so nothing here needs its own check of the content system.
- The old system stands down by `PlayerDBCInfo.getCurrentForm` and `DBCData.getForm` returning null. What 1.2.1 saved about a player's form and heat stays as it is; record forms have their own tags, `npcdbcFormHeat` and `npcdbcFormTimers`.
- `active` is the form the player is in, `counting` the one whose numbers apply (fusion and statuses can swap it). As in 1.2.1, attributes take the multipliers of the active form and the mastery multiplier of the counting one.
- What a form requires or changes besides numbers: mind (`PlayerForms.mindSpent`, counted by `DBCPlayerData.calculateMindBonuses`, which `DBCData` adds custom skills to), power points (`Hooks.POWER_POINTS`, to which `main` adds the old forms) and mastery links (`PlayerForms.linkMastery`, called wherever a level or the active form changes, and through `linkLoadedMastery` when a player's data is loaded, at login or into another profile slot, where it saves at once). A link never gives a player a form, but one they lack keeps the level, as 1.2.1 saves it, and has it when it is given. A link to a DBC form passes DBC's form ID as it is, where 1.2.1 converts it twice and so misses the forms that aren't racial.
- In a fight: damage negation, tail cut and the destroyer (`Hooks.DESTROYER`). With CustomNPC+ the damage of a player or mob is worked out by `main`'s `DBCUtils`, which takes negation off itself and sets `Hooks.DBC_DAMAGE_NEGATION` to 0, so DBC's own damage (`MixinFormDamage`) isn't reduced twice. `Hooks.TAIL_CUT` answers for both kinds of form.
- CustomNPC+'s attributes and magic are added by `main`'s `DBCItemAttributes.preListener`, from the `counting` form as for old forms, unscaled by mastery. They change only when CustomNPC+ recalculates, so whatever changes a player's form calls `Hooks.RECALCULATE_ATTRIBUTES`.
- On screen: `FormUpkeepHandler` sends what the heat bar shows (`FormHeatPacket`, only when it changes), and `MixinFormHeat` and `MixinFormHeatBar` draw it; `main`'s heat mixins stand aside by `usesRecords`. `MixinFormDetails` puts name, mastery and colors on DBC's status screen (`client/StatusScreenText`, shared with `main`), and has to run before `main`'s `drawDetails`, which cancels.
- Dodge (`combat/Dodge`) is triggered by `DBCServerEvents.dodgeEvent`; `ServerEventHandler` overrides `dodgeChance` for old forms and NPCs.
- Movement speed (`RecordForm.speed`): with CustomNPC+ `DBCData`'s speed getters take it, without it `MixinFormSpeed` does.
- Mastery gains are kept in memory and saved every 10 s, on logout, at server stop, and with anything else that saves the player. So read records through `PlayerForms.records`, never straight from the store, or a level looks old and a save undoes gains. A crash loses up to 10 s of gain, and a client learns its level as late.
- A client asks by `FormRequest` and `FormRequests` checks it: it never names the form to transform into, the server takes the selected one. The rage charge is timed by the client only, as in 1.2.1.
- DBC's keys: `client/FormKeys` holds what they do, `MixinFormKeys` and `MixinFormRelease` hook DBC on the client, `MixinFormAscend` on the server. The old keys' code in `main` stands aside by `ContentSystem.usesRecords`.
- The client says why a form can't be taken by running `FormBook.ascend` on a copy of its records. It doesn't know pain or fusion, so those are told only by the server's answer.
- A selection slot that starts with `PlayerRecords.PRIVATE`, such as the Form Wheel's, is sent to its owner only.
- A client without CustomNPC+ has no player data, so its attributes go by what DBC asks with.
- What else raises an attribute (`Hooks.FORM_BONUSES`) and which of DBC's calculations leave forms out (`Hooks.CALCULATION`) come from `main`. Without it there are neither.
- Our stat sheet (`client/gui/dbc/StatSheetGui`) reads forms through `Hooks.STAT_SHEET_FORMS`: record forms by default, `main`'s `OldStatSheetForm` adds the old ones. It takes the player's DBC values from `JRMCoreH`, never from `DBCPlayerData`; addon bonuses come from there and so are empty without CustomNPC+. `MixinStatSheetScreen` puts the sheet in place of DBC's.
- `CarriedState` takes over the heat and form timers that the conversion of a 1.2.1 world left in a slot's records; a tag that holds something already wins.
