# crystal: CrystalGUI 0.0.1 trial

> Up: [`src/fixtures/AGENT.md`](../../../../../AGENT.md)

A dev-only screen that proves CrystalGUI works on 1.7.10 beside DBC and CustomNPC+. Mode `screen` opens it, clicks and types through Crystal's input, checks what the server received and saves pictures to `run/fixture-reports/screenshots`. Add `-PcrystalLanguage` to include the optional scripting module.

`TrialScreen` is the pattern for our real screens: an ordinary `GuiScreen` holding a `UIDocument`. `FormKeysPanel` is the pattern for a panel: `build` and `serve` run on the server, the client rebuilds it.

## Learned
- **Read the source inside the jar**, `assets/crystalgui/sources` in `com.crystalgui:core`. The GitHub source is newer than 0.0.1 and different: networking moved from CrystalGUI to CrystalGraphics and its classes were renamed (`ProtocolConnection` became `CgProtocolConnection`).
- **Don't use Crystal's desktop** (`CgUiScreen`, F6 and F7). It starts the Crystal Editor, an IDE, on top of our window, and ignores Minecraft's GUI scale. Our own screen avoids both, but the keys still work, and opening the desktop replaces our mount. So set the mount every time a screen opens.
- Use only `com.crystalgui` and `com.crystalgraphics` core classes. `com.crystalgui.mc` is internal. A client asks for a window with `ClientWindows.requestOpen`; the server allows it with `ServerWindows.openable`, which must check permissions itself.
- `closedByServer` can run on the network thread. Set a flag there and close in `updateScreen`.
- A window can arrive after the screen was closed. Close it at once, or it stays open on the server until logout.
- `endFrame` must run even if painting throws. The paint context is shared, so one skipped `endFrame` breaks every later frame. Crystal's own desktop has this gap.
- Limits: 64 windows per connection, 10,000 elements and 2 MB per window, 600 messages a second.
- Installing CrystalGUI gives every server a shared `workspace` folder that any connected player can read and operators can write to.
- The screen must not pause the game, or single-player never answers.
- Around painting, call `CgGlState.invalidateAllIfPresent()` and restore texture unit 0, no shader and 2D textures. Without that Minecraft and Crystal see each other's stale GL state.
- `StyleSheet.DEFAULT` is not added automatically.
- Colors in stylesheets are `#RRGGBBAA`, not Minecraft's `AARRGGBB`. Colors in Java, such as `ColorSelector` values, are ARGB.
- DBC hides its whole HUD when the game window is not in front. A picture without the HUD is not a rendering bug; `showWorld` forces the focus flag.
- **Give every `TextField` a `setMaxLength`.** It measures text once per character from the start, once per edit: about 0.2 s at 1,000 characters, 0.4 s at 2,000, and a frozen client at 100,000. Set it in `build`, which also runs on the server, so the server cuts to that length too.
- `§` color codes are drawn as text. Names need converting before they are shown.

## Networking: ours or Crystal's
Decided: Crystal's is used by its screens. Records, login sync and player data keep our own packets until Crystal's networking stops changing, then they switch. Keep packet code behind a small interface so that stays easy. Why not yet:
- The API already changed after 0.0.1.
- Messages are interleaved, so a small update sent after a large sync can arrive first. Ours arrive in order.

Tested in game: a 100,000-character client message arrives whole, though 1.7.10 allows only about 32 KB per client packet. Also tested on a dedicated server: the panel works, survives a dimension change by being opened again, and a kick with it open ends on the normal disconnected screen. The rest comes from reading the source.

Before `LargeAbstractPacket` carries anything from client to server it needs what Crystal has: a size limit, since it allocates whatever size the sender claims, and a cleanup of unfinished messages when a player leaves. Crystal allows 8 MB of unfinished messages per connection and drops what goes over, with only a log line.
