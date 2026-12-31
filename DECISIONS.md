# Decisions

What was decided for 2.0 and why, and what is still open. An open entry has options and a pick; the code follows the pick until the owner decides.

## Open

### The version number of 2.0 builds
`@Mod` still says 1.2.1, so Forge lets a 2.0 development build and a real 1.2.1 connect to each other, and they would misread each other's packets.
- a) Give 2.0 builds their own version, such as 2.0.0-dev, before testers get one.
- b) Keep it until the release.
- Pick: a, not done: the owner chooses the number.

## Decided by the owner, 2026-12
- **Without CustomNPC+,** capsules, Fruit of Might and potara refuse to be used and are not consumed, until the code they need is free of CustomNPC+. We write no effect system of our own: the parent mod's gets hooked up.
- **CustomNPC+ or Scribe will be a dependency at release** and handles permissions. Until then, a stub that asks CustomNPC+ and refuses without it.
- **Things that don't work without CustomNPC+** are fine for now, as long as old data migrates properly or the code is built for Scribe's return. Old data is never lost.
- **Scripts that use internal classes** such as `DBCUtils` are unsupported, so their static fields may move.
- **`lib/CustomNPC-Plus.jar`** may be deleted.
- **1.2.2 gets no further fixes** for now; fixes go into 2.0.
- **2.0 stays a development release.** Testers get the CrystalGUI jars we build; its authors allowed it.
- **A DBC server without our mod is refused** with a `@NetworkCheckHandler`, instead of crashing the client while joining.
- **Learning a DBC skill costs TP again** (1.2.1 charges nothing with CustomNPC+).
- **Phase 5 starts with the packet interface.** Outlines ask the outline permission.
- **Starting the game, on Java 8 and 17, comes first.** Other untested areas are tested later.
- **NPCs use forms only for their looks;** their saved form level stays ignored.
- **The save format of the `ressurrection` branch is not migrated.**
- **Records have a permanent ID** besides their key, and saved data points to the ID. **Player data is our own file** behind a storage interface.
- **Skill record commands** (5D): everyone may list, upgrade and unlearn their own, only operators give and take, until real permissions exist.
- **Outline record commands** (5E1) follow them: everyone lists and selects their own; only operators give, take, reload and delete.
- **Form record commands** (5F2a): everyone lists, selects, clears and reverts their own; only operators transform by command (it skips the rage charge), give, take, reload, delete and set mastery.
- **Transforming by keys** (5F2b) may add client requests to transform into a form, revert and select one. The server checks that the player has the form and may use it. They may also save their Form Wheel's slots on the server.

## Decided by the owner on 2026-12-30, after 5.0
- **Records are resolved by our own code and saved as JSON,** not by Crystal's `CgAssetData`: it can't move an inherited list entry, and editing a parent's list can break or silently change a child ([`docs/plan/crystal-assets.md`](docs/plan/crystal-assets.md)). The resolver is behind an interface, so Crystal's stays possible.
- **A parent is deleted only after the user confirms they are sure.** Children that stay keep their look: they take over the changes they inherited from it.

## Decided by the owner on 2026-12-31
- **The owner reviews the code after phase 6,** not after 5F: the project is not migrated far enough to review well before.
- **Plans live on the branch `plans`,** one folder each, with the sessions and limits described in `AGENT.md`.
- **The conversion of 1.2.1 data is written now** (phase 6), to find what 2.0 can't hold yet. Backup, first start and rollout wait until just before release; nothing is released before everything is migrated.
- **Data is migrated cleanly** and handled better than in 1.2.1, not copied in its old shape. What nothing uses yet, such as `formMagicData`, still gets a place.
- **Numbers for scripts** follow 1.2.1's rules. New content gets them by the server option `Content Numbers`, `migrated` by default.
- **Profile slots are DBC's,** behind one hook for their control and management that CustomNPC+ or Scribe can take over.
- **Cleaning up `DBCData`** belongs to a later cleanup phase, with the modern Java sweep.

## Picked, until the owner says otherwise
### Which CrystalGUI players install
Our screens need a CrystalGUI newer than its last release, 0.0.1. We build it from a commit, with small changes of our own (`crystal-patches`).
- a) Ship our jars next to the mod, with their source, as the LGPL asks. Another mod that needs a different CrystalGUI can't be installed beside ours.
- b) Ask its authors for a release or a snapshot that holds this commit, and offer them our changes.
- Pick: a until b exists.

### Java syntax
We compile with JDK 25 and jvmdowngrader rewrites the jar to Java 8 (T7). The library stays Java 8's.
- a) Modern syntax in all our modules, `api` included, where only new types become records.
- b) Keep `api` on a real JDK 8 compiler.
- Pick: a (somehussar, 2026-12-30).

### Script events of skill records
They are the old `SkillEvent`, whose ID is a number, and records have none.
- a) ID -1 and a new `getSkillKey()`. A script that looks the ID up finds nothing.
- b) New events of their own, later with the scripting work (phase 9).
- Pick: a.

### How aura records are drawn without CustomNPC+
DBC's own aura takes the record's settings. The "Revamp Aura" renderer, a client option that is off by default, and what is particles of our own stay with CustomNPC+.
- a) Leave it so.
- b) Move the revamp renderer and the particles out of CustomNPC+ too, about 1,900 lines.
- Pick: a, until the owner decides.

### A damaged player file is not replaced by its backup on its own
The player reads as having no records and nothing is saved for them, until the file is fixed or removed.
- a) Leave it to the admin, who finds the version before it in `.bak`.
- b) Load the backup automatically, keeping the damaged file aside.
- Pick: a, so nobody plays on older data without anyone noticing.

## Settled
- **Modules are source sets of one Gradle project**, `api <- core <- dbc <- main`, where `main` is the old code that may use CustomNPC+. The compiler enforces the arrows. Subprojects would each need their own Minecraft and a merge of jars and refmaps.
- **The mod class keeps its name.** FML hands the mod object to addons, and a second mod class would break `CustomNpcPlusDBC.instance`.
- **CustomNPC+ is never in our jar.**
- **A form's damage negation applies once.** With CustomNPC+, 1.2.1 applied it twice to damage taken against the player's own DBC defence (players, ki attacks, mobs, NPCs without DBC stats, falls, fire and the like), and once to damage worked out from the DBC stats of an NPC, an ability or a script. So an old form with negation takes more of the first kind than it did (somehussar, 2026-12-31).
- **`AbstractPacket` lost `npc`, `setNPC`, `needsNPC` and `getPermission`.** Their types belong to CustomNPC+, and no packet of ours used them. A packet from another mod that overrides `getPermission` or `needsNPC` is no longer checked for it and must do so in `receiveData`.
- **`DBCForm.getParent` and `getChild` and the constructors of `DBCDataStats` and `DBCDataBonus` take a `DBCPlayerData`**, the class above `DBCData` that works without CustomNPC+. Scripts and source code that pass a `DBCData` still work, a compiled mod that calls them must be compiled again.
- **Networking and saving stay our own** until a Crystal release contains its networking. The packet code is to sit behind a small interface, so switching later is easy.
