<!-- SWITCHU: SwitchUNative's own README (Peanuts Native's is at https://github.com/igawa6/peanuts-native). peanuts/scripts/games_catalog.py finds no table markers here and leaves it alone. -->
<div align="center">

# SwitchUNative

**Your Switch games on Android, natively, in a home that feels like a console.**

**[Website](https://aidencantcode.github.io/SwitchUNative/)** · **[Download](https://github.com/aidencantcode/SwitchUNative/releases/latest)** · **[Compatibility](https://aidencantcode.github.io/SwitchUNative/compat/)**

<img src="switchu/media/home.jpg" alt="SwitchUNative's Home: Metroid Prime 4: Beyond selected, its hero art and logo across the top, the games in glass frames and the dock in glass" width="880">

</div>

SwitchUNative plays Switch games on Android as native ports: each supported game is rebuilt on your phone or handheld from your own copy and runs
directly on its CPU and GPU, with no emulator in between. It is built on [Peanuts Native](https://github.com/igawa6/peanuts-native) and adds a
home of its own: a carousel of your games under their hero art, a store page for every game, themes, and glass that bends what is behind it.

You bring the games, the keys and the firmware, from your own console. SwitchUNative ships none of them.

**Download:** the APK is on the [Releases](https://github.com/aidencantcode/SwitchUNative/releases) page, named after the Peanuts Native version it is
built on (SwitchUNative 0.1.10 is Peanuts Native 0.1.10 and SwitchUNative's own changes). What changed in each: [CHANGELOG.md](CHANGELOG.md).
It installs beside Peanuts Native (`dev.nxnative.android.switchu`), with its own games folder and saves.

## Home and themes

<table>
<tr>
<td><img src="switchu/media/home-shelf.jpg" alt="Home: the next game selected, its art behind the glass"></td>
<td><img src="switchu/media/studio.jpg" alt="Studio: themes, background, colours, Home, glass, notifications, games and saves, art sources"></td>
</tr>
<tr>
<td align="center">Home</td>
<td align="center">Studio</td>
</tr>
</table>

- **Home**: the selected game's hero and logo across the top; a carousel (or a two-row shelf) of tiles in glass frames that spring under the focus, with a ring of glass in your highlight colours; your Wi-Fi, battery and time; a glass dock (Store, Studio, Builds, **+** to add a game, Settings); the pad's hints. A plays, X opens the store page, Y the game's menu. Tap **SwitchU** for the version.
- **Themes**: ten presets (Cloud, Mint, Aurora, Aero, Midnight, Ocean, Ribbons, Bubblegum, Sunset, Neon), each a background, its colours and an accent. Then any part of it: eight animated backgrounds or **your own picture, GIF or video**, dimmed as you like; the accent and highlight colours (swatches or a colour wheel); light or dark; your own font.
- **Glass** on every panel: it bends what is behind its edges, with rainbow edges like a lens (a port of [liquidglass](https://github.com/ybouane/liquidglass)'s shader, Android 13 and newer). Studio › Glass: Glass, Tint or Solid colour, with Roughness (clear to matte), Refraction, Edge light and Rainbow edges.
- **Installing a game**: **+** on the dock: pick the game, its update and its DLC. The installer shows your files' version beside the one the game was tested with, in red on a mismatch, with **Build anyway**. While it builds, a rainbow ring fills round its tile and its art goes from black and white to colour.
- **Notifications**: a glass card with a glow that travels round the screen's edge when a build finishes, art arrives or a theme changes. Top or bottom, accent or rainbow glow, which glass, how long.

<img src="switchu/media/game-menu.jpg" alt="A game's menu in glass over its art: Play, Store page, Game settings, Build and files, Change the icon" width="880">

## A store page for every game

<table>
<tr>
<td><img src="switchu/media/store.jpg" alt="The Store's Featured page"></td>
</tr>
<tr>
<td><img src="switchu/media/store-page.jpg" alt="Metroid Prime 4: Beyond's store page"></td>
<td><img src="switchu/media/store-page-screenshots.jpg" alt="A store page's description and screenshots"></td>
</tr>
</table>

- **The Store** lists every game this version plays: Featured, All games, Your library, Search.
- **Store pages**: hero and logo, icon, publisher, developer and release year, genres, the description, screenshots (tap for full screen), and Play, Game settings and Files.
- **Art, found by itself**: the store text and official pictures from [Nlib](https://api.nlib.cc) (TitleDB) by title ID; heroes, logos and icons from [SteamGridDB](https://www.steamgriddb.com); descriptions, screenshots and fan art from [TheGamesDB](https://thegamesdb.net) for games Nlib does not know. The last two use your own free API keys (Studio › Art sources).
- **Your own art**: change any game's icon, hero or logo (SteamGridDB's choices, the official one, or your own picture), and add your own screenshots.

## Games and tweaks in SwitchUNative

Everything Peanuts Native plays, SwitchUNative plays. On top of that:

| Game | What SwitchUNative did |
|---|---|
| **The Wolf Among Us Remastered** (`0100E000276F6000`) | A new profile: a reader for Telltale's archives (`.ttarch2`, `.t3fxpack`), so all 4,761 of its shaders build; **up to 120 fps** with display pacing (the game steps by measured time, checked against its own timeline at 60 and at 120) |
| **80's OVERDRIVE** (`01006B1011B9E000`) | Its profile, and the pause and results screens at full speed (a fix in the audio renderer) |
| **Disco Elysium - The Final Cut** (`01006C5015E84000`) | A new profile (Unity 2020.3); boots to its menu; **up to 120 fps** with display pacing |
| **Little Nightmares III** (`010066101A55A000`) | A new profile (Unreal Engine 4): its encrypted pak opened and its LZ4 shader archives decoded on the PC; boots to its title screen; **up to 120 fps** |
| **Assassin's Creed The Rebel Collection** (`010044700DEB0000`) | A new profile: a reader for AnvilNext's `.forge` archives (LZO1X blocks, both versions), so Black Flag's and Rogue's 147,601 shaders split; up to 120 fps. *Not run on a device yet* |
| **Metroid Prime 4: Beyond** (`010019A01E2F2000`) | A new profile (Retro's engine, as Metroid Prime Remastered): 248,405 shaders; **plays at 60 fps on an Odin 3**, every effect drawn; a 5-instruction patch fixes a crash during loads; capped at 60 (it steps once a frame: 120 ran it at double speed) |

<img src="switchu/media/wolf-120fps.jpg" alt="The Wolf Among Us Remastered's title screen at 121 fps on an AYN Odin 3" width="880">

*The Wolf Among Us Remastered at 121 fps (8.2 ms frames) on an AYN Odin 3, Qualcomm's driver.*

<img src="switchu/media/metroid-cinematic-60fps.jpg" alt="Metroid Prime 4: Beyond's opening cinematic at a locked 60 fps on an AYN Odin 3" width="880">

*Metroid Prime 4: Beyond's opening cinematic at a locked 60 fps on an AYN Odin 3 (Turnip).*

<img src="switchu/media/metroid-title-60fps.jpg" alt="Metroid Prime 4: Beyond's title screen at 61 fps on an AYN Odin 3" width="880">

*Its title screen, with the performance overlay: 61 fps, 16.5 ms frames, 3.1 GB.*

## Compatibility

[The compatibility page](https://aidencantcode.github.io/SwitchUNative/compat/) lists every game: whether it plays, its version, its frame rate, who added it, and what SwitchUNative
changed. It and [the website](https://aidencantcode.github.io/SwitchUNative/) are made from this repository (`switchu/compat.py`, `switchu/site.py`)
and published by GitHub Pages on every push, so they follow the games added here and in Peanuts Native.

Who added each game, what its profile patches and how far it plays are all written in **[Peanuts Native](https://github.com/igawa6/peanuts-native)**:
each game's notes are in its `dm/games/<title ID>/README.md` there.

## Building

See [SWITCHU.md](SWITCHU.md): how this fork follows Peanuts Native, what it changes, and how to build the APK.

## Credits and license

SwitchUNative is built on Peanuts Native and Banana Native, and keeps their licences: [LICENSE](LICENSE) (MIT) for the code, and
[android/NOTICE.md](android/NOTICE.md) for what the APK includes (with frame generation in, the APK is GPL-3.0-or-later).

Thanks to Peanuts Native's contributors for the engine and every game profile; Nlib and TitleDB, SteamGridDB and TheGamesDB for the store info and art.
The look takes ideas from iiSU and Cocoon, and its glass from DrasticRA. The glass shader is a port of [ybouane/liquidglass](https://github.com/ybouane/liquidglass)
(MIT; its notice is in [switchu/THIRD_PARTY.md](switchu/THIRD_PARTY.md)). SwitchUNative is not affiliated with any of them, nor with Nintendo.
