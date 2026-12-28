# crystal: CrystalGUI trial

> Up: [`src/fixtures/AGENT.md`](../../../../../AGENT.md)

A dev-only screen that proves CrystalGUI works on 1.7.10 beside DBC and CustomNPC+. Mode `screen` opens it, clicks and types through Crystal's input, checks what the server received and saves pictures to `run/fixture-reports/screenshots`. Add `-PcrystalLanguage` to include the optional scripting module.

We use an unreleased CrystalGUI, built from the commit RPG Core uses. How to build it: `./gradlew buildCrystal`. What we change in it: `crystal-patches`, each with its reason at the top.

Points marked *(read)* come from Crystal's source. The others were seen in our game.

## The pattern for our screens
A screen is an **application** whose state lives on the server:

| Class | Part |
| --- | --- |
| `FormKeysModel` | The state: a plain class with public fields and a codec. The client gets its own copy |
| `FormKeysApp` | The application: its state, the commands a client may send, and the server's half |
| `FormKeysPage` | The page, built by the client only |
| `FixturePlugin` | Lists the application, found through `META-INF/services` on both sides |

- `KIND.open().show()` on the client asks the server, which answers in `onAsk` with `open()` or `refuse(reason)`. **Check permissions there and in every command.** The player comes from the connection.
- After changing the model on the server call `TYPE.touch(model)`, or the client isn't told.
- The client changes a value with `edited(getter, setter)` and asks for something with `send(command, value)`. Limits on a field are only hints for honest clients, so `afterEdit` checks them again.
- Fields a client must not change need `readOnly` in the codec.
- `gameScale()` follows Minecraft's GUI scale. Without it the page ignores that setting.
- `destroyOnClose()` ends the application with its screen. Without it a closed screen is kept, with its server session *(read)*.
- Escape, the mouse, the keyboard and the drawing are Crystal's. We need no `GuiScreen`.

## Traps
- **A page runs on its own thread.** Never touch its elements from the client thread, or Minecraft from the page. Use `CgUiScreen.runOnScreen`, which waits, only in tests.
- **An edit can arrive after a later command.** Each field sends one edit at a time and waits for the answer, so "save" right after fast typing may use the old text *(read)*. Send the value inside the command when that matters.
- **The screen can open late**, whenever the server's answer comes, over whatever the player is doing by then *(read)*.
- Single-player must not pause under it, or the server never answers. Not pausing is the default.
- **A page taller than the window is centered, so its top is cut off too.** Give the page `max-height: 100%; overflow: auto` and its children `flex-shrink: 0`. Test at GUI scale 3.
- **`ColorSelector` with `bindBidirectional` never sends what the player picks**, a bug in Crystal. Use `bind` and send from `onColorChanged`, as `FormKeysPage` does. Check other widgets with real clicks too, because the page looks right while the server gets nothing.
- **Give every `TextField` a `setMaxLength`.** Measuring gets slow with length: 0.25 s at 2,000 characters. It now slows the page and not the game.
- `§` color codes are drawn as text. Names need converting before they are shown.
- Colors in stylesheets are `#RRGGBBAA`, not Minecraft's `AARRGGBB`. Colors in Java, such as `ColorSelector` values, are ARGB.
- Opening a Crystal screen builds its whole desktop in memory. The desktop has no key in our build, but players can bind one.
- Every server gets a shared `workspace` folder that any connected player can read and operators can write to *(read)*.
- `rfg.deobf` does nothing for modules from a local Maven folder and doesn't say so. The game then stops with `NoSuchMethodError: func_...`. Pass it files.
- DBC hides its whole HUD when the game window is not in front. A picture without the HUD is not a rendering bug; `showWorld` forces the focus flag.
- Item slots inside a page don't work on 1.7.10 *(read)*.

## Frame rate
The trial reports frames per second in the fixture world and at the empty sky. Measured in development on an integrated graphics chip:

| | 0.0.1 | our build |
| --- | --- | --- |
| Fixture world | 7.7 to 8.1 | 6.4 to 7.1 |
| Sky | 33 to 36 | 26 to 30 |
| Sky with the screen open | 31 to 33 | 24 to 25 |

- The fixture world is slow because of DBC's particles and entity searches, not Crystal. The first seconds after joining are slower still, so compare only the later values.
- CrystalGraphics hooks into 17 places of the game, entity rendering included, and 0.0.1 had 3. Why it costs more even without a screen is not known.

## Changed since 0.0.1
- `com.crystalgui.net.window` is gone, with `Networked`, `UiType`, `ServerScope` and `ClientWindows`. Applications replace it.
- The server no longer builds elements. It only sends state.
- Our own `GuiScreen` around a `UIDocument` is no longer needed.

## Networking: ours or Crystal's
Crystal's is used by its screens. Records, login sync and player data keep our own packets, because Crystal's networking has never been in a release and still changes. Small messages can also arrive before a larger one sent earlier *(read)*; ours arrive in order. Keep packet code behind a small interface, so switching later stays easy.

Our packet rules and limits: [`network/AGENT.md`](../../../../../../dbc/java/kamkeel/npcdbc/network/AGENT.md).
