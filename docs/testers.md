# Testing a 2.0 development build

2.0 is unfinished. **Use a copy of your world**, never the only one.

## What goes in `mods/`
The same mods on the server and on each client:

| Mod | From |
| --- | --- |
| Dragon Block C, JRMCore, JBRAClient, JFamilyC | as for 1.2.1 |
| UniMixins | as for 1.2.1 |
| The addon jar | the build you were sent |
| `crystalgraphics`, `crystalgraphics-joml`, `crystalgui` | sent with it. Released versions of CrystalGUI are refused |
| CustomNPC+ | optional. A server with it needs clients with it |

Without CustomNPC+ the game starts and worlds load, but forms, auras, custom skills and our items don't work yet.

Minecraft 1.7.10 on Java 8 is tested. Java 17 and newer (lwjgl3ify) and OptiFine are not: say so if you try them.

The first start compiles shaders and can take some minutes, partly with a black window.

## Reporting
Send `logs/fml-client-latest.log` (or `fml-server-latest.log`), the crash report if there is one, your Java version and what you did.

## For whoever sends the build
1. `./gradlew buildCrystal` once, then `./gradlew build`. The addon jar is the one in `build/libs/` without `-dev`, `-sources` or `-api` in its name.
2. The three Crystal jars are in `<Gradle user home>/crystal/<crystalVersion>/maven/com/`: `crystalgraphics/crystalgraphics`, `crystalgraphics/crystalgraphics-joml` and `crystalgui/crystalgui`, each in a folder named after the version.
3. They are LGPL: send their source too, the folder `crystal/<crystalVersion>/source` (with our patches applied, without its build folders), or a place to download it.
4. Their authors allowed sharing these builds with testers. Publishing them anywhere else is not covered.
