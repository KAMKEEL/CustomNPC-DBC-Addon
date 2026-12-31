# Open checks

What merged work has not been tried. Delete a line once someone has checked it, and add the result to the item's file.

## Needs a person at the game
| What | From |
| --- | --- |
| The review of 5F: the owner will test record forms later (noted 2026-12-31). Nothing past 5F starts before their go | [README](README.md) |
| Outlines and auras on other races, in transformations and with OptiFine | [5E1](5E1-outlines.md), [5E2](5E2-auras.md) |
| Outlines on the first-person arm and in GUIs | [5E1](5E1-outlines.md) |
| Aura sounds, lightning, Kaioken, the `type` presets and secondary auras | [5E2](5E2-auras.md) |
| Overlays: hidden face parts, female and young models, other races, the first-person arm, OptiFine | [5E3](5E3-overlays.md) |
| That the outline and aura permissions are not mixed up (read in the code only) | [T5](T5-permissions.md) |
| The tester page `docs/testers.md`, not yet seen by the owner | [T2](T2-team-setup.md) |
| That the fixed double learning of skills is what the owner saw | [T4](T4-skills.md) |
| OptiFine in general, fights without CustomNPC+, a normal game install | [T6](T6-close-phase-4.md) |
| Firing a ki attack in a form that destroys, old (with CustomNPC+) and record (with and without) | [5F4](5F4-form-effects.md) |
| How a dodge looks and feels, and dodging while riding an NPC mount | [5F4](5F4-form-effects.md) |
| How a record form's speed feels running and flying, with and without CustomNPC+ | [5F4](5F4-form-effects.md) |
| The status screen's tooltips in a record form, and an old form's status screen since its text code moved | [5F4](5F4-form-effects.md) |
| The heat bar while a record form heats up, cools down and overheats, and after logging in again (checked: the server's numbers and one screenshot) | [5F4](5F4-form-effects.md) |

## Needs two players or a dedicated server
| What | From |
| --- | --- |
| Two players at once: seeing another player's outline and aura, and what a later joiner gets and a reload of player data (both unit tested only) | [5E0](5E0-player-sync.md), [5E2](5E2-auras.md), [T6](T6-close-phase-4.md) |
| Seeing another player's overlay | [5E3](5E3-overlays.md) |
| Records switched on (`Content System`) on a dedicated server | [5E2](5E2-auras.md) |
| Record files read back after a dedicated server restarts | [5B](5B-storage.md) |
| Custom skill records on a dedicated server | [5D](5D-skills.md) |
| The heat bar, and a form's CustomNPC+ attributes and magic, on a dedicated server | [5F4](5F4-form-effects.md) |

## Needs another setup
| What | From |
| --- | --- |
| Storage on Linux, and byte for byte that it leaves old game and CustomNPC+ files alone | [5B](5B-storage.md) |
| Whether CustomNPC+'s logout `NullPointerException`s on a server-only install happen without T7 too | [T7](T7-modern-java.md) |
| The release jar on Java 17 with lwjgl3ify, `runClient17`, `21` and `25` | [T7](T7-modern-java.md#not-checked) |
| The Javadoc workflow, the TypeScript generator on records, an addon or script using a record from `api` | [T7](T7-modern-java.md#not-checked) |
| The CrystalGUI step in CI, `Run Client (IJ Native)` | [T2](T2-team-setup.md) |
