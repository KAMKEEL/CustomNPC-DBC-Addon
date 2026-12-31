# Packets

Our own packets, used until Crystal's networking stops changing. The code is still from 1.2.1.

## Sending
The mod's code sends through `DBCNetwork`, not `DBCPacketHandler.Instance` (the test fixtures still do). `DBCPacketHandler` is the one `PacketSender`; another network library goes behind that interface. Packet classes and receiving are still tied to our handler.

## Rules
- **Never trust a client.** Take the player from the connection, not from the packet, and check every size, ID and permission on the server.
- **The REQUEST channel edits content.** `Hooks.MAY_REQUEST` decides who may use it, and without the hook nobody may. A packet that changes content must also ask `Hooks.MAY_EDIT` in `receiveData`, which leaves the answer to CustomNPC+ (later Scribe) and refuses without it.
- **Packet IDs are the ordinals of the `EnumPacket...` enums.** Only add at the end. `DBCPacketHandler` registers packets free of CustomNPC+, `LegacyPackets` in `main` the rest.
- **Register packets only the server sends** with `registerClientOnly`. The server then drops them unread. Checking the direction in `receiveData` is too late.
- `FormRequest` is all a client may ask about record forms: transform, revert, select and save the Form Wheel (`DECISIONS.md`). Another request needs the owner's yes.
- `DBCSetValPacket` accepts three values from clients, always for the sender. Add new ones there one by one.
- **No Java serialization.** Reading it can run code the sender chose. Write plain values, as `CapsuleInfo` does.
- **Never reserve memory from a claimed size** without a limit.
- **Forge pads packets with zeros**, because it sends the buffer's whole array. Read lengths from the packet, not `readableBytes()`.

## Records
`RecordSync` sends `Content.records()` at login, before anything that could refer to a record, then each change to everyone. The client keeps them in `Content.CLIENT`, emptied on every connect. `RecordMessages` (core) is the content of the messages; the client only reads it.

`PlayerSync` sends what players have (`PlayerRecords`) after the records: each player everything of their own, and everyone what others can see, which is the selections and their colours of the form they are in. `core/player/PlayerSharing` decides who gets what; the client keeps it in `Content.CLIENT_PLAYERS`, also emptied on connect.

## Large messages
`LargeAbstractPacket` splits a message into pieces of 10,000 bytes and `MessageAssembler` joins them. Only the server sends them; all unfinished ones together may take 64 MB, and they are dropped on disconnect. To accept one from a client, give each player their own assembler with a much lower limit, and clear it when they leave.

`MessageAssembler` has unit tests. The fixtures' dedicated server run sends forged packets; the report says what the server did with them.

## Known problems
- Not every packet a client may send follows the first rule yet. Check each one when it is replaced.
- At login `PingPacket` arrives before the skill list, so the client has no custom skills until the next update. Send definitions before player data.
