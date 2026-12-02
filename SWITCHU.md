# SwitchUNative

A personal fork of [Peanuts Native](https://github.com/igawa6/peanuts-native) that follows its `dev` branch. The app works the same as Peanuts Native: you import your own game dumps and keys, it prepares each game on the phone, and it plays them. SwitchUNative only adds a few games and its own branding. A new home screen is planned (below).

It installs as **`dev.nxnative.android.switchu`** ("SwitchUNative"), next to Peanuts Native, and keeps its own data. One APK carries every game.

**This repository holds no game data or keys of any kind:** no NSPs, `.nup` files, packs, shader libraries, firmware, keys or APKs. Nothing of that kind may be committed or uploaded here.

## What differs from Peanuts Native

| Change | Files |
|---|---|
| App name and package: `nxApp=peanuts`, `nxAppId=switchu`, `nxLabel=SwitchUNative` as the build defaults | `android/app/gradle.properties` (the block marked `SWITCHU`) |
| 80's OVERDRIVE (`01006B1011B9E000`, update 1.1.0) | `dm/games/01006B1011B9E000/`, the title list (`peanuts/release-titles.txt`, `nxGames`, `peanuts/games.tsv` → `games_catalog.py`), a row in `dm/tools/tests/test_android_frame_rate_games.py` |
| The audio renderer holds an update for a rendered frame only when the renderer has effects. This fixes MonoGame games' pause and results screens running at 9 to 17 fps; `DM_AUDREN_WAIT=1` restores the old behaviour. | `dm/host/hle_audren.c`, its test in `dm/host/tests/t_audren_layout.c`, `docs/reference/audio.md` |

The game profile and the audio fix are written to upstream's rules (patches gated by build ID, no per-title branches in shared code), so each can also be offered upstream as a pull request of its own.

## Keeping up with Peanuts Native

```sh
git fetch upstream
git rebase upstream/dev        # the commits above sit on top of upstream's dev
python3 peanuts/scripts/games_catalog.py   # if upstream's title list changed: rewrites games.json and the README tables
python3 dm/tools/tests/test_android_games.py && python3 dm/tools/tests/test_android_frame_rate_games.py
```

If a rebase conflicts in `nxGames` or `peanuts/release-titles.txt`, take upstream's line and add this fork's title IDs back at the end.

## Building

This is the same as a Peanuts Native build. First build the on-device packer's stage, with `android/ondevice/build.sh <work dir>` on a Mac or `peanuts/scripts/ondevice-stage.sh <work dir>` on Linux (it needs zsh, and `ANDROID_NDK_HOME` set). Then:

```sh
cd android/app
./gradlew apk -PnxPackStage=<work dir>/stage     # → out/nxnative-android-peanuts.apk, installed as dev.nxnative.android.switchu
```

Install the publishing hooks once per clone with `sh peanuts/scripts/install-hooks.sh`. The pre-push hook runs `check-publish.sh`, which blocks AI attribution and private paths or addresses.

## Planned

- A carousel home screen with themes, a game page per supported title (art and descriptions from SteamGridDB and OpenGamesDB), and themed notifications.
