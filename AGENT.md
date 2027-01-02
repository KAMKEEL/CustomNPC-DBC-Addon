# NPCDBC 2.0: internal guide

Internal notes for whoever changes this code, agents included. User documentation lives elsewhere.

**What this is:** the CustomNPC+ DBC Addon for Minecraft 1.7.10, being rewritten as NPCDBC 2.0 on `rewrite/2.0`, branched from `main` (1.2.1). Old and new code live side by side until each part is replaced. The `ressurrection` and `race` branches are sources of ideas and are never merged.

## Start here
Current work is on the branch `phase-8`, which holds phases 5 and 6 too; check it out first. The repository's default branch, `main`, is 1.2.1.

Plans are on their own branch, `plans`, which holds no code. Check it out once per computer, beside this checkout: `git fetch origin plans && git worktree add ../npcdbc-plans plans`.

If you have no context: read this file, then `INDEX.md` of the plan library and the `agents/` notes of a plan (where the work stands and what to take), then [`DECISIONS.md`](DECISIONS.md). Before changing code, read the `AGENT.md` of its package.

| For | Read |
| --- | --- |
| Plans, their state and history | `../npcdbc-plans/INDEX.md` |
| What makes records inherit | [`docs/record-rules.md`](docs/record-rules.md) |
| 1.2.1's data, for compatibility and migration | [`docs/data-model.md`](docs/data-model.md) |
| Testing in the real game | [`tools/testing/`](tools/testing/README.md) |

A medium or large feature gets a plan in the library before code. Its sessions are a `PLAN-X-MAIN` that leads, letter sessions (`PLAN-X-A`, `-B`) that each complete independent items, and a `PLAN-X-REVIEW`; see `roles/` there. MAIN has about 3 of them unless the owner allows more; the others use at most 2 subagents at once, and no subagent is solely responsible for implementing something. Small fixes need no plan, but every commit is still reviewed. Several people and AI clients work here: what one needs to know goes into the repository, not a chat.

## CrystalGUI and CrystalGraphics
Our screens and more are built on these two libraries. Their sources and docs are in this repository, as submodules to read:

| Folder | Start at | Networking |
| --- | --- | --- |
| `reference/CrystalGUI` (the UI, "CGUI") | `AGENTS.md`, then `dev-docs/` (developers) and `docs/` (guides) | `dev-docs/CGUI_NETWORKING_PRIMER.md` |
| `reference/CrystalGraphics` (the engine under it, "CG") | `AGENTS.md`, then `docs/` | `docs/NETWORKING.md` |

- A folder is empty, as in a new clone or worktree: `git submodule update --init reference/CrystalGUI reference/CrystalGraphics`.
- Paths starting `CrystalGraphics/` in CGUI's docs mean `reference/CrystalGraphics/`; leave the empty folder of that name inside CGUI.
- CGUI's `docs/` is a submodule of its own. If it is empty: `git -c core.longpaths=true -C reference/CrystalGUI submodule update --init --checkout docs` (some paths there are too long for Windows without that setting).
- Before using, judging or reviewing anything of either library, read its `AGENTS.md` and the `CLAUDE.md` of each package concerned. Put this, with the two folders, in the brief of every session or agent that will.
- **Never change anything in `reference/`,** and add or change no patch in `crystal-patches`. A missing feature or a bug is for their developer: write down what we want, what exists and what is missing, and give it to the owner. Security findings never go into this public repository.
- The folders hold the commits we build, without `crystal-patches`. Move each only together with its pin, `crystalCommit` or `crystalGraphicsCommit`. Before asking for a feature, check their newest branches on GitHub (on 2027-01-02 `worktree-rhi` for CGUI and `rhi` for CG).
- Their rules for building, testing and committing are for work in their own repositories.

## Where notes go
- This file: rules and routing for the whole repository.
- An `AGENT.md` in a package: what that package is for, its rules and its traps. Change it in the same commit as the code it describes.
- Don't list every class or repeat the code. Write down what the code can't say.

