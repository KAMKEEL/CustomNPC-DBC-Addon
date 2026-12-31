# PLAN-6-REVIEW notes

## Risks left
- Numbers: with CustomNPC+ the old editors keep counting from their own `lastID` after a conversion, and so does the number table for new record files. One number can then mean two things, and `NumberTable.migrate` of the later old one throws. Nothing reads the table yet.
- `Content Numbers = always` on a 1.2.1 world already opened with 2.0 records: `migrate` throws. Only development worlds can be in that state.
- Milestone 7: a missing outline alpha reads as 0 and a missing aura or outline `menuName` as "" in 1.2.1, unlike the record defaults. `formMagicData.Override` is true without the block, false when the block lacks the key.
- A CustomNPC+ profile rollback restores its slots, not our record data.
- A temporary profile clone (negative slot) is gone from CustomNPC+ after a restart; DBC keeps its records.
- Rollout: a player with any 2.0 data counts as converted. One who played before the conversion, or was left out for a damaged file and played since, is never converted.
