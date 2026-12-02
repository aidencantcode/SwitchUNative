# SwitchUNative

A personal fork of [Peanuts Native](https://github.com/igawa6/peanuts-native) that follows its `dev` branch. Games import, build and play exactly as in Peanuts Native; SwitchUNative adds a few games, its own branding, and its own home: a carousel Home, a Store with a page per game, Studio (themes, backgrounds, colours, glass, notifications) and themed notifications. The player-facing description is the [README](README.md).

It installs as **`dev.nxnative.android.switchu`** ("SwitchUNative"), next to Peanuts Native, and keeps its own data. One APK carries every game.

**This repository holds no game data or keys of any kind:** no NSPs, `.nup` files, packs, shader libraries, firmware, keys or APKs, and no API keys (the SteamGridDB and TheGamesDB keys are each player's own, typed into Studio › Art sources and kept in the app's settings). Nothing of that kind may be committed or uploaded here.

## What differs from Peanuts Native

| Change | Files |
|---|---|
| App name and package: `nxApp=peanuts`, `nxAppId=switchu`, `nxLabel=SwitchUNative` as the build defaults; the build tag `switchunative-<version>` | `android/app/gradle.properties` (the block marked `SWITCHU`), `android/app/build.gradle` |
| The launcher icon | `android/app/src/main/res/mipmap-anydpi-v26/su_launcher.xml`, `drawable/su_launcher_*.xml`; the manifest's `android:icon` |
| SwitchUNative's UI: Home, the Store and store pages, Studio, the art picker, notifications | `android/app/src/main/java/dev/switchu/` (below) |
| 80's OVERDRIVE (`01006B1011B9E000`, update 1.1.0) | `dm/games/01006B1011B9E000/`, the title list (`peanuts/release-titles.txt`, `nxGames`, `peanuts/games.tsv` → `games_catalog.py`), a row in `dm/tools/tests/test_android_frame_rate_games.py` |
| The Wolf Among Us Remastered (`0100E000276F6000`, base 1.0.0), up to 120 fps | `dm/games/0100E000276F6000/`, `dm/gfx/tools/telltale.py`, `shader_split.py`'s `telltale_shaders`, the title list and frame rate row as above |
| The audio renderer holds an update for a rendered frame only when the renderer has effects. This fixes MonoGame games' pause and results screens running at 9 to 17 fps; `DM_AUDREN_WAIT=1` restores the old behaviour. | `dm/host/hle_audren.c`, its test in `dm/host/tests/t_audren_layout.c`, `docs/reference/audio.md` |
| The README, the compatibility page | `README.md`, `compat/index.html` (from `switchu/compat.py`, `switchu/compat.html`, `switchu/tweaks.tsv`), `switchu/media/` |

The game profiles and the audio fix are written to upstream's rules (patches gated by build ID, no per-title branches in shared code), so each can also be offered upstream as a pull request of its own.

## The UI (`dev.switchu`)

Peanuts' own Home still runs underneath, hidden: the scan, the build queue and the launch stay Peanuts' code. SwitchUNative's layer sits over it and reads the games from it. Peanuts' other pages (Settings, a game's settings, Builds, the first-run setup) show as they are, and Back from them returns to SwitchUNative's Home.

| Class | What it is |
|---|---|
| `Shell` | The layer: the backdrop under everything, Home, the pages over it, the pad's keys, Back, the file pickers |
| `Home` | The hero (art and logo), the shelf of tiles, the status pills, the dock, the hints |
| `StoreFront`, `StorePage`, `GameMenu`, `ArtPicker`, `Studio` | The Store, a game's store page, Y's menu, the art picker, the settings |
| `Art` | Store info and art: Nlib (TitleDB, no key) for every game; SteamGridDB and TheGamesDB (the player's keys) only for games in the player's library; the player's own picks and imports |
| `Installer` | Add a game (Home's `+`): the files picked anywhere, read by the importer's probe, built into the games folder; asks where the games live the first time |
| `Folders` | The games and saves folders, moving saves and games, the history of moves |
| `Halo` | The selection highlight: one ring per window that follows the focused control tagged `R.id.su_target` (`Kit.focusable`), so none is left behind |
| `Skin` | Peanuts' own pages in SwitchUNative's colours: each of its `bn_*` colours mapped to the palette, cards as frosted glass |
| `Backdrop`, `Glass`, `Notify`, `Kit`, `Su` | Backgrounds and themes, liquid glass, notifications, controls, the palette, images and HTTP (the glass, backgrounds and notifications ported from DrasticRA) |

The hooks into upstream files, each one line marked `SWITCHU`:

| File | Hook |
|---|---|
| `MainActivity.onCreate` | `setContentView(dev.switchu.Shell.wrap(this, frame, bananas))` |
| `MainActivity.build` | `dev.switchu.Shell.built(...)`: whether Peanuts' Home is the page |
| `MainActivity.dispatchKeyEvent`, `onBackPressed`, `onActivityResult` | `Shell.key`, `Shell.back`, `Shell.result` first |
| `dev.peanuts.ui.Library` | `render()` tells `Library.suChanged`; the block at its end: `SuGame`/`suGames` (each game's state, paths, and what its tap, page and Build run), `suPath`/`suTreePath` (a picker's URI as a path), `suInstall` (a build from the installer), `suRescan` |
| `dev.nxnative.android.PadFocus.watch` | a SwitchUNative control (tag `R.id.su_target`) gets no Peanuts focus frame: the window's one highlight is `dev.switchu.Halo` |
| `dm/gfx/tools/shader_split.py` | a shader whose record cannot be read back is left out with a `[RED]` line instead of stopping the split (marked `SWITCHU(upstream-candidate)`) |
| `dev.peanuts.PeanutsPrefs.buildGameDir` | `dev.switchu.Folders.gameFolder(...)`: a game's build folder is named after the game (`<games folder>/<Game Name>`), as an import's `.nup` already is; a folder by title ID that an older build made stays in use |

## Games and saves

```
SwitchUNative/Games/<Game Name>/   the game's build: <Game Name>.nup and pack/ (Peanuts' game folder and build folder are both this Games folder)
SwitchUNative/Saves/<Game Name>/   its save (Peanuts' per-game save folder: the launcher's folder_save_<title ID>, given to the game as DM_SAVE)
```

- Adding a game (Home's `+`, `Installer`): the player picks the files (base, update, DLC: NSP, NSZ, XCI, XCZ, .nup, from anywhere); each is read by the importer's probe (`dev.peanuts.importer.Native`) to know what it is; the build is Peanuts' own (`BuildRequest`, `BuildPipeline`) with the Games folder as its root.
- Saves: `Folders.moveSaves` copies a save, checks the copy's size, then removes the old one with what sits beside it (`.lock`, the pending set), and sets the game's save folder; never while a game's process runs. A new game's save starts in the Saves folder (`Folders.placeNewSaves`).
- Every move is written down in the app (Studio › Games and saves › What moved, the `moves` list in `switchu` prefs) with where it came from and the app version.
- **After merging a new Peanuts Native**, check that it still keeps a game's save folder in `folder_save_<title ID>` (`dev.nxnative.android.Prefs.folder`, `GameActivity.saveDir`) and its builds under `PeanutsPrefs.buildGameDir`. If either moved, follow it in `Folders` (`saveOf`, `gameFolder`) before releasing, so saves are found where they are.

## The compatibility page

`compat/index.html` is made from the repository: `python3 switchu/compat.py` (and `--check` to see it is current). Run it after merging upstream or adding a game; a game SwitchUNative added or changed gets a line in `switchu/tweaks.tsv`. GitHub Pages can serve it (Settings › Pages, from the branch's root, at `/compat/`).

## Keeping up with Peanuts Native

```sh
git fetch upstream
git rebase upstream/dev        # the commits above sit on top of upstream's dev
python3 peanuts/scripts/games_catalog.py   # if upstream's title list changed: rewrites games.json
python3 switchu/compat.py                  # the compatibility page
python3 dm/tools/tests/test_android_games.py && python3 dm/tools/tests/test_android_frame_rate_games.py
```

If a rebase conflicts in `nxGames` or `peanuts/release-titles.txt`, take upstream's line and add this fork's title IDs back at the end. If it conflicts in `README.md`, keep this fork's.

## Building

This is the same as a Peanuts Native build. First build the on-device packer's stage, with `android/ondevice/build.sh <work dir>` on a Mac or `peanuts/scripts/ondevice-stage.sh <work dir>` on Linux (it needs zsh, and `ANDROID_NDK_HOME` set). Then:

```sh
cd android/app
./gradlew apk -PnxPackStage=<work dir>/stage     # → out/nxnative-android-peanuts.apk, installed as dev.nxnative.android.switchu
```

Install the publishing hooks once per clone with `sh peanuts/scripts/install-hooks.sh`. The pre-push hook runs `check-publish.sh`, which blocks AI attribution and private paths or addresses.

## Next

- Peanuts' own pages (Settings, a game's settings, Builds, the first-run setup) in SwitchUNative's look.
- Sounds for Home's moves.
