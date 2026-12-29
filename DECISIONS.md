# Decisions

What was decided for 2.0 and why, and what is still open. An open entry has options and a pick; the code follows the pick until the owner decides.

## Open

### Capsules, fruit and potara without CustomNPC+
Regeneration and exhausted capsules and the Fruit of Might need CustomNPC+'s effect system, potaras need our fusion code. The other capsules only change DBC values.
- a) All refuse to be used for now and are not consumed. The simple capsules work again once the DBC code is free of CustomNPC+, the rest after the effect rewrite.
- b) As a, and items that don't work are hidden from the creative tab.
- c) NPCDBC gets an effect system of its own now.
- Pick: a.

### Static fields of `DBCUtils`
Scripts and our mixins write the same public static fields, for example `lastSetDamage`. If the rules move out of `DBCUtils`, scripts can't reach a moved field, because Nashorn doesn't see inherited ones.
- a) Move them. Scripts that use them break.
- b) Keep them on `DBCUtils` and let the new code reach them through an interface.
- c) Leave `DBCUtils` where it is until forms are rewritten.
- Pick: c, with b for a single field if a mixin needs it.

### `lib/CustomNPC-Plus.jar`
It holds the same classes as the submodule and nothing uses it any more.
- a) Delete it.
- b) Keep it, for example for a quick look with a decompiler.
- Pick: a. Not done, because it is the owner's file.

### The deleted skill crash in 1.2.2
A player who learned a custom skill that was deleted, or whose file is missing, crashes the game or can't join. 1.2.1 and 1.2.2 have this, 2.0 is fixed. The level stays in the player's file in case the skill comes back.
- a) Put the same fix into 1.2.2 before its release.
- b) Leave 1.2.2 as it is.
- Pick: a. Not done, because 1.2.2 is ready for release and the owner decides what goes in.

### Which CrystalGUI players install
Our screens need a CrystalGUI newer than its last release, 0.0.1. We build it from a commit, with small changes of our own (`crystal-patches`).
- a) Ship our jars next to the mod, with their source, as the LGPL asks. Another mod that needs a different CrystalGUI can't be installed beside ours.
- b) Ask its authors for a release or a snapshot that holds this commit, and offer them our changes.
- Pick: a until b exists.

### A client with our mod on a DBC server without it
DBC's config packet is read with our extra data that the server never wrote, so the client crashes while joining. 1.2.1 does the same.
- a) Refuse such a server with a `@NetworkCheckHandler`: servers that have DBC but not this mod. Players see why instead of crashing.
- b) Have the server's data say whether it carries our additions. It can't: DBC's packet has no room for that.
- c) Leave it.
- Pick: a, in its own change. Not done, because it changes which servers players can join.

### Learning a DBC skill costs no TP
`SkillEvent.Learn` never stores the cost it is given, so the event carries 0 and the player pays nothing. 1.2.2 does the same. Without CustomNPC+ there is no event, so the real cost is paid there.
- a) Fix it in 2.0, in its own commit with a changelog line.
- b) Fix it in 2.0 and in 1.2.2.
- c) Leave it.
- Pick: c until the owner decides, because phase 4 keeps how the game plays.

### What phase 4 left for phase 5
In `main`, because they need forms, auras, custom skills, NPCs or `DBCUtils`: `DBCUtils` itself, DBC's form, ki and damage maths, ki charging, and the aura, bar and screen mixins. Without CustomNPC+ the divine multiplier, ki revamp and charging dex options therefore do nothing. The small interface in front of the packet code is not made either: `DBCPacketHandler.Instance` is still called directly.
- a) Make the interface first in phase 5, and move the rest with the system it belongs to.
- b) Leave the interface until the switch to Crystal's networking.
- Pick: a.

## Settled
- **Modules are source sets of one Gradle project**, `api <- core <- dbc <- main`, where `main` is the old code that may use CustomNPC+. The compiler enforces the arrows. Subprojects would each need their own Minecraft and a merge of jars and refmaps.
- **The mod class keeps its name.** FML hands the mod object to addons, and a second mod class would break `CustomNpcPlusDBC.instance`.
- **CustomNPC+ is never in our jar.**
- **`AbstractPacket` lost `npc`, `setNPC`, `needsNPC` and `getPermission`.** Their types belong to CustomNPC+, and no packet of ours used them. A packet from another mod that overrides `getPermission` or `needsNPC` is no longer checked for it and must do so in `receiveData`.
- **`DBCForm.getParent` and `getChild` and the constructors of `DBCDataStats` and `DBCDataBonus` take a `DBCPlayerData`**, the class above `DBCData` that works without CustomNPC+. Scripts and source code that pass a `DBCData` still work, a compiled mod that calls them must be compiled again.
- **Networking and saving stay our own** until a Crystal release contains its networking. The packet code is to sit behind a small interface, so switching later is easy.