| Guide | Covers |
| --- | --- |
| [`src/core/java/kamkeel/npcdbc/core/AGENT.md`](src/core/java/kamkeel/npcdbc/core/AGENT.md) | New 2.0 code that knows nothing of Minecraft |
| [`src/core/java/kamkeel/npcdbc/storage/AGENT.md`](src/core/java/kamkeel/npcdbc/storage/AGENT.md) | Record and player files in the world folder |
| [`src/core/java/kamkeel/npcdbc/migration/AGENT.md`](src/core/java/kamkeel/npcdbc/migration/AGENT.md) | Turning a 1.2.1 world into 2.0 data |
| [`src/dbc/java/kamkeel/npcdbc/form/AGENT.md`](src/dbc/java/kamkeel/npcdbc/form/AGENT.md) | Record forms in the game |
| [`src/dbc/java/kamkeel/npcdbc/client/render/AGENT.md`](src/dbc/java/kamkeel/npcdbc/client/render/AGENT.md) | Drawing players with and without CustomNPC+ |
| [`src/dbc/java/kamkeel/npcdbc/network/AGENT.md`](src/dbc/java/kamkeel/npcdbc/network/AGENT.md) | Packets: what the server may trust, and size limits |
| [`DECISIONS.md`](DECISIONS.md) | Choices already made, and those the owner still has to make |
| [`src/fixtures/AGENT.md`](src/fixtures/AGENT.md) | Running the game unattended, and the 1.2.1 fixture worlds |

## Modules
```
api <- core <- dbc <- main -> CustomNPC+
```
Each is a source set, `src/<module>/java`, and all four end up in one jar. The compiler enforces the arrows (`gradle.modules.gradle`).

| Module | Holds | May use |
| --- | --- | --- |
| `api` | Script interfaces without CustomNPC+ types | Minecraft |
| `core` | Data, rules, and configs that need no DBC | Minecraft |
| `dbc` | Access to DBC, client code and mixins, as long as they don't need CustomNPC+ | Minecraft, DBC |
| `main` | Everything from 1.2.1 that isn't free of CustomNPC+ yet | everything |

- New code goes into `core`, or into `dbc` if it needs DBC, is client code or is a mixin. Only what needs CustomNPC+ goes into `main`.
- When a class in `main` no longer needs CustomNPC+, move it and keep its package: scripts, addons and mixin configs find it by name.
- The mod ID and logger are in `NPCDBC` (core). `CustomNpcPlusDBC.ID` stays for other mods.
- A CustomNPC+ helper that code outside `main` needs gets an own copy with the same results and the same simple name, such as `util.ValueUtil`. Copy only what is used.
- `dbc` calls `main` through a hook, or through an interface the class in `main` implements (`BlurredScreen`). `main` sets each hook once in preInit.
- All hooks are in `hook.Hooks` (dbc) and nowhere else, or the startup check misses them: with CustomNPC+ a hook that isn't set stops the game.
- What a hook does without CustomNPC+ is its fallback in `Hooks`; callers never check for null. A permission hook's fallback refuses.
- The mod class creates `CustomNpcsMain` and the proxy by name, depending on the side and whether CustomNPC+ is installed. Never put `@Mod`, `@SidedProxy`, `@Mod.Instance` or `@Metadata` on a class in `main`: FML loads those classes even without CustomNPC+.
- A player's values are in `DBCPlayerData` (dbc), with our CustomNPC+ parts in its subclass `DBCData`. `dbc` gets them from `Hooks.PLAYER_DATA` and never creates one itself, or a player has two. On the server each call loads the saved values into that one object again, so save a change before anything else can ask for it. Don't keep the object in a field: a respawn makes a new one. On a client without CustomNPC+ it is empty (race 0, no attributes) and shows no error, so a mixin in `dbc` that uses it must run only on the server, or take its values from `JRMCoreH`. `DBCPlayerData` may not touch the tags only `DBCData` knows, or playing without CustomNPC+ deletes forms and custom skills.
- Event handlers: `DBCServerEvents` and `DBCClientEvents` (dbc) hold what needs no CustomNPC+. `ServerEventHandler` and `ClientEventHandler` (main) extend them and are registered instead. Never override a `@SubscribeEvent` method: without its own annotation Forge drops the handler and only prints an error. Let the event method call a protected method and override that.
- Items are registered in `dbc` whether CustomNPC+ is installed or not, always under the same names and config conditions. Forge deletes unregistered items from the world for good. What an item does goes through `Hooks.ITEM_USE`.
- A public static field that other code may write stays in its class. Lower modules read it through a hook; a copy would miss their writes.
- `NPCDBCLateMixins` lists a mixin from `main` with `withCustomNpcs`. Early mixins must all be in `dbc`, because they are chosen before the mod list exists.
- A mixin that changes what DBC or we send or read goes into `dbc`: server and client need not both have CustomNPC+, and one side alone misreads the rest of the packet.
- Resources all stay in `src/main/resources`. Mixins of both modules use the same configs, and the build merges their refmaps.

