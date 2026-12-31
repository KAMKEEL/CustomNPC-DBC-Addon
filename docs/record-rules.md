# The record model

Decided with the owner. A change here needs their yes.

## A record
- A **key** (`npcdbc:custom/<name>`, see `core/key/ResourceKey`): what people type. It never changes after creation.
- A **permanent ID**: what saved data points to (unlocked forms, skill levels, parents, NPC forms). A new record with an old name gets a new ID and inherits nothing. Built-in records get fixed IDs.
- At most one **parent**, and only the fields it changes.
- Every value is saved with its **kind**. Only constants and colors exist now; formulas and easings have a reserved kind and no code.
- List entries have permanent IDs. A child can edit, insert, remove and move single entries.

## Numbers for scripts
The legacy script API names content by number or name, so new records need numbers too. The table is built (`core/record/NumberTable`); no script method reads it yet.

- One table per world maps number to record ID, for migrated and new records, separately for each kind of content as 1.2.1 numbers them. Migrated records keep their old numbers.
- One server option says which new records get one: `migrated` (the default: only in a world converted from 1.2.1), `always` or `never`. Migrated records keep their old numbers in every case.
- A number is assigned once, when the record is first loaded, and saved at once. It is never derived from the name or the loading order.
- A number is never used again, even after deletion.
- A child or copy of a record is a new record with its own number. Editing or renaming a record keeps its number.
- The number is not a field of the record, so it isn't inherited and editing files by hand can't duplicate it.
- A record file copied to another server may get another number there, so shared scripts should use names for new records. Name lookups stay case-insensitive.

## Inheritance
- Auras, outlines and overlays can be **embedded** in another record, with overrides.
- Precedence: the record's own value, then the parent form's override, then the child form's override. The last wins.
- Loops are rejected.
- Links such as next form or fusion form are plain references: store the ID, look it up on each use.
- A parent has the same race or none. This is only a check and can be loosened later.

## Loss and deletion
- A missing parent disables its children. They stay on disk, flagged for repair.
- Deleting a parent happens only after the user confirms they are sure. They are told how many records inherit from it and choose: promote the children, attach them to the grandparent, or delete them too. Children that stay keep their look.
- A deletion record fixes references in data that is loaded later.
- Migrated records (phase 6) have no parent and set every field, so their values can't shift.

## Without CustomNPC+
- Effects, profiles, abilities, gear attributes and NPC features are off. Their old data is never deleted or rewritten.
- NPC forms stay visual only: stats stay with CustomNPC+.
- CustomNPC+ or its successor Scribe will be a dependency at release. Don't write our own effect or permission system.
