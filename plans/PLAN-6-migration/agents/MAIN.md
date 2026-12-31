# PLAN-6-MAIN notes

## Gap analysis, 2026-12-31 (read in the code, nothing run)

Records already hold and use: forms (rules, stats, links, stacks, mastery links, looks), auras, outlines, overlays without scripts, skill definitions, and a player's unlocks, mastery, selections, form wheel of records, heat and timers (under new tags).

No place yet: categories, tags, aura and outline `menuName`, `formMagicData`, overlay scripts, player form colours, DBC entries in the form wheel, `SelectedDBCForm`, profile slots. NPC data, ability stats and conditions, effects, bonuses, abilities and script numbers stay with the old system.

Blockers:
1. Record player files are per UUID: all profile slots would share them.
2. NPCs, conditions and scripts hold int IDs that only the old controllers resolve. No ID table is saved; `core/legacy/LegacyKeys` has no caller.
3. `PlayerRecords.set` grants the record and `remove` drops its values; 1.2.1 keeps mastery of forms a player no longer has.
4. Player form colours have no home; `isCustomizable` does nothing for records.
5. With CustomNPC+, `Content System = auto` means `old`, so migrated data is unused until the switch changes.
6. Record skills are only used by their command; their mind cost is not counted.

Values some records clamp on read (aura size, alpha and intensity, outline ranges, overlay alpha, furType, skill maxLevel) can differ from old out-of-range values. The migrator must write `formSize`, `keepOriginalSize`, aura `type` and `copyDBCSuperformColors` explicitly.

Small stale things seen: `core/AGENT.md` says lists have no `Field`; the `Content System` config comment says only player outlines follow it.