## Rules
- Few comments, only for what the code can't show. English only. No column alignment. No duplicated logic.
- Write new and touched code with records, `var`, `switch` expressions and pattern matching where they make it clearer, without breaking what scripts, addons or mixins use. The library stays Java 8's, and `api` has the limits under Build.
- `kamkeel.npcdbc.api` is used by other people's scripts. Never remove or change a method: add the new one, mark the old one `@Deprecated` and have it delegate.
- Every world saved by 1.2.1 must load in 2.0 with the same values. Older versions go through 1.2.1 first.
- One topic per commit, reviewed by a second agent, without attribution lines.
- Never run `git reset --hard`, `git clean`, `git stash` or a forced push here without the user's explicit yes.
- `run/` holds the developer's own worlds. Test in a separate worktree (`tools/testing/worktree.sh`).

## Build
- Gradle runs on JDK 25. We write modern Java and ship Java 8 (`gradle.java8.gradle`): records, `var` and `switch` expressions are fine, but the library is Java 8's. javac doesn't check that: a newer method compiles, and works only if jvmdowngrader has a stand-in. `checkJar` fails on a stand-in it doesn't list, but one with no stand-in passes the build and fails only when it runs on Java 8. In `api` only new types become records, and `api` sources must stay readable for JDK 11's Javadoc (`var` is fine; records, `switch` expressions, pattern matching and text blocks are not, and only the publish workflow notices). Using them there needs a newer Javadoc first.
- Run the game through the Gradle tasks. IntelliJ's "IJ Native" run configurations and hotswap put modern classes into a Java 8 game.
- A JDK 8 is needed too: the CustomNPC+ source and the tests use it.
- The CustomNPC+ source in the `CustomNPC-Plus` submodule is a source set of its own and never enters our jar. Development runs load it as a separate jar, and `-PwithoutCNPC` leaves it out.
- `runObfClient` and `runObfServer` have no CustomNPC+. Test the release jar in a separate instance with the published CustomNPC+ jar.
- `./gradlew build` checks the release jar (`gradle.checks.gradle`): only files listed there, and no development names of Minecraft members, and no use of a member that only CustomNPC+'s access transformer opens. In development all three work, so only this check or a real game finds them.
- `standaloneTest` (part of `build`, on Java 8 with the downgraded classes) loads every class of `api`, `core` and `dbc` without `main`, CustomNPC+ and Janino, and applies the mixins of `dbc`, except the OptiFine ones, to the real classes. It runs none of our code, so types used only inside a method body are left to the compiler and the game.
- `./gradlew compareApi -Pold=<jar>` lists public and protected members that changed since an older release jar. It only prints; every difference needs a reason in the commit.
- `./gradlew test` runs the unit tests, also on Java 8; `tools/testing/` checks in the real game, one run at a time on a computer: everything that starts a fixtures game goes through its queue.
- CrystalGUI and CrystalGraphics are built from pinned commits, because the last release is too old for our screens. Run `./gradlew buildCrystal` once: about 12 minutes, 2 GB of disk plus downloads. Other tasks stop with a message until then. The result is in the Gradle user home, so all worktrees share it. CrystalGraphics has its own pin, as CrystalGUI's submodule can be behind what it needs. Upstream can drop a commit; the project owner keeps an archive of the sources.
- That build includes our changes from `crystal-patches`, so the mod needs exactly these jars and refuses the released ones.
- To move to another commit, set `crystalCommit`, `crystalGraphicsCommit` and `crystalVersion` in `gradle.properties` and the two versions in `@Mod`.
- `-PcrystalLanguage` adds Crystal's optional scripting module.
