# 1.2.1 fixtures

Worlds saved by the unmodified 1.2.1 code, for testing the 2.0 migration. Frozen: do not regenerate them with 2.0 code.

| File | Contents |
| --- | --- |
| `base.zip` | Trimmed world: every saved form, aura, outline, skill, ability, NPC and player field, two profile slots, a chest of items |
| `base-report.txt` | What 1.2.1 held in memory when it saved `base` |
| `dat_player.zip` | Player file in `.dat` format |
| `missing_files.zip` | `fx_parent` form, `fx_secondary` aura and `fx_full` outline deleted |
| `duplicate_ids.zip` | Copies of one form and one aura that share an ID |
| `renamed_form.zip` | `fx_a_target` renamed by hand to `fx_b_target` |
| `broken_maps.zip` | ID maps cut in half; the `.dat_old` copies are intact |
| `bad_values.zip` | Overlay `colorType` 99 and a `NaN` form size |
| `lost_stacks.zip` | Form stacks already overwritten with -1 |
| `missing_skill.zip` | Definition of a learned skill deleted; crashes 1.2.1 when the player joins |

The damaged copies hold only `customnpcs/`; the rest of the world is in `base.zip`.

They were made with `./gradlew runClient -Pfixtures=create:npcdbc_1_2_1 -PdevelopmentEnvironmentUserName=FixturePlayer`, then `src/fixtures/tools/variants.py` and `pack.py`.
